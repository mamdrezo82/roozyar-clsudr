// The plan the model proposes. The app shows it as a preview and only creates items after the user approves.
// Everything here is validated and clamped again on the server: the model output is never trusted.

export const GOAL_CATEGORIES = ['ACADEMIC', 'CAREER', 'HEALTH', 'PERSONAL'] as const;
export const TASK_CATEGORIES = ['NONE', 'WORK', 'STUDY', 'PERSONAL', 'HEALTH'] as const;
export const PRIORITIES = ['CRITICAL', 'IMPORTANT', 'NORMAL'] as const;
export const REPEATS = ['NONE', 'DAILY', 'WEEKLY', 'MONTHLY'] as const;
export const WEEKDAYS = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'] as const;

export interface PlanGoal { title: string; description: string; category: string; deadline: string | null }
export interface PlanHabit { title: string; icon: string; weekdays: string[]; targetCount: number; unit: string; reminderTime: string | null }
export interface PlanTask {
  title: string; description: string; dueDate: string | null; dueTime: string | null;
  estimateMinutes: number | null; priority: string; category: string; repeat: string; goalIndex: number | null;
}
export interface Plan { summary: string; goals: PlanGoal[]; habits: PlanHabit[]; tasks: PlanTask[]; questions: string[] }

export const LIMITS = { goals: 5, habits: 8, tasks: 30, questions: 3, title: 120, text: 400, summary: 600 };

const DATE = /^\d{4}-\d{2}-\d{2}$/;
const TIME = /^([01]\d|2[0-3]):[0-5]\d$/;

/** JSON schema given to the model as the tool's input schema. */
export const PLAN_TOOL = {
  name: 'create_plan',
  description: 'Propose a plan (goals, habits and tasks) for the user. Nothing is created until the user approves it.',
  input_schema: {
    type: 'object',
    properties: {
      summary: { type: 'string', description: 'Two or three sentences explaining the plan, in the user language.' },
      goals: {
        type: 'array', maxItems: LIMITS.goals,
        items: {
          type: 'object',
          properties: {
            title: { type: 'string' }, description: { type: 'string' },
            category: { type: 'string', enum: [...GOAL_CATEGORIES] },
            deadline: { type: 'string', description: 'YYYY-MM-DD or empty' },
          },
          required: ['title', 'category'],
        },
      },
      habits: {
        type: 'array', maxItems: LIMITS.habits,
        items: {
          type: 'object',
          properties: {
            title: { type: 'string' }, icon: { type: 'string', description: 'One emoji' },
            weekdays: { type: 'array', items: { type: 'string', enum: [...WEEKDAYS] } },
            targetCount: { type: 'integer', minimum: 1, maximum: 50 }, unit: { type: 'string' },
            reminderTime: { type: 'string', description: 'HH:MM 24h or empty' },
          },
          required: ['title', 'weekdays', 'targetCount'],
        },
      },
      tasks: {
        type: 'array', maxItems: LIMITS.tasks,
        items: {
          type: 'object',
          properties: {
            title: { type: 'string' }, description: { type: 'string' },
            dueDate: { type: 'string', description: 'YYYY-MM-DD, not before today' },
            dueTime: { type: 'string', description: 'HH:MM 24h or empty' },
            estimateMinutes: { type: 'integer', minimum: 5, maximum: 480 },
            priority: { type: 'string', enum: [...PRIORITIES] },
            category: { type: 'string', enum: [...TASK_CATEGORIES] },
            repeat: { type: 'string', enum: [...REPEATS] },
            goalIndex: { type: 'integer', description: 'Index in goals this task belongs to, or -1' },
          },
          required: ['title', 'priority', 'category'],
        },
      },
      questions: {
        type: 'array', maxItems: LIMITS.questions,
        items: { type: 'string' },
        description: 'Only if important information is missing; the user can answer and ask again.',
      },
    },
    required: ['summary', 'goals', 'habits', 'tasks'],
  },
} as const;

const str = (v: unknown, max: number): string =>
  typeof v === 'string' ? v.replace(/[\u0000-\u0008\u000B\u000C\u000E-\u001F\u202A-\u202E\u2066-\u2069]/g, '').trim().slice(0, max) : '';
const oneOf = <T extends readonly string[]>(v: unknown, list: T, fallback: T[number]): T[number] =>
  typeof v === 'string' && (list as readonly string[]).includes(v) ? v : fallback;
const int = (v: unknown, min: number, max: number): number | null =>
  typeof v === 'number' && Number.isFinite(v) ? Math.min(max, Math.max(min, Math.round(v))) : null;

function validDate(v: unknown, today: string): string | null {
  if (typeof v !== 'string' || !DATE.test(v)) return null;
  const d = new Date(v + 'T00:00:00Z');
  if (Number.isNaN(d.getTime()) || d.toISOString().slice(0, 10) !== v) return null;
  if (v < today) return null;                                   // never in the past
  const limit = new Date(today + 'T00:00:00Z'); limit.setUTCFullYear(limit.getUTCFullYear() + 3);
  return d <= limit ? v : null;
}

/** Turns the raw tool input from the model into a safe Plan, dropping anything invalid. */
export function sanitizePlan(raw: unknown, today: string): Plan {
  const r = (raw && typeof raw === 'object' ? raw : {}) as Record<string, unknown>;
  const arr = (v: unknown, max: number): unknown[] => (Array.isArray(v) ? v.slice(0, max) : []);

  const goals: PlanGoal[] = arr(r.goals, LIMITS.goals).flatMap((g) => {
    const o = g as Record<string, unknown>; const title = str(o?.title, LIMITS.title);
    return title ? [{ title, description: str(o.description, LIMITS.text), category: oneOf(o.category, GOAL_CATEGORIES, 'PERSONAL'), deadline: validDate(o.deadline, today) }] : [];
  });

  const habits: PlanHabit[] = arr(r.habits, LIMITS.habits).flatMap((h) => {
    const o = h as Record<string, unknown>; const title = str(o?.title, LIMITS.title);
    if (!title) return [];
    const days = [...new Set(arr(o.weekdays, 7).filter((d): d is string => typeof d === 'string' && (WEEKDAYS as readonly string[]).includes(d)))];
    const time = typeof o.reminderTime === 'string' && TIME.test(o.reminderTime) ? o.reminderTime : null;
    return [{ title, icon: str(o.icon, 8) || '✅', weekdays: days.length ? days : [...WEEKDAYS], targetCount: int(o.targetCount, 1, 50) ?? 1, unit: str(o.unit, 30), reminderTime: time }];
  });

  const tasks: PlanTask[] = arr(r.tasks, LIMITS.tasks).flatMap((t) => {
    const o = t as Record<string, unknown>; const title = str(o?.title, LIMITS.title);
    if (!title) return [];
    const dueDate = validDate(o.dueDate, today);
    const gi = int(o.goalIndex, -1, LIMITS.goals - 1);
    return [{
      title, description: str(o.description, LIMITS.text), dueDate,
      dueTime: dueDate && typeof o.dueTime === 'string' && TIME.test(o.dueTime) ? o.dueTime : null,
      estimateMinutes: int(o.estimateMinutes, 5, 480),
      priority: oneOf(o.priority, PRIORITIES, 'NORMAL'), category: oneOf(o.category, TASK_CATEGORIES, 'NONE'),
      repeat: dueDate ? oneOf(o.repeat, REPEATS, 'NONE') : 'NONE',
      goalIndex: gi !== null && gi >= 0 && gi < goals.length ? gi : null,
    }];
  });

  const questions = arr(r.questions, LIMITS.questions).map((q) => str(q, LIMITS.text)).filter(Boolean);
  return { summary: str(r.summary, LIMITS.summary), goals, habits, tasks, questions };
}
