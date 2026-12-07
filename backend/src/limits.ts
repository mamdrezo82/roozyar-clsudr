// Per-day counters in KV. KV is eventually consistent, so this is a safety net against abuse and runaway cost,
// not an exact meter. Real protection against fake clients is Play Integrity (see README).

export interface KV { get(key: string): Promise<string | null>; put(key: string, value: string, opts?: { expirationTtl?: number }): Promise<void> }

export interface Quota { perInstall: number; perIp: number; global: number }

const day = (now: Date) => now.toISOString().slice(0, 10);

async function count(kv: KV, key: string): Promise<number> {
  const v = await kv.get(key);
  const n = v ? parseInt(v, 10) : 0;
  return Number.isFinite(n) ? n : 0;
}

export type Verdict = { ok: true } | { ok: false; reason: 'install' | 'ip' | 'global' };

/** Checks all three limits and, if allowed, counts this request. */
export async function consume(kv: KV, installId: string, ip: string, quota: Quota, now = new Date()): Promise<Verdict> {
  const d = day(now);
  const keys = { install: `rl:${d}:i:${installId}`, ip: `rl:${d}:p:${ip}`, global: `rl:${d}:g` };
  const [i, p, g] = await Promise.all([count(kv, keys.install), count(kv, keys.ip), count(kv, keys.global)]);
  if (g >= quota.global) return { ok: false, reason: 'global' };
  if (i >= quota.perInstall) return { ok: false, reason: 'install' };
  if (p >= quota.perIp) return { ok: false, reason: 'ip' };
  const ttl = { expirationTtl: 2 * 86400 };
  await Promise.all([
    kv.put(keys.install, String(i + 1), ttl), kv.put(keys.ip, String(p + 1), ttl), kv.put(keys.global, String(g + 1), ttl),
  ]);
  return { ok: true };
}
