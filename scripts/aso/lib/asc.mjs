// App Store Connect API client: ES256 token, paged GET, POST, retry on 429 and 5xx.
// Needs only Node's built-in crypto and fetch. The key comes from the environment and is never printed.
import { createPrivateKey, sign } from 'node:crypto';

const BASE = 'https://api.appstoreconnect.apple.com';

const b64url = (input) => Buffer.from(input).toString('base64url');

/** Builds a JWT for the App Store Connect API (ES256, 15 minutes). */
export function makeToken({ keyId, issuerId, keyContent, base64 = true, now = Date.now() }) {
  const pem = base64 ? Buffer.from(keyContent, 'base64').toString('utf8') : keyContent;
  const key = createPrivateKey(pem);
  const iat = Math.floor(now / 1000);
  const header = b64url(JSON.stringify({ alg: 'ES256', kid: keyId, typ: 'JWT' }));
  const payload = b64url(JSON.stringify({ iss: issuerId, iat, exp: iat + 15 * 60, aud: 'appstoreconnect-v1' }));
  const signature = sign('sha256', Buffer.from(`${header}.${payload}`), { key, dsaEncoding: 'ieee-p1363' });
  return `${header}.${payload}.${b64url(signature)}`;
}

export class AscError extends Error {
  constructor(status, method, path, detail) {
    super(`ASC ${method} ${path} -> ${status}${detail ? `: ${detail}` : ''}`);
    this.status = status;
  }
}

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));

export class AscClient {
  /** `tokenFn` returns a fresh token; `fetchFn` is injectable for tests. */
  constructor({ tokenFn, fetchFn = fetch, retries = 3, backoffMs = 2000 }) {
    this.tokenFn = tokenFn;
    this.fetchFn = fetchFn;
    this.retries = retries;
    this.backoffMs = backoffMs;
    this.token = null;
    this.tokenAt = 0;
  }

  currentToken() {
    // A token lives 15 minutes; renew after 10.
    if (!this.token || Date.now() - this.tokenAt > 10 * 60 * 1000) {
      this.token = this.tokenFn();
      this.tokenAt = Date.now();
    }
    return this.token;
  }

  async request(method, pathOrUrl, body) {
    const url = pathOrUrl.startsWith('http') ? pathOrUrl : `${BASE}${pathOrUrl}`;
    for (let attempt = 0; ; attempt++) {
      const res = await this.fetchFn(url, {
        method,
        headers: {
          Authorization: `Bearer ${this.currentToken()}`,
          ...(body ? { 'Content-Type': 'application/json' } : {}),
        },
        body: body ? JSON.stringify(body) : undefined,
      });
      if ((res.status === 429 || res.status >= 500) && attempt < this.retries) {
        await sleep(this.backoffMs * (attempt + 1));
        continue;
      }
      if (!res.ok) {
        let detail = '';
        try {
          const err = await res.json();
          detail = (err.errors ?? []).map((e) => `${e.code}: ${e.detail ?? e.title}`).join('; ');
        } catch {
          // no JSON body
        }
        throw new AscError(res.status, method, pathOrUrl.replace(BASE, ''), detail);
      }
      return res.status === 204 ? null : res.json();
    }
  }

  get(path) {
    return this.request('GET', path);
  }

  post(path, body) {
    return this.request('POST', path, body);
  }

  /** All `data` entries of a paged list, following `links.next`. */
  async list(path) {
    const out = [];
    let next = path;
    while (next) {
      const page = await this.get(next);
      out.push(...(page.data ?? []));
      next = page.links?.next ?? null;
    }
    return out;
  }
}

/** Reads the key from APPLE_API_* environment variables. Throws a plain message when one is missing. */
export function tokenFnFromEnv(env = process.env) {
  const keyId = env.APPLE_API_KEY_ID;
  const issuerId = env.APPLE_API_ISSUER_ID;
  const keyContent = env.APPLE_API_KEY_CONTENT;
  if (!keyId || !issuerId || !keyContent) {
    throw new Error('APPLE_API_KEY_ID, APPLE_API_ISSUER_ID and APPLE_API_KEY_CONTENT must all be set');
  }
  return () => makeToken({ keyId, issuerId, keyContent });
}
