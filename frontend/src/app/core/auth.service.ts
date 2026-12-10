import { Injectable, signal } from '@angular/core';
import Keycloak from 'keycloak-js';

declare global {
  interface Window { BMS_CONFIG?: { keycloakUrl?: string; keycloakRealm?: string; keycloakClientId?: string }; }
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly config = window.BMS_CONFIG ?? {};
  private readonly client = new Keycloak({
    url: this.config.keycloakUrl ?? 'http://localhost:8180',
    realm: this.config.keycloakRealm ?? 'bms',
    clientId: this.config.keycloakClientId ?? 'bms-web'
  });
  readonly ready = signal(false);
  readonly authenticated = signal(false);
  readonly username = signal('');
  readonly roles = signal<string[]>([]);

  async initialize(): Promise<void> {
    const loggedIn = await this.client.init({ onLoad: 'check-sso', pkceMethod: 'S256', checkLoginIframe: false });
    this.authenticated.set(loggedIn);
    this.username.set(this.client.tokenParsed?.['preferred_username'] ?? '');
    this.roles.set((this.client.tokenParsed?.['realm_access'] as { roles?: string[] } | undefined)?.roles ?? []);
    this.ready.set(true);
  }
  async login(): Promise<void> { await this.client.login({ redirectUri: window.location.origin }); }
  async logout(): Promise<void> { await this.client.logout({ redirectUri: window.location.origin }); }
  async token(): Promise<string | undefined> {
    if (!this.client.authenticated) return undefined;
    await this.client.updateToken(30);
    return this.client.token;
  }
  hasRole(role: string): boolean { return this.roles().includes(role); }
}
