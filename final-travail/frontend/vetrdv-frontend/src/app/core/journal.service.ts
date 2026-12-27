import { Injectable, signal } from '@angular/core';

export interface JournalEntry {
  id: number;
  time: Date;
  label: string;
  method: string;
  url: string;
  status: number;
  ms: number;
  account: string;
  requestBody?: unknown;
  responseBody?: unknown;
  expected?: number[];
}

/** Journal de toutes les requetes envoyees (affiche a droite de l'ecran). */
@Injectable({ providedIn: 'root' })
export class JournalService {
  private seq = 0;
  readonly entries = signal<JournalEntry[]>([]);

  add(entry: Omit<JournalEntry, 'id' | 'time'>): JournalEntry {
    const full: JournalEntry = { ...entry, id: ++this.seq, time: new Date() };
    this.entries.update((list) => [full, ...list].slice(0, 150));
    return full;
  }

  clear() {
    this.entries.set([]);
  }
}
