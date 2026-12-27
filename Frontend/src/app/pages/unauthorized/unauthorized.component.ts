import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';

import { AuthService } from '../../core/auth/auth.service';

@Component({
  selector: 'app-unauthorized',
  imports: [RouterLink],
  template: `
    <section class="card denied fade-in">
      <p class="code" aria-hidden="true">403</p>
      <h1>Accès refusé</h1>
      <p class="muted">
        Votre compte ne dispose pas des autorisations requises pour accéder à cette ressource.
      </p>

      @if (auth.businessRoles().length > 0) {
        <p class="roles-info">
          Rôles actuels :
          @for (role of auth.businessRoles(); track role) {
            <span class="role-badge" [class]="'role-' + role.toLowerCase()">{{ role }}</span>
          }
        </p>
      }

      <a routerLink="/" class="btn btn-primary">Retour à l'accueil</a>
    </section>
  `,
  styles: `
    .denied {
      max-width: 520px;
      margin: 2.5rem auto;
      text-align: center;
      padding: 2.75rem 2rem;
      border-top: 4px solid var(--sc-danger);
    }

    .code {
      margin: 0;
      font-size: 3.4rem;
      font-weight: 800;
      color: var(--sc-danger);
      line-height: 1;
    }

    h1 {
      margin: 0.6rem 0 0.6rem;
      color: var(--sc-navy);
    }

    .roles-info {
      display: flex;
      justify-content: center;
      align-items: center;
      gap: 0.45rem;
      margin: 1.15rem 0 1.5rem;
      font-size: 0.9rem;
      color: var(--sc-text-secondary);
    }
  `,
})
export class UnauthorizedComponent {
  protected readonly auth = inject(AuthService);
}
