import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { AuthService } from '../../core/auth/auth.service';
import { AnnonceDto, AnnonceResponseDto, EventDto } from '../../core/models/campus.models';
import { ContentsService } from '../../core/services/contents.service';
import { EventsService } from '../../core/services/events.service';
import { extractApiError } from '../../core/utils/http-error.util';

@Component({
  selector: 'app-contents',
  imports: [FormsModule, DatePipe],
  template: `
    <div class="page-header">
      <div>
        <h1>Annonces</h1>
        <p class="muted">Publications du campus avec enrichissement OpenFeign de l'événement associé via <code>/api/contents</code>.</p>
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

    <div class="section-stack">
      @if (canManage()) {
        <section class="card">
          <h2>{{ editingId() ? "Modifier l'annonce #" + editingId() : 'Nouvelle annonce' }}</h2>
          <form class="form-grid" (ngSubmit)="save()">
            <label class="field">
              <span>Titre *</span>
              <input type="text" [(ngModel)]="form.title" name="cntTitle" required />
            </label>
            <label class="field">
              <span>Événement lié (OpenFeign)</span>
              <select [(ngModel)]="form.eventId" name="cntEventId">
                <option [ngValue]="null">Aucun</option>
                @for (ev of events(); track ev.id) {
                  <option [ngValue]="ev.id">#{{ ev.id }} — {{ ev.title }}</option>
                }
              </select>
            </label>
            <label class="field field-full">
              <span>Description *</span>
              <textarea [(ngModel)]="form.description" name="cntDesc" rows="3" required></textarea>
            </label>
            <div class="form-actions">
              <button type="submit" class="btn btn-primary">
                {{ editingId() ? 'Mettre à jour' : "Publier l'annonce" }}
              </button>
              @if (editingId()) {
                <button type="button" class="btn btn-secondary" (click)="resetForm()">Annuler</button>
              }
            </div>
          </form>
        </section>
      }

      <section class="card">
        <h2>Liste des annonces</h2>
        @if (loading()) {
          <div class="skeleton-grid" aria-busy="true" aria-label="Chargement des annonces">
            <div class="skeleton-line short"></div>
            <div class="skeleton-line tall"></div>
            <div class="skeleton-line tall"></div>
          </div>
        } @else if (contents().length === 0) {
          <p class="empty-state">Aucune annonce publiée.</p>
        } @else {
          <div class="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Titre</th>
                  <th>Description</th>
                  <th>Événement</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                @for (item of contents(); track item.id) {
                  <tr>
                    <td>#{{ item.id }}</td>
                    <td><strong>{{ item.title }}</strong></td>
                    <td>{{ item.description }}</td>
                    <td>{{ item.eventId ? '#' + item.eventId : '—' }}</td>
                    <td class="row-actions">
                      <button type="button" class="btn btn-sm btn-secondary" (click)="viewDetails(item.id)">Détails</button>
                      @if (canManage()) {
                        <button type="button" class="btn btn-sm btn-secondary" (click)="edit(item)">Modifier</button>
                        <button type="button" class="btn btn-sm btn-danger" (click)="remove(item)">Supprimer</button>
                      }
                    </td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        }
      </section>

      @if (selected(); as detail) {
        <section class="card detail-panel">
          <div class="toolbar">
            <h3>Détails enrichis — {{ detail.title }} (#{{ detail.id }})</h3>
            <button type="button" class="btn btn-sm btn-secondary" (click)="selected.set(null)">Fermer</button>
          </div>
          <dl class="kv-grid">
            <dt>Description</dt><dd>{{ detail.description }}</dd>
            <dt>Événement ID</dt><dd>{{ detail.eventId ?? '—' }}</dd>
            <dt>Événement (OpenFeign)</dt>
            <dd>
              @if (detail.event; as ev) {
                <span class="badge badge-success">
                  #{{ ev.id }} — {{ ev.title }} {{ ev.status ? '(' + ev.status + ')' : '' }}
                </span>
                @if (ev.dates) {
                  <div class="subtext">Date : {{ ev.dates | date: 'short' }}</div>
                }
              } @else {
                <span class="muted">Aucun événement enrichi</span>
              }
            </dd>
          </dl>
        </section>
      }
    </div>
  `,
})
export class ContentsComponent implements OnInit {
  protected readonly auth = inject(AuthService);
  private readonly contentsService = inject(ContentsService);
  private readonly eventsService = inject(EventsService);

  protected readonly loading = signal(false);
  protected readonly errorMsg = signal<string | null>(null);
  protected readonly successMsg = signal<string | null>(null);

  protected readonly contents = signal<AnnonceDto[]>([]);
  protected readonly events = signal<EventDto[]>([]);
  protected readonly selected = signal<AnnonceResponseDto | null>(null);
  protected readonly editingId = signal<number | null>(null);

  protected form: { title: string; description: string; eventId: number | null } = {
    title: '',
    description: '',
    eventId: null,
  };

  ngOnInit(): void {
    this.loadAll();
  }

  protected canManage(): boolean {
    return this.auth.hasAnyRole(['STAFF', 'ADMIN']);
  }

  protected loadAll(): void {
    this.clearAlerts();
    this.loading.set(true);
    this.contentsService.listContents().subscribe({
      next: (data) => {
        this.contents.set(data);
        this.loading.set(false);
      },
      error: (err) => {
        this.errorMsg.set(extractApiError(err));
        this.loading.set(false);
      },
    });
    this.eventsService.listEvents().subscribe({
      next: (data) => this.events.set(data),
      error: () => {},
    });
  }

  protected save(): void {
    this.clearAlerts();
    const payload = {
      title: this.form.title.trim(),
      description: this.form.description.trim(),
      eventId: this.form.eventId,
    };
    const id = this.editingId();
    const req$ = id
      ? this.contentsService.updateContent(id, payload)
      : this.contentsService.createContent(payload);

    req$.subscribe({
      next: () => {
        this.successMsg.set(id ? 'Annonce mise à jour.' : 'Annonce publiée.');
        this.resetForm();
        this.loadAll();
      },
      error: (err) => this.errorMsg.set(extractApiError(err)),
    });
  }

  protected edit(item: AnnonceDto): void {
    this.editingId.set(item.id);
    this.form = {
      title: item.title,
      description: item.description,
      eventId: item.eventId,
    };
  }

  protected resetForm(): void {
    this.editingId.set(null);
    this.form = { title: '', description: '', eventId: null };
  }

  protected viewDetails(id: number): void {
    this.clearAlerts();
    this.contentsService.getContentDetails(id).subscribe({
      next: (detail) => this.selected.set(detail),
      error: (err) => this.errorMsg.set(extractApiError(err)),
    });
  }

  protected remove(item: AnnonceDto): void {
    if (!window.confirm(`Supprimer l'annonce « ${item.title} » ?`)) {
      return;
    }
    this.clearAlerts();
    this.contentsService.deleteContent(item.id).subscribe({
      next: () => {
        this.successMsg.set(`Annonce #${item.id} supprimée.`);
        this.selected.set(null);
        this.loadAll();
      },
      error: (err) => this.errorMsg.set(extractApiError(err)),
    });
  }

  private clearAlerts(): void {
    this.errorMsg.set(null);
    this.successMsg.set(null);
  }
}
