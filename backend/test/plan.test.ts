import { describe, expect, it } from 'vitest';
import { consume, type KV } from '../src/limits';
import { sanitizePlan } from '../src/plan';

const TODAY = '2026-12-07';

describe('sanitizePlan', () => {
  it('keeps a valid plan and links tasks to goals', () => {
    const p = sanitizePlan({
      summary: 'x', goals: [{ title: 'Konkur', category: 'ACADEMIC', deadline: '2027-06-01' }],
      habits: [{ title: 'Read', weekdays: ['MONDAY'], targetCount: 2, reminderTime: '07:30' }],
      tasks: [{ title: 'Math', dueDate: '2026-12-09', dueTime: '18:00', priority: 'IMPORTANT', category: 'STUDY', goalIndex: 0, estimateMinutes: 60 }],
    }, TODAY);
    expect(p.goals[0].deadline).toBe('2027-06-01');
    expect(p.tasks[0].goalIndex).toBe(0);
    expect(p.habits[0].reminderTime).toBe('07:30');
  });

  it('drops past dates, bad enums and impossible values', () => {
    const p = sanitizePlan({
      goals: [{ title: 'g', category: 'HACK', deadline: '2020-01-01' }],
      habits: [{ title: 'h', weekdays: ['FUNDAY'], targetCount: 9999, reminderTime: '25:99' }],
      tasks: [{ title: 't', dueDate: '2026-02-30', dueTime: '10:00', priority: 'X', category: 'Y', repeat: 'EVERY', estimateMinutes: 99999, goalIndex: 7 }],
    }, TODAY);
    expect(p.goals[0]).toMatchObject({ category: 'PERSONAL', deadline: null });
    expect(p.habits[0]).toMatchObject({ targetCount: 50, reminderTime: null });
    expect(p.habits[0].weekdays).toHaveLength(7);
    expect(p.tasks[0]).toMatchObject({ dueDate: null, dueTime: null, priority: 'NORMAL', category: 'NONE', repeat: 'NONE', estimateMinutes: 480, goalIndex: null });
  });

  it('limits sizes, strips control characters and ignores non-objects', () => {
    const many = Array.from({ length: 100 }, (_, i) => ({ title: `t${i}\u202E`, priority: 'NORMAL', category: 'NONE' }));
    const p = sanitizePlan({ summary: 'a'.repeat(5000), goals: 'nope', habits: null, tasks: many, questions: ['q1', 'q2', 'q3', 'q4'] }, TODAY);
    expect(p.summary).toHaveLength(600);
    expect(p.tasks).toHaveLength(30);
    expect(p.tasks[0].title).toBe('t0');
    expect(p.questions).toHaveLength(3);
    expect(sanitizePlan('garbage', TODAY).tasks).toEqual([]);
  });
});

describe('consume', () => {
  const memory = (): KV => {
    const m = new Map<string, string>();
    return { get: async (k) => m.get(k) ?? null, put: async (k, v) => { m.set(k, v); } };
  };
  const quota = { perInstall: 2, perIp: 5, global: 100 };

  it('allows up to the per-install limit, then refuses', async () => {
    const kv = memory();
    expect((await consume(kv, 'a', '1.1.1.1', quota)).ok).toBe(true);
    expect((await consume(kv, 'a', '1.1.1.1', quota)).ok).toBe(true);
    expect(await consume(kv, 'a', '1.1.1.1', quota)).toEqual({ ok: false, reason: 'install' });
    expect((await consume(kv, 'b', '1.1.1.1', quota)).ok).toBe(true);
  });

  it('applies the per-IP and global limits across installs', async () => {
    const kv = memory();
    for (let i = 0; i < 5; i++) expect((await consume(kv, `i${i}`, '9.9.9.9', quota)).ok).toBe(true);
    expect(await consume(kv, 'new', '9.9.9.9', quota)).toEqual({ ok: false, reason: 'ip' });
    expect(await consume(kv, 'x', '8.8.8.8', { ...quota, global: 5 })).toEqual({ ok: false, reason: 'global' });
  });

  it('resets on a new day', async () => {
    const kv = memory();
    const d1 = new Date('2026-12-07T10:00:00Z'), d2 = new Date('2026-12-08T10:00:00Z');
    await consume(kv, 'a', '1.1.1.1', quota, d1); await consume(kv, 'a', '1.1.1.1', quota, d1);
    expect((await consume(kv, 'a', '1.1.1.1', quota, d1)).ok).toBe(false);
    expect((await consume(kv, 'a', '1.1.1.1', quota, d2)).ok).toBe(true);
  });
});
