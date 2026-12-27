import { Component, effect, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { RouterLink } from '@angular/router';
import { catchError, forkJoin, of } from 'rxjs';

import { AuthService } from '../../core/auth/auth.service';
import { ApiService } from '../../core/services/api.service';
import { ContentsService } from '../../core/services/contents.service';
import { EventsService } from '../../core/services/events.service';
import { ItemsService } from '../../core/services/items.service';
import { NotificationsService } from '../../core/services/notifications.service';
import { ReservationsService } from '../../core/services/reservations.service';

interface MetricState {
  label: string;
  value: number | null;
  detail: string;
  route: string;
  accent: 'blue' | 'teal' | 'navy' | 'amber' | 'rose';
}

@Component({
  selector: 'app-home',
  imports: [RouterLink],
  template: `
    @if (auth.authenticated()) {
      <!-- ========== DASHBOARD AUTHENTIFIÉ ========== -->
      <section class="dash-hero fade-in">
        <div>
          <span class="dash-eyebrow">Espace {{ roleLabel() }}</span>
          <h1>Bonjour, {{ auth.user()?.fullName || auth.user()?.username }}</h1>
          <p class="dash-subtitle">
            Voici l'aperçu temps réel de votre portail universitaire Smart Campus.
          </p>
        </div>
        <div class="dash-hero-actions">
          <button type="button" class="btn btn-teal" (click)="refreshDashboard()" [disabled]="loadingMetrics()">
            {{ loadingMetrics() ? 'Actualisation...' : 'Actualiser' }}
          </button>
        </div>
      </section>

      @if (metricsError()) {
        <div class="alert alert-error">
          Certains indicateurs n'ont pas pu être récupérés. Vérifiez que l'API Gateway est accessible.
        </div>
      }

      <section aria-label="Indicateurs clés du campus" class="kpi-grid">
        @if (loadingMetrics() && metrics().length === 0) {
          @for (n of [1, 2, 3, 4, 5]; track n) {
            <article class="card kpi-card">
              <div class="skeleton-line short"></div>
              <div class="skeleton-line tall" style="margin-top: 0.65rem;"></div>
              <div class="skeleton-line" style="margin-top: 0.5rem;"></div>
            </article>
          }
        } @else {
          @for (m of metrics(); track m.label) {
            <a class="card kpi-card kpi-link" [class]="'accent-' + m.accent" [routerLink]="m.route">
              <span class="kpi-label">{{ m.label }}</span>
              <strong class="kpi-value">{{ m.value === null ? '—' : m.value }}</strong>
              <span class="kpi-detail">{{ m.detail }}</span>
            </a>
          }
        }
      </section>

      <section class="dash-section">
        <div class="section-heading">
          <h2>Accès rapide aux services</h2>
          <p class="muted">Les actions affichées s'adaptent automatiquement à votre rôle métier.</p>
        </div>

        <div class="quick-grid">
          @for (svc of services; track svc.route) {
            <a class="card quick-card" [routerLink]="svc.route">
              <div class="quick-top">
                <span class="quick-icon" [class]="'icon-' + svc.accent" aria-hidden="true">{{ svc.icon }}</span>
                <span class="quick-arrow" aria-hidden="true">→</span>
              </div>
              <h3>{{ svc.title }}</h3>
              <p class="muted">{{ svc.description }}</p>
            </a>
          }
        </div>
      </section>

      <section class="card diag-card">
        <div class="toolbar">
          <div>
            <h2>État technique de la session</h2>
            <p class="muted">Connexion sécurisée via API Gateway (<code>{{ api.baseUrl }}</code>).</p>
          </div>
          <div class="header-actions">
            <button type="button" class="btn btn-sm btn-secondary" (click)="checkHealth()">
              Vérifier Gateway
            </button>
            <button type="button" class="btn btn-sm btn-primary" (click)="pingProtected()">
              Ping API protégée
            </button>
          </div>
        </div>
        @if (gatewayStatus(); as status) {
          <p class="diag-out">{{ status }}</p>
        }
        @if (protectedStatus(); as pStatus) {
          <p class="diag-out">{{ pStatus }}</p>
        }
      </section>
    } @else {
      <!-- ========== PAGE PUBLIQUE (NON AUTHENTIFIÉE) ========== -->
      <section class="landing-hero fade-in">
        <div class="hero-copy">
          <span class="hero-pill">Portail universitaire · Campus Digital</span>
          <h1>Tout votre campus, réuni dans une seule plateforme.</h1>
          <p class="hero-lead">
            Smart Campus centralise les réservations de salles, la vie associative et événementielle,
            les annonces officielles, les objets perdus et vos notifications — en toute sécurité.
          </p>
          <div class="hero-cta">
            <button type="button" class="btn btn-primary btn-lg" (click)="login()">
              Se connecter avec Keycloak
            </button>
            <a href="#services" class="btn btn-secondary btn-lg">Découvrir les services</a>
          </div>
          <p class="hero-note">
            Authentification unique OIDC avec PKCE S256 · Aucune donnée métier exposée avant connexion.
          </p>
        </div>

        <div class="hero-visual" aria-hidden="true">
          <div class="visual-card">
            <div class="visual-head">
              <span class="visual-dot blue"></span>
              <span class="visual-dot teal"></span>
              <span class="visual-dot slate"></span>
              <span class="visual-title">Smart Campus</span>
            </div>
            <div class="visual-rows">
              <div class="visual-row">
                <span class="vr-tag vr-blue">Salles</span>
                <span>Réservations &amp; équipements</span>
              </div>
              <div class="visual-row">
                <span class="vr-tag vr-teal">Campus</span>
                <span>Événements &amp; vie de clubs</span>
              </div>
              <div class="visual-row">
                <span class="vr-tag vr-navy">Info</span>
                <span>Annonces officielles</span>
              </div>
              <div class="visual-row">
                <span class="vr-tag vr-amber">Trouvés</span>
                <span>Objets perdus &amp; réclamations</span>
              </div>
              <div class="visual-row">
                <span class="vr-tag vr-teal">Alertes</span>
                <span>Notifications ciblées</span>
              </div>
            </div>
          </div>
        </div>
      </section>

      @if (auth.initError(); as err) {
        <div class="alert alert-error" style="margin-top: 1.5rem;">
          <strong>Authentification indisponible :</strong> {{ err }}
        </div>
      }

      <section id="services" class="landing-section">
        <div class="section-heading centered">
          <span class="section-tag">Cinq services intégrés</span>
          <h2>Conçu pour les étudiants, enseignants et administrateurs</h2>
          <p class="muted">Chaque module repose sur un microservice dédié derrière une API Gateway sécurisée.</p>
        </div>

        <div class="public-services-grid">
          @for (svc of services; track svc.route) {
            <article class="card service-showcase">
              <span class="quick-icon" [class]="'icon-' + svc.accent" aria-hidden="true">{{ svc.icon }}</span>
              <h3>{{ svc.title }}</h3>
              <p class="muted">{{ svc.description }}</p>
            </article>
          }
        </div>
      </section>

      <section class="landing-section advantages-band">
        <div class="section-heading centered">
          <span class="section-tag">Pourquoi Smart Campus ?</span>
          <h2>Simple, sécurisé et pensé pour le quotidien universitaire</h2>
        </div>

        <div class="advantages-grid">
          @for (adv of advantages; track adv.title) {
            <article class="adv-card">
              <h3>{{ adv.title }}</h3>
              <p>{{ adv.description }}</p>
            </article>
          }
        </div>

        <div class="cta-banner">
          <div>
            <h2>Prêt à accéder à votre espace ?</h2>
            <p>Connectez-vous avec votre compte SmartCampusRealm pour retrouver vos services.</p>
          </div>
          <button type="button" class="btn btn-teal btn-lg" (click)="login()">Se connecter</button>
        </div>
      </section>
    }
  `,
})
export class HomeComponent {
  protected readonly auth = inject(AuthService);
  protected readonly api = inject(ApiService);
  private readonly reservationsService = inject(ReservationsService);
  private readonly eventsService = inject(EventsService);
  private readonly contentsService = inject(ContentsService);
  private readonly itemsService = inject(ItemsService);
  private readonly notificationsService = inject(NotificationsService);

  protected readonly loadingMetrics = signal(false);
  protected readonly metricsError = signal(false);
  protected readonly metrics = signal<MetricState[]>([]);
  protected readonly gatewayStatus = signal<string | null>(null);
  protected readonly protectedStatus = signal<string | null>(null);

  private loadedForUser = '';

  protected readonly services = [
    {
      title: 'Réservations',
      description: 'Consultez les salles et équipements disponibles et suivez vos réservations.',
      route: '/reservations',
      icon: 'R',
      accent: 'blue',
    },
    {
      title: 'Événements',
      description: 'Découvrez la vie des clubs, les événements enrichis et les inscriptions.',
      route: '/events',
      icon: 'E',
      accent: 'teal',
    },
    {
      title: 'Annonces',
      description: 'Retrouvez les annonces officielles liées aux événements du campus.',
      route: '/contents',
      icon: 'A',
      accent: 'navy',
    },
    {
      title: 'Objets perdus',
      description: 'Déclarez un objet perdu ou trouvé et suivez correspondances et réclamations.',
      route: '/items',
      icon: 'O',
      accent: 'amber',
    },
    {
      title: 'Notifications',
      description: 'Consultez vos alertes personnalisées issues des événements métiers.',
      route: '/notifications',
      icon: 'N',
      accent: 'rose',
    },
  ];

  protected readonly advantages = [
    {
      title: 'Accès unique sécurisé',
      description: 'Authentification Keycloak OIDC avec Authorization Code Flow et PKCE S256.',
    },
    {
      title: 'Droits adaptés au rôle',
      description: 'Expérience dédiée pour les profils STUDENT, STAFF et ADMIN.',
    },
    {
      title: 'Données centralisées',
      description: 'Toutes les communications transitent par l’API Gateway unique sur le port 8090.',
    },
  ];

  constructor() {
    effect(() => {
      if (this.auth.authenticated()) {
        const key = this.auth.user()?.sub || 'auth';
        if (this.loadedForUser !== key) {
          this.loadedForUser = key;
          this.refreshDashboard();
        }
      } else {
        this.loadedForUser = '';
        this.metrics.set([]);
      }
    });
  }

  protected roleLabel(): string {
    if (this.auth.isAdmin()) return 'Administrateur';
    if (this.auth.isStaff()) return 'Staff / Enseignant';
    return 'Étudiant';
  }

  protected login(): void {
    void this.auth.login('/');
  }

  protected refreshDashboard(): void {
    this.loadingMetrics.set(true);
    this.metricsError.set(false);

    let hadError = false;
    const onErr = () => {
      hadError = true;
      return of(null);
    };

    forkJoin({
      resources: this.reservationsService.listResources('', true).pipe(catchError(onErr)),
      events: this.eventsService.listEvents().pipe(catchError(onErr)),
      contents: this.contentsService.listContents().pipe(catchError(onErr)),
      items: this.itemsService.listItems().pipe(catchError(onErr)),
      notifications: this.notificationsService.listNotifications(false).pipe(catchError(onErr)),
    }).subscribe((res) => {
      this.metricsError.set(hadError);
      const next: MetricState[] = [];

      if (res.resources !== null) {
        next.push({
          label: 'Ressources disponibles',
          value: res.resources.length,
          detail: 'Salles & équipements actifs',
          route: '/reservations',
          accent: 'blue',
        });
      }
      if (res.events !== null) {
        next.push({
          label: 'Événements',
          value: res.events.length,
          detail: 'Catalogués sur le campus',
          route: '/events',
          accent: 'teal',
        });
      }
      if (res.contents !== null) {
        next.push({
          label: 'Annonces',
          value: res.contents.length,
          detail: 'Publications actives',
          route: '/contents',
          accent: 'navy',
        });
      }
      if (res.items !== null) {
        next.push({
          label: 'Objets perdus / trouvés',
          value: res.items.length,
          detail: 'Déclarations enregistrées',
          route: '/items',
          accent: 'amber',
        });
      }
      if (res.notifications !== null) {
        const unread = res.notifications.filter((n) => !n.is_read).length;
        next.push({
          label: 'Notifications non lues',
          value: unread,
          detail: `Sur ${res.notifications.length} au total`,
          route: '/notifications',
          accent: 'rose',
        });
      }

      this.metrics.set(next);
      this.loadingMetrics.set(false);
    });
  }

  protected checkHealth(): void {
    this.gatewayStatus.set('Vérification Gateway en cours...');
    this.api.checkGatewayHealth().subscribe({
      next: (res) => this.gatewayStatus.set(`Gateway /actuator/health : ${res.status}`),
      error: (err: HttpErrorResponse) =>
        this.gatewayStatus.set(`Erreur Gateway : HTTP ${err.status || 'réseau'}`),
    });
  }

  protected pingProtected(): void {
    this.protectedStatus.set('Appel protégé en cours...');
    this.api.pingNotifications().subscribe({
      next: (res) =>
        this.protectedStatus.set(`API protégée OK : ${res.service} (${res.status}) — ${res.message}`),
      error: (err: HttpErrorResponse) =>
        this.protectedStatus.set(`Erreur API protégée : HTTP ${err.status || 'réseau'}`),
    });
  }
}
