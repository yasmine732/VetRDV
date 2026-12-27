import { Component, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { DatePipe, JsonPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { SessionService } from './core/session.service';
import { JournalService, JournalEntry } from './core/journal.service';
import { StatusBadge } from './core/ui';
import { CONFIG } from './core/config';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, FormsModule, DatePipe, JsonPipe, StatusBadge],
  templateUrl: './app.html',
})
export class App {
  readonly session = inject(SessionService);
  readonly journal = inject(JournalService);
  readonly gateway = CONFIG.gatewayUrl;
  readonly journalOpen = signal(true);
  readonly expanded = signal<number | null>(null);

  readonly nav = [
    { path: '/comptes', label: 'Comptes & tokens', hint: 'Login, inscription, Keycloak' },
    { path: '/donnees', label: 'Préparer les données', hint: 'Clinique, vétérinaire, créneaux, animal' },
    { path: '/synchrone', label: 'Comm. synchrone', hint: 'OpenFeign + Eureka + Resilience4j' },
    { path: '/asynchrone', label: 'Comm. asynchrone', hint: 'RabbitMQ → Notification' },
    { path: '/securite', label: 'Sécurité', hint: 'JWT, rôles, Keycloak' },
    { path: '/supervision', label: 'Supervision', hint: 'Eureka, Swagger, RabbitMQ, santé' },
  ];

  toggle(e: JournalEntry) {
    this.expanded.set(this.expanded() === e.id ? null : e.id);
  }
  verdict(e: JournalEntry): 'ok' | 'ko' | null {
    if (!e.expected) return null;
    return e.expected.includes(e.status) ? 'ok' : 'ko';
  }
}
