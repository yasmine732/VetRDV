import { Component, computed, input } from '@angular/core';
import { JsonPipe } from '@angular/common';
import { CallResult } from './api.service';

/** Pastille de code HTTP (vert 2xx, orange 4xx, rouge 5xx / pas de reponse). */
@Component({
  selector: 'app-status',
  template: `<span class="status" [class]="'status s' + family()">{{ code() === 0 ? 'ERR' : code() }}</span>`,
})
export class StatusBadge {
  readonly code = input.required<number>();
  readonly family = computed(() => (this.code() === 0 ? 5 : Math.floor(this.code() / 100)));
}

/** Resultat d'un appel : code, temps, verdict attendu/obtenu et corps de la reponse. */
@Component({
  selector: 'app-result',
  imports: [StatusBadge, JsonPipe],
  template: `
    @if (result(); as r) {
      <div class="result" [class.pass]="r.pass === true" [class.fail]="r.pass === false">
        <div class="result-head">
          <app-status [code]="r.status" />
          <span class="muted">{{ r.ms }} ms</span>
          @if (r.pass === true) { <span class="verdict ok">✔ résultat attendu</span> }
          @if (r.pass === false) { <span class="verdict ko">✘ résultat inattendu</span> }
        </div>
        @if (r.body !== null && r.body !== '') { <pre>{{ r.body | json }}</pre> }
      </div>
    }
  `,
})
export class ResultBox {
  readonly result = input<CallResult | null>(null);
}
