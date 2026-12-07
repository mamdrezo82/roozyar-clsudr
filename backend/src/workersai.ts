import { PLAN_TOOL } from './plan';
import { SYSTEM } from './anthropic';

/** The Workers AI binding (`[ai] binding = "AI"` in wrangler.toml). Typed loosely because response shapes differ per model. */
export interface AiBinding { run(model: string, input: Record<string, unknown>): Promise<unknown> }

/** Pulls a JSON object out of the different response shapes Workers AI models return. */
export function extractJson(result: unknown): unknown {
  const tryParse = (t: string): unknown => {
    const start = t.indexOf('{'); const end = t.lastIndexOf('}');
    if (start < 0 || end <= start) throw new Error('model_no_json');
    return JSON.parse(t.slice(start, end + 1));
  };
  const r = result as any;
  const candidates: unknown[] = [
    r?.response,                                              // classic: { response: string | object }
    r?.choices?.[0]?.message?.parsed,                         // OpenAI-style structured output
    r?.choices?.[0]?.message?.content,                        // OpenAI-style text
    r?.output?.flatMap?.((o: any) => o?.content ?? [])?.map?.((c: any) => c?.text)?.join?.(''),   // Responses-style
    r?.result?.response,
  ];
  for (const c of candidates) {
    if (c && typeof c === 'object') return c;                  // already an object
    if (typeof c === 'string' && c.includes('{')) { try { return tryParse(c); } catch { /* try next */ } }
  }
  throw new Error('model_no_json');
}

export interface WorkersAiArgs { ai: AiBinding; model: string; locale: string; today: string; timezone: string; message: string }

export async function proposePlanWorkersAi(a: WorkersAiArgs): Promise<unknown> {
  const user = `locale: ${a.locale}\ntoday: ${a.today}\ntimezone: ${a.timezone}\n<user_request>\n${a.message}\n</user_request>`;
  const result = await a.ai.run(a.model, {
    messages: [
      { role: 'system', content: SYSTEM + '\nReply with a single JSON object that matches the schema, and nothing else.' },
      { role: 'user', content: user },
    ],
    max_tokens: 2500,
    reasoning: { effort: 'low' },                     // reasoning models are slow; planning does not need long thinking
    response_format: { type: 'json_schema', json_schema: { name: 'plan', schema: PLAN_TOOL.input_schema } },
  });
  try {
    return extractJson(result);
  } catch (e) {
    // The shape of the result is included so it can be fixed; the caller only shows it when DEBUG_ERRORS is on.
    throw new Error(`${(e as Error).message}: ${JSON.stringify(result).slice(0, 700)}`);
  }
}
