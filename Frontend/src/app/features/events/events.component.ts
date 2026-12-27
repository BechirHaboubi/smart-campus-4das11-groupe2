import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { AuthService } from '../../core/auth/auth.service';
import {
  ClubDto,
  ClubStatus,
  EventDto,
  EventResponseDto,
  EventStatus,
  MembershipDto,
  OrganizerType,
  RegistrationDto,
} from '../../core/models/campus.models';
import { EventsService } from '../../core/services/events.service';
import { ReservationsService } from '../../core/services/reservations.service';
import { extractApiError, normalizeDateTimeInput } from '../../core/utils/http-error.util';

@Component({
  selector: 'app-events',
  imports: [FormsModule, DatePipe],
  template: `
    <div class="page-header">
      <div>
        <h1>Événements &amp; Clubs</h1>
        <p class="muted">Gestion des événements (enrichis OpenFeign), clubs, adhésions et inscriptions via <code>/api/events</code>.</p>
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

    <div class="tabs" role="tablist" aria-label="Sections événements">
      <button type="button" role="tab" class="tab-btn" [attr.aria-selected]="activeTab() === 'events'" [class.active]="activeTab() === 'events'" (click)="activeTab.set('events')">
        Événements ({{ events().length }})
      </button>
      <button type="button" role="tab" class="tab-btn" [attr.aria-selected]="activeTab() === 'clubs'" [class.active]="activeTab() === 'clubs'" (click)="activeTab.set('clubs')">
        Clubs ({{ clubs().length }})
      </button>
      <button type="button" role="tab" class="tab-btn" [attr.aria-selected]="activeTab() === 'my'" [class.active]="activeTab() === 'my'" (click)="activeTab.set('my')">
        Adhésions &amp; Inscriptions
      </button>
    </div>

    @if (loading()) {
      <div class="card skeleton-grid" aria-busy="true" aria-label="Chargement des événements">
        <div class="skeleton-line short"></div>
        <div class="skeleton-line tall"></div>
        <div class="skeleton-line tall"></div>
      </div>
    } @else if (activeTab() === 'events') {
      <div class="section-stack">
        @if (canManageEvents()) {
          <section class="card">
            <h2>{{ editingEventId() ? "Modifier l'événement #" + editingEventId() : 'Nouvel événement' }}</h2>
            <form class="form-grid" (ngSubmit)="saveEvent()">
              <label class="field">
                <span>Titre *</span>
                <input type="text" [(ngModel)]="eventForm.title" name="evTitle" required />
              </label>
              <label class="field">
                <span>Organisateur *</span>
                <select [(ngModel)]="eventForm.organizerType" name="evOrgType">
                  <option value="INSTITUTION">INSTITUTION</option>
                  <option value="CLUB">CLUB</option>
                </select>
              </label>
              <label class="field">
                <span>Statut *</span>
                <select [(ngModel)]="eventForm.status" name="evStatus">
                  <option value="DRAFT">DRAFT</option>
                  <option value="PENDING">PENDING</option>
                  <option value="PUBLISHED">PUBLISHED</option>
                  <option value="CANCELLED">CANCELLED</option>
                  <option value="COMPLETED">COMPLETED</option>
                </select>
              </label>
              <label class="field">
                <span>Date &amp; heure</span>
                <input type="datetime-local" [(ngModel)]="eventForm.dates" name="evDates" />
              </label>
              <label class="field">
                <span>Capacité</span>
                <input type="number" [(ngModel)]="eventForm.capacity" name="evCap" min="1" />
              </label>
              <label class="field">
                <span>Ressource liée (ID OpenFeign)</span>
                <select [(ngModel)]="eventForm.resourceId" name="evResId">
                  <option [ngValue]="null">Aucune</option>
                  @for (r of availableResourceIds(); track r.id) {
                    <option [ngValue]="r.id">#{{ r.id }} — {{ r.name }}</option>
                  }
                </select>
              </label>
              <label class="field">
                <span>Club (optionnel)</span>
                <select [(ngModel)]="eventForm.clubId" name="evClubId">
                  <option [ngValue]="null">Aucun</option>
                  @for (c of clubs(); track c.id) {
                    <option [ngValue]="c.id">#{{ c.id }} — {{ c.name }}</option>
                  }
                </select>
              </label>
              <label class="field field-full">
                <span>Description</span>
                <textarea [(ngModel)]="eventForm.description" name="evDesc" rows="2"></textarea>
              </label>
              <div class="form-actions">
                <button type="submit" class="btn btn-primary">
                  {{ editingEventId() ? 'Mettre à jour' : "Créer l'événement" }}
                </button>
                @if (editingEventId()) {
                  <button type="button" class="btn btn-secondary" (click)="resetEventForm()">Annuler</button>
                }
              </div>
            </form>
          </section>
        }

        <section class="card">
          <h2>Liste des événements</h2>
          @if (events().length === 0) {
            <p class="empty-state">Aucun événement disponible.</p>
          } @else {
            <div class="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>ID</th>
                    <th>Titre</th>
                    <th>Organisateur</th>
                    <th>Date</th>
                    <th>Ressource</th>
                    <th>Statut</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  @for (ev of events(); track ev.id) {
                    <tr>
                      <td>#{{ ev.id }}</td>
                      <td>
                        <strong>{{ ev.title }}</strong>
                        <div class="subtext">{{ ev.description }}</div>
                      </td>
                      <td>{{ ev.organizerType }}</td>
                      <td>{{ ev.dates ? (ev.dates | date: 'short') : '—' }}</td>
                      <td>{{ ev.resourceId ? '#' + ev.resourceId : '—' }}</td>
                      <td><span class="badge" [class]="eventStatusClass(ev.status)">{{ ev.status }}</span></td>
                      <td class="row-actions">
                        <button type="button" class="btn btn-sm btn-secondary" (click)="viewEventDetails(ev.id)">Détails</button>
                        <button type="button" class="btn btn-sm btn-primary" (click)="registerToEvent(ev)">S'inscrire</button>
                        @if (canManageEvents()) {
                          <button type="button" class="btn btn-sm btn-secondary" (click)="editEvent(ev)">Modifier</button>
                        }
                        @if (auth.isAdmin()) {
                          <button type="button" class="btn btn-sm btn-danger" (click)="deleteEvent(ev)">Supprimer</button>
                        }
                      </td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          }
        </section>

        @if (selectedEvent(); as detail) {
          <section class="card detail-panel">
            <div class="toolbar">
              <h3>Détails enrichis — {{ detail.title }} (#{{ detail.id }})</h3>
              <button type="button" class="btn btn-sm btn-secondary" (click)="selectedEvent.set(null)">Fermer</button>
            </div>
            <dl class="kv-grid">
              <dt>Description</dt><dd>{{ detail.description || '—' }}</dd>
              <dt>Statut</dt><dd>{{ detail.status }}</dd>
              <dt>Capacité</dt><dd>{{ detail.capacity ?? '—' }}</dd>
              <dt>Date</dt><dd>{{ detail.dates ? (detail.dates | date: 'short') : '—' }}</dd>
              <dt>Inscriptions</dt><dd>{{ detail.registrations?.length ?? 0 }}</dd>
              <dt>Ressource (OpenFeign)</dt>
              <dd>
                @if (detail.resource; as res) {
                  <span class="badge badge-success">
                    #{{ res.id }} — {{ res.name }} ({{ res.type }})
                  </span>
                } @else {
                  <span class="muted">Aucune ressource enrichie</span>
                }
              </dd>
            </dl>
          </section>
        }
      </div>
    } @else if (activeTab() === 'clubs') {
      <div class="section-stack">
        <section class="card">
          <h2>Créer un club</h2>
          <form class="form-grid" (ngSubmit)="createClub()">
            <label class="field">
              <span>Nom *</span>
              <input type="text" [(ngModel)]="clubForm.name" name="clubName" required />
            </label>
            <label class="field">
              <span>Catégorie *</span>
              <input type="text" [(ngModel)]="clubForm.category" name="clubCat" required placeholder="Ex: Tech, Sport" />
            </label>
            <label class="field">
              <span>Statut</span>
              <select [(ngModel)]="clubForm.status" name="clubStatus">
                <option value="ACTIVE">ACTIVE</option>
                <option value="INACTIVE">INACTIVE</option>
                <option value="SUSPENDED">SUSPENDED</option>
              </select>
            </label>
            <label class="field field-full">
              <span>Description</span>
              <textarea [(ngModel)]="clubForm.description" name="clubDesc" rows="2"></textarea>
            </label>
            <div class="form-actions">
              <button type="submit" class="btn btn-primary">Créer le club</button>
            </div>
          </form>
        </section>

        <section class="card">
          <h2>Liste des clubs</h2>
          @if (clubs().length === 0) {
            <p class="empty-state">Aucun club enregistré.</p>
          } @else {
            <div class="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>ID</th>
                    <th>Nom</th>
                    <th>Catégorie</th>
                    <th>Statut</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  @for (c of clubs(); track c.id) {
                    <tr>
                      <td>#{{ c.id }}</td>
                      <td>
                        <strong>{{ c.name }}</strong>
                        <div class="subtext">{{ c.description }}</div>
                      </td>
                      <td>{{ c.category }}</td>
                      <td><span class="badge badge-info">{{ c.status }}</span></td>
                      <td class="row-actions">
                        <button type="button" class="btn btn-sm btn-primary" (click)="joinClub(c)">Demander adhésion</button>
                        @if (auth.isAdmin()) {
                          <button type="button" class="btn btn-sm btn-danger" (click)="deleteClub(c)">Supprimer</button>
                        }
                      </td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          }
        </section>
      </div>
    } @else {
      <div class="section-stack">
        <section class="card">
          <h2>Mes adhésions clubs</h2>
          @if (memberships().length === 0) {
            <p class="empty-state">Aucune adhésion trouvée pour votre compte.</p>
          } @else {
            <div class="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>ID</th>
                    <th>Club</th>
                    <th>Rôle</th>
                    <th>Statut</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  @for (m of memberships(); track m.id) {
                    <tr>
                      <td>#{{ m.id }}</td>
                      <td>Club #{{ m.clubId ?? '—' }}</td>
                      <td>{{ m.role }}</td>
                      <td><span class="badge badge-info">{{ m.status }}</span></td>
                      <td>
                        <button type="button" class="btn btn-sm btn-danger" (click)="deleteMembership(m)">Retirer</button>
                      </td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          }
        </section>

        <section class="card">
          <h2>Mes inscriptions aux événements</h2>
          @if (registrations().length === 0) {
            <p class="empty-state">Aucune inscription trouvée pour votre compte.</p>
          } @else {
            <div class="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>ID</th>
                    <th>Événement</th>
                    <th>Statut</th>
                    <th>Liste d'attente</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  @for (reg of registrations(); track reg.id) {
                    <tr>
                      <td>#{{ reg.id }}</td>
                      <td>Événement #{{ reg.eventId ?? '—' }}</td>
                      <td><span class="badge badge-success">{{ reg.status }}</span></td>
                      <td>{{ reg.waitlistRank ?? '—' }}</td>
                      <td>
                        <button type="button" class="btn btn-sm btn-danger" (click)="deleteRegistration(reg)">Annuler</button>
                      </td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          }
        </section>
      </div>
    }
  `,
})
export class EventsComponent implements OnInit {
  protected readonly auth = inject(AuthService);
  private readonly eventsService = inject(EventsService);
  private readonly reservationsService = inject(ReservationsService);

  protected readonly activeTab = signal<'events' | 'clubs' | 'my'>('events');
  protected readonly loading = signal(false);
  protected readonly errorMsg = signal<string | null>(null);
  protected readonly successMsg = signal<string | null>(null);

  protected readonly events = signal<EventDto[]>([]);
  protected readonly clubs = signal<ClubDto[]>([]);
  protected readonly memberships = signal<MembershipDto[]>([]);
  protected readonly registrations = signal<RegistrationDto[]>([]);
  protected readonly availableResourceIds = signal<{ id: number; name: string }[]>([]);
  protected readonly selectedEvent = signal<EventResponseDto | null>(null);
  protected readonly editingEventId = signal<number | null>(null);

  protected eventForm: {
    title: string;
    description: string;
    organizerType: OrganizerType;
    status: EventStatus;
    dates: string;
    capacity: number | null;
    resourceId: number | null;
    clubId: number | null;
  } = {
    title: '',
    description: '',
    organizerType: 'INSTITUTION',
    status: 'DRAFT',
    dates: '',
    capacity: 50,
    resourceId: null,
    clubId: null,
  };

  protected clubForm: {
    name: string;
    description: string;
    category: string;
    status: ClubStatus;
  } = { name: '', description: '', category: '', status: 'ACTIVE' };

  ngOnInit(): void {
    this.loadAll();
  }

  protected canManageEvents(): boolean {
    return this.auth.hasAnyRole(['STAFF', 'ADMIN']);
  }

  protected loadAll(): void {
    this.clearAlerts();
    this.loading.set(true);
    this.eventsService.listEvents().subscribe({
      next: (data) => {
        this.events.set(data);
        this.loading.set(false);
      },
      error: (err) => {
        this.errorMsg.set(extractApiError(err));
        this.loading.set(false);
      },
    });
    this.eventsService.listClubs().subscribe({
      next: (data) => this.clubs.set(data),
      error: () => {
        // Erreur principale déjà affichée si Gateway KO
      },
    });
    this.reservationsService.listResources().subscribe({
      next: (data) => this.availableResourceIds.set(data.map((r) => ({ id: r.id, name: r.name }))),
      error: () => {
        // Optionnel pour le sélecteur
      },
    });
    const uid = this.currentUserId();
    if (uid) {
      this.eventsService.listMembershipsByUser(uid).subscribe({
        next: (data) => this.memberships.set(data),
        error: () => {},
      });
      this.eventsService.listRegistrationsByUser(uid).subscribe({
        next: (data) => this.registrations.set(data),
        error: () => {},
      });
    }
  }

  protected saveEvent(): void {
    this.clearAlerts();
    const payload = {
      organizerType: this.eventForm.organizerType,
      organizerId: this.currentUserId(),
      title: this.eventForm.title.trim(),
      description: this.eventForm.description.trim(),
      dates: this.eventForm.dates ? normalizeDateTimeInput(this.eventForm.dates) : null,
      capacity: this.eventForm.capacity,
      roomId: null,
      reservationId: null,
      resourceId: this.eventForm.resourceId,
      status: this.eventForm.status,
    };

    const editId = this.editingEventId();
    const req$ = editId
      ? this.eventsService.updateEvent(editId, payload, this.eventForm.clubId)
      : this.eventsService.createEvent(payload, this.eventForm.clubId);

    req$.subscribe({
      next: () => {
        this.successMsg.set(editId ? 'Événement mis à jour.' : 'Événement créé.');
        this.resetEventForm();
        this.loadAll();
      },
      error: (err) => this.errorMsg.set(extractApiError(err)),
    });
  }

  protected editEvent(ev: EventDto): void {
    this.editingEventId.set(ev.id);
    this.eventForm = {
      title: ev.title,
      description: ev.description || '',
      organizerType: ev.organizerType,
      status: ev.status,
      dates: ev.dates ? ev.dates.slice(0, 16) : '',
      capacity: ev.capacity,
      resourceId: ev.resourceId,
      clubId: ev.clubId ?? null,
    };
  }

  protected resetEventForm(): void {
    this.editingEventId.set(null);
    this.eventForm = {
      title: '',
      description: '',
      organizerType: 'INSTITUTION',
      status: 'DRAFT',
      dates: '',
      capacity: 50,
      resourceId: null,
      clubId: null,
    };
  }

  protected viewEventDetails(id: number): void {
    this.clearAlerts();
    this.eventsService.getEventDetails(id).subscribe({
      next: (detail) => this.selectedEvent.set(detail),
      error: (err) => this.errorMsg.set(extractApiError(err)),
    });
  }

  protected deleteEvent(ev: EventDto): void {
    if (!window.confirm(`Supprimer l'événement « ${ev.title} » ?`)) {
      return;
    }
    this.clearAlerts();
    this.eventsService.deleteEvent(ev.id).subscribe({
      next: () => {
        this.successMsg.set(`Événement #${ev.id} supprimé.`);
        this.selectedEvent.set(null);
        this.loadAll();
      },
      error: (err) => this.errorMsg.set(extractApiError(err)),
    });
  }

  protected createClub(): void {
    this.clearAlerts();
    this.eventsService
      .createClub({
        name: this.clubForm.name.trim(),
        description: this.clubForm.description.trim(),
        category: this.clubForm.category.trim(),
        status: this.clubForm.status,
      })
      .subscribe({
        next: () => {
          this.successMsg.set('Club créé.');
          this.clubForm = { name: '', description: '', category: '', status: 'ACTIVE' };
          this.loadAll();
        },
        error: (err) => this.errorMsg.set(extractApiError(err)),
      });
  }

  protected deleteClub(club: ClubDto): void {
    if (!window.confirm(`Supprimer le club « ${club.name} » ?`)) {
      return;
    }
    this.clearAlerts();
    this.eventsService.deleteClub(club.id).subscribe({
      next: () => {
        this.successMsg.set(`Club #${club.id} supprimé.`);
        this.loadAll();
      },
      error: (err) => this.errorMsg.set(extractApiError(err)),
    });
  }

  protected joinClub(club: ClubDto): void {
    this.clearAlerts();
    this.eventsService
      .createMembership(club.id, {
        userId: this.currentUserId(),
        role: 'MEMBER',
        status: 'PENDING',
      })
      .subscribe({
        next: () => {
          this.successMsg.set(`Demande d'adhésion envoyée au club « ${club.name} ».`);
          this.loadAll();
        },
        error: (err) => this.errorMsg.set(extractApiError(err)),
      });
  }

  protected registerToEvent(ev: EventDto): void {
    this.clearAlerts();
    this.eventsService
      .createRegistration(ev.id, {
        userId: this.currentUserId(),
        status: 'CONFIRMED',
      })
      .subscribe({
        next: () => {
          this.successMsg.set(`Inscription enregistrée pour « ${ev.title} ».`);
          this.loadAll();
        },
        error: (err) => this.errorMsg.set(extractApiError(err)),
      });
  }

  protected deleteMembership(m: MembershipDto): void {
    if (!window.confirm(`Retirer l'adhésion #${m.id} ?`)) {
      return;
    }
    this.clearAlerts();
    this.eventsService.deleteMembership(m.id).subscribe({
      next: () => {
        this.successMsg.set('Adhésion supprimée.');
        this.loadAll();
      },
      error: (err) => this.errorMsg.set(extractApiError(err)),
    });
  }

  protected deleteRegistration(reg: RegistrationDto): void {
    if (!window.confirm(`Annuler l'inscription #${reg.id} ?`)) {
      return;
    }
    this.clearAlerts();
    this.eventsService.deleteRegistration(reg.id).subscribe({
      next: () => {
        this.successMsg.set('Inscription annulée.');
        this.loadAll();
      },
      error: (err) => this.errorMsg.set(extractApiError(err)),
    });
  }

  protected eventStatusClass(status: string): string {
    switch (status) {
      case 'PUBLISHED':
      case 'COMPLETED':
        return 'badge-success';
      case 'CANCELLED':
        return 'badge-danger';
      default:
        return 'badge-warning';
    }
  }

  private currentUserId(): string {
    return this.auth.user()?.sub || this.auth.user()?.username || '';
  }

  private clearAlerts(): void {
    this.errorMsg.set(null);
    this.successMsg.set(null);
  }
}
