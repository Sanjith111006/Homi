import { http, HttpResponse } from 'msw';
import type { ActionResult, ChoreWrite, RescheduleOptions, Suggestion, Task, TaskWrite } from '@/api/contract';
import { addDays, minutesToTime } from '@/lib/format/dates';
import { TEMPLATES } from '../seed';
import { db, isTaskOverdue, nextOccurrence, nowIso, nowMinutes, occurrencesFor, save, toChore, toTask, today, uid, type ChoreRec, type TaskRec } from '../db';
import { BASE, body, guard, noContent, notFound, paginate, problem, requireMember } from '../http';

function ownTask(id: string | readonly string[] | undefined, userId: string): TaskRec | undefined {
  return db.tasks.find((t) => t.id === id && t.userId === userId);
}

function taskById(stepOrTaskId: string, userId: string): { task: TaskRec; stepIndex: number | null } | null {
  const task = ownTask(stepOrTaskId, userId);
  if (task) return { task, stepIndex: null };
  const parent = db.tasks.find((t) => t.userId === userId && t.steps.some((s) => s.id === stepOrTaskId));
  if (!parent) return null;
  return { task: parent, stepIndex: parent.steps.findIndex((s) => s.id === stepOrTaskId) };
}

function sortTasks(list: Task[]): Task[] {
  const rank = (t: Task) => (t.isOverdue ? 0 : t.dueTime ? 1 : 2);
  const pri = { HIGH: 0, MEDIUM: 1, LOW: 2 } as const;
  return list.sort((a, b) => rank(a) - rank(b) || (a.dueTime ?? '').localeCompare(b.dueTime ?? '') || pri[a.priority] - pri[b.priority]);
}

function applyWrite(t: TaskRec, b: TaskWrite) {
  if (b.title !== undefined) t.title = b.title.trim();
  if (b.notes !== undefined) t.notes = b.notes || null;
  if (b.dueDate !== undefined) t.dueDate = b.dueDate;
  if (b.dueTime !== undefined) t.dueTime = b.dueTime;
  if (b.priority !== undefined) t.priority = b.priority;
  if (b.reminderOffsetMinutes !== undefined) t.reminderOffsetMinutes = b.reminderOffsetMinutes;
  if (b.recurrence !== undefined) t.recurrence = b.recurrence;
  if (b.steps !== undefined) {
    t.steps = b.steps.map((s) => {
      const existing = s.id ? t.steps.find((x) => x.id === s.id) : undefined;
      return existing ? { ...existing, title: s.title } : { id: uid('step'), title: s.title, status: 'PENDING' as const, completedAt: null };
    });
  }
  if (t.dueTime && t.reminderOffsetMinutes === undefined) t.reminderOffsetMinutes = 15;
}

export const taskHandlers = [
  http.get(`${BASE}/tasks`, guard(({ request }) => {
    const { user } = requireMember(request);
    const url = new URL(request.url);
    const date = url.searchParams.get('date') ?? today();
    const includeCompleted = url.searchParams.get('includeCompleted') !== 'false';
    const isToday = date === today();
    const list = db.tasks
      .filter((t) => t.userId === user.id)
      .filter((t) => {
        if (t.status === 'DONE' && !includeCompleted) return false;
        if (t.dueDate === date) return true;
        if (t.dueDate === null && t.status === 'PENDING') return true;
        if (isToday && t.status === 'PENDING' && isTaskOverdue(t)) return true;
        return false;
      })
      .map(toTask);
    return HttpResponse.json(sortTasks(list));
  })),
  http.post(`${BASE}/tasks`, guard(async ({ request }) => {
    const { user } = requireMember(request);
    const b = await body<TaskWrite>(request);
    if (!b.title?.trim()) return problem(400, 'VALIDATION_FAILED', 'Invalid', { fieldErrors: [{ field: 'title', code: 'REQUIRED', message: 'Required' }] });
    const t: TaskRec = {
      id: uid('task'),
      userId: user.id,
      title: '',
      notes: null,
      dueDate: null,
      dueTime: null,
      priority: 'MEDIUM',
      reminderOffsetMinutes: null,
      recurrence: { type: 'NONE' },
      status: 'PENDING',
      completedAt: null,
      source: 'MANUAL',
      mealPlanId: null,
      steps: [],
      version: 1,
    };
    applyWrite(t, b);
    db.tasks.push(t);
    save();
    return HttpResponse.json(toTask(t), { status: 201 });
  })),
  http.get(`${BASE}/tasks/:id`, guard(({ request, params }) => {
    const { user } = requireMember(request);
    const t = ownTask(params.id, user.id);
    return t ? HttpResponse.json(toTask(t)) : notFound();
  })),
  http.patch(`${BASE}/tasks/:id`, guard(async ({ request, params }) => {
    const { user } = requireMember(request);
    const t = ownTask(params.id, user.id);
    if (!t) return notFound();
    const b = await body<TaskWrite>(request);
    if (b.version !== undefined && b.version !== t.version) return problem(409, 'STALE_VERSION', 'Stale', { current: toTask(t) });
    applyWrite(t, b);
    t.version += 1;
    save();
    return HttpResponse.json(toTask(t));
  })),
  http.delete(`${BASE}/tasks/:id`, guard(({ request, params }) => {
    const { user } = requireMember(request);
    const t = ownTask(params.id, user.id);
    if (!t) return notFound();
    db.tasks = db.tasks.filter((x) => x.id !== t.id);
    save();
    return noContent();
  })),
  http.post(`${BASE}/tasks/:id/complete`, guard(({ request, params }) => {
    const { user, hh } = requireMember(request);
    const found = taskById(String(params.id), user.id);
    if (!found) return notFound();
    const { task, stepIndex } = found;
    const suggestions: Suggestion[] = [];
    if (stepIndex !== null) {
      const view = toTask(task).steps[stepIndex];
      if (view.locked) return problem(409, 'STEP_LOCKED');
      task.steps[stepIndex].status = 'DONE';
      task.steps[stepIndex].completedAt = nowIso();
      const next = task.steps[stepIndex + 1];
      if (next && hh.rules.R7 && task.title.toLowerCase().includes('laundry')) {
        const at = minutesToTime(Math.min(23 * 60 + 55, nowMinutes() + 60));
        suggestions.push({
          type: 'NEXT_STEP_REMINDER',
          message: `Remind you to ${next.title.toLowerCase()} in 60 min?`,
          acceptAction: { method: 'POST', path: '/tasks', body: { title: `${next.title} (${task.title})`, dueDate: today(), dueTime: at, reminderOffsetMinutes: 5, priority: 'MEDIUM' } },
        });
      }
      if (task.steps.every((s) => s.status === 'DONE')) {
        task.status = 'DONE';
        task.completedAt = nowIso();
      }
    } else {
      if (task.steps.some((s) => s.status !== 'DONE')) {
        // Completing a parent completes all its steps.
        task.steps.forEach((s) => {
          s.status = 'DONE';
          s.completedAt = s.completedAt ?? nowIso();
        });
      }
      task.status = 'DONE';
      task.completedAt = nowIso();
    }
    if (task.status === 'DONE') {
      if (task.recurrence.type !== 'NONE' && task.dueDate) {
        const next = nextOccurrence(task.recurrence, task.dueDate);
        if (next) {
          db.tasks.push({ ...task, id: uid('task'), dueDate: next, status: 'PENDING', completedAt: null, version: 1, steps: task.steps.map((s) => ({ ...s, id: uid('step'), status: 'PENDING', completedAt: null })) });
        }
      }
      if (task.mealPlanId && hh.rules.R4) {
        const mp = db.mealPlans.find((m) => m.id === task.mealPlanId);
        if (mp && mp.status === 'PLANNED') {
          suggestions.push({ type: 'UPDATE_PANTRY', message: 'Update pantry?', acceptAction: { method: 'GET', path: `/meal-plans/${mp.id}/deduction-preview` } });
        }
      }
    }
    task.version += 1;
    save();
    const result: ActionResult<Task> = { data: toTask(task), linkedChanges: null, suggestions, warnings: [] };
    return HttpResponse.json(result);
  })),
  http.post(`${BASE}/tasks/:id/reopen`, guard(({ request, params }) => {
    const { user } = requireMember(request);
    const found = taskById(String(params.id), user.id);
    if (!found) return notFound();
    const { task, stepIndex } = found;
    if (stepIndex !== null) {
      task.steps.forEach((s, i) => {
        if (i >= stepIndex) {
          s.status = 'PENDING';
          s.completedAt = null;
        }
      });
    }
    task.status = 'PENDING';
    task.completedAt = null;
    task.version += 1;
    save();
    return HttpResponse.json(toTask(task));
  })),
  http.get(`${BASE}/tasks/:id/reschedule-options`, guard(({ request, params }) => {
    const { user } = requireMember(request);
    const t = ownTask(params.id, user.id);
    if (!t) return notFound();
    const t0 = today();
    const busy = new Set(db.tasks.filter((x) => x.userId === user.id && x.dueDate === t0 && x.dueTime && x.status === 'PENDING').map((x) => x.dueTime));
    let slot = Math.ceil((nowMinutes() + 1) / 30) * 30;
    while (slot < 22 * 60 && busy.has(minutesToTime(slot))) slot += 30;
    const opts: RescheduleOptions = {
      laterToday: slot < 22 * 60 ? { dueDate: t0, dueTime: minutesToTime(slot) } : null,
      tomorrow: { dueDate: addDays(t0, 1), dueTime: t.dueTime },
    };
    return HttpResponse.json(opts);
  })),
  http.post(`${BASE}/tasks/:id/reschedule`, guard(async ({ request, params }) => {
    const { user } = requireMember(request);
    const t = ownTask(params.id, user.id);
    if (!t) return notFound();
    const b = await body<{ dueDate: string; dueTime?: string | null }>(request);
    t.dueDate = b.dueDate;
    if (b.dueTime !== undefined) t.dueTime = b.dueTime;
    t.version += 1;
    save();
    return HttpResponse.json(toTask(t));
  })),
  http.get(`${BASE}/task-templates`, guard(({ request }) => {
    requireMember(request);
    return HttpResponse.json(TEMPLATES);
  })),
  http.post(`${BASE}/tasks/from-template`, guard(async ({ request }) => {
    const { user } = requireMember(request);
    const b = await body<{ templateId: string; dueDate: string; dueTime?: string | null; reminderOffsetMinutes?: number | null }>(request);
    const tpl = TEMPLATES.find((x) => x.id === b.templateId);
    if (!tpl) return notFound();
    const t: TaskRec = {
      id: uid('task'),
      userId: user.id,
      title: tpl.name,
      notes: null,
      dueDate: b.dueDate,
      dueTime: b.dueTime ?? null,
      priority: 'MEDIUM',
      reminderOffsetMinutes: b.dueTime ? b.reminderOffsetMinutes ?? 15 : null,
      recurrence: tpl.defaultRecurrence,
      status: 'PENDING',
      completedAt: null,
      source: 'TEMPLATE',
      mealPlanId: null,
      steps: tpl.steps.map((s) => ({ id: uid('step'), title: s, status: 'PENDING' as const, completedAt: null })),
      version: 1,
    };
    db.tasks.push(t);
    save();
    return HttpResponse.json(toTask(t), { status: 201 });
  })),

  // ---- HomeCare ----
  http.get(`${BASE}/chores`, guard(({ request }) => {
    const { user, hh } = requireMember(request);
    return HttpResponse.json(db.chores.filter((c) => c.householdId === hh.id).sort((a, b) => a.title.localeCompare(b.title)).map((c) => toChore(c, user.id)));
  })),
  http.post(`${BASE}/chores`, guard(async ({ request }) => {
    const { user, hh } = requireMember(request);
    const b = await body<ChoreWrite>(request);
    if (!b.title?.trim()) return problem(400, 'VALIDATION_FAILED', 'Invalid', { fieldErrors: [{ field: 'title', code: 'REQUIRED', message: 'Required' }] });
    const c: ChoreRec = {
      id: uid('chore'),
      householdId: hh.id,
      title: b.title.trim(),
      category: b.category ?? 'OTHER',
      recurrence: b.recurrence,
      startDate: b.startDate ?? today(),
      dueTime: b.dueTime ?? null,
      assigneeId: b.assigneeUserId ?? null,
      createdById: user.id,
      active: b.active ?? true,
      version: 1,
    };
    db.chores.push(c);
    save();
    return HttpResponse.json(toChore(c, user.id), { status: 201 });
  })),
  http.get(`${BASE}/chores/history`, guard(({ request }) => {
    const { user, hh } = requireMember(request);
    const url = new URL(request.url);
    const days = Number(url.searchParams.get('days') ?? 30);
    const from = addDays(today(), -days);
    const all = occurrencesFor(hh.id, from, addDays(today(), -1), user.id).filter((o) => o.status !== 'PENDING');
    const todays = occurrencesFor(hh.id, today(), today(), user.id).filter((o) => o.status === 'DONE');
    const occ = [...all, ...todays].sort((a, b) => b.dueDate.localeCompare(a.dueDate));
    const members = db.users.filter((u) => u.householdId === hh.id);
    const summary = members.map((m) => ({
      member: { id: m.id, name: m.name, colourIndex: m.colourIndex ?? 9 },
      done: occ.filter((o) => o.status === 'DONE' && o.completedBy?.id === m.id).length,
      missed: occ.filter((o) => o.status === 'MISSED' && o.assignee?.id === m.id).length,
    }));
    return HttpResponse.json({ summary, occurrences: paginate(occ, url) });
  })),
  http.get(`${BASE}/chores/:id`, guard(({ request, params }) => {
    const { user, hh } = requireMember(request);
    const c = db.chores.find((x) => x.id === params.id && x.householdId === hh.id);
    return c ? HttpResponse.json(toChore(c, user.id)) : notFound();
  })),
  http.patch(`${BASE}/chores/:id`, guard(async ({ request, params }) => {
    const { user, hh } = requireMember(request);
    const c = db.chores.find((x) => x.id === params.id && x.householdId === hh.id);
    if (!c) return notFound();
    const b = await body<Partial<ChoreWrite>>(request);
    if (b.version !== undefined && b.version !== c.version) return problem(409, 'STALE_VERSION', 'Stale', { current: toChore(c, user.id) });
    if (b.title !== undefined) c.title = b.title.trim();
    if (b.category !== undefined) c.category = b.category;
    if (b.recurrence !== undefined) c.recurrence = b.recurrence;
    if (b.startDate !== undefined) c.startDate = b.startDate;
    if (b.dueTime !== undefined) c.dueTime = b.dueTime;
    if (b.assigneeUserId !== undefined) c.assigneeId = b.assigneeUserId;
    if (b.active !== undefined) c.active = b.active;
    c.version += 1;
    save();
    return HttpResponse.json(toChore(c, user.id));
  })),
  http.delete(`${BASE}/chores/:id`, guard(({ request, params }) => {
    const { user, hh } = requireMember(request);
    const c = db.chores.find((x) => x.id === params.id && x.householdId === hh.id);
    if (!c) return notFound();
    if (user.role !== 'OWNER' && c.createdById !== user.id) return problem(403, 'FORBIDDEN_ACTION');
    db.chores = db.chores.filter((x) => x.id !== c.id);
    save();
    return noContent();
  })),
  http.get(`${BASE}/chore-occurrences`, guard(({ request }) => {
    const { user, hh } = requireMember(request);
    const url = new URL(request.url);
    const from = url.searchParams.get('from') ?? today();
    const to = url.searchParams.get('to') ?? from;
    const assignees = url.searchParams.getAll('assignee');
    const statuses = url.searchParams.getAll('status');
    const categories = url.searchParams.getAll('category');
    // As the API: from today, yesterday's missed chores are listed for one more day (FR-CHORE-03).
    const carried = from === today() ? occurrencesFor(hh.id, addDays(from, -1), addDays(from, -1), user.id).filter((o) => o.status === 'MISSED') : [];
    let list = [...carried, ...occurrencesFor(hh.id, from, to, user.id)];
    if (assignees.length)
      list = list.filter((o) => assignees.some((a) => (a === 'me' ? o.assignee?.id === user.id : a === 'unassigned' ? !o.assignee : o.assignee?.id === a)));
    if (statuses.length) list = list.filter((o) => statuses.includes(o.status));
    if (categories.length) list = list.filter((o) => categories.includes(o.category));
    return HttpResponse.json(list);
  })),
  http.post(`${BASE}/chore-occurrences/:id/complete`, guard(({ request, params }) => {
    const { user, hh } = requireMember(request);
    const id = String(params.id);
    const choreId = id.split('_')[0];
    const c = db.chores.find((x) => x.id === choreId && x.householdId === hh.id);
    if (!c) return notFound();
    if (user.role !== 'OWNER' && c.assigneeId && c.assigneeId !== user.id) return problem(403, 'FORBIDDEN_ACTION');
    db.occ[id] = { ...(db.occ[id] ?? {}), status: 'DONE', completedById: user.id, completedAt: nowIso() };
    save();
    const date = db.occ[id].dueDate ?? id.split('_')[1];
    const occ = occurrencesFor(hh.id, addDays(date, 0), date, user.id).find((o) => o.id === id);
    return occ ? HttpResponse.json(occ) : notFound();
  })),
  http.post(`${BASE}/chore-occurrences/:id/reopen`, guard(({ request, params }) => {
    const { user, hh } = requireMember(request);
    const id = String(params.id);
    if (!db.occ[id]) return notFound();
    db.occ[id] = { ...db.occ[id], status: 'PENDING', completedById: null, completedAt: null };
    save();
    const date = db.occ[id].dueDate ?? id.split('_')[1];
    const occ = occurrencesFor(hh.id, date, date, user.id).find((o) => o.id === id);
    return occ ? HttpResponse.json(occ) : notFound();
  })),
  http.post(`${BASE}/chore-occurrences/:id/reschedule`, guard(async ({ request, params }) => {
    const { user, hh } = requireMember(request);
    const id = String(params.id);
    const b = await body<{ dueDate: string }>(request);
    db.occ[id] = { status: 'PENDING', completedById: null, completedAt: null, dueDate: b.dueDate };
    save();
    const scheduled = id.split('_')[1];
    const from = scheduled < today() ? scheduled : today();
    const occ = occurrencesFor(hh.id, from, b.dueDate, user.id).find((o) => o.id === id);
    return occ ? HttpResponse.json(occ) : notFound();
  })),
];
