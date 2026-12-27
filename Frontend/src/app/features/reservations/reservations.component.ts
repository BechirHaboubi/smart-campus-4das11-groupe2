import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { AuthService } from '../../core/auth/auth.service';
import {
  ReservationDto,
  ResourceDto,
  ResourceType,
  SourceType,
} from '../../core/models/campus.models';
import { ReservationsService } from '../../core/services/reservations.service';
import { extractApiError, normalizeDateTimeInput } from '../../core/utils/http-error.util';

@Component({
  selector: 'app-reservations',
  imports: [FormsModule, DatePipe],
  template: `
    <div class="page-header">
      <div>
        <h1>Ressources &amp; Réservations</h1>
        <p class="muted">Catalogue des salles/équipements et suivi des demandes via <code>/api/resources</code> et <code>/api/reservations</code>.</p>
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

    <div class="tabs" role="tablist" aria-label="Sections réservations">
      <button type="button" role="tab" class="tab-btn" [attr.aria-selected]="activeTab() === 'resources'" [class.active]="activeTab() === 'resources'" (click)="activeTab.set('resources')">
        Ressources ({{ resources().length }})
      </button>
      <button type="button" role="tab" class="tab-btn" [attr.aria-selected]="activeTab() === 'reservations'" [class.active]="activeTab() === 'reservations'" (click)="activeTab.set('reservations')">
        Réservations ({{ reservations().length }})
      </button>
    </div>

    @if (loading()) {
      <div class="card skeleton-grid" aria-busy="true" aria-label="Chargement des ressources et réservations">
        <div class="skeleton-line short"></div>
        <div class="skeleton-line tall"></div>
        <div class="skeleton-line tall"></div>
      </div>
    } @else if (activeTab() === 'resources') {
      <div class="section-stack">
        @if (auth.isAdmin()) {
          <section class="card">
            <h2>{{ editingResourceId() ? 'Modifier la ressource #' + editingResourceId() : 'Nouvelle ressource' }}</h2>
            <form class="form-grid" (ngSubmit)="saveResource()">
              <label class="field">
                <span>Nom *</span>
                <input type="text" [(ngModel)]="resourceForm.name" name="resName" required maxlength="100" placeholder="Ex: Salle A101" />
              </label>
              <label class="field">
                <span>Type *</span>
                <select [(ngModel)]="resourceForm.type" name="resType">
                  <option value="ROOM">ROOM (Salle)</option>
                  <option value="EQUIPMENT">EQUIPMENT (Équipement)</option>
                </select>
              </label>
              @if (resourceForm.type === 'ROOM') {
                <label class="field">
                  <span>Capacité *</span>
                  <input type="number" [(ngModel)]="resourceForm.capacity" name="resCap" min="1" required />
                </label>
              } @else {
                <label class="field">
                  <span>Quantité totale *</span>
                  <input type="number" [(ngModel)]="resourceForm.totalQuantity" name="resQty" min="1" required />
                </label>
              }
              <div class="form-actions">
                <button type="submit" class="btn btn-primary">
                  {{ editingResourceId() ? 'Mettre à jour' : 'Créer la ressource' }}
                </button>
                @if (editingResourceId()) {
                  <button type="button" class="btn btn-secondary" (click)="resetResourceForm()">Annuler</button>
                }
              </div>
            </form>
          </section>
        }

        <section class="card">
          <div class="toolbar">
            <h2>Liste des ressources</h2>
            <div class="filters">
              <select aria-label="Filtrer par type de ressource" [(ngModel)]="resourceTypeFilter" (ngModelChange)="loadResources()">
                <option value="">Tous les types</option>
                <option value="ROOM">ROOM</option>
                <option value="EQUIPMENT">EQUIPMENT</option>
              </select>
              <select aria-label="Filtrer par statut de ressource" [(ngModel)]="resourceActiveFilter" (ngModelChange)="loadResources()">
                <option value="all">Tous les statuts</option>
                <option value="true">Actives</option>
                <option value="false">Inactives</option>
              </select>
            </div>
          </div>

          @if (resources().length === 0) {
            <p class="empty-state">Aucune ressource trouvée.</p>
          } @else {
            <div class="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>ID</th>
                    <th>Nom</th>
                    <th>Type</th>
                    <th>Capacité / Quantité</th>
                    <th>Statut</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  @for (res of resources(); track res.id) {
                    <tr>
                      <td>#{{ res.id }}</td>
                      <td><strong>{{ res.name }}</strong></td>
                      <td><span class="badge badge-info">{{ res.type }}</span></td>
                      <td>{{ res.type === 'ROOM' ? (res.capacity + ' places') : (res.totalQuantity + ' unités') }}</td>
                      <td>
                        <span class="status-pill" [class]="res.active ? 'status-up' : 'status-neutral'">
                          {{ res.active ? 'Active' : 'Inactive' }}
                        </span>
                      </td>
                      <td class="row-actions">
                        <button type="button" class="btn btn-sm btn-secondary" (click)="selectedResource.set(res)">Détails</button>
                        @if (auth.isAdmin()) {
                          <button type="button" class="btn btn-sm btn-secondary" (click)="editResource(res)">Modifier</button>
                          <button type="button" class="btn btn-sm btn-secondary" (click)="toggleResourceActive(res)">
                            {{ res.active ? 'Désactiver' : 'Activer' }}
                          </button>
                          <button type="button" class="btn btn-sm btn-danger" (click)="deleteResource(res)">Supprimer</button>
                        }
                      </td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          }
        </section>

        @if (selectedResource(); as detail) {
          <section class="card detail-panel">
            <div class="toolbar">
              <h3>Détails de la ressource #{{ detail.id }}</h3>
              <button type="button" class="btn btn-sm btn-secondary" (click)="selectedResource.set(null)">Fermer</button>
            </div>
            <dl class="kv-grid">
              <dt>Nom</dt><dd>{{ detail.name }}</dd>
              <dt>Type</dt><dd>{{ detail.type }}</dd>
              <dt>Capacité</dt><dd>{{ detail.capacity ?? '—' }}</dd>
              <dt>Quantité totale</dt><dd>{{ detail.totalQuantity ?? '—' }}</dd>
              <dt>Active</dt><dd>{{ detail.active ? 'Oui' : 'Non' }}</dd>
            </dl>
          </section>
        }
      </div>
    } @else {
      <div class="section-stack">
        @if (canCreateReservation()) {
          <section class="card">
            <h2>Nouvelle réservation</h2>
            <form class="form-grid" (ngSubmit)="createReservation()">
              <label class="field">
                <span>Ressource *</span>
                <select [(ngModel)]="reservationForm.resourceId" name="bkResId" required>
                  <option [ngValue]="0" disabled>Choisir une ressource...</option>
                  @for (res of resources(); track res.id) {
                    <option [ngValue]="res.id">#{{ res.id }} — {{ res.name }} ({{ res.type }})</option>
                  }
                </select>
              </label>
              <label class="field">
                <span>Quantité *</span>
                <input type="number" [(ngModel)]="reservationForm.quantity" name="bkQty" min="1" required />
              </label>
              <label class="field">
                <span>Participants</span>
                <input type="number" [(ngModel)]="reservationForm.participantCount" name="bkPart" min="1" />
              </label>
              <label class="field">
                <span>Source *</span>
                <select [(ngModel)]="reservationForm.sourceType" name="bkSrc">
                  <option value="MANUAL">MANUAL</option>
                  <option value="EVENT">EVENT</option>
                </select>
              </label>
              <label class="field">
                <span>Référence source</span>
                <input type="text" [(ngModel)]="reservationForm.sourceReference" name="bkRef" placeholder="Ex: EVT-12" />
              </label>
              <label class="field">
                <span>Début *</span>
                <input type="datetime-local" [(ngModel)]="reservationForm.startDateTime" name="bkStart" required />
              </label>
              <label class="field">
                <span>Fin *</span>
                <input type="datetime-local" [(ngModel)]="reservationForm.endDateTime" name="bkEnd" required />
              </label>
              <div class="form-actions">
                <button type="submit" class="btn btn-primary" [disabled]="resources().length === 0">
                  Créer la réservation
                </button>
              </div>
            </form>
          </section>
        }

        <section class="card">
          <h2>Liste des réservations</h2>
          @if (reservations().length === 0) {
            <p class="empty-state">Aucune réservation enregistrée.</p>
          } @else {
            <div class="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>ID</th>
                    <th>Ressource</th>
                    <th>Période</th>
                    <th>Qté</th>
                    <th>Source</th>
                    <th>Statut</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  @for (b of reservations(); track b.id) {
                    <tr>
                      <td>#{{ b.id }}</td>
                      <td>
                        <strong>{{ b.resourceName }}</strong>
                        <div class="subtext">{{ b.resourceType }} (#{{ b.resourceId }})</div>
                      </td>
                      <td>
                        <div>{{ b.startDateTime | date: 'short' }}</div>
                        <div class="subtext">→ {{ b.endDateTime | date: 'short' }}</div>
                      </td>
                      <td>{{ b.quantity }}</td>
                      <td>{{ b.sourceType }}</td>
                      <td><span class="badge" [class]="statusClass(b.status)">{{ b.status }}</span></td>
                      <td class="row-actions">
                        <button type="button" class="btn btn-sm btn-secondary" (click)="selectedReservation.set(b)">Détails</button>
                        @if (auth.isAdmin() && b.status === 'PENDING') {
                          <button type="button" class="btn btn-sm btn-primary" (click)="approveReservation(b)">Approuver</button>
                          <button type="button" class="btn btn-sm btn-danger" (click)="rejectReservation(b)">Rejeter</button>
                        }
                        @if (canCreateReservation() && b.status !== 'CANCELLED') {
                          <button type="button" class="btn btn-sm btn-secondary" (click)="cancelReservation(b)">Annuler</button>
                        }
                      </td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          }
        </section>

        @if (selectedReservation(); as bk) {
          <section class="card detail-panel">
            <div class="toolbar">
              <h3>Détails de la réservation #{{ bk.id }}</h3>
              <button type="button" class="btn btn-sm btn-secondary" (click)="selectedReservation.set(null)">Fermer</button>
            </div>
            <dl class="kv-grid">
              <dt>Demandeur (sub)</dt><dd><code>{{ bk.requesterId }}</code></dd>
              <dt>Ressource</dt><dd>{{ bk.resourceName }} (#{{ bk.resourceId }})</dd>
              <dt>Participants</dt><dd>{{ bk.participantCount ?? '—' }}</dd>
              <dt>Source</dt><dd>{{ bk.sourceType }} {{ bk.sourceReference ? '(' + bk.sourceReference + ')' : '' }}</dd>
              <dt>Créée le</dt><dd>{{ bk.createdAt | date: 'short' }}</dd>
              <dt>Statut</dt><dd>{{ bk.status }}</dd>
            </dl>
          </section>
        }
      </div>
    }
  `,
})
export class ReservationsComponent implements OnInit {
  protected readonly auth = inject(AuthService);
  private readonly service = inject(ReservationsService);

  protected readonly activeTab = signal<'resources' | 'reservations'>('resources');
  protected readonly loading = signal(false);
  protected readonly errorMsg = signal<string | null>(null);
  protected readonly successMsg = signal<string | null>(null);

  protected readonly resources = signal<ResourceDto[]>([]);
  protected readonly reservations = signal<ReservationDto[]>([]);
  protected readonly selectedResource = signal<ResourceDto | null>(null);
  protected readonly selectedReservation = signal<ReservationDto | null>(null);
  protected readonly editingResourceId = signal<number | null>(null);

  protected resourceTypeFilter: ResourceType | '' = '';
  protected resourceActiveFilter: 'all' | 'true' | 'false' = 'all';

  protected resourceForm: {
    name: string;
    type: ResourceType;
    capacity: number | null;
    totalQuantity: number | null;
  } = { name: '', type: 'ROOM', capacity: 30, totalQuantity: null };

  protected reservationForm: {
    resourceId: number;
    quantity: number;
    participantCount: number | null;
    startDateTime: string;
    endDateTime: string;
    sourceType: SourceType;
    sourceReference: string;
  } = {
    resourceId: 0,
    quantity: 1,
    participantCount: 10,
    startDateTime: '',
    endDateTime: '',
    sourceType: 'MANUAL',
    sourceReference: '',
  };

  ngOnInit(): void {
    this.loadAll();
  }

  protected canCreateReservation(): boolean {
    return this.auth.hasAnyRole(['STAFF', 'ADMIN']);
  }

  protected loadAll(): void {
    this.clearAlerts();
    this.loading.set(true);
    this.loadResources(true);
    this.service.listReservations().subscribe({
      next: (data) => {
        this.reservations.set(data);
        this.loading.set(false);
      },
      error: (err) => {
        this.errorMsg.set(extractApiError(err));
        this.loading.set(false);
      },
    });
  }

  protected loadResources(keepLoading = false): void {
    if (!keepLoading) {
      this.clearAlerts();
    }
    const active =
      this.resourceActiveFilter === 'all' ? null : this.resourceActiveFilter === 'true';
    this.service.listResources(this.resourceTypeFilter, active).subscribe({
      next: (data) => {
        this.resources.set(data);
        if (this.reservationForm.resourceId === 0 && data.length > 0) {
          this.reservationForm.resourceId = data[0].id;
        }
      },
      error: (err) => this.errorMsg.set(extractApiError(err)),
    });
  }

  protected saveResource(): void {
    this.clearAlerts();
    const payload = {
      name: this.resourceForm.name.trim(),
      type: this.resourceForm.type,
      capacity: this.resourceForm.type === 'ROOM' ? this.resourceForm.capacity : null,
      totalQuantity: this.resourceForm.type === 'EQUIPMENT' ? this.resourceForm.totalQuantity : null,
    };

    const editId = this.editingResourceId();
    const req$ = editId
      ? this.service.updateResource(editId, payload)
      : this.service.createResource(payload);

    req$.subscribe({
      next: () => {
        this.successMsg.set(editId ? 'Ressource mise à jour.' : 'Ressource créée avec succès.');
        this.resetResourceForm();
        this.loadResources();
      },
      error: (err) => this.errorMsg.set(extractApiError(err)),
    });
  }

  protected editResource(res: ResourceDto): void {
    this.editingResourceId.set(res.id);
    this.resourceForm = {
      name: res.name,
      type: res.type,
      capacity: res.capacity,
      totalQuantity: res.totalQuantity,
    };
  }

  protected resetResourceForm(): void {
    this.editingResourceId.set(null);
    this.resourceForm = { name: '', type: 'ROOM', capacity: 30, totalQuantity: null };
  }

  protected toggleResourceActive(res: ResourceDto): void {
    this.clearAlerts();
    const req$ = res.active
      ? this.service.deactivateResource(res.id)
      : this.service.activateResource(res.id);
    req$.subscribe({
      next: () => {
        this.successMsg.set(`Ressource #${res.id} ${res.active ? 'désactivée' : 'activée'}.`);
        this.loadResources();
      },
      error: (err) => this.errorMsg.set(extractApiError(err)),
    });
  }

  protected deleteResource(res: ResourceDto): void {
    if (!window.confirm(`Désactiver / supprimer la ressource « ${res.name} » ?`)) {
      return;
    }
    this.clearAlerts();
    this.service.deleteResource(res.id).subscribe({
      next: () => {
        this.successMsg.set(`Ressource #${res.id} supprimée / désactivée.`);
        this.loadResources();
      },
      error: (err) => this.errorMsg.set(extractApiError(err)),
    });
  }

  protected createReservation(): void {
    this.clearAlerts();
    const requesterId = this.auth.user()?.sub || this.auth.user()?.username || 'unknown';
    this.service
      .createReservation({
        requesterId,
        resourceId: Number(this.reservationForm.resourceId),
        quantity: Number(this.reservationForm.quantity),
        participantCount: this.reservationForm.participantCount,
        startDateTime: normalizeDateTimeInput(this.reservationForm.startDateTime),
        endDateTime: normalizeDateTimeInput(this.reservationForm.endDateTime),
        sourceType: this.reservationForm.sourceType,
        sourceReference: this.reservationForm.sourceReference.trim() || null,
      })
      .subscribe({
        next: (created) => {
          this.successMsg.set(`Réservation #${created.id} créée (${created.status}).`);
          this.loadAll();
        },
        error: (err) => this.errorMsg.set(extractApiError(err)),
      });
  }

  protected approveReservation(b: ReservationDto): void {
    this.clearAlerts();
    this.service.approveReservation(b.id).subscribe({
      next: () => {
        this.successMsg.set(`Réservation #${b.id} approuvée.`);
        this.loadAll();
      },
      error: (err) => this.errorMsg.set(extractApiError(err)),
    });
  }

  protected rejectReservation(b: ReservationDto): void {
    this.clearAlerts();
    this.service.rejectReservation(b.id).subscribe({
      next: () => {
        this.successMsg.set(`Réservation #${b.id} rejetée.`);
        this.loadAll();
      },
      error: (err) => this.errorMsg.set(extractApiError(err)),
    });
  }

  protected cancelReservation(b: ReservationDto): void {
    if (!window.confirm(`Annuler la réservation #${b.id} ?`)) {
      return;
    }
    this.clearAlerts();
    this.service.cancelReservation(b.id).subscribe({
      next: () => {
        this.successMsg.set(`Réservation #${b.id} annulée.`);
        this.loadAll();
      },
      error: (err) => this.errorMsg.set(extractApiError(err)),
    });
  }

  protected statusClass(status: string): string {
    switch (status) {
      case 'APPROVED':
        return 'badge-success';
      case 'REJECTED':
      case 'CANCELLED':
        return 'badge-danger';
      default:
        return 'badge-warning';
    }
  }

  private clearAlerts(): void {
    this.errorMsg.set(null);
    this.successMsg.set(null);
  }
}
