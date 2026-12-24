import { useEffect, useState } from 'react';
import type { Chore, ChoreCategory, Recurrence } from '@/api/contract';
import { Button, SelectField, Sheet, TextField, Toggle, useToast } from '@/design-system';
import { AssigneePicker, DueDateField, RecurrenceField, TimeField, recurrenceError } from '@/components/forms/pickers';
import { useToday } from '@/app/hooks/useToday';
import { useMembers } from '@/features/household';
import { errorMessage } from '@/lib/errors/messages';
import { CHORE_CATEGORY_LABELS } from '@/lib/format/labels';
import { useCreateChore, useDeleteChore, useUpdateChore } from '../api/queries';
import styles from './homecare.module.css';

interface Draft {
  title: string;
  category: ChoreCategory;
  recurrence: Recurrence;
  startDate: string;
  dueTime: string | null;
  assigneeUserId: string | null;
  active: boolean;
}

/** S12 Chore form (DESIGN §15.4, FR-CHORE-01). */
export function ChoreFormSheet({ open, onOpenChange, chore, onSaved }: { open: boolean; onOpenChange: (o: boolean) => void; chore?: Chore | null; onSaved?: (c: Chore) => void }) {
  const today = useToday();
  const toast = useToast();
  const members = useMembers();
  const create = useCreateChore();
  const update = useUpdateChore();
  const del = useDeleteChore();
  const [draft, setDraft] = useState<Draft>(() => blank(today));
  const [errors, setErrors] = useState<{ title?: string; recurrence?: string }>({});
  const [dirty, setDirty] = useState(false);
  const [confirmDelete, setConfirmDelete] = useState(false);

  useEffect(() => {
    if (!open) return;
    setErrors({});
    setDirty(false);
    setConfirmDelete(false);
    setDraft(
      chore
        ? { title: chore.title, category: chore.category, recurrence: chore.recurrence, startDate: chore.startDate, dueTime: chore.dueTime, assigneeUserId: chore.assignee?.id ?? null, active: chore.active }
        : blank(today),
    );
  }, [open, chore, today]);

  const set = (patch: Partial<Draft>) => {
    setDirty(true);
    setDraft((d) => ({ ...d, ...patch }));
  };

  const save = async () => {
    const next: typeof errors = {};
    if (!draft.title.trim()) next.title = 'Enter a chore name';
    else if (draft.title.trim().length > 120) next.title = 'Keep the name under 120 characters';
    const rErr = recurrenceError(draft.recurrence);
    if (rErr) next.recurrence = rErr;
    setErrors(next);
    if (Object.keys(next).length) {
      if (next.title) document.querySelector<HTMLInputElement>("[data-field=chore-title]")?.focus();
      return;
    }
    const body = { title: draft.title.trim(), category: draft.category, recurrence: draft.recurrence, startDate: draft.startDate, dueTime: draft.dueTime, assigneeUserId: draft.assigneeUserId };
    try {
      const saved = chore ? await update.mutateAsync({ id: chore.id, ...body, active: draft.active, version: chore.version }) : await create.mutateAsync(body);
      toast.show({ message: chore ? 'Chore updated' : 'Chore added', tone: 'success' });
      onOpenChange(false);
      onSaved?.(saved);
    } catch (e) {
      toast.show({ message: errorMessage(e), tone: 'error' });
    }
  };

  const saving = create.isPending || update.isPending;

  return (
    <Sheet
      open={open}
      onOpenChange={onOpenChange}
      title={chore ? 'Edit chore' : 'New chore'}
      dirty={dirty}
      onSubmit={(e) => {
        e.preventDefault();
        void save();
      }}
      footer={
        <Button type="submit" variant="primary" fullWidth loading={saving}>
          {chore ? 'Save changes' : 'Add chore'}
        </Button>
      }
    >
      <div className={styles.form}>
        <TextField data-field="chore-title" label="Chore" placeholder="e.g. Water the plants" maxLength={120} value={draft.title} onChange={(e) => set({ title: e.target.value })} error={errors.title} />
        <SelectField
          label="Category"
          value={draft.category}
          onChange={(e) => set({ category: e.target.value as ChoreCategory })}
          options={(Object.keys(CHORE_CATEGORY_LABELS) as ChoreCategory[]).map((c) => ({ value: c, label: CHORE_CATEGORY_LABELS[c] }))}
        />
        <RecurrenceField value={draft.recurrence} onChange={(recurrence) => set({ recurrence })} anchorDate={draft.startDate} error={errors.recurrence} />
        <DueDateField date={draft.startDate} onDateChange={(d) => d && set({ startDate: d })} today={today} allowNone={false} />
        <TimeField label="Due time" value={draft.dueTime} onChange={(dueTime) => set({ dueTime })} />
        <AssigneePicker members={members} value={draft.assigneeUserId} onChange={(assigneeUserId) => set({ assigneeUserId })} />
        {chore ? <Toggle write={false} label="Active" description="Pause a chore to stop new occurrences without deleting its history." checked={draft.active} onChange={(active) => set({ active })} /> : null}
        {chore?.canDelete ? (
          confirmDelete ? (
            <div className={styles.inlineConfirm} role="alert">
              <p className="t-body">Delete “{chore.title}” for everyone? Its history is removed too.</p>
              <div className={styles.confirmActions}>
                <Button type="button" variant="secondary" onClick={() => setConfirmDelete(false)}>
                  Keep it
                </Button>
                <Button
                  type="button"
                  variant="danger"
                  loading={del.isPending}
                  onClick={() =>
                    del.mutate(chore.id, {
                      onSuccess: () => {
                        toast.show({ message: 'Chore deleted', tone: 'success' });
                        onOpenChange(false);
                      },
                      onError: (e) => toast.show({ message: errorMessage(e), tone: 'error' }),
                    })
                  }
                >
                  Delete
                </Button>
              </div>
            </div>
          ) : (
            <div>
              <Button type="button" variant="dangerGhost" onClick={() => setConfirmDelete(true)}>
                Delete chore
              </Button>
            </div>
          )
        ) : null}
      </div>
    </Sheet>
  );
}

function blank(today: string): Draft {
  return { title: '', category: 'CLEANING', recurrence: { type: 'WEEKLY', weekdays: ['SAT'] }, startDate: today, dueTime: null, assigneeUserId: null, active: true };
}
