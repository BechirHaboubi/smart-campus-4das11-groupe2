import { HttpParams } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';

import { NotificationDto } from '../models/campus.models';
import { ApiService } from './api.service';

@Injectable({
  providedIn: 'root',
})
export class NotificationsService {
  private readonly api = inject(ApiService);
  readonly unreadCount = signal(0);

  listNotifications(includeAll = false): Observable<NotificationDto[]> {
    const params = includeAll ? new HttpParams().set('all', 'true') : undefined;
    return this.api.get<NotificationDto[]>('/api/notifications', params).pipe(
      tap((items) => {
        if (!includeAll) {
          this.unreadCount.set(items.filter((n) => !n.is_read).length);
        }
      }),
    );
  }

  getNotification(id: number): Observable<NotificationDto> {
    return this.api.get<NotificationDto>(`/api/notifications/${id}`);
  }

  markAsRead(id: number): Observable<NotificationDto> {
    return this.api.patch<NotificationDto>(`/api/notifications/${id}/read`, {});
  }

  refreshUnreadCount(): void {
    this.listNotifications(false).subscribe({
      error: () => {
        // Silencieux pour le badge de navigation
      },
    });
  }
}
