import { CookingPot, Repeat } from 'lucide-react';
import type { Task } from '@/api/contract';
import { Badge, Button, Checkbox, ListRow, StatusText } from '@/design-system';
import { formatRelativeDate } from '@/lib/format/dates';
import { dueState, formatTime } from '@/lib/format/time';
import { highlightDomId } from '@/lib/hooks/useHighlight';
import styles from './tasks.module.css';

interface TaskRowProps {
  task: Task;
  today: string;
  onToggle: (done: boolean) => void;
  onReschedule?: () => void;
  highlighted?: boolean;
}

/** Task row (DESIGN §7.12): tick, title, due/overdue, steps progress, repeat and priority markers. */
export function TaskRow({ task, today, onToggle, onReschedule, highlighted }: TaskRowProps) {
  const done = task.status === 'DONE';
  const due = done ? { kind: 'none' as const, label: '' } : dueState(task.dueDate, task.dueTime, task.isOverdue);
  const dateLabel = task.dueDate && task.dueDate !== today ? formatRelativeDate(task.dueDate, today) : '';
  const when = [dateLabel, formatTime(task.dueTime)].filter(Boolean).join(', ');
  const hasSteps = task.stepProgress.total > 0;
  const firstPending = task.steps.find((s) => s.status === 'PENDING');
  return (
    <ListRow
      id={highlightDomId(task.id)}
      highlighted={highlighted}
      done={done}
      to={`/day/task/${task.id}`}
      linkLabel={`${task.title}${hasSteps ? `, ${task.stepProgress.done} of ${task.stepProgress.total} steps done` : ''}`}
      leading={
        <Checkbox
          checked={done}
          onChange={onToggle}
          label={`${task.title}${when ? `, due ${when}` : ''}`}
          locked={hasSteps && !done && Boolean(firstPending)}
          lockedHint={firstPending ? `Finish the steps first. Next: ${firstPending.title}` : undefined}
        />
      }
      title={task.title}
      strongTitle={task.priority === 'HIGH' && !done}
      meta={[
        due.kind === 'overdue' ? (
          <StatusText key="o" tone="danger">
            {due.label}
          </StatusText>
        ) : due.kind === 'soon' ? (
          <StatusText key="s" tone="attention">
            {due.label}
          </StatusText>
        ) : null,
        when || null,
        hasSteps ? `${task.stepProgress.done} of ${task.stepProgress.total} steps` : null,
        task.mealPlanId ? (
          <span key="cook" className={styles.metaIcon}>
            <CookingPot size={14} strokeWidth={1.75} aria-hidden />
            Cooking
          </span>
        ) : null,
        task.recurrence.type !== 'NONE' ? (
          <span key="rep" className={styles.metaIcon}>
            <Repeat size={14} strokeWidth={1.75} aria-hidden />
            <span className="visually-hidden">Repeats</span>
          </span>
        ) : null,
      ]}
      trailing={
        <>
          {task.priority === 'HIGH' && !done ? <Badge tone="danger">High</Badge> : null}
          {task.isOverdue && !done && onReschedule ? (
            <Button variant="ghost" size="sm" onClick={onReschedule}>
              Reschedule
            </Button>
          ) : null}
        </>
      }
    />
  );
}
