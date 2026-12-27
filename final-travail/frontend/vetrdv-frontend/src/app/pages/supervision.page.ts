import { Component, inject, signal } from '@angular/core';
import { ApiService, CallResult } from '../core/api.service';
import { CONFIG } from '../core/config';
import { ResultBox } from '../core/ui';

@Component({
  selector: 'app-supervision',
  imports: [ResultBox],
  template: `
    <h1>Supervision</h1>
    <p class="lead">Les outils à garder ouverts pendant la démo.</p>
    <div class="links">
      @for (l of links; track l.url) {
        <a class="card link" [href]="l.url" target="_blank">
          <strong>{{ l.name }}</strong><span class="muted">{{ l.what }}</span><code>{{ l.url }}</code>
        </a>
      }
    </div>
    <div class="card">
      <h2>Santé de la Gateway</h2>
      <p class="muted">GET /actuator/health (route publique) : état de la Gateway et de ses dépendances.</p>
      <button (click)="health()">Vérifier</button>
      <app-result [result]="result()" />
    </div>
  `,
})
export class SupervisionPage {
  private api = inject(ApiService);
  readonly result = signal<CallResult | null>(null);
  readonly links = [
    { name: 'Eureka', what: 'Services enregistrés (tous doivent être UP)', url: CONFIG.links.eureka },
    { name: 'Swagger (Gateway)', what: 'Documentation de tous les services, bouton Authorize', url: CONFIG.links.swagger },
    { name: 'RabbitMQ', what: 'Files notification.appointment / notification.emergency (guest / guest)', url: CONFIG.links.rabbitmq },
    { name: 'Keycloak', what: 'Realm vetrdv : utilisateurs, rôles, client gateway (admin / admin)', url: CONFIG.links.keycloak },
  ];

  async health() {
    this.result.set(await this.api.call({ label: 'Santé Gateway', method: 'GET', path: '/actuator/health', auth: 'none', expected: 200 }));
  }
}
