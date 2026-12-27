import { HttpClient, HttpErrorResponse, HttpHeaders } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { CONFIG } from './config';
import { JournalService } from './journal.service';
import { Account, SessionService } from './session.service';
import { tamperToken } from './jwt';

export type Auth = 'active' | 'none' | 'tampered' | Account | { token: string; label: string };

export interface CallOptions {
  label: string;
  method: 'GET' | 'POST' | 'PUT' | 'DELETE';
  path: string;
  body?: unknown;
  auth?: Auth;
  expected?: number | number[];
  /** URL complete (ex. Keycloak) au lieu de la Gateway. */
  url?: string;
  form?: Record<string, string>;
  silent?: boolean;
}

export interface CallResult {
  status: number;
  body: any;
  ms: number;
  ok: boolean;
  /** true si le code obtenu est celui attendu. */
  pass?: boolean;
}

/** Tous les appels passent par la Gateway (http://localhost:8090) et sont journalises. */
@Injectable({ providedIn: 'root' })
export class ApiService {
  private http = inject(HttpClient);
  private journal = inject(JournalService);
  private session = inject(SessionService);

  async call(o: CallOptions): Promise<CallResult> {
    const url = o.url ?? CONFIG.gatewayUrl + o.path;
    let headers = new HttpHeaders();
    let accountLabel = 'sans token';
    const auth = o.auth ?? 'active';
    if (auth === 'active' || auth === 'tampered') {
      const a = this.session.active();
      if (a) {
        headers = headers.set('Authorization', 'Bearer ' + (auth === 'tampered' ? tamperToken(a.token) : a.token));
        accountLabel = (auth === 'tampered' ? 'token MODIFIE de ' : '') + a.label;
      }
    } else if (auth !== 'none') {
      headers = headers.set('Authorization', 'Bearer ' + auth.token);
      accountLabel = auth.label;
    }
    let payload: unknown = o.body;
    if (o.form) {
      headers = headers.set('Content-Type', 'application/x-www-form-urlencoded');
      payload = new URLSearchParams(o.form).toString();
    }

    const start = performance.now();
    let status = 0;
    let body: any = null;
    try {
      const res = await firstValueFrom(
        this.http.request(o.method, url, { body: payload, headers, observe: 'response', responseType: 'text' }),
      );
      status = res.status;
      body = parse(res.body);
    } catch (e) {
      const err = e as HttpErrorResponse;
      status = err.status ?? 0;
      body = status === 0
        ? { message: 'Pas de réponse : Gateway arrêtée, mauvaise URL ou CORS (' + url + ')' }
        : parse(err.error);
    }
    const ms = Math.round(performance.now() - start);
    const expected = o.expected == null ? undefined : Array.isArray(o.expected) ? o.expected : [o.expected];
    if (!o.silent) {
      this.journal.add({
        label: o.label, method: o.method, url: url.replace(CONFIG.gatewayUrl, ''), status, ms,
        account: accountLabel, requestBody: o.form ? '(formulaire)' : o.body, responseBody: body, expected,
      });
    }
    return { status, body, ms, ok: status >= 200 && status < 300, pass: expected ? expected.includes(status) : undefined };
  }
}

function parse(text: unknown): any {
  if (typeof text !== 'string' || text === '') return text ?? null;
  try {
    return JSON.parse(text);
  } catch {
    return text;
  }
}
