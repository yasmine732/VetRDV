import { Injectable, computed, signal } from '@angular/core';
import { decodeJwt, roleFromPayload } from './jwt';

export type Provider = 'vetrdv' | 'keycloak';

export interface Account {
  key: string;
  label: string;
  email: string;
  role: string;
  userId: number | null;
  token: string;
  provider: Provider;
}

const STORAGE_KEY = 'vetrdv.accounts';

/** Comptes connectes (plusieurs tokens a la fois : OWNER, VET, ADMIN, Keycloak...). */
@Injectable({ providedIn: 'root' })
export class SessionService {
  readonly accounts = signal<Account[]>(this.load());
  readonly activeKey = signal<string | null>(this.accounts()[0]?.key ?? null);
  readonly active = computed(() => this.accounts().find((a) => a.key === this.activeKey()) ?? null);

  addFromToken(token: string, provider: Provider, email?: string, userId?: number | null): Account {
    const payload = decodeJwt(token)?.payload ?? {};
    const role = roleFromPayload(payload);
    const id = userId ?? (payload['userId'] != null ? Number(payload['userId']) : null);
    const mail = email ?? payload['email'] ?? payload['sub'] ?? payload['preferred_username'] ?? 'inconnu';
    const account: Account = {
      key: `${provider}:${mail}`,
      label: `${role} - ${mail}${provider === 'keycloak' ? ' (Keycloak)' : ''}`,
      email: mail,
      role,
      userId: id,
      token,
      provider,
    };
    this.accounts.update((list) => [account, ...list.filter((a) => a.key !== account.key)]);
    this.activeKey.set(account.key);
    this.save();
    return account;
  }

  activate(key: string) {
    this.activeKey.set(key);
  }

  remove(key: string) {
    this.accounts.update((list) => list.filter((a) => a.key !== key));
    if (this.activeKey() === key) this.activeKey.set(this.accounts()[0]?.key ?? null);
    this.save();
  }

  /** Premier compte ayant ce role (pour les tests qui demandent un OWNER, un VET...). */
  byRole(role: string, provider?: Provider): Account | null {
    return this.accounts().find((a) => a.role === role && (!provider || a.provider === provider)) ?? null;
  }

  private load(): Account[] {
    try {
      return JSON.parse(localStorage.getItem(STORAGE_KEY) ?? '[]');
    } catch {
      return [];
    }
  }

  private save() {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(this.accounts()));
    } catch {
      /* stockage indisponible : les comptes restent en memoire */
    }
  }
}
