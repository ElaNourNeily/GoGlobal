import { Injectable, computed, signal } from '@angular/core';
import Keycloak from 'keycloak-js';

const config = {
  url: 'http://localhost:8080',
  realm: 'Skill-Forge',
  clientId: 'skillforge-web',
};

@Injectable({ providedIn: 'root' })
export class AuthService {
  readonly keycloak = new Keycloak(config);
  readonly ready = signal(false);
  readonly authenticated = signal(false);
  readonly username = signal('');
  readonly fullName = signal('');
  readonly roles = signal<string[]>([]);
  readonly subject = signal('');
  readonly error = signal('');
  readonly roleLabel = computed(() => {
    const labels: Record<string, string> = {
      ADMIN: 'Administrateur', TEACHER: 'Enseignant', STUDENT: 'Étudiant',
      ORGANIZER: 'Organisateur', WORKSHOP_MANAGER: 'Responsable atelier', CERTIFIER: 'Certificateur',
    };
    return this.roles().map(role => labels[role]).filter(Boolean).join(' · ') || 'Membre';
  });

  private started?: Promise<void>;

  init(): Promise<void> {
    if (this.started) return this.started;
    this.started = this.start();
    return this.started;
  }

  private async start(): Promise<void> {
    try {
      this.keycloak.onTokenExpired = () => {
        void this.keycloak.updateToken(30).then(() => this.sync()).catch(() => {
          this.authenticated.set(false);
          this.error.set('Session expirée. Veuillez vous reconnecter.');
        });
      };
      await this.keycloak.init({
        onLoad: 'check-sso',
        pkceMethod: 'S256',
        checkLoginIframe: false,
        responseMode: 'query',
        redirectUri: window.location.origin + '/',
      });
      this.sync();
    } catch {
      this.error.set('Impossible de joindre Keycloak. Vérifiez que le serveur est démarré sur le port 8080.');
    } finally {
      const clean = new URL(window.location.href);
      for (const key of ['code','state','session_state','iss','error','error_description','error_uri']) clean.searchParams.delete(key);
      window.history.replaceState(window.history.state, '', clean.pathname + clean.search + clean.hash);
      this.ready.set(true);
    }
  }

  private sync(): void {
    this.authenticated.set(!!this.keycloak.authenticated);
    const token = this.keycloak.tokenParsed;
    this.username.set(token?.['preferred_username'] || '');
    this.fullName.set(token?.['name'] || token?.['preferred_username'] || 'Membre');
    this.subject.set(token?.sub || '');
    const realm = this.keycloak.realmAccess?.roles || [];
    const client = this.keycloak.resourceAccess?.['API Gateway']?.roles || [];
    this.roles.set([...new Set([...realm, ...client])].filter(r =>
      ['STUDENT','TEACHER','ORGANIZER','WORKSHOP_MANAGER','CERTIFIER','ADMIN'].includes(r)));
  }

  can(roles?: readonly string[]): boolean {
    if (!roles?.length) return this.authenticated();
    return this.roles().includes('ADMIN') || roles.some(r => this.roles().includes(r));
  }

  async login(): Promise<void> {
    await this.keycloak.login({ redirectUri: window.location.origin + '/' });
  }

  async register(): Promise<void> {
    await this.keycloak.register({ redirectUri: window.location.origin + '/' });
  }

  async logout(): Promise<void> {
    await this.keycloak.logout({ redirectUri: window.location.origin + '/' });
  }

  async token(): Promise<string> {
    if (!this.authenticated()) throw new Error('Connectez-vous pour accéder à SkillForge.');
    await this.keycloak.updateToken(30);
    if (!this.keycloak.token) throw new Error('Session expirée. Reconnectez-vous.');
    return this.keycloak.token;
  }
}



