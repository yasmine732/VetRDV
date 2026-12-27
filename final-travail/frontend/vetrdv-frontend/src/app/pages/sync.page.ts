import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService, CallResult } from '../core/api.service';
import { DataService } from '../core/data.service';
import { ResultBox } from '../core/ui';

interface Scenario {
  id: string;
  title: string;
  expected: number[];
  explain: string;
  feign: string;
  prepare?: string;
}

@Component({
  selector: 'app-sync',
  imports: [FormsModule, ResultBox],
  template: `
    <h1>Communication synchrone</h1>
    <p class="lead">Pour créer un rendez-vous, Appointment appelle d'autres microservices <b>par leur nom Eureka</b> avec OpenFeign,
      et attend leur réponse. Chaque appel passe par un circuit breaker Resilience4j.</p>

    <div class="flow card">
      <div class="node client">Navigateur</div><div class="arrow">→</div>
      <div class="node gw">API Gateway<small>8090 · JWT</small></div><div class="arrow">→</div>
      <div class="node me">Appointment<small>8082</small></div><div class="arrow">⇢</div>
      <div class="stack">
        <div class="node">User Service<small>GET http://user-service/internal/users/&#123;id&#125;</small></div>
        <div class="node">Animal Service<small>GET http://animals/animals/&#123;id&#125;</small></div>
        <div class="node">Vet Service<small>GET http://vetservice/vets/&#123;id&#125; + /slots/vet/&#123;id&#125;</small></div>
      </div>
    </div>

    <div class="card">
      <h2>Rendez-vous de test</h2>
      @if (!data.owner()) {
        <p class="warn">Connecte d'abord un compte OWNER (page Comptes & tokens).</p>
      } @else {
        <p class="muted">Compte utilisé : <b>{{ data.owner()!.label }}</b> (ownerId = {{ data.owner()!.userId }})</p>
        <div class="row">
          <label>Animal
            <select [(ngModel)]="animalId">
              @for (a of data.animals(); track a.id) { <option [ngValue]="a.id">#{{ a.id }} {{ a.nom }}</option> }
            </select>
          </label>
          <label>Vétérinaire
            <select [(ngModel)]="vetId" (ngModelChange)="data.loadSlots($event)">
              @for (v of data.vets(); track v.id) { <option [ngValue]="v.id">#{{ v.id }} {{ v.nom }}</option> }
            </select>
          </label>
          <label>Créneau LIBRE
            <select [(ngModel)]="slotId">
              @for (s of freeSlots(); track s.id) { <option [ngValue]="s.id">#{{ s.id }} {{ s.debut.replace('T', ' ') }}</option> }
            </select>
          </label>
          <label>Motif<input [(ngModel)]="motif"></label>
        </div>
        <div class="row">
          <button class="ghost" (click)="reload()">Actualiser les listes</button>
          <span class="muted">{{ freeSlots().length }} créneau(x) libre(s) · dernier créneau réservé : {{ lastReserved() ?? '—' }}</span>
        </div>
      }
    </div>

    <h2>Scénarios à montrer</h2>
    <div class="tests">
      @for (s of scenarios; track s.id) {
        <div class="card test">
          <div class="test-head">
            <h3>{{ s.title }}</h3>
            <span class="expect">attendu {{ s.expected.join(' / ') }}</span>
          </div>
          <p>{{ s.explain }}</p>
          <p class="feign"><b>Appel Feign :</b> {{ s.feign }}</p>
          @if (s.prepare) { <p class="warn">{{ s.prepare }}</p> }
          <button (click)="run(s)" [disabled]="!data.owner() || running()">Lancer</button>
          <app-result [result]="results()[s.id] ?? null" />
        </div>
      }
    </div>

    <div class="card tip">
      <h3>À montrer dans la console « Appointment 8082 »</h3>
      <pre>[UserClient#findUser] ---> GET http://user-service/internal/users/1
[AnimalClient#findAnimal] ---> GET http://animals/animals/1
[VetClient#findVet] ---> GET http://vetservice/vets/1  &lt;--- HTTP/1.1 200
[pool-2-thread-4]  = l'appel passe par le circuit breaker Resilience4j</pre>
      <p class="muted">Les services sont appelés par leur nom Eureka (animals, vetservice, user-service) : aucune URL ni port écrit en dur.
        Le load balancer remplace le nom par l'adresse trouvée dans Eureka.</p>
    </div>
  `,
})
export class SyncPage implements OnInit {
  private api = inject(ApiService);
  readonly data = inject(DataService);

  animalId: number | null = null;
  vetId: number | null = null;
  slotId: number | null = null;
  motif = 'Consultation';
  readonly running = signal(false);
  readonly results = signal<Record<string, CallResult>>({});
  readonly lastReserved = signal<number | null>(null);
  readonly freeSlots = computed(() => this.data.slots().filter((s) => s.statut === 'LIBRE'));

  readonly scenarios: Scenario[] = [
    { id: 'ok', title: '1. Cas nominal', expected: [201],
      explain: 'Owner actif, animal à lui, vétérinaire existant, créneau LIBRE : le rendez-vous est créé (PENDING).',
      feign: 'User (owner actif ?) → Animal (animal à lui ?) → Vet (créneau libre ?) : trois réponses 200.' },
    { id: 'animal404', title: '2. Animal inexistant', expected: [404],
      explain: 'animalId = 999999 : Animal Service répond 404, Appointment renvoie « Animal introuvable ».',
      feign: 'AnimalClient#findAnimal → HTTP 404 (FeignException.NotFound, ignorée par le circuit breaker).' },
    { id: 'vet404', title: '3. Vétérinaire inexistant', expected: [404],
      explain: 'vetId = 999999 : Vet Service répond 404, Appointment renvoie « Vétérinaire introuvable ».',
      feign: 'VetClient#findVet → HTTP 404.' },
    { id: 'slot409', title: '4. Créneau déjà réservé', expected: [409],
      explain: 'On réutilise le créneau du cas nominal : il n\'est plus LIBRE, Appointment refuse (409 Conflict).',
      feign: 'VetClient#findSlots → le créneau n\'est plus LIBRE.' },
    { id: 'down503', title: '5. Service arrêté (Resilience4j)', expected: [503],
      explain: 'Animal Service ne répond plus : le fallback renvoie 503 avec un message clair. Répète 5 fois : le circuit s\'ouvre (réponse immédiate), puis se referme 20 s après le redémarrage.',
      feign: 'AnimalClient → connexion refusée ou absent d\'Eureka → fallback AnimalClientFallbackFactory.',
      prepare: 'Avant de lancer : ferme la fenêtre « Animal 8084 » (ou docker compose stop animals).' },
  ];

  ngOnInit() { this.reload(); }

  async reload() {
    await Promise.all([this.data.loadAnimals(), this.data.loadVets()]);
    this.animalId ??= this.data.animals()[0]?.id ?? null;
    this.vetId ??= this.data.vets()[0]?.id ?? null;
    await this.data.loadSlots(this.vetId);
    this.slotId = this.freeSlots()[0]?.id ?? null;
  }

  async run(s: Scenario) {
    const owner = this.data.owner()!;
    const reserved = this.lastReserved() ?? this.data.slots().find((x) => x.statut !== 'LIBRE')?.id ?? this.slotId;
    const body = {
      ownerId: owner.userId,
      animalId: s.id === 'animal404' ? 999999 : this.animalId,
      vetId: s.id === 'vet404' ? 999999 : this.vetId,
      slotId: s.id === 'slot409' ? reserved : this.slotId,
      motif: this.motif,
    };
    this.running.set(true);
    try {
      const r = await this.api.call({ label: 'Sync : ' + s.title, method: 'POST', path: '/api/appointments', auth: owner, body, expected: s.expected });
      this.results.update((m) => ({ ...m, [s.id]: r }));
      if (r.status === 201) {
        this.lastReserved.set(body.slotId);
        await this.data.loadSlots(this.vetId);
        this.slotId = this.freeSlots()[0]?.id ?? null;
      }
    } finally {
      this.running.set(false);
    }
  }
}
