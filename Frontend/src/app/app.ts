import { Component, computed, effect, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

import { AuthService } from './core/auth/auth.service';
import { NotificationsService } from './core/services/notifications.service';

interface NavLinkItem {
  path: string;
  label: string;
  icon: 'dashboard' | 'calendar' | 'sparkles' | 'megaphone' | 'search' | 'bell';
  exact?: boolean;
  showBadge?: boolean;
}

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  protected readonly auth = inject(AuthService);
  protected readonly notificationsService = inject(NotificationsService);
  private readonly router = inject(Router);

  protected readonly mobileMenuOpen = signal(false);

  protected readonly navLinks: NavLinkItem[] = [
    { path: '/', label: 'Tableau de bord', icon: 'dashboard', exact: true },
    { path: '/reservations', label: 'Réservations', icon: 'calendar' },
    { path: '/events', label: 'Événements', icon: 'sparkles' },
    { path: '/contents', label: 'Annonces', icon: 'megaphone' },
    { path: '/items', label: 'Objets perdus', icon: 'search' },
    { path: '/notifications', label: 'Notifications', icon: 'bell', showBadge: true },
  ];

  protected readonly userInitials = computed(() => {
    const user = this.auth.user();
    const base = (user?.fullName || user?.username || 'SC').trim();
    const parts = base.split(/\s+/).filter(Boolean);
    if (parts.length >= 2) {
      return (parts[0][0] + parts[1][0]).toUpperCase();
    }
    return base.slice(0, 2).toUpperCase();
  });

  protected readonly isHomeRoute = computed(() => this.router.url === '/');

  constructor() {
    effect(() => {
      if (this.auth.authenticated()) {
        this.notificationsService.refreshUnreadCount();
      } else {
        this.notificationsService.unreadCount.set(0);
      }
    });
  }

  protected toggleMobileMenu(): void {
    this.mobileMenuOpen.update((open) => !open);
  }

  protected closeMobileMenu(): void {
    this.mobileMenuOpen.set(false);
  }

  protected login(): void {
    void this.auth.login('/');
  }

  protected logout(): void {
    this.closeMobileMenu();
    void this.auth.logout();
  }
}
