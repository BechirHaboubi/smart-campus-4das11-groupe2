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
        Objets ({{ items().length }})
      </button>
      <button type="button" role="tab" class="tab-btn" [attr.aria-selected]="activeTab() === 'claims'" [class.active]="activeTab() === 'claims'" (click)="activeTab.set('claims')">
        Réclamations ({{ claims().length }})
      </button>
    </div>

    @if (activeTab() === 'items') {
      <div class="section-stack">
        <section class="card">
          <h2>Déclarer un objet</h2>
          <form class="form-grid" (ngSubmit)="createItem()">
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
              <span>Date de l'événement</span>
              <input type="date" [(ngModel)]="itemForm.eventDate" name="itDate" />
            </label>
            <label class="field">
              <span>Question de vérification</span>
              <input type="text" [(ngModel)]="itemForm.verificationQuestion" name="itQ" placeholder="Ex: Couleur du porte-clés ?" />
            </label>
            <label class="field field-full">
              <span>Description</span>
              <textarea [(ngModel)]="itemForm.description" name="itDesc" rows="2"></textarea>
            </label>
            <div class="form-actions">
              <button type="submit" class="btn btn-primary">Déclarer l'objet</button>
            </div>
          </form>
        </section>

        <section class="card">
          <div class="toolbar">
            <h2>Liste des objets</h2>
            <div class="filters">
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
            </div>
          </div>

          @if (loading()) {
            <div class="skeleton-grid" aria-busy="true" aria-label="Chargement des objets">
              <div class="skeleton-line short"></div>
              <div class="skeleton-line tall"></div>
              <div class="skeleton-line tall"></div>
            </div>
          } @else if (items().length === 0) {
            <p class="empty-state">Aucun objet déclaré.</p>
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
                  @for (it of items(); track it.id) {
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
              <dt>ID</dt><dd><code>{{ detail.id }}</code></dd>
              <dt>Statut</dt><dd>{{ detail.status }}</dd>
              <dt>Lieu</dt><dd>{{ detail.placeText || '—' }}</dd>
              <dt>Question</dt><dd>{{ detail.verificationQuestion || '—' }}</dd>
              <dt>Déclarant</dt><dd><code>{{ detail.reporterId }}</code></dd>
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
              <h4>Correspondances détectées ({{ matches().length }})</h4>
              @if (matches().length === 0) {
                <p class="muted">Aucune correspondance trouvée pour cet objet.</p>
              } @else {
                <ul class="simple-list">
                  @for (m of matches(); track m.otherItemId) {
                    <li>Objet <code>{{ m.otherItemId }}</code> — Score : <strong>{{ m.score }}</strong></li>
                  }
                </ul>
              }
            </div>

            <div class="detail-subsection">
              <h4>Soumettre une réclamation</h4>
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
        <h2>Liste des réclamations</h2>
        @if (claims().length === 0) {
          <p class="empty-state">Aucune réclamation enregistrée.</p>
        } @else {
          <div class="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Objet ID</th>
                  <th>Demandeur</th>
                  <th>Réponse</th>
                  <th>Statut</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                @for (c of claims(); track c.claimId) {
                  <tr>
                    <td><code>{{ c.claimId }}</code></td>
                    <td><code>{{ c.itemId }}</code></td>
                    <td><code>{{ c.claimantId }}</code></td>
                    <td>{{ c.answer }}</td>
                    <td><span class="badge" [class]="claimStatusClass(c.status)">{{ c.status }}</span></td>
                    <td class="row-actions">
                      @if (auth.isAdmin() && c.claimId && c.status === 'PENDING') {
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

  protected typeFilter: ItemType | '' = '';
  protected statusFilter: ItemStatus | '' = '';

  protected claimAnswer = '';
  protected handoverPoint = '';
  protected handoverAt = '';

  protected itemForm: {
    type: ItemType;
    title: string;
    description: string;
    category: string;
    placeText: string;
    eventDate: string;
    verificationQuestion: string;
  } = {
    type: 'LOST',
    title: '',
    description: '',
    category: '',
    placeText: '',
    eventDate: '',
    verificationQuestion: '',
  };

  ngOnInit(): void {
    this.loadAll();
  }

  protected loadAll(): void {
    this.clearAlerts();
    this.loadItems();
    this.loadClaims();
  }

  protected loadItems(): void {
    this.loading.set(true);
    this.itemsService.listItems(this.typeFilter, this.statusFilter).subscribe({
      next: (data) => {
        this.items.set(data);
        this.loading.set(false);
      },
      error: (err) => {
        this.errorMsg.set(extractApiError(err));
        this.loading.set(false);
      },
    });
  }

  protected loadClaims(): void {
    this.itemsService.listClaims().subscribe({
      next: (data) => this.claims.set(data),
      error: () => {},
    });
  }

  protected createItem(): void {
    this.clearAlerts();
    const payload: ItemDto = {
      type: this.itemForm.type,
      title: this.itemForm.title.trim(),
      description: this.itemForm.description.trim(),
      category: this.itemForm.category.trim(),
      placeText: this.itemForm.placeText.trim(),
      roomId: null,
      eventDate: this.itemForm.eventDate || null,
      photoRef: null,
      reporterId: this.currentUserId(),
      verificationQuestion: this.itemForm.verificationQuestion.trim(),
    };
    this.itemsService.createItem(payload).subscribe({
      next: () => {
        this.successMsg.set('Objet déclaré avec succès.');
        this.itemForm = {
          type: 'LOST',
          title: '',
          description: '',
          category: '',
          placeText: '',
          eventDate: '',
          verificationQuestion: '',
        };
        this.loadItems();
      },
      error: (err) => this.errorMsg.set(extractApiError(err)),
    });
  }

  protected selectItem(it: ItemDto): void {
    this.clearAlerts();
    this.selectedItem.set(it);
    this.matches.set([]);
    if (it.id) {
      this.itemsService.findMatches(it.id).subscribe({
        next: (data) => this.matches.set(data),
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

  protected submitClaim(itemId: string): void {
    if (!this.claimAnswer.trim()) {
      return;
    }
    this.clearAlerts();
    this.itemsService
      .createClaim({
        itemId,
        claimantId: this.currentUserId(),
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
    this.itemsService.approveClaim(c.claimId, this.currentUserId()).subscribe({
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
    this.itemsService.rejectClaim(c.claimId, this.currentUserId()).subscribe({
      next: () => {
        this.successMsg.set('Réclamation rejetée.');
        this.loadAll();
      },
      error: (err) => this.errorMsg.set(extractApiError(err)),
    });
  }

  protected deleteClaim(c: ClaimDto): void {
    if (!c.claimId || !window.confirm(`Supprimer la réclamation ${c.claimId} ?`)) {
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

  protected saveHandover(itemId: string): void {
    this.clearAlerts();
    this.itemsService
      .addHandover(itemId, {
        point: this.handoverPoint.trim(),
        handedAt: this.handoverAt ? normalizeDateTimeInput(this.handoverAt) : null,
        handedBy: this.currentUserId(),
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

  private currentUserId(): string {
    return this.auth.user()?.sub || this.auth.user()?.username || 'unknown';
  }

  private clearAlerts(): void {
    this.errorMsg.set(null);
    this.successMsg.set(null);
  }
}
