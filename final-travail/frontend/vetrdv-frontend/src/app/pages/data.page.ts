import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService, CallResult } from '../core/api.service';
import { DataService } from '../core/data.service';
import { SessionService } from '../core/session.service';
import { ResultBox } from '../core/ui';

@Component({
  selector: 'app-data',
  imports: [FormsModule, ResultBox],
  template: `
    <h1>Préparer les données</h1>
    <p class="lead">Une seule fois avant les tests : une clinique, un vétérinaire, des créneaux LIBRE, puis un animal.
      Chaque bloc indique le compte utilisé.</p>

    <div class="steps">
      <div class="card">
        <h2><span class="step">1</span> Clinique</h2>
        <p class="muted">POST /api/clinics — compte {{ staffLabel() }}</p>
        <label>Nom<input [(ngModel)]="clinic.nom"></label>
        <div class="row"><label>Adresse<input [(ngModel)]="clinic.adresse"></label><label>Ville<input [(ngModel)]="clinic.ville"></label></div>
        <button (click)="createClinic()" [disabled]="!data.staff()">Créer la clinique</button>
        <app-result [result]="clinicResult()" />
        <div class="list-head"><span>Cliniques existantes</span><button class="ghost small" (click)="data.loadClinics()">Actualiser</button></div>
        <ul class="list">
          @for (c of data.clinics(); track c.id) { <li><b>#{{ c.id }}</b> {{ c.nom }} <span class="muted">{{ c.ville }}</span></li> }
          @empty { <li class="muted">Clique sur Actualiser.</li> }
        </ul>
      </div>

      <div class="card">
        <h2><span class="step">2</span> Vétérinaire</h2>
        <p class="muted">POST /api/vets — <b>userId</b> = id du compte VET dans user_db
          @if (data.vet(); as v) { (ici <b>{{ v.userId }}</b>) }</p>
        <div class="row">
          <label>userId<input type="number" [(ngModel)]="vet.userId"></label>
          <label>clinicId<input type="number" [(ngModel)]="vet.clinicId"></label>
        </div>
        <div class="row"><label>Nom<input [(ngModel)]="vet.nom"></label><label>Spécialité<input [(ngModel)]="vet.specialite"></label></div>
        <button (click)="createVet()" [disabled]="!data.staff()">Créer le vétérinaire</button>
        <app-result [result]="vetResult()" />
        <div class="list-head"><span>Vétérinaires</span><button class="ghost small" (click)="data.loadVets()">Actualiser</button></div>
        <ul class="list">
          @for (v of data.vets(); track v.id) {
            <li><b>#{{ v.id }}</b> {{ v.nom }} <span class="muted">userId {{ v.userId }} · {{ v.specialite }}</span></li>
          } @empty { <li class="muted">Clique sur Actualiser.</li> }
        </ul>
      </div>

      <div class="card">
        <h2><span class="step">3</span> Créneaux</h2>
        <p class="muted">POST /api/slots — crée plusieurs créneaux LIBRE (un par test de rendez-vous).</p>
        <div class="row">
          <label>vetId<input type="number" [(ngModel)]="slot.vetId"></label>
          <label>Date<input type="date" [(ngModel)]="slot.date"></label>
          <label>Nombre<input type="number" min="1" max="10" [(ngModel)]="slot.count"></label>
        </div>
        <button (click)="createSlots()" [disabled]="!data.staff()">Créer {{ slot.count }} créneau(x) de 30 min</button>
        <app-result [result]="slotResult()" />
        <div class="list-head"><span>Créneaux du vétérinaire {{ slot.vetId }}</span><button class="ghost small" (click)="data.loadSlots(slot.vetId)">Actualiser</button></div>
        <ul class="list">
          @for (s of data.slots(); track s.id) {
            <li><b>#{{ s.id }}</b> {{ s.debut.replace('T', ' ') }} <span class="tag" [class.free]="s.statut === 'LIBRE'">{{ s.statut }}</span></li>
          } @empty { <li class="muted">Clique sur Actualiser.</li> }
        </ul>
      </div>

      <div class="card">
        <h2><span class="step">4</span> Animal</h2>
        <p class="muted">POST /api/animals — compte {{ data.owner()?.label ?? 'OWNER (non connecté)' }}</p>
        <div class="row">
          <label>Nom<input [(ngModel)]="animal.nom"></label>
          <label>Espèce<select [(ngModel)]="animal.espece"><option>CHIEN</option><option>CHAT</option></select></label>
        </div>
        <div class="row"><label>Race<input [(ngModel)]="animal.race"></label><label>Naissance<input type="date" [(ngModel)]="animal.dateNaissance"></label></div>
        <button (click)="createAnimal()" [disabled]="!data.owner()">Créer l'animal</button>
        <app-result [result]="animalResult()" />
        <div class="list-head"><span>Mes animaux</span><button class="ghost small" (click)="data.loadAnimals()">Actualiser</button></div>
        <ul class="list">
          @for (a of data.animals(); track a.id) { <li><b>#{{ a.id }}</b> {{ a.nom }} <span class="muted">{{ a.espece }} · ownerId {{ a.ownerId }}</span></li> }
          @empty { <li class="muted">Clique sur Actualiser.</li> }
        </ul>
      </div>
    </div>
  `,
})
export class DataPage {
  private api = inject(ApiService);
  private session = inject(SessionService);
  readonly data = inject(DataService);

  clinic = { nom: 'Clinique VetRDV', adresse: '1 rue du Parc', ville: 'Tunis' };
  vet = { userId: this.data.vet()?.userId ?? 2, clinicId: 1, nom: 'Dr Test', specialite: 'Médecine générale' };
  slot = { vetId: 1, date: '2027-01-10', count: 4 };
  animal = { nom: 'Rex', espece: 'CHIEN', race: 'Berger', dateNaissance: '2022-05-01' };

  readonly clinicResult = signal<CallResult | null>(null);
  readonly vetResult = signal<CallResult | null>(null);
  readonly slotResult = signal<CallResult | null>(null);
  readonly animalResult = signal<CallResult | null>(null);

  staffLabel() { return this.data.staff()?.label ?? 'ADMIN ou VET (non connecté)'; }

  async createClinic() {
    const r = await this.api.call({ label: 'Créer clinique', method: 'POST', path: '/api/clinics', auth: this.data.staff()!, body: this.clinic, expected: [200, 201] });
    this.clinicResult.set(r);
    if (r.ok) { this.vet.clinicId = r.body.id; this.data.loadClinics(); }
  }

  async createVet() {
    const r = await this.api.call({ label: 'Créer vétérinaire', method: 'POST', path: '/api/vets', auth: this.data.staff()!, body: this.vet, expected: [200, 201] });
    this.vetResult.set(r);
    if (r.ok) { this.slot.vetId = r.body.id; this.data.loadVets(); }
  }

  async createSlots() {
    let last: CallResult | null = null;
    const created: number[] = [];
    for (let i = 0; i < this.slot.count; i++) {
      const h = 9 + Math.floor(i / 2), m = (i % 2) * 30;
      const debut = `${this.slot.date}T${pad(h)}:${pad(m)}:00`;
      const fin = `${this.slot.date}T${pad(m === 30 ? h + 1 : h)}:${pad(m === 30 ? 0 : 30)}:00`;
      last = await this.api.call({ label: 'Créer créneau ' + debut, method: 'POST', path: '/api/slots', auth: this.data.staff()!,
        body: { debut, fin, statut: 'LIBRE', vetId: this.slot.vetId }, expected: [200, 201] });
      if (!last.ok) break;
      created.push(last.body.id);
    }
    this.slotResult.set(last && last.ok ? { ...last, body: { créneaux_créés: created } } : last);
    this.data.loadSlots(this.slot.vetId);
  }

  async createAnimal() {
    const owner = this.data.owner()!;
    const r = await this.api.call({ label: 'Créer animal', method: 'POST', path: '/api/animals', auth: owner,
      body: { ...this.animal, ownerId: owner.userId }, expected: [200, 201] });
    this.animalResult.set(r);
    if (r.ok) this.data.loadAnimals();
  }
}

function pad(n: number) { return String(n).padStart(2, '0'); }
