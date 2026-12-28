import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { AuthService } from '../../core/auth/auth.service';
import {
  ClaimDto,
  ItemDto,
  ItemStatus,
  ItemType,
  MatchDto,
} from '../../core/models/campus.models';
import { ItemsService } from '../../core/services/items.service';
import { extractApiError, normalizeDateTimeInput } from '../../core/utils/http-error.util';

type ClaimView = 'all' | 'mine' | 'received';

interface ItemFormState {
  type: ItemType;
  title: string;
  description: string;
  category: string;
  placeText: string;
  roomId: string;
  eventDate: string;
  photoRef: string;
  color: string;
  brand: string;
  signs: string;
  verificationQuestion: string;
}

const EMPTY_FORM: ItemFormState = {
  type: 'LOST',
  title: '',
  description: '',
  category: '',
  placeText: '',
  roomId: '',
  eventDate: '',
  photoRef: '',
  color: '',
  brand: '',
  signs: '',
  verificationQuestion: '',
};

@Component({
  selector: 'app-items',
  imports: [FormsModule, DatePipe],
  template: `
    <div class="page-header">
      <div>
        <h1>Objets perdus &amp; trouvés</h1>
        <p class="muted">Déclarations, correspondances, réclamations et remises via <code>/api/items</code>, <code>/api/claims</code> et <code>/api/matches</code>.</p>
      </div>
      <div class="header-actions">
        <button type="button" class="btn btn-secondary" (click)="loadAll()">Rafraîchir</button>
      </div>
    </div>

    @if (errorMsg(); as err) {
      <div class="alert alert-error" role="alert">{{ err }}</div>
    }
    @if (successMsg(); as ok) {
      <div class="alert alert-success" role="status">{{ ok }}</div>
    }

    <div class="tabs" role="tablist" aria-label="Sections objets perdus">
      <button type="button" role="tab" class="tab-btn" [attr.aria-selected]="activeTab() === 'items'" [class.active]="activeTab() === 'items'" (click)="activeTab.set('items')">
        Objets ({{ visibleItems().length }})
      </button>
      <button type="button" role="tab" class="tab-btn" [attr.aria-selected]="activeTab() === 'claims'" [class.active]="activeTab() === 'claims'" (click)="activeTab.set('claims')">
        Réclamations ({{ visibleClaims().length }})
      </button>
    </div>

    @if (activeTab() === 'items') {
      <div class="section-stack">
        <section class="card">
          <h2>{{ editingId() ? "Modifier l'objet" : 'Déclarer un objet' }}</h2>
          <form class="form-grid" (ngSubmit)="saveItem()">
            <label class="field">
              <span>Type *</span>
              <select [(ngModel)]="itemForm.type" name="itType">
                <option value="LOST">LOST (Perdu)</option>
                <option value="FOUND">FOUND (Trouvé)</option>
              </select>
            </label>
            <label class="field">
              <span>Titre *</span>
              <input type="text" [(ngModel)]="itemForm.title" name="itTitle" required placeholder="Ex: Clés voiture" />
            </label>
            <label class="field">
              <span>Catégorie</span>
              <input type="text" [(ngModel)]="itemForm.category" name="itCat" placeholder="Ex: Électronique, Clés" />
            </label>
            <label class="field">
              <span>Lieu</span>
              <input type="text" [(ngModel)]="itemForm.placeText" name="itPlace" placeholder="Ex: Bloc A, Cafétéria" />
            </label>
            <label class="field">
              <span>Salle (numéro, facultatif)</span>
              <input type="number" [(ngModel)]="itemForm.roomId" name="itRoom" min="0" />
            </label>
            <label class="field">
              <span>Date de l'événement</span>
              <input type="date" [(ngModel)]="itemForm.eventDate" name="itDate" />
            </label>
            <label class="field">
              <span>Couleur</span>
              <input type="text" [(ngModel)]="itemForm.color" name="itColor" placeholder="Ex: Noir" />
            </label>
            <label class="field">
              <span>Marque</span>
              <input type="text" [(ngModel)]="itemForm.brand" name="itBrand" placeholder="Ex: Samsung" />
            </label>
            <label class="field">
              <span>Signes distinctifs</span>
              <input type="text" [(ngModel)]="itemForm.signs" name="itSigns" placeholder="Ex: Coque cassée" />
            </label>
            <label class="field">
              <span>Référence photo</span>
              <input type="text" [(ngModel)]="itemForm.photoRef" name="itPhoto" placeholder="Ex: photo-123.jpg" />
            </label>
            @if (itemForm.type === 'FOUND') {
              <label class="field field-full">
                <span>Question de vérification (seul le propriétaire connaît la réponse)</span>
                <input type="text" [(ngModel)]="itemForm.verificationQuestion" name="itQ" placeholder="Ex: Couleur du porte-clés ?" />
              </label>
            }
            <label class="field field-full">
              <span>Description</span>
              <textarea [(ngModel)]="itemForm.description" name="itDesc" rows="2"></textarea>
            </label>
            <div class="form-actions">
              <button type="submit" class="btn btn-primary">{{ editingId() ? 'Enregistrer les modifications' : "Déclarer l'objet" }}</button>
              @if (editingId()) {
                <button type="button" class="btn btn-secondary" (click)="cancelEdit()">Annuler</button>
              }
            </div>
          </form>
        </section>

        <section class="card">
          <div class="toolbar">
            <h2>Liste des objets</h2>
            <div class="filters">
              <input type="search" aria-label="Recherche par mot-clé" placeholder="Mot-clé (titre, description, lieu)..." [(ngModel)]="keyword" (keyup.enter)="loadItems()" />
              <input type="text" aria-label="Filtrer par catégorie" placeholder="Catégorie" [(ngModel)]="categoryFilter" (keyup.enter)="loadItems()" />
              <input type="date" aria-label="Date de début" [(ngModel)]="fromDate" (ngModelChange)="loadItems()" />
              <input type="date" aria-label="Date de fin" [(ngModel)]="toDate" (ngModelChange)="loadItems()" />
              <select aria-label="Filtrer par type d'objet" [(ngModel)]="typeFilter" (ngModelChange)="loadItems()">
                <option value="">Tous les types</option>
                <option value="LOST">LOST</option>
                <option value="FOUND">FOUND</option>
              </select>
              <select aria-label="Filtrer par statut d'objet" [(ngModel)]="statusFilter" (ngModelChange)="loadItems()">
                <option value="">Tous les statuts</option>
                <option value="OPEN">OPEN</option>
                <option value="MATCH_PROPOSED">MATCH_PROPOSED</option>
                <option value="CLAIM_PENDING">CLAIM_PENDING</option>
                <option value="RETURNED">RETURNED</option>
                <option value="EXPIRED">EXPIRED</option>
              </select>
              <label class="check-inline">
                <input type="checkbox" [(ngModel)]="mineOnly" name="mineOnly" />
                <span>Mes déclarations</span>
              </label>
              <button type="button" class="btn btn-sm btn-primary" (click)="loadItems()">Rechercher</button>
              <button type="button" class="btn btn-sm btn-secondary" (click)="resetFilters()">Réinitialiser</button>
            </div>
          </div>

          @if (loading()) {
            <div class="skeleton-grid" aria-busy="true" aria-label="Chargement des objets">
              <div class="skeleton-line short"></div>
              <div class="skeleton-line tall"></div>
              <div class="skeleton-line tall"></div>
            </div>
          } @else if (visibleItems().length === 0) {
            <p class="empty-state">Aucun objet trouvé.</p>
          } @else {
            <div class="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Type</th>
                    <th>Titre</th>
                    <th>Catégorie</th>
                    <th>Lieu</th>
                    <th>Date</th>
                    <th>Statut</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  @for (it of visibleItems(); track it.id) {
                    <tr>
                      <td>
                        <span class="badge" [class]="it.type === 'LOST' ? 'badge-warning' : 'badge-info'">
                          {{ it.type }}
                        </span>
                      </td>
                      <td>
                        <strong>{{ it.title }}</strong>
                        <div class="subtext">{{ it.description }}</div>
                      </td>
                      <td>{{ it.category || '—' }}</td>
                      <td>{{ it.placeText || '—' }}</td>
                      <td>{{ it.eventDate || '—' }}</td>
                      <td><span class="badge" [class]="itemStatusClass(it.status)">{{ it.status }}</span></td>
                      <td class="row-actions">
                        <button type="button" class="btn btn-sm btn-secondary" (click)="selectItem(it)">Détails</button>
                        @if (canEdit(it)) {
                          <button type="button" class="btn btn-sm btn-secondary" (click)="startEdit(it)">Modifier</button>
                        }
                        @if (auth.isAdmin() && it.id) {
                          <button type="button" class="btn btn-sm btn-danger" (click)="deleteItem(it)">Supprimer</button>
                        }
                      </td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          }
        </section>

        @if (selectedItem(); as detail) {
          <section class="card detail-panel">
            <div class="toolbar">
              <h3>Détails — {{ detail.title }} ({{ detail.type }})</h3>
              <button type="button" class="btn btn-sm btn-secondary" (click)="selectedItem.set(null)">Fermer</button>
            </div>
            <dl class="kv-grid">
              <dt>Statut</dt><dd>{{ detail.status }}</dd>
              <dt>Lieu</dt><dd>{{ detail.placeText || '—' }}</dd>
              <dt>Déclarant</dt><dd>{{ who(detail.reporterId) }}</dd>
              <dt>Expire le</dt><dd>{{ detail.expiresAt ? (detail.expiresAt | date: 'dd/MM/yyyy') : '—' }}</dd>
              @if (detail.attributes) {
                <dt>Caractéristiques</dt>
                <dd>{{ attributesText(detail) }}</dd>
              }
              @if (detail.photoRef) {
                <dt>Photo (référence)</dt><dd><code>{{ detail.photoRef }}</code></dd>
              }
              @if (detail.type === 'FOUND') {
                <dt>Question</dt><dd>{{ detail.verificationQuestion || '—' }}</dd>
              }
              <dt>Remise (Handover)</dt>
              <dd>
                @if (detail.handover; as ho) {
                  <span>{{ ho.point }} ({{ ho.handedAt | date: 'short' }})</span>
                  @if (auth.isAdmin() && detail.id) {
                    <button type="button" class="btn btn-sm btn-danger inline-btn" (click)="deleteHandover(detail.id)">Retirer</button>
                  }
                } @else {
                  <span class="muted">Non remis</span>
                }
              </dd>
            </dl>

            <div class="detail-subsection">
              <h4>Correspondances détectées</h4>
              @if (!canSeeMatches(detail)) {
                <p class="muted">Les correspondances ne sont visibles que par la personne qui a déclaré l'objet et par l'administration.</p>
              } @else if (matches().length === 0) {
                <p class="muted">Aucune correspondance trouvée pour cet objet.</p>
              } @else {
                <ul class="simple-list">
                  @for (m of matches(); track m.otherItemId) {
                    <li>
                      <strong>{{ itemLabel(m.otherItemId) }}</strong>
                      @if (itemType(m.otherItemId); as other) {
                        <span class="badge" [class]="other === 'LOST' ? 'badge-warning' : 'badge-info'">{{ other }}</span>
                      }
                      — Compatibilité : <strong>{{ percent(m.score) }}</strong>
                    </li>
                  }
                </ul>
              }
            </div>

            @if (canClaim(detail)) {
              <div class="detail-subsection">
                <h4>Réclamer cet objet</h4>
                <p class="muted">Question : {{ detail.verificationQuestion || 'Décrivez précisément cet objet.' }}</p>
                <form class="inline-form" (ngSubmit)="submitClaim(detail.id!)">
                  <input
                    type="text"
                    [(ngModel)]="claimAnswer"
                    name="claimAnswer"
                    required
                    placeholder="Votre réponse à la question de vérification..."
                  />
                  <button type="submit" class="btn btn-primary">Envoyer la réclamation</button>
                </form>
              </div>
            }

            @if (auth.isAdmin() && detail.id) {
              <div class="detail-subsection">
                <h4>Enregistrer la remise (ADMIN)</h4>
                <form class="inline-form" (ngSubmit)="saveHandover(detail.id!)">
                  <input type="text" [(ngModel)]="handoverPoint" name="hoPoint" required placeholder="Point de remise (ex: Accueil Bloc A)" />
                  <input type="datetime-local" [(ngModel)]="handoverAt" name="hoAt" />
                  <button type="submit" class="btn btn-primary">Valider la remise</button>
                </form>
              </div>
            }
          </section>
        }
      </div>
    } @else {
      <section class="card">
        <div class="toolbar">
          <h2>Réclamations</h2>
          <div class="filters">
            <select aria-label="Filtrer les réclamations" [(ngModel)]="claimView" name="claimView">
              <option value="all">Toutes celles que je peux voir</option>
              <option value="mine">Déposées par moi</option>
              <option value="received">Reçues sur mes objets</option>
            </select>
          </div>
        </div>
        @if (visibleClaims().length === 0) {
          <p class="empty-state">Aucune réclamation.</p>
        } @else {
          <div class="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Objet</th>
                  <th>Demandeur</th>
                  <th>Réponse</th>
                  <th>Statut</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                @for (c of visibleClaims(); track c.claimId) {
                  <tr>
                    <td><strong>{{ itemLabel(c.itemId) }}</strong></td>
                    <td>{{ who(c.claimantId) }}</td>
                    <td>{{ c.answer }}</td>
                    <td><span class="badge" [class]="claimStatusClass(c.status)">{{ c.status }}</span></td>
                    <td class="row-actions">
                      @if (canDecide(c)) {
                        <button type="button" class="btn btn-sm btn-primary" (click)="approveClaim(c)">Approuver</button>
                        <button type="button" class="btn btn-sm btn-danger" (click)="rejectClaim(c)">Rejeter</button>
                      }
                      @if (auth.isAdmin() && c.claimId) {
                        <button type="button" class="btn btn-sm btn-secondary" (click)="deleteClaim(c)">Supprimer</button>
                      }
                    </td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        }
      </section>
    }
  `,
})
export class ItemsComponent implements OnInit {
  protected readonly auth = inject(AuthService);
  private readonly itemsService = inject(ItemsService);

  protected readonly activeTab = signal<'items' | 'claims'>('items');
  protected readonly loading = signal(false);
  protected readonly errorMsg = signal<string | null>(null);
  protected readonly successMsg = signal<string | null>(null);

  protected readonly items = signal<ItemDto[]>([]);
  protected readonly claims = signal<ClaimDto[]>([]);
  protected readonly selectedItem = signal<ItemDto | null>(null);
  protected readonly matches = signal<MatchDto[]>([]);
  protected readonly editingId = signal<string | null>(null);
  // every item seen so far (list + items referenced by claims or matches), by id
  private readonly known = signal<Record<string, ItemDto>>({});

  protected keyword = '';
  protected categoryFilter = '';
  protected fromDate = '';
  protected toDate = '';
  protected typeFilter: ItemType | '' = '';
  protected statusFilter: ItemStatus | '' = '';
  protected mineOnly = false;
  protected claimView: ClaimView = 'all';

  protected claimAnswer = '';
  protected handoverPoint = '';
  protected handoverAt = '';

  protected itemForm: ItemFormState = { ...EMPTY_FORM };

  ngOnInit(): void {
    this.loadAll();
  }

  // ---------- derived views ----------

  protected visibleItems(): ItemDto[] {
    const me = this.me();
    return this.mineOnly ? this.items().filter((i) => i.reporterId === me) : this.items();
  }

  protected visibleClaims(): ClaimDto[] {
    const me = this.me();
    const all = this.claims();
    if (this.claimView === 'mine') {
      return all.filter((c) => c.claimantId === me);
    }
    if (this.claimView === 'received') {
      return all.filter((c) => this.known()[c.itemId]?.reporterId === me && c.claimantId !== me);
    }
    return all;
  }

  // ---------- permissions (the backend enforces them too) ----------

  protected canEdit(it: ItemDto): boolean {
    return !!it.id && (this.auth.isAdmin() || it.reporterId === this.me());
  }

  protected canSeeMatches(it: ItemDto): boolean {
    return this.auth.isAdmin() || it.reporterId === this.me();
  }

  // only a FOUND item can be claimed, never by its own reporter
  protected canClaim(it: ItemDto): boolean {
    return (
      !!it.id &&
      it.type === 'FOUND' &&
      it.reporterId !== this.me() &&
      it.status !== 'RETURNED' &&
      it.status !== 'EXPIRED'
    );
  }

  // the finder of the object, or an administrator
  protected canDecide(c: ClaimDto): boolean {
    if (!c.claimId || c.status !== 'PENDING') {
      return false;
    }
    return this.auth.isAdmin() || this.known()[c.itemId]?.reporterId === this.me();
  }

  // ---------- readable names ----------

  protected who(userId?: string | null): string {
    if (!userId) {
      return '—';
    }
    return userId === this.me() ? 'Moi' : `Utilisateur ${userId.slice(0, 8)}…`;
  }

  protected itemLabel(itemId: string): string {
    return this.known()[itemId]?.title ?? itemId;
  }

  protected itemType(itemId: string): ItemType | null {
    return this.known()[itemId]?.type ?? null;
  }

  protected percent(score: number): string {
    return `${Math.round(score * 100)} %`;
  }

  protected attributesText(it: ItemDto): string {
    const labels: Record<string, string> = { color: 'Couleur', brand: 'Marque', signs: 'Signes' };
    return Object.entries(it.attributes ?? {})
      .filter(([, v]) => !!v)
      .map(([k, v]) => `${labels[k] ?? k} : ${v}`)
      .join(' · ') || '—';
  }

  // ---------- loading ----------

  protected loadAll(): void {
    this.clearAlerts();
    this.loadItems();
    this.loadClaims();
  }

  protected loadItems(): void {
    this.loading.set(true);
    this.itemsService
      .listItems({
        type: this.typeFilter,
        status: this.statusFilter,
        q: this.keyword.trim(),
        category: this.categoryFilter.trim(),
        from: this.fromDate,
        to: this.toDate,
      })
      .subscribe({
        next: (data) => {
          this.items.set(data);
          this.remember(data);
          this.loading.set(false);
        },
        error: (err) => {
          this.errorMsg.set(extractApiError(err));
          this.loading.set(false);
        },
      });
  }

  protected resetFilters(): void {
    this.keyword = '';
    this.categoryFilter = '';
    this.fromDate = '';
    this.toDate = '';
    this.typeFilter = '';
    this.statusFilter = '';
    this.mineOnly = false;
    this.loadItems();
  }

  protected loadClaims(): void {
    this.itemsService.listClaims().subscribe({
      next: (data) => {
        this.claims.set(data);
        this.fetchMissing(data.map((c) => c.itemId));
      },
      error: () => {},
    });
  }

  private remember(list: ItemDto[]): void {
    const next = { ...this.known() };
    for (const it of list) {
      if (it.id) {
        next[it.id] = it;
      }
    }
    this.known.set(next);
  }

  // titles and reporters of items that are not in the current list
  private fetchMissing(ids: string[]): void {
    const missing = [...new Set(ids)].filter((id) => !!id && !this.known()[id]);
    for (const id of missing) {
      this.itemsService.getItem(id).subscribe({
        next: (it) => this.remember([it]),
        error: () => {},
      });
    }
  }

  // ---------- items ----------

  protected saveItem(): void {
    this.clearAlerts();
    const f = this.itemForm;
    const attributes: Record<string, string> = {};
    if (f.color.trim()) attributes['color'] = f.color.trim();
    if (f.brand.trim()) attributes['brand'] = f.brand.trim();
    if (f.signs.trim()) attributes['signs'] = f.signs.trim();

    const payload: ItemDto = {
      type: f.type,
      title: f.title.trim(),
      description: f.description.trim(),
      category: f.category.trim(),
      placeText: f.placeText.trim(),
      roomId: f.roomId !== '' && f.roomId !== null ? Number(f.roomId) : null,
      eventDate: f.eventDate || null,
      photoRef: f.photoRef.trim() || null,
      attributes,
      // the server takes the real reporter from the token
      reporterId: this.me(),
      verificationQuestion: f.type === 'FOUND' ? f.verificationQuestion.trim() : '',
    };

    const id = this.editingId();
    const request = id
      ? this.itemsService.updateItem(id, payload)
      : this.itemsService.createItem(payload);
    request.subscribe({
      next: (saved) => {
        this.successMsg.set(id ? 'Objet modifié.' : 'Objet déclaré avec succès.');
        this.cancelEdit();
        if (this.selectedItem()?.id === saved.id) {
          this.selectedItem.set(saved);
        }
        this.loadAll();
      },
      error: (err) => this.errorMsg.set(extractApiError(err)),
    });
  }

  protected startEdit(it: ItemDto): void {
    this.clearAlerts();
    this.editingId.set(it.id ?? null);
    const a = it.attributes ?? {};
    this.itemForm = {
      type: it.type,
      title: it.title ?? '',
      description: it.description ?? '',
      category: it.category ?? '',
      placeText: it.placeText ?? '',
      roomId: it.roomId !== null && it.roomId !== undefined ? String(it.roomId) : '',
      eventDate: it.eventDate ?? '',
      photoRef: it.photoRef ?? '',
      color: a['color'] ?? '',
      brand: a['brand'] ?? '',
      signs: a['signs'] ?? '',
      verificationQuestion: it.verificationQuestion ?? '',
    };
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  protected cancelEdit(): void {
    this.editingId.set(null);
    this.itemForm = { ...EMPTY_FORM };
  }

  protected selectItem(it: ItemDto): void {
    this.clearAlerts();
    this.selectedItem.set(it);
    this.matches.set([]);
    // matches are private: only the reporter and ADMIN may ask for them
    if (it.id && this.canSeeMatches(it)) {
      this.itemsService.findMatches(it.id).subscribe({
        next: (data) => {
          this.matches.set(data);
          this.fetchMissing(data.map((m) => m.otherItemId));
        },
        error: () => {},
      });
    }
  }

  protected deleteItem(it: ItemDto): void {
    if (!it.id || !window.confirm(`Supprimer l'objet « ${it.title} » ?`)) {
      return;
    }
    this.clearAlerts();
    this.itemsService.deleteItem(it.id).subscribe({
      next: () => {
        this.successMsg.set('Objet supprimé.');
        this.selectedItem.set(null);
        this.loadItems();
      },
      error: (err) => this.errorMsg.set(extractApiError(err)),
    });
  }

  // ---------- claims ----------

  protected submitClaim(itemId: string): void {
    if (!this.claimAnswer.trim()) {
      return;
    }
    this.clearAlerts();
    this.itemsService
      .createClaim({
        itemId,
        claimantId: this.me(),
        answer: this.claimAnswer.trim(),
        status: 'PENDING',
      })
      .subscribe({
        next: () => {
          this.successMsg.set('Réclamation envoyée.');
          this.claimAnswer = '';
          this.loadAll();
        },
        error: (err) => this.errorMsg.set(extractApiError(err)),
      });
  }

  protected approveClaim(c: ClaimDto): void {
    if (!c.claimId) {
      return;
    }
    this.clearAlerts();
    this.itemsService.approveClaim(c.claimId, this.me()).subscribe({
      next: () => {
        this.successMsg.set('Réclamation approuvée.');
        this.loadAll();
      },
      error: (err) => this.errorMsg.set(extractApiError(err)),
    });
  }

  protected rejectClaim(c: ClaimDto): void {
    if (!c.claimId) {
      return;
    }
    this.clearAlerts();
    this.itemsService.rejectClaim(c.claimId, this.me()).subscribe({
      next: () => {
        this.successMsg.set('Réclamation rejetée.');
        this.loadAll();
      },
      error: (err) => this.errorMsg.set(extractApiError(err)),
    });
  }

  protected deleteClaim(c: ClaimDto): void {
    if (!c.claimId || !window.confirm('Supprimer cette réclamation ?')) {
      return;
    }
    this.clearAlerts();
    this.itemsService.deleteClaim(c.claimId).subscribe({
      next: () => {
        this.successMsg.set('Réclamation supprimée.');
        this.loadClaims();
      },
      error: (err) => this.errorMsg.set(extractApiError(err)),
    });
  }

  // ---------- handover (ADMIN) ----------

  protected saveHandover(itemId: string): void {
    this.clearAlerts();
    this.itemsService
      .addHandover(itemId, {
        point: this.handoverPoint.trim(),
        handedAt: this.handoverAt ? normalizeDateTimeInput(this.handoverAt) : null,
        handedBy: this.me(),
      })
      .subscribe({
        next: (updated) => {
          this.successMsg.set('Remise enregistrée.');
          this.handoverPoint = '';
          this.handoverAt = '';
          this.selectedItem.set(updated);
          this.loadItems();
        },
        error: (err) => this.errorMsg.set(extractApiError(err)),
      });
  }

  protected deleteHandover(itemId: string): void {
    if (!window.confirm('Supprimer les informations de remise ?')) {
      return;
    }
    this.clearAlerts();
    this.itemsService.deleteHandover(itemId).subscribe({
      next: (updated) => {
        this.successMsg.set('Remise supprimée.');
        this.selectedItem.set(updated);
        this.loadItems();
      },
      error: (err) => this.errorMsg.set(extractApiError(err)),
    });
  }

  // ---------- badges ----------

  protected itemStatusClass(status?: string): string {
    switch (status) {
      case 'RETURNED':
        return 'badge-success';
      case 'EXPIRED':
        return 'badge-danger';
      case 'CLAIM_PENDING':
      case 'MATCH_PROPOSED':
        return 'badge-warning';
      default:
        return 'badge-info';
    }
  }

  protected claimStatusClass(status?: string): string {
    switch (status) {
      case 'APPROVED':
        return 'badge-success';
      case 'REJECTED':
        return 'badge-danger';
      default:
        return 'badge-warning';
    }
  }

  private me(): string {
    return this.auth.user()?.sub || this.auth.user()?.username || '';
  }

  private clearAlerts(): void {
    this.errorMsg.set(null);
    this.successMsg.set(null);
  }
}
