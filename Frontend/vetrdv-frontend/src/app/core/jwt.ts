/** Decodage d'un JWT (sans verification : c'est la Gateway qui verifie la signature). */
export interface DecodedJwt {
  header: Record<string, unknown>;
  payload: Record<string, any>;
}

function b64urlDecode(part: string): string {
  const b64 = part.replace(/-/g, '+').replace(/_/g, '/').padEnd(Math.ceil(part.length / 4) * 4, '=');
  const bytes = Uint8Array.from(atob(b64), (c) => c.charCodeAt(0));
  return new TextDecoder().decode(bytes);
}

export function decodeJwt(token: string): DecodedJwt | null {
  try {
    const [h, p] = token.split('.');
    return { header: JSON.parse(b64urlDecode(h)), payload: JSON.parse(b64urlDecode(p)) };
  } catch {
    return null;
  }
}

/** Modifie un caractere de la signature : le token devient invalide (test 401). */
export function tamperToken(token: string): string {
  const parts = token.split('.');
  if (parts.length !== 3 || parts[2].length < 10) return token + 'x';
  const sig = parts[2];
  const i = Math.floor(sig.length / 2);
  const c = sig[i] === 'A' ? 'B' : 'A';
  parts[2] = sig.slice(0, i) + c + sig.slice(i + 1);
  return parts.join('.');
}

/** Role VetRDV contenu dans un token VetRDV (claim role) ou Keycloak (realm_access.roles). */
export function roleFromPayload(payload: Record<string, any>): string {
  if (typeof payload['role'] === 'string') return payload['role'];
  const roles: string[] = [
    ...(payload['realm_access']?.roles ?? []),
    ...(payload['resource_access']?.gateway?.roles ?? []),
  ].map((r: string) => (r.toUpperCase() === 'USER' ? 'OWNER' : r.toUpperCase()));
  return ['ADMIN', 'VET', 'OWNER'].find((r) => roles.includes(r)) ?? '?';
}

export function expiresIn(payload: Record<string, any>): string {
  if (!payload['exp']) return 'sans expiration';
  const s = Math.round(payload['exp'] - Date.now() / 1000);
  if (s <= 0) return 'expire';
  return s > 3600 ? `${Math.round(s / 3600)} h` : `${Math.round(s / 60)} min`;
}
