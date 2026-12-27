import { Component, inject, signal } from '@angular/core';
import { ApiService, CallOptions, CallResult } from '../core/api.service';
import { DataService } from '../core/data.service';
import { Account, SessionService } from '../core/session.service';
import { tamperToken } from '../core/jwt';
import { ResultBox } from '../core/ui';

interface SecTest {
  id: string;
  title: string;
  expected: number;
  who: string;
  why: string;
  account: () => Account | null;
  build: (a: Account) => Omit<CallOptions, 'label' | 'expected'>;
}

@Component({
  selector: 'app-security',
  imports: [ResultBox],
  template: `
    <h1>Sécurité</h1>
    <p class="lead">La Gateway vérifie chaque token (signature, expiration, rôle) avant de transmettre la requête.
      Elle accepte deux sortes de tokens : le JWT de User Service et l'access token Keycloak.</p>

    <div class="row">
      <button (click)="runAll()" [disabled]="running()">Lancer tous les tests</button>
      <span class="muted">{{ passed() }} / {{ done() }} conformes</span>
    </div>

    <div class="tests">
      @for (t of tests; track t.id) {
        <div class="card test">
          <div class="test-head"><h3>{{ t.title }}</h3><span class="expect">attendu {{ t.expected }}</span></div>
          <p class="muted">Compte : {{ t.who }}</p>
          <p>{{ t.why }}</p>
          @if (t.account()) {
            <button (click)="run(t)" [disabled]="running()">Lancer</button>
          } @else {
            <p class="warn">Compte manquant : {{ t.who }} (page Comptes & tokens).</p>
          }
          <app-result [result]="results()[t.id] ?? null" />
        </div>
      }
    </div>
  `,
})
export class SecurityPage {
  private api = inject(ApiService);
  private session = inject(SessionService);
  private data = inject(DataService);
  readonly running = signal(false);
  readonly results = signal<Record<string, CallResult>>({});
  readonly passed = signal(0);
  readonly done = signal(0);

  private anyAccount = () => this.session.active() ?? this.session.accounts()[0] ?? null;
  private kc = (role: string) => this.session.byRole(role, 'keycloak');

  readonly tests: SecTest[] = [
    { id: 'none', title: '1. Aucun token', expected: 401, who: 'aucun',
      why: 'Sans en-tête Authorization, la Gateway refuse avant même d\'appeler le microservice.',
      account: this.anyAccount, build: () => ({ method: 'GET', path: '/api/appointments', auth: 'none' }) },
    { id: 'tampered', title: '2. Token modifié', expected: 401, who: 'OWNER (signature altérée)',
      why: 'Un caractère de la signature est changé : la vérification de signature échoue.',
      account: () => this.data.owner(), build: (a) => ({ method: 'GET', path: '/api/appointments', auth: { token: tamperToken(a.token), label: 'token MODIFIE de ' + a.label } }) },
    { id: 'valid', title: '3. Token OWNER valide', expected: 200, who: 'OWNER',
      why: 'Signature correcte, rôle autorisé : la Gateway transmet X-User-Id et X-User-Role au service.',
      account: () => this.data.owner(), build: (a) => ({ method: 'GET', path: '/api/appointments', auth: a }) },
    { id: 'role', title: '4. Mauvais rôle', expected: 403, who: 'VET',
      why: 'Seuls OWNER et ADMIN peuvent créer un rendez-vous : un VET reçoit 403 (règle de la Gateway).',
      account: () => this.data.vet(), build: (a) => ({ method: 'POST', path: '/api/appointments', auth: a,
        body: { ownerId: a.userId, animalId: 1, vetId: 1, slotId: 1, motif: 'test sécurité' } }) },
    { id: 'admin-only', title: '5. Route réservée à l\'ADMIN', expected: 403, who: 'OWNER',
      why: 'GET /api/users (liste de tous les comptes) est réservé à l\'ADMIN.',
      account: () => this.data.owner(), build: (a) => ({ method: 'GET', path: '/api/users', auth: a }) },
    { id: 'other-user', title: '6. Compte d\'un autre utilisateur', expected: 403, who: 'OWNER',
      why: 'Un OWNER ne peut lire que son propre compte : /api/users/{autre id} est refusé.',
      account: () => this.data.owner(), build: (a) => ({ method: 'GET', path: '/api/users/' + ((a.userId ?? 0) + 1), auth: a }) },
    { id: 'spoof', title: '7. Usurpation (ownerId d\'un autre)', expected: 403, who: 'OWNER',
      why: 'Le token est valide, mais ownerId ≠ utilisateur du token : Appointment refuse.',
      account: () => this.data.owner(), build: (a) => ({ method: 'POST', path: '/api/appointments', auth: a,
        body: { ownerId: (a.userId ?? 0) + 1, animalId: 1, vetId: 1, slotId: 1, motif: 'usurpation' } }) },
    { id: 'admin', title: '8. ADMIN sur une route ADMIN', expected: 200, who: 'ADMIN',
      why: 'Avec le bon rôle, la même route que le test 5 répond 200.',
      account: () => this.data.admin(), build: (a) => ({ method: 'GET', path: '/api/users', auth: a }) },
    { id: 'kc', title: '9. Token Keycloak', expected: 200, who: 'OWNER Keycloak',
      why: 'Token émis par Keycloak (realm vetrdv) : la Gateway le vérifie avec les clés publiques du realm.',
      account: () => this.kc('OWNER') ?? this.kc('ADMIN'), build: (a) => ({ method: 'GET', path: '/api/appointments', auth: a }) },
    { id: 'kc-tampered', title: '10. Token Keycloak modifié', expected: 401, who: 'compte Keycloak',
      why: 'Même un token Keycloak modifié est rejeté (signature RS256 invalide).',
      account: () => this.session.accounts().find((x) => x.provider === 'keycloak') ?? null,
      build: (a) => ({ method: 'GET', path: '/api/appointments', auth: { token: tamperToken(a.token), label: 'token Keycloak MODIFIE' } }) },
  ];

  async run(t: SecTest) {
    const a = t.account();
    if (!a) return;
    const r = await this.api.call({ ...t.build(a), label: 'Sécurité : ' + t.title, expected: t.expected });
    this.results.update((m) => ({ ...m, [t.id]: r }));
    const values = Object.values(this.results());
    this.done.set(values.length);
    this.passed.set(values.filter((x) => x.pass).length);
  }

  async runAll() {
    this.running.set(true);
    try {
      for (const t of this.tests) if (t.account()) await this.run(t);
    } finally {
      this.running.set(false);
    }
  }
}
