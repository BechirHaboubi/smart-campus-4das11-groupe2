import { Injectable, computed, signal } from '@angular/core';
import Keycloak from 'keycloak-js';

import { environment } from '../../../environments/environment';

export interface SmartCampusUser {
  sub: string;
  username: string;
  fullName: string;
  email: string;
  roles: string[];
}

@Injectable({
  providedIn: 'root',
})
export class AuthService {
  private readonly keycloak = new Keycloak({
    url: environment.keycloak.url,
    realm: environment.keycloak.realm,
    clientId: environment.keycloak.clientId,
  });

  readonly initialized = signal(false);
  readonly authenticated = signal(false);
  readonly initError = signal<string | null>(null);
  readonly user = signal<SmartCampusUser | null>(null);

  readonly roles = computed(() => this.user()?.roles ?? []);
  readonly isAdmin = computed(() => this.roles().includes('ADMIN'));
  readonly isStaff = computed(() => this.roles().includes('STAFF'));
  readonly isStudent = computed(() => this.roles().includes('STUDENT'));

  readonly businessRoles = computed(() =>
    this.roles().filter((role) => role === 'ADMIN' || role === 'STAFF' || role === 'STUDENT'),
  );

  async init(): Promise<void> {
    try {
      const authenticated = await this.keycloak.init({
        onLoad: 'check-sso',
        pkceMethod: 'S256',
        checkLoginIframe: false,
      });

      this.authenticated.set(authenticated);
      this.syncUserFromToken();

      this.keycloak.onAuthSuccess = () => {
        this.authenticated.set(true);
        this.syncUserFromToken();
      };
      this.keycloak.onAuthLogout = () => {
        this.authenticated.set(false);
        this.user.set(null);
      };
      this.keycloak.onTokenExpired = () => {
        void this.getValidToken();
      };

      this.initError.set(null);
    } catch {
      this.authenticated.set(false);
      this.user.set(null);
      this.initError.set(
        "Impossible d'initialiser l'authentification Keycloak. Vérifiez que http://localhost:8180 est accessible.",
      );
    } finally {
      this.initialized.set(true);
    }
  }

  async login(redirectPath = '/'): Promise<void> {
    await this.keycloak.login({
      redirectUri: window.location.origin + redirectPath,
    });
  }

  async logout(): Promise<void> {
    this.authenticated.set(false);
    this.user.set(null);
    await this.keycloak.logout({
      redirectUri: window.location.origin + '/',
    });
  }

  async getValidToken(minValiditySeconds = 30): Promise<string | null> {
    if (!this.keycloak.authenticated) {
      return null;
    }
    try {
      await this.keycloak.updateToken(minValiditySeconds);
      this.syncUserFromToken();
      return this.keycloak.token ?? null;
    } catch {
      this.authenticated.set(false);
      this.user.set(null);
      return null;
    }
  }

  hasRole(role: string): boolean {
    return this.roles().includes(role);
  }

  hasAnyRole(allowedRoles: readonly string[]): boolean {
    return allowedRoles.some((role) => this.roles().includes(role));
  }

  private syncUserFromToken(): void {
    const parsed = this.keycloak.tokenParsed as Record<string, unknown> | undefined;
    if (!parsed) {
      this.user.set(null);
      return;
    }

    const realmAccess = parsed['realm_access'] as { roles?: unknown } | undefined;
    const rawRoles = Array.isArray(realmAccess?.roles) ? realmAccess.roles : [];
    const roles = rawRoles.filter((r): r is string => typeof r === 'string');

    const username = typeof parsed['preferred_username'] === 'string' ? parsed['preferred_username'] : '';
    const fullName = typeof parsed['name'] === 'string' && parsed['name'].trim() ? parsed['name'] : username;
    const email = typeof parsed['email'] === 'string' ? parsed['email'] : '';
    const sub = typeof parsed['sub'] === 'string' ? parsed['sub'] : '';

    this.user.set({ sub, username, fullName, email, roles });
  }
}
