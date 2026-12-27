import { Routes } from '@angular/router';

import { authGuard } from './core/auth/auth.guard';
import { HomeComponent } from './pages/home/home.component';
import { UnauthorizedComponent } from './pages/unauthorized/unauthorized.component';

export const routes: Routes = [
  { path: '', component: HomeComponent, title: 'Smart Campus — Accueil' },
  {
    path: 'reservations',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/reservations/reservations.component').then(
        (m) => m.ReservationsComponent,
      ),
    title: 'Smart Campus — Réservations',
  },
  {
    path: 'events',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/events/events.component').then((m) => m.EventsComponent),
    title: 'Smart Campus — Événements',
  },
  {
    path: 'contents',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/contents/contents.component').then((m) => m.ContentsComponent),
    title: 'Smart Campus — Annonces',
  },
  {
    path: 'items',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/items/items.component').then((m) => m.ItemsComponent),
    title: 'Smart Campus — Objets perdus',
  },
  {
    path: 'notifications',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/notifications/notifications.component').then(
        (m) => m.NotificationsComponent,
      ),
    title: 'Smart Campus — Notifications',
  },
  { path: 'unauthorized', component: UnauthorizedComponent, title: 'Smart Campus — Accès refusé' },
  { path: '**', redirectTo: '' },
];
