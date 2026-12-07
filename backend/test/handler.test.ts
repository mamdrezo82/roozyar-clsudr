import { afterEach, describe, expect, it, vi } from 'vitest';
import worker, { type Env } from '../src/index';

const kv = () => { const m = new Map<string, string>(); return { get: async (k: string) => m.get(k) ?? null, put: async (k: string, v: string) => { m.set(k, v); } }; };
const env = (over: Partial<Env> = {}): Env => ({ LIMITS: kv(), ANTHROPIC_API_KEY: 'k', PROVIDER: 'anthropic', DAILY_PER_INSTALL: '2', ...over });
const today = new Date().toISOString().slice(0, 10);
const ID = '3f0c2a52-8d1e-4b7a-9c1f-0a1b2c3d4e5f';
const post = (body: unknown) => new Request('https://x/v1/plan', { method: 'POST', body: JSON.stringify(body) });
const good = { installId: ID, locale: 'fa', today, message: 'من کنکوری هستم' };

const modelReply = (input: unknown) => vi.fn(async () => new Response(JSON.stringify({ content: [{ type: 'tool_use', name: 'create_plan', input }] }), { status: 200 }));

afterEach(() => vi.unstubAllGlobals());

describe('POST /v1/plan', () => {
  it('rejects bad input without calling the model', async () => {
    const f = vi.fn(); vi.stubGlobal('fetch', f);
    expect((await worker.fetch(post({ ...good, installId: 'nope' }), env())).status).toBe(400);
    expect((await worker.fetch(post({ ...good, message: '' }), env())).status).toBe(400);
    expect((await worker.fetch(post({ ...good, message: 'x'.repeat(1501) }), env())).status).toBe(400);
    expect((await worker.fetch(post({ ...good, today: '2001-01-01' }), env())).status).toBe(400);
    expect(f).not.toHaveBeenCalled();
  });

  it('returns a sanitized plan and never leaks model errors', async () => {
    vi.stubGlobal('fetch', modelReply({ summary: 's', goals: [], habits: [], tasks: [{ title: 'Study', priority: 'IMPORTANT', category: 'STUDY' }] }));
    const ok = await worker.fetch(post(good), env());
    expect(ok.status).toBe(200);
    expect((await ok.json() as any).plan.tasks[0].title).toBe('Study');

    vi.stubGlobal('fetch', vi.fn(async () => new Response('secret details', { status: 500 })));
    const bad = await worker.fetch(post(good), env());
    expect(bad.status).toBe(502);
    expect(await bad.text()).not.toContain('secret');
  });

  it('rate limits per install', async () => {
    vi.stubGlobal('fetch', modelReply({ summary: '', goals: [], habits: [], tasks: [{ title: 'a', priority: 'NORMAL', category: 'NONE' }] }));
    const e = env();
    expect((await worker.fetch(post(good), e)).status).toBe(200);
    expect((await worker.fetch(post(good), e)).status).toBe(200);
    expect((await worker.fetch(post(good), e)).status).toBe(429);
  });

  it('refuses everything when integrity enforcement is requested but not implemented', async () => {
    expect((await worker.fetch(post(good), env({ INTEGRITY_MODE: 'enforce' }))).status).toBe(501);
  });
});

describe('Workers AI provider', () => {
  const plan = { summary: 's', goals: [], habits: [], tasks: [{ title: 'Study', priority: 'NORMAL', category: 'STUDY' }] };
  const ai = (result: unknown) => ({ run: vi.fn(async () => result) });

  it.each([
    ['classic object', { response: plan }],
    ['classic string with prose around it', { response: 'Here you go: ' + JSON.stringify(plan) + ' done' }],
    ['openai-style content', { choices: [{ message: { content: JSON.stringify(plan) } }] }],
    ['openai-style parsed', { choices: [{ message: { parsed: plan } }] }],
  ])('accepts %s', async (_n, result) => {
    const res = await worker.fetch(post(good), env({ PROVIDER: 'workers-ai', AI: ai(result) }));
    expect(res.status).toBe(200);
    expect((await res.json() as any).plan.tasks[0].title).toBe('Study');
  });

  it('retries once when the first answer has no JSON', async () => {
    const run = vi.fn().mockResolvedValueOnce({ response: 'no json here' }).mockResolvedValueOnce({ response: plan });
    const res = await worker.fetch(post(good), env({ PROVIDER: 'workers-ai', AI: { run } }));
    expect(res.status).toBe(200);
    expect(run).toHaveBeenCalledTimes(2);
  });

  it('returns 502 on unusable output and 503 when the AI binding is missing', async () => {
    expect((await worker.fetch(post(good), env({ PROVIDER: 'workers-ai', AI: ai({ response: 'sorry, no' }) }))).status).toBe(502);
    expect((await worker.fetch(post(good), env({ PROVIDER: 'workers-ai' }))).status).toBe(503);
  });
});
