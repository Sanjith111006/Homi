import { useEffect, useMemo, useState } from 'react';
import { Controller, useFieldArray, useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { ArrowDown, ArrowUp, ChevronDown, ListChecks, Plus, X } from 'lucide-react';
import type { Priority, Recurrence, Task, TaskTemplate } from '@/api/contract';
import { Button, IconButton, InlineError, SegmentedControl, Sheet, SkeletonRows, TextAreaField, TextField, useToast } from '@/design-system';
import { DueDateField, RecurrenceField, ReminderField, TimeField, recurrenceError } from '@/components/forms/pickers';
import formStyles from '@/components/forms/forms.module.css';
import { useToday } from '@/app/hooks/useToday';
import { applyServerFieldErrors } from '@/lib/errors/fieldErrors';
import { errorMessage } from '@/lib/errors/messages';
import { formatRecurrence } from '@/lib/format/labels';
import styles from '@/components/options.module.css';
import { useCreateFromTemplate, useCreateTask, useTemplates, useUpdateTask } from '../api/queries';

const recurrenceSchema = z.object({
  type: z.enum(['NONE', 'DAILY', 'WEEKLY', 'MONTHLY', 'EVERY_N_DAYS']),
  weekdays: z.array(z.enum(['MON', 'TUE', 'WED', 'THU', 'FRI', 'SAT', 'SUN'])).optional(),
  monthDay: z.number().optional(),
  intervalDays: z.number().optional(),
});

/** FR-TASK-01/03/05 limits. */
const taskSchema = z
  .object({
    title: z.string().trim().min(1, 'Enter a title').max(120, 'Keep the title under 120 characters'),
    notes: z.string().max(1000, 'Keep notes under 1000 characters'),
    dueDate: z.string().nullable(),
    dueTime: z.string().nullable(),
    priority: z.enum(['LOW', 'MEDIUM', 'HIGH']),
    reminderOffsetMinutes: z.number().nullable(),
    recurrence: recurrenceSchema,
    steps: z.array(z.object({ id: z.string().optional(), title: z.string().trim().min(1, 'Enter a step or remove it').max(80, 'Keep steps under 80 characters') })).max(10),
    scope: z.enum(['THIS', 'FUTURE']),
  })
  .superRefine((v, ctx) => {
    if (v.dueTime && !v.dueDate) ctx.addIssue({ code: 'custom', path: ['dueDate'], message: 'Pick a date for this time' });
    if (v.recurrence.type !== 'NONE' && !v.dueDate) ctx.addIssue({ code: 'custom', path: ['dueDate'], message: 'Pick a start date for a repeating task' });
    const rErr = recurrenceError(v.recurrence as Recurrence);
    if (rErr) ctx.addIssue({ code: 'custom', path: ['recurrence'], message: rErr });
  });

type TaskValues = z.infer<typeof taskSchema>;

interface TaskFormSheetProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  /** Edit an existing task; omit to create. */
  task?: Task;
  /** Default date for a new task (the day selected in My Day). */
  defaultDate?: string | null;
  /** Start with the template picker (S9, "Use template"). */
  startWithTemplate?: boolean;
  onSaved?: (task: Task) => void;
}

function toValues(task: Task | undefined, defaultDate: string | null): TaskValues {
  return {
    title: task?.title ?? '',
    notes: task?.notes ?? '',
    dueDate: task ? task.dueDate : defaultDate,
    dueTime: task?.dueTime ?? null,
    priority: task?.priority ?? 'MEDIUM',
    reminderOffsetMinutes: task ? task.reminderOffsetMinutes : 15,
    recurrence: (task?.recurrence ?? { type: 'NONE' }) as TaskValues['recurrence'],
    steps: task?.steps.map((s) => ({ id: s.id, title: s.title })) ?? [],
    scope: 'THIS',
  };
}

/** S9 Task form (DESIGN §15.3). */
export function TaskFormSheet({ open, onOpenChange, task, defaultDate = null, startWithTemplate, onSaved }: TaskFormSheetProps) {
  const today = useToday();
  const toast = useToast();
  const create = useCreateTask();
  const update = useUpdateTask();
  const fromTemplate = useCreateFromTemplate();
  const [template, setTemplate] = useState<TaskTemplate | null>(null);
  const [pickingTemplate, setPickingTemplate] = useState(Boolean(startWithTemplate));
  const [moreOpen, setMoreOpen] = useState(false);
  const templates = useTemplates(open && pickingTemplate);

  const form = useForm<TaskValues>({
    resolver: zodResolver(taskSchema),
    mode: 'onTouched',
    defaultValues: toValues(task, defaultDate),
  });
  const { control, register, handleSubmit, watch, setValue, reset, formState, setError, setFocus } = form;
  const steps = useFieldArray({ control, name: 'steps' });

  useEffect(() => {
    if (!open) return;
    reset(toValues(task, defaultDate));
    setTemplate(null);
    setPickingTemplate(Boolean(startWithTemplate));
    const t = task;
    setMoreOpen(Boolean(t && (t.recurrence.type !== 'NONE' || t.steps.length || t.notes)));
  }, [open, task, defaultDate, startWithTemplate, reset]);

  const dueDate = watch('dueDate');
  const dueTime = watch('dueTime');
  const saving = create.isPending || update.isPending || fromTemplate.isPending;
  const isEdit = Boolean(task);
  const isRecurringEdit = isEdit && task?.recurrence.type !== 'NONE';

  const onSubmit = handleSubmit(
    async (v) => {
      try {
        let saved: Task;
        if (template) {
          saved = await fromTemplate.mutateAsync({ templateId: template.id, dueDate: v.dueDate ?? today, dueTime: v.dueTime, reminderOffsetMinutes: v.dueTime ? v.reminderOffsetMinutes : null });
        } else {
          const body = {
            title: v.title.trim(),
            notes: v.notes.trim() || null,
            dueDate: v.dueDate,
            dueTime: v.dueTime,
            priority: v.priority as Priority,
            reminderOffsetMinutes: v.dueTime ? v.reminderOffsetMinutes : null,
            recurrence: v.recurrence as Recurrence,
            steps: v.steps.map((s) => ({ id: s.id, title: s.title.trim() })),
          };
          saved = task ? await update.mutateAsync({ id: task.id, ...body, version: task.version, scope: isRecurringEdit ? v.scope : undefined }) : await create.mutateAsync(body);
        }
        toast.show({ message: isEdit ? 'Task updated' : 'Task added', tone: 'success' });
        onOpenChange(false);
        onSaved?.(saved);
      } catch (error) {
        const handled = applyServerFieldErrors(error, setError, { title: 'title', notes: 'notes', dueDate: 'dueDate', dueTime: 'dueTime' });
        if (!handled) toast.show({ message: errorMessage(error), tone: 'error' });
      }
    },
    (errors) => {
      // Open "More options" if the first error lives there, then focus it (DESIGN §9.3).
      if (errors.recurrence || errors.steps || errors.notes) setMoreOpen(true);
      const first = (['title', 'dueDate', 'notes'] as const).find((k) => errors[k]);
      if (first === 'title' || first === 'notes') setTimeout(() => setFocus(first), 0);
    },
  );

  const sheetTitle = isEdit ? 'Edit task' : pickingTemplate ? 'Use a template' : template ? template.name : 'New task';
  const summary = useMemo(() => (template ? templateMeta(template) : ''), [template]);

  return (
    <Sheet
      open={open}
      onOpenChange={onOpenChange}
      title={sheetTitle}
      dirty={formState.isDirty || Boolean(template)}
      onSubmit={pickingTemplate ? (e) => e.preventDefault() : onSubmit}
      footer={
        pickingTemplate ? (
          <Button type="button" variant="secondary" fullWidth onClick={() => setPickingTemplate(false)}>
            Start from scratch
          </Button>
        ) : (
          <Button type="submit" variant="primary" fullWidth loading={saving}>
            {isEdit ? 'Save changes' : 'Add task'}
          </Button>
        )
      }
    >
      {pickingTemplate ? (
        templates.isPending ? (
          <SkeletonRows count={4} />
        ) : templates.error ? (
          <InlineError message="Couldn't load templates." onRetry={() => void templates.refetch()} />
        ) : (
          <ul className={styles.optionList} aria-label="Templates">
            {(templates.data ?? []).map((t) => (
              <li key={t.id}>
                <button
                  type="button"
                  className={styles.option}
                  onClick={() => {
                    setTemplate(t);
                    // The Title field is hidden for a template, but the schema still checks it.
                    setValue('title', t.name, { shouldDirty: true });
                    setValue('dueDate', defaultDate ?? today, { shouldDirty: true });
                    setPickingTemplate(false);
                  }}
                >
                  <span className={styles.metaIcon}>
                    <ListChecks size={20} strokeWidth={1.75} aria-hidden />
                    {t.name}
                  </span>
                  <span className={styles.optionMeta}>
                    {templateMeta(t)}
                  </span>
                </button>
              </li>
            ))}
          </ul>
        )
      ) : (
        <div className={formStyles.steps} style={{ gap: 'var(--space-4)' }}>
          {template ? (
            <div>
              <p className="t-small t-secondary">{summary}</p>
              <p className="t-small">{template.steps.join(' → ')}</p>
            </div>
          ) : (
            <>
              {!isEdit ? (
                <div>
                  <Button type="button" variant="ghost" size="sm" icon={ListChecks} onClick={() => setPickingTemplate(true)}>
                    Use a template
                  </Button>
                </div>
              ) : null}
              <TextField label="Title" autoComplete="off" maxLength={120} {...register('title')} error={formState.errors.title?.message} />
            </>
          )}
          <Controller
            control={control}
            name="dueDate"
            render={({ field, fieldState }) => <DueDateField date={field.value} onDateChange={(d) => field.onChange(d)} today={today} allowNone={!template} error={fieldState.error?.message} />}
          />
          <Controller control={control} name="dueTime" render={({ field, fieldState }) => <TimeField value={field.value} onChange={field.onChange} error={fieldState.error?.message} />} />
          {!template ? (
            <Controller
              control={control}
              name="priority"
              render={({ field }) => (
                <SegmentedControl<Priority>
                  label="Priority"
                  value={field.value}
                  onChange={field.onChange}
                  options={[
                    { value: 'LOW', label: 'Low' },
                    { value: 'MEDIUM', label: 'Medium' },
                    { value: 'HIGH', label: 'High' },
                  ]}
                />
              )}
            />
          ) : null}

          <button type="button" className={formStyles.disclosure} aria-expanded={moreOpen} aria-controls="task-more" onClick={() => setMoreOpen((o) => !o)}>
            More options
            <ChevronDown size={20} strokeWidth={1.75} aria-hidden />
          </button>
          {moreOpen ? (
            <div id="task-more" className={formStyles.steps} style={{ gap: 'var(--space-4)' }}>
              <Controller
                control={control}
                name="reminderOffsetMinutes"
                render={({ field }) => <ReminderField value={field.value} onChange={field.onChange} disabled={!dueTime} />}
              />
              {!template ? (
                <>
                  <Controller
                    control={control}
                    name="recurrence"
                    render={({ field, fieldState }) => (
                      <RecurrenceField value={field.value as Recurrence} onChange={(r) => field.onChange(r)} anchorDate={dueDate ?? today} error={fieldState.error?.message ?? formState.errors.recurrence?.root?.message} />
                    )}
                  />
                  <TextAreaField label="Notes" optional rows={3} maxLength={1000} {...register('notes')} error={formState.errors.notes?.message} />
                  <fieldset className={formStyles.group}>
                    <legend className={formStyles.legend}>
                      Steps <span className={formStyles.optional}>(optional)</span>
                    </legend>
                    <p className={formStyles.helper}>Each step unlocks when the one before it is done.</p>
                    <ol className={formStyles.steps}>
                      {steps.fields.map((f, i) => (
                        <li key={f.id} className={formStyles.stepRow}>
                          <span className={formStyles.stepNumber} aria-hidden>
                            {i + 1}.
                          </span>
                          <TextField label={`Step ${i + 1}`} hideLabel maxLength={80} {...register(`steps.${i}.title`)} error={formState.errors.steps?.[i]?.title?.message} />
                          <IconButton icon={ArrowUp} label={`Move step ${i + 1} up`} disabled={i === 0} onClick={() => steps.move(i, i - 1)} showTooltip={false} />
                          <IconButton icon={ArrowDown} label={`Move step ${i + 1} down`} disabled={i === steps.fields.length - 1} onClick={() => steps.move(i, i + 1)} showTooltip={false} />
                          <IconButton icon={X} label={`Remove step ${i + 1}`} onClick={() => steps.remove(i)} showTooltip={false} />
                        </li>
                      ))}
                    </ol>
                    {steps.fields.length < 10 ? (
                      <div>
                        <Button type="button" variant="ghost" size="sm" icon={Plus} onClick={() => steps.append({ title: '' }, { shouldFocus: true })}>
                          Add step
                        </Button>
                      </div>
                    ) : null}
                  </fieldset>
                </>
              ) : null}
            </div>
          ) : null}

          {isRecurringEdit ? (
            <Controller
              control={control}
              name="scope"
              render={({ field }) => (
                <SegmentedControl<'THIS' | 'FUTURE'>
                  label="Apply changes to"
                  value={field.value}
                  onChange={field.onChange}
                  options={[
                    { value: 'THIS', label: 'This one' },
                    { value: 'FUTURE', label: 'This and future' },
                  ]}
                />
              )}
            />
          ) : null}
        </div>
      )}
    </Sheet>
  );
}

/** "4 steps · Every day", or just "4 steps" when the template doesn't repeat. */
function templateMeta(t: TaskTemplate): string {
  return [`${t.steps.length} steps`, formatRecurrence(t.defaultRecurrence)].filter(Boolean).join(' · ');
}
