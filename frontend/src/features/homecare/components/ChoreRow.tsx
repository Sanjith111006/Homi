import type { ReactNode } from 'react';
import { SprayCan } from 'lucide-react';
import type { ChoreOccurrence } from '@/api/contract';
import { Avatar, Checkbox, ListRow, StatusText } from '@/design-system';
import { formatRelativeDate } from '@/lib/format/dates';
import { refFirstName } from '@/lib/format/labels';
import { formatTime } from '@/lib/format/time';
import { highlightDomId } from '@/lib/hooks/useHighlight';

interface ChoreRowProps {
  occurrence: ChoreOccurrence;
  today: string;
  onToggle: (done: boolean) => void;
  /** Show the HomeCare icon in the meta line (chores inside My Day, DESIGN §15.3). */
  showChoreIcon?: boolean;
  showDate?: boolean;
  highlighted?: boolean;
  trailing?: ReactNode;
  onOpen?: () => void;
}

/** Chore row (DESIGN §7.12): tick, title, due, assignee avatar. Members can only tick their own or unassigned chores. */
export function ChoreRow({ occurrence: o, today, onToggle, showChoreIcon, showDate, highlighted, trailing, onOpen }: ChoreRowProps) {
  const done = o.status === 'DONE';
  const overdue = !done && (o.isOverdue || o.status === 'MISSED');
  const when = [showDate ? formatRelativeDate(o.dueDate, today) : '', formatTime(o.dueTime)].filter(Boolean).join(', ');
  const label = `${o.title}${when ? `, due ${when}` : ''}`;
  return (
    <ListRow
      id={highlightDomId(o.id)}
      highlighted={highlighted}
      done={done}
      leading={
        <Checkbox
          checked={done}
          onChange={onToggle}
          label={label}
          locked={!o.canComplete && !done}
          lockedHint={o.assignee ? `Assigned to ${refFirstName(o.assignee)}` : undefined}
        />
      }
      title={
        onOpen ? (
          <button type="button" onClick={onOpen} className="row-title-button">
            {o.title}
          </button>
        ) : (
          o.title
        )
      }
      meta={[
        showChoreIcon ? (
          <span key="chore" style={{ display: 'inline-flex', alignItems: 'center', gap: 4 }}>
            <SprayCan size={14} strokeWidth={1.75} aria-hidden />
            Chore
          </span>
        ) : null,
        overdue ? (
          <StatusText key="overdue" tone="danger">
            {o.status === 'MISSED' ? 'Missed' : 'Overdue'}
          </StatusText>
        ) : null,
        when || null,
        done && o.completedBy ? `Done by ${refFirstName(o.completedBy)}` : null,
      ]}
      trailing={
        <>
          {trailing}
          <Avatar name={o.assignee?.name ?? null} colourIndex={o.assignee?.colourIndex} size={24} />
        </>
      }
    />
  );
}
