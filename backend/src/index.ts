import { proposePlan } from './anthropic';
import { proposePlanWorkersAi, type AiBinding } from './workersai';
import { consume, type KV } from './limits';
import { sanitizePlan } from './plan';

export interface Env {
  LIMITS: KV;
  AI?: AiBinding;
  ANTHROPIC_API_KEY?: string;
  PROVIDER?: string;          // "workers-ai" (default, free tier) or "anthropic"
  MODEL?: string;
  DAILY_PER_INSTALL?: string;
  DAILY_PER_IP?: string;
  DAILY_GLOBAL?: string;
  INTEGRITY_MODE?: string;
  DEBUG_ERRORS?: string;       // "true" only while debugging: puts the error text in the response
}

const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i;
const LOCALE = /^[a-z]{2,3}(-[A-Za-z0-9]{2,8})?$/;
const DATE = /^\d{4}-\d{2}-\d{2}$/;
const MAX_BODY = 6_000;
const MAX_MESSAGE = 1_500;

const json = (status: number, body: unknown) =>
  new Response(JSON.stringify(body), { status, headers: { 'content-type': 'application/json; charset=utf-8', 'cache-control': 'no-store' } });

const num = (v: string | undefined, d: number) => { const n = parseInt(v ?? '', 10); return Number.isFinite(n) && n > 0 ? n : d; };

export default {
  async fetch(req: Request, env: Env): Promise<Response> {
    const url = new URL(req.url);
    if (url.pathname === '/health') return json(200, { ok: true });
    if (url.pathname !== '/v1/plan') return json(404, { error: 'not_found' });
    if (req.method !== 'POST') return json(405, { error: 'method_not_allowed' });

    // Fake-client protection. "enforce" is reserved for Play Integrity verification, which is not implemented yet,
    // so enabling it rejects everything instead of pretending to be secure.
    if ((env.INTEGRITY_MODE ?? 'off') === 'enforce') return json(501, { error: 'integrity_not_implemented' });

    const raw = await req.text();
    if (raw.length > MAX_BODY) return json(413, { error: 'too_large' });
    let body: Record<string, unknown>;
    try { body = JSON.parse(raw); } catch { return json(400, { error: 'bad_json' }); }

    const installId = String(body.installId ?? '');
    const locale = String(body.locale ?? '');
    const today = String(body.today ?? '');
    const timezone = String(body.timezone ?? 'UTC').slice(0, 60);
    const message = typeof body.message === 'string' ? body.message.trim() : '';
    if (!UUID.test(installId) || !LOCALE.test(locale) || !DATE.test(today)) return json(400, { error: 'bad_request' });
    if (!message || message.length > MAX_MESSAGE) return json(400, { error: 'bad_message' });
    const serverDay = new Date().toISOString().slice(0, 10);
    if (Math.abs(Date.parse(today) - Date.parse(serverDay)) > 2 * 86_400_000) return json(400, { error: 'bad_date' });

    const ip = req.headers.get('cf-connecting-ip') ?? 'unknown';
    const verdict = await consume(env.LIMITS, installId, ip, {
      perInstall: num(env.DAILY_PER_INSTALL, 10), perIp: num(env.DAILY_PER_IP, 30), global: num(env.DAILY_GLOBAL, 2000),
    });
    if (!verdict.ok) return json(429, { error: 'rate_limited', reason: verdict.reason });

    try {
      const provider = env.PROVIDER ?? 'workers-ai';
      let raw: unknown;
      if (provider === 'anthropic') {
        if (!env.ANTHROPIC_API_KEY) return json(503, { error: 'not_configured' });
        raw = await proposePlan({ apiKey: env.ANTHROPIC_API_KEY, model: env.MODEL ?? 'claude-haiku-5-5', locale, today, timezone, message });
      } else {
        if (!env.AI) return json(503, { error: 'not_configured' });
        const args = { ai: env.AI, model: env.MODEL ?? '@cf/openai/gpt-oss-120b', locale, today, timezone, message };
        try {
          raw = await proposePlanWorkersAi(args);
        } catch (e) {
          if (!String((e as Error)?.message).startsWith('model_no_json')) throw e;
          raw = await proposePlanWorkersAi(args);          // open models sometimes answer without JSON: one retry
        }
      }
      const plan = sanitizePlan(raw, today);
      if (!plan.goals.length && !plan.habits.length && !plan.tasks.length) return json(502, { error: 'empty_plan' });
      return json(200, { plan });
    } catch (e) {
      // details stay out of the response unless DEBUG_ERRORS is on
      const detail = env.DEBUG_ERRORS === 'true' ? String((e as Error)?.message ?? e).slice(0, 900) : undefined;
      return json(502, { error: 'model_unavailable', detail });
    }
  },
};
