import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { JsonPipe } from '@angular/common';
import { ApiService, CallResult } from '../core/api.service';
import { SessionService } from '../core/session.service';
import { CONFIG } from '../core/config';
import { decodeJwt, expiresIn } from '../core/jwt';
import { ResultBox } from '../core/ui';

@Component({
  selector: 'app-accounts',
  imports: [FormsModule, JsonPipe, ResultBox],
  template: `
    <h1>Comptes & tokens</h1>
    <p class="lead">Connecte plusieurs comptes (OWNER, VET, ADMIN) : chaque test choisit automatiquement le bon token.
      Le compte actif (en haut) sert aux autres actions.</p>

    <div class="grid2">
      <div class="card">
        <h2>Connexion VetRDV</h2>
        <p class="muted">POST /api/users/login → User Service génère un JWT signé (HS256).</p>
        <label>Email<input [(ngModel)]="email" placeholder="owner@test.com"></label>
        <label>Mot de passe<input [(ngModel)]="password" type="password"></label>
        <button (click)="login()" [disabled]="busy()">Se connecter</button>
        <div class="quick">
          <span class="muted">Remplir :</span>
          <button class="ghost small" (click)="fill('owner@test.com','Owner123!')">owner</button>
          <button class="ghost small" (click)="fill('vet@test.com','Vet12345!')">vet</button>
          <button class="ghost small" (click)="fill('admin@test.com','Admin123!')">admin</button>
        </div>
        <app-result [result]="loginResult()" />
      </div>

      <div class="card">
        <h2>Inscription (compte OWNER)</h2>
        <p class="muted">POST /api/users : route publique, crée toujours un compte OWNER.</p>
        <label>Email<input [(ngModel)]="newEmail" placeholder="owner@test.com"></label>
        <label>Mot de passe<input [(ngModel)]="newPassword" type="password"></label>
        <button (click)="register()" [disabled]="busy()">Créer le compte</button>
        <app-result [result]="registerResult()" />
        <details>
          <summary>Comment obtenir un compte VET ou ADMIN ?</summary>
          <p>Le premier ADMIN se crée en dehors de l'API : inscris-le ici, puis dans pgAdmin (user_db) :
            <code>UPDATE users SET role='ADMIN' WHERE email='admin@test.com';</code></p>
          <p>Ensuite, connecté en ADMIN, crée les vétérinaires avec le formulaire « Créer un compte VET ».</p>
        </details>
      </div>

      <div class="card">
        <h2>Créer un compte VET (ADMIN requis)</h2>
        <p class="muted">POST /api/users/admin avec le token du compte actif. Un OWNER reçoit 403.</p>
        <label>Email<input [(ngModel)]="vetEmail" placeholder="vet@test.com"></label>
        <label>Mot de passe<input [(ngModel)]="vetPassword" type="password"></label>
        <button (click)="createVet()" [disabled]="busy()">Créer le VET</button>
        <app-result [result]="vetResult()" />
      </div>

      <div class="card">
        <h2>Token Keycloak</h2>
        <p class="muted">Demande un access token au realm <b>{{ realm }}</b> (client gateway). La Gateway accepte aussi ce token.</p>
        <label>Utilisateur Keycloak<input [(ngModel)]="kcUser" placeholder="owner"></label>
        <label>Mot de passe<input [(ngModel)]="kcPassword" type="password"></label>
        <div class="row">
          <button (click)="keycloak('password')" [disabled]="busy()">Token utilisateur</button>
          <button class="ghost" (click)="keycloak('client_credentials')" [disabled]="busy()">Client Credentials</button>
        </div>
        <app-result [result]="kcResult()" />
        <details>
          <summary>Ou coller un token</summary>
          <textarea [(ngModel)]="pasted" rows="3" placeholder="eyJhbGciOi..."></textarea>
          <button class="ghost" (click)="paste()">Ajouter ce token</button>
        </details>
      </div>
    </div>

    <h2>Comptes connectés</h2>
    <div class="card">
      <table>
        <thead><tr><th>Compte</th><th>Rôle</th><th>userId</th><th>Origine</th><th>Expire</th><th></th></tr></thead>
        <tbody>
          @for (a of session.accounts(); track a.key) {
            <tr [class.active-row]="a.key === session.activeKey()">
              <td>{{ a.email }}</td>
              <td><span class="role" [class]="'role r-' + a.role">{{ a.role }}</span></td>
              <td>{{ a.userId ?? '—' }}</td>
              <td>{{ a.provider === 'keycloak' ? 'Keycloak' : 'User Service' }}</td>
              <td>{{ exp(a.token) }}</td>
              <td class="actions">
                <button class="ghost small" (click)="session.activate(a.key)">Activer</button>
                <button class="ghost small danger" (click)="session.remove(a.key)">Retirer</button>
              </td>
            </tr>
          } @empty {
            <tr><td colspan="6" class="muted">Aucun compte. Commence par l'inscription puis la connexion.</td></tr>
          }
        </tbody>
      </table>
    </div>

    @if (decoded(); as d) {
      <h2>Contenu du token actif</h2>
      <div class="grid2">
        <div class="card"><h3>En-tête</h3><pre>{{ d.header | json }}</pre></div>
        <div class="card"><h3>Payload (claims)</h3><pre>{{ d.payload | json }}</pre>
          <p class="muted">La Gateway vérifie la signature, puis transmet <code>X-User-Id</code> et <code>X-User-Role</code> aux microservices.</p>
        </div>
      </div>
    }
  `,
})
export class AccountsPage {
  private api = inject(ApiService);
  readonly session = inject(SessionService);
  readonly realm = CONFIG.keycloakRealm;
  readonly busy = signal(false);

  email = 'owner@test.com'; password = 'Owner123!';
  newEmail = ''; newPassword = '';
  vetEmail = 'vet@test.com'; vetPassword = 'Vet12345!';
  kcUser = 'owner'; kcPassword = 'Owner123!';
  pasted = '';

  readonly loginResult = signal<CallResult | null>(null);
  readonly registerResult = signal<CallResult | null>(null);
  readonly vetResult = signal<CallResult | null>(null);
  readonly kcResult = signal<CallResult | null>(null);
  readonly decoded = computed(() => (this.session.active() ? decodeJwt(this.session.active()!.token) : null));

  fill(email: string, password: string) { this.email = email; this.password = password; }
  exp(token: string) { const d = decodeJwt(token); return d ? expiresIn(d.payload) : '?'; }

  async login() {
    await this.run(async () => {
      const r = await this.api.call({ label: 'Login ' + this.email, method: 'POST', path: '/api/users/login', auth: 'none',
        body: { email: this.email, motDePasse: this.password }, expected: 200 });
      if (r.ok && r.body?.token) this.session.addFromToken(r.body.token, 'vetrdv', r.body.email, r.body.id);
      this.loginResult.set(r.ok ? { ...r, body: { id: r.body.id, email: r.body.email, role: r.body.role, token: '(enregistré)' } } : r);
    });
  }

  async register() {
    await this.run(async () => {
      this.registerResult.set(await this.api.call({ label: 'Inscription ' + this.newEmail, method: 'POST', path: '/api/users', auth: 'none',
        body: { email: this.newEmail, motDePasse: this.newPassword, role: 'OWNER', statut: 'ACTIVE' }, expected: [200, 201] }));
    });
  }

  async createVet() {
    await this.run(async () => {
      this.vetResult.set(await this.api.call({ label: 'Créer VET ' + this.vetEmail, method: 'POST', path: '/api/users/admin',
        body: { email: this.vetEmail, motDePasse: this.vetPassword, role: 'VET', statut: 'ACTIVE' } }));
    });
  }

  async keycloak(grant: 'password' | 'client_credentials') {
    await this.run(async () => {
      const form: Record<string, string> = { grant_type: grant, client_id: CONFIG.keycloakClientId, client_secret: CONFIG.keycloakClientSecret };
      if (grant === 'password') { form['username'] = this.kcUser; form['password'] = this.kcPassword; }
      const r = await this.api.call({ label: 'Token Keycloak (' + grant + ')', method: 'POST', auth: 'none', path: '',
        url: `${CONFIG.keycloakUrl}/realms/${CONFIG.keycloakRealm}/protocol/openid-connect/token`, form, expected: 200 });
      if (r.ok && r.body?.access_token) {
        const a = this.session.addFromToken(r.body.access_token, 'keycloak');
        this.kcResult.set({ ...r, body: { compte: a.label, userId: a.userId, expires_in: r.body.expires_in } });
      } else {
        this.kcResult.set(r);
      }
    });
  }

  paste() {
    const t = this.pasted.trim().replace(/^Bearer\s+/i, '');
    if (!decodeJwt(t)) { this.kcResult.set({ status: 0, ms: 0, ok: false, body: { message: "Ce texte n'est pas un JWT." } }); return; }
    this.session.addFromToken(t, decodeJwt(t)!.payload['iss'] ? 'keycloak' : 'vetrdv');
    this.pasted = '';
  }

  private async run(fn: () => Promise<void>) {
    this.busy.set(true);
    try { await fn(); } finally { this.busy.set(false); }
  }
}
