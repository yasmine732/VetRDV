import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DatePipe } from '@angular/common';
import { ApiService, CallResult } from '../core/api.service';
import { DataService, Notification } from '../core/data.service';
import { CONFIG } from '../core/config';
import { ResultBox } from '../core/ui';

@Component({
  selector: 'app-async',
  imports: [FormsModule, DatePipe, ResultBox],
  template: `
    <h1>Communication asynchrone</h1>
    <p class="lead">Appointment et Emergency <b>publient un message</b> dans RabbitMQ puis répondent tout de suite.
      Notification Service consomme la file et enregistre la notification, sans appel REST direct.</p>

    <div class="flow card">
      <div class="node me">Appointment / Emergency</div><div class="arrow">→</div>
      <div class="node gw">RabbitMQ<small>exchange vetrdv.events</small></div><div class="arrow">→</div>
      <div class="node">files<small>notification.appointment · notification.emergency</small></div><div class="arrow">→</div>
      <div class="node">Notification<small>&#64;RabbitListener → MongoDB</small></div>
    </div>

    @if (!data.owner() || !data.vet()) {
      <p class="warn">Il faut un compte OWNER et un compte VET connectés (page Comptes & tokens).</p>
    }

    <div class="grid2">
      <div>
        <div class="card">
          <div class="list-head"><h2>Rendez-vous (OWNER)</h2><button class="ghost small" (click)="data.loadAppointments()">Actualiser</button></div>
          <p class="muted">Seules la <b>confirmation</b> (VET) et l'<b>annulation</b> envoient un message (la création n'en envoie pas).</p>
          <table>
            <thead><tr><th>#</th><th>Animal</th><th>Créneau</th><th>Statut</th><th></th></tr></thead>
            <tbody>
              @for (a of data.appointments(); track a.id) {
                <tr>
                  <td>{{ a.id }}</td><td>{{ a.animalId }}</td><td>{{ a.slotId }}</td>
                  <td><span class="tag" [class]="'tag st-' + a.statut">{{ a.statut }}</span></td>
                  <td class="actions">
                    @if (a.statut === 'PENDING') { <button class="small" (click)="confirm(a.id)" [disabled]="!data.vet()">Confirmer (VET)</button> }
                    @if (a.statut === 'PENDING' || a.statut === 'CONFIRMED') { <button class="small ghost" (click)="cancel(a.id)">Annuler (OWNER)</button> }
                  </td>
                </tr>
              } @empty { <tr><td colspan="5" class="muted">Aucun rendez-vous : crée-en un dans « Comm. synchrone ».</td></tr> }
            </tbody>
          </table>
          <app-result [result]="apptResult()" />
        </div>

        <div class="card">
          <div class="list-head"><h2>Urgences</h2><button class="ghost small" (click)="data.loadEmergencies()">Actualiser</button></div>
          <div class="row">
            <label>Animal<select [(ngModel)]="emAnimal">
              @for (a of data.animals(); track a.id) { <option [ngValue]="a.id">#{{ a.id }} {{ a.nom }}</option> }
            </select></label>
            <label>Description<input [(ngModel)]="emDescription"></label>
          </div>
          <button (click)="declare()" [disabled]="!data.owner()">Déclarer l'urgence (OWNER) → message DECLARED</button>
          <table>
            <thead><tr><th>#</th><th>Priorité</th><th>Statut</th><th>Actions VET</th></tr></thead>
            <tbody>
              @for (e of data.emergencies(); track e.id) {
                <tr>
                  <td>{{ e.id }}</td><td>{{ e.priority }}</td>
                  <td><span class="tag">{{ e.status }}</span></td>
                  <td class="actions">
                    @if (e.status === 'PENDING') { <button class="small" (click)="assign(e.id)" [disabled]="!myVetId()">Assigner</button> }
                    @if (e.status === 'ASSIGNED') { <button class="small" (click)="status(e.id, 'IN_PROGRESS')">En cours</button> }
                    @if (e.status === 'IN_PROGRESS') { <button class="small" (click)="status(e.id, 'RESOLVED')">Résoudre</button> }
                  </td>
                </tr>
              } @empty { <tr><td colspan="4" class="muted">Aucune urgence.</td></tr> }
            </tbody>
          </table>
          @if (data.vet() && !myVetId()) { <p class="warn">Aucun vétérinaire n'a userId = {{ data.vet()!.userId }} : crée-le dans « Préparer les données ».</p> }
          <app-result [result]="emResult()" />
        </div>
      </div>

      <div>
        <div class="card live">
          <div class="list-head">
            <h2>Notifications de l'owner <span class="pulse" [class.on]="polling()"></span></h2>
            <label class="inline"><input type="checkbox" [ngModel]="polling()" (ngModelChange)="polling.set($event)"> actualiser toutes les 3 s</label>
          </div>
          @if (lastAction(); as la) {
            <p class="muted">Dernière action : {{ la.label }} à {{ la.time | date: 'HH:mm:ss' }}</p>
          }
          <ul class="notifs">
            @for (n of notifications(); track n.id) {
              <li [class.fresh]="fresh().has(n.id)">
                <div><span class="tag">{{ n.typeNotif }}</span> {{ n.contenu }}</div>
                <small class="muted">{{ n.createdAt | date: 'HH:mm:ss' }} · {{ n.canal }}
                  @if (arrival()[n.id]; as d) { · arrivée {{ d }} après l'action }</small>
              </li>
            } @empty { <li class="muted">Aucune notification pour l'instant.</li> }
          </ul>
        </div>

        <div class="card tip">
          <h3>Le test qui prouve l'asynchrone (file d'attente)</h3>
          <ol>
            <li>Ouvre RabbitMQ : <a [href]="rabbitUrl" target="_blank">{{ rabbitUrl }}</a> (guest / guest) → Queues : <code>notification.appointment</code> a 1 consumer.</li>
            <li>Arrête <b>Notification 8086</b> (ferme sa fenêtre, ou <code>docker compose stop notification-service</code>).</li>
            <li>Annule un rendez-vous ici : la réponse est quand même <b>200</b>.</li>
            <li>Dans RabbitMQ, la file affiche <b>Ready = 1</b> : le message attend.</li>
            <li>Relance Notification : Ready repasse à 0 et la notification « ANNULATION » apparaît à droite.</li>
          </ol>
        </div>
      </div>
    </div>
  `,
})
export class AsyncPage implements OnInit {
  private api = inject(ApiService);
  readonly data = inject(DataService);
  readonly rabbitUrl = CONFIG.links.rabbitmq;

  emAnimal: number | null = null;
  emDescription = 'Chien blessé à la patte';
  readonly apptResult = signal<CallResult | null>(null);
  readonly emResult = signal<CallResult | null>(null);
  readonly notifications = signal<Notification[]>([]);
  readonly fresh = signal<Set<string>>(new Set());
  readonly arrival = signal<Record<string, string>>({});
  readonly lastAction = signal<{ label: string; time: Date } | null>(null);
  readonly polling = signal(true);
  readonly myVetId = computed(() => this.data.vets().find((v) => v.userId === this.data.vet()?.userId)?.id ?? null);
  private known = new Set<string>();
  private first = true;

  constructor() {
    const timer = setInterval(() => { if (this.polling()) this.loadNotifications(true); }, 3000);
    inject(DestroyRef).onDestroy(() => clearInterval(timer));
  }

  async ngOnInit() {
    await Promise.all([this.data.loadAppointments(), this.data.loadEmergencies(), this.data.loadAnimals(), this.data.loadVets()]);
    this.emAnimal = this.data.animals()[0]?.id ?? null;
    this.loadNotifications(false);
  }

  async loadNotifications(silent: boolean) {
    const owner = this.data.owner(); if (!owner) return;
    const r = await this.api.call({ label: 'Mes notifications', method: 'GET', path: '/api/notifications', auth: owner, silent });
    if (!r.ok || !Array.isArray(r.body)) return;
    const list = [...(r.body as Notification[])].sort((a, b) => (b.createdAt ?? '').localeCompare(a.createdAt ?? ''));
    const newOnes = list.filter((n) => !this.known.has(n.id)).map((n) => n.id);
    list.forEach((n) => this.known.add(n.id));
    if (!this.first && newOnes.length) {
      this.fresh.set(new Set(newOnes));
      const la = this.lastAction();
      if (la) {
        const s = ((Date.now() - la.time.getTime()) / 1000).toFixed(1) + ' s';
        this.arrival.update((m) => ({ ...m, ...Object.fromEntries(newOnes.map((id) => [id, s])) }));
      }
    }
    this.first = false;
    this.notifications.set(list);
  }

  async confirm(id: number) {
    this.mark('confirmation du RDV ' + id);
    this.apptResult.set(await this.api.call({ label: 'Async : confirmer RDV ' + id, method: 'PUT', path: `/api/appointments/${id}/status`,
      auth: this.data.vet()!, body: { statut: 'CONFIRMED' }, expected: 200 }));
    this.data.loadAppointments();
  }

  async cancel(id: number) {
    this.mark('annulation du RDV ' + id);
    this.apptResult.set(await this.api.call({ label: 'Async : annuler RDV ' + id, method: 'PUT', path: `/api/appointments/${id}/cancel`,
      auth: this.data.owner()!, expected: 200 }));
    this.data.loadAppointments();
  }

  async declare() {
    const owner = this.data.owner()!;
    this.mark('déclaration d\'urgence');
    this.emResult.set(await this.api.call({ label: 'Async : déclarer urgence', method: 'POST', path: '/api/emergencies', auth: owner,
      body: { ownerId: owner.userId, animalId: this.emAnimal, description: this.emDescription, symptoms: 'Saignement', location: 'Tunis' }, expected: [200, 201] }));
    this.data.loadEmergencies();
  }

  async assign(id: number) {
    this.mark('assignation de l\'urgence ' + id);
    this.emResult.set(await this.api.call({ label: 'Async : assigner urgence ' + id, method: 'PUT', path: `/api/emergencies/${id}/assign`,
      auth: this.data.vet()!, body: { vetId: this.myVetId() }, expected: 200 }));
    this.data.loadEmergencies();
  }

  async status(id: number, status: string) {
    this.mark('urgence ' + id + ' → ' + status);
    this.emResult.set(await this.api.call({ label: 'Async : urgence ' + id + ' → ' + status, method: 'PUT', path: `/api/emergencies/${id}/status`,
      auth: this.data.vet()!, body: { status }, expected: 200 }));
    this.data.loadEmergencies();
  }

  private mark(label: string) { this.lastAction.set({ label, time: new Date() }); }
}
