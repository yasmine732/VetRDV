import { Injectable, inject, signal } from '@angular/core';
import { ApiService } from './api.service';
import { Account, SessionService } from './session.service';

export interface Animal { id: number; nom: string; espece: string; race?: string; ownerId: number }
export interface Vet { id: number; userId: number; nom: string; specialite: string; clinicId?: number }
export interface Slot { id: number; debut: string; fin: string; statut: string }
export interface Clinic { id: number; nom: string; ville?: string }
export interface Appointment { id: number; ownerId: number; animalId: number; vetId: number; slotId: number; motif: string; statut: string }
export interface Emergency { id: number; ownerId: number; animalId: number; vetId?: number; description: string; priority: string; status: string }
export interface Notification { id: string; userId: number; typeNotif: string; canal: string; contenu: string; statut: string; createdAt: string }

/** Listes partagees entre les pages (animaux, veterinaires, creneaux...). */
@Injectable({ providedIn: 'root' })
export class DataService {
  private api = inject(ApiService);
  private session = inject(SessionService);

  readonly animals = signal<Animal[]>([]);
  readonly vets = signal<Vet[]>([]);
  readonly clinics = signal<Clinic[]>([]);
  readonly slots = signal<Slot[]>([]);
  readonly appointments = signal<Appointment[]>([]);
  readonly emergencies = signal<Emergency[]>([]);

  owner(): Account | null { return this.session.byRole('OWNER', 'vetrdv') ?? this.session.byRole('OWNER'); }
  vet(): Account | null { return this.session.byRole('VET', 'vetrdv') ?? this.session.byRole('VET'); }
  admin(): Account | null { return this.session.byRole('ADMIN', 'vetrdv') ?? this.session.byRole('ADMIN'); }
  staff(): Account | null { return this.admin() ?? this.vet(); }

  async loadAnimals() {
    const a = this.owner(); if (!a) return;
    const r = await this.api.call({ label: 'Mes animaux', method: 'GET', path: '/api/animals', auth: a });
    if (r.ok && Array.isArray(r.body)) this.animals.set(r.body);
  }
  async loadVets() {
    const a = this.session.active() ?? this.staff(); if (!a) return;
    const r = await this.api.call({ label: 'Vétérinaires', method: 'GET', path: '/api/vets', auth: a });
    if (r.ok && Array.isArray(r.body)) this.vets.set(r.body);
  }
  async loadClinics() {
    const a = this.session.active() ?? this.staff(); if (!a) return;
    const r = await this.api.call({ label: 'Cliniques', method: 'GET', path: '/api/clinics', auth: a });
    if (r.ok && Array.isArray(r.body)) this.clinics.set(r.body);
  }
  async loadSlots(vetId: number | null) {
    if (!vetId) { this.slots.set([]); return; }
    const a = this.session.active() ?? this.staff(); if (!a) return;
    const r = await this.api.call({ label: 'Créneaux du vétérinaire ' + vetId, method: 'GET', path: '/api/slots/vet/' + vetId, auth: a });
    if (r.ok && Array.isArray(r.body)) this.slots.set(r.body);
  }
  async loadAppointments() {
    const a = this.owner(); if (!a) return;
    const r = await this.api.call({ label: 'Mes rendez-vous', method: 'GET', path: '/api/appointments', auth: a });
    if (r.ok && Array.isArray(r.body)) this.appointments.set(r.body);
  }
  async loadEmergencies() {
    const a = this.owner(); if (!a) return;
    const r = await this.api.call({ label: 'Mes urgences', method: 'GET', path: '/api/emergencies?ownerId=' + a.userId, auth: a });
    if (r.ok && Array.isArray(r.body)) this.emergencies.set(r.body);
  }
}
