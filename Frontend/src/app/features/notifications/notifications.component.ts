import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { AuthService } from '../../core/auth/auth.service';
import { NotificationDto } from '../../core/models/campus.models';
import { NotificationsService } from '../../core/services/notifications.service';
import { extractApiError } from '../../core/utils/http-error.util';

@Component({
  selector: 'app-notifications',
  imports: [FormsModule, DatePipe],
  template: `
    <div class="page-header">
      <div>
        <h1>Notifications</h1>
        <p class="muted">Alertes persistées dans PostgreSQL via <code>/api/notifications</code> (rafraîchissement REST manuel).</p>
      </div>
      <div class="header-actions">
        @if (auth.isAdmin()) {
          <label class="checkbox-inline">
            <input type="checkbox" [(ngModel)]="showAll" (ngModelChange)="load()" />
            Toutes les notifications (ADMIN)
          </label>
        }
        <button type="button" class="btn btn-secondary" (click)="load()">Rafraîchir</button>
      </div>
    </div>

    @if (errorMsg(); as err) {
      <div class="alert alert-error" role="alert">{{ err }}</div>
    }
    @if (successMsg(); as ok) {
      <div class="alert alert-success" role="status">{{ ok }}</div>
    }

    <section class="card fade-in">
      @if (loading()) {
        <div class="skeleton-grid" aria-busy="true" aria-label="Chargement des notifications">
          <div class="skeleton-line short"></div>
          <div class="skeleton-line tall"></div>
          <div class="skeleton-line tall"></div>
        </div>
      } @else if (notifications().length === 0) {
        <p class="empty-state">Aucune notification disponible.</p>
      } @else {
        <div class="notif-list">
          @for (n of notifications(); track n.id) {
            <article class="notif-item" [class.unread]="!n.is_read">
              <div class="notif-head">
                <div class="notif-title-row">
                  <span class="badge badge-info">{{ n.event_type }}</span>
                  <strong>{{ n.title }}</strong>
                  @if (!n.is_read) {
                    <span class="badge badge-warning">Non lu</span>
                  } @else {
                    <span class="badge badge-success">Lu</span>
                  }
                </div>
                <span class="subtext">{{ n.created_at | date: 'short' }}</span>
              </div>
              <p class="notif-message">{{ n.message }}</p>
              <div class="notif-meta">
                <span class="subtext">
                  ID #{{ n.id }}
                  @if (n.entity_id) { · Entité #{{ n.entity_id }} }
                  · Destinataire : {{ n.recipient_id ?? 'Diffusion générale' }}
                </span>
                @if (!n.is_read) {
                  <button type="button" class="btn btn-sm btn-primary" (click)="markRead(n)">
                    Marquer comme lu
                  </button>
                }
              </div>
            </article>
          }
        </div>
      }
    </section>
  `,
  styles: `
    .checkbox-inline {
      display: inline-flex;
      align-items: center;
      gap: 0.45rem;
      font-size: 0.88rem;
      color: #334155;
      cursor: pointer;
    }

    .notif-list {
      display: flex;
      flex-direction: column;
      gap: 0.85rem;
    }

    .notif-item {
      padding: 1rem 1.2rem;
      border-radius: var(--sc-radius);
      border: 1px solid var(--sc-border);
      background: var(--sc-surface);
      transition: border-color var(--sc-transition), box-shadow var(--sc-transition);
    }

    .notif-item:hover {
      box-shadow: var(--sc-shadow-sm);
      border-color: var(--sc-border-strong);
    }

    .notif-item.unread {
      border-left: 4px solid var(--sc-teal);
      background: #f0fdfa55;
    }

    .notif-head {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 0.75rem;
      flex-wrap: wrap;
    }

    .notif-title-row {
      display: flex;
      align-items: center;
      gap: 0.5rem;
      flex-wrap: wrap;
    }

    .notif-message {
      margin: 0.55rem 0;
      color: #334155;
    }

    .notif-meta {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 0.75rem;
      flex-wrap: wrap;
    }
  `,
})
export class NotificationsComponent implements OnInit {
  protected readonly auth = inject(AuthService);
  private readonly service = inject(NotificationsService);

  protected readonly loading = signal(false);
  protected readonly errorMsg = signal<string | null>(null);
  protected readonly successMsg = signal<string | null>(null);
  protected readonly notifications = signal<NotificationDto[]>([]);
  protected showAll = false;

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.errorMsg.set(null);
    this.successMsg.set(null);
    this.loading.set(true);
    const includeAll = this.showAll && this.auth.isAdmin();
    this.service.listNotifications(includeAll).subscribe({
      next: (data) => {
        this.notifications.set(data);
        this.loading.set(false);
      },
      error: (err) => {
        this.errorMsg.set(extractApiError(err));
        this.loading.set(false);
      },
    });
  }

  protected markRead(notif: NotificationDto): void {
    this.errorMsg.set(null);
    this.successMsg.set(null);
    this.service.markAsRead(notif.id).subscribe({
      next: () => {
        this.successMsg.set(`Notification #${notif.id} marquée comme lue.`);
        this.load();
      },
      error: (err) => this.errorMsg.set(extractApiError(err)),
    });
  }
}
