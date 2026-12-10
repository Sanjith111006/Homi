import { useMemo, useState } from 'react';
import { CircleAlert, History, Plus, SprayCan, UserRound } from 'lucide-react';
import type { ChoreCategory, ChoreOccurrence, ChoreOccurrenceStatus } from '@/api/contract';
import {
  Avatar,
  Button,
  ChipRow,
  EmptyState,
  ErrorState,
  Fab,
  FilterChip,
  FilteredEmpty,
  LinkButton,
  ListContainer,
  LoadingState,
  PageHeader,
  SectionHeading,
  SkeletonRows,
  TabPanel,
  Tabs,
  useToast,
} from '@/design-system';
import { page } from '@/app/layout/page';
import { useToday } from '@/app/hooks/useToday';
import { useMembers } from '@/features/household';
import { NotificationBell } from '@/features/notifications';
import { errorMessage } from '@/lib/errors/messages';
import { addDays, formatFullDate, startOfWeek } from '@/lib/format/dates';
import { CHORE_CATEGORY_LABELS, firstName } from '@/lib/format/labels';
import { useSessionState } from '@/lib/hooks/useSessionState';
import { useChore, useChoreOccurrences, useChores, useCompleteOccurrence, useReopenOccurrence } from '../api/queries';
import { ChoreFormSheet } from '../components/ChoreFormSheet';
import { ChoreRescheduleSheet } from '../components/ChoreRescheduleSheet';
import { ChoreRow } from '../components/ChoreRow';
import styles from '../components/homecare.module.css';

type TabValue = 'today' | 'week';
interface Filters {
  assignees: string[];
  categories: ChoreCategory[];
  statuses: ChoreOccurrenceStatus[];
}
const NO_FILTERS: Filters = { assignees: [], categories: [], statuses: [] };

/** S11 HomeCare board (DESIGN §15.4). */
export function HomeCarePage() {
  const today = useToday();
  const members = useMembers();
  const toast = useToast();
  const [tab, setTab] = useSessionState<TabValue>('homecare.tab', 'today');
  const [filters, setFilters] = useSessionState<Filters>('homecare.filters', NO_FILTERS);
  const [form, setForm] = useState<{ open: boolean; choreId: string | null }>({ open: false, choreId: null });
  const [rescheduling, setRescheduling] = useState<ChoreOccurrence | null>(null);
  const editing = useChore(form.choreId);

  const weekStart = startOfWeek(today);
  const range = tab === 'today' ? { from: addDays(today, -7), to: today } : { from: weekStart, to: addDays(weekStart, 6) };
  const occurrences = useChoreOccurrences({ ...range, assignee: filters.assignees, category: filters.categories, status: filters.statuses });
  const allChores = useChores();
  const complete = useCompleteOccurrence();
  const reopen = useReopenOccurrence();

  const anyFilter = filters.assignees.length + filters.categories.length + filters.statuses.length > 0;
  const toggle = <T,>(list: T[], v: T) => (list.includes(v) ? list.filter((x) => x !== v) : [...list, v]);
  const list = useMemo(() => occurrences.data ?? [], [occurrences.data]);

  const todayGroups = useMemo(() => {
    const overdue = list.filter((o) => o.status !== 'DONE' && (o.isOverdue || o.status === 'MISSED' || o.dueDate < today));
    const pending = list.filter((o) => o.status === 'PENDING' && o.dueDate === today && !o.isOverdue);
    const done = list.filter((o) => o.status === 'DONE' && o.dueDate === today);
    return { overdue, pending, done };
  }, [list, today]);

  const weekDays = useMemo(
    () =>
      Array.from({ length: 7 }, (_, i) => addDays(weekStart, i))
        .map((d) => ({ date: d, items: list.filter((o) => o.dueDate === d) }))
        .filter((d) => d.items.length),
    [list, weekStart],
  );

  const weekCounts = useMemo(
    () =>
      members
        .map((m) => ({ member: m, done: list.filter((o) => o.status === 'DONE' && o.completedBy?.id === m.userId).length }))
        .filter((x) => x.done > 0),
    [list, members],
  );

  const toggleDone = (o: ChoreOccurrence, done: boolean) => (done ? complete : reopen).mutate(o.id, { onError: (e) => toast.show({ message: errorMessage(e), tone: 'error' }) });

  const row = (o: ChoreOccurrence, showDate = false) => (
    <ChoreRow
      key={o.id}
      occurrence={o}
      today={today}
      showDate={showDate}
      onToggle={(d) => toggleDone(o, d)}
      onOpen={() => setForm({ open: true, choreId: o.choreId })}
      trailing={
        o.status === 'MISSED' || (o.status === 'PENDING' && o.dueDate < today) ? (
          <Button variant="ghost" size="sm" onClick={() => setRescheduling(o)}>
            Reschedule
          </Button>
        ) : null
      }
    />
  );

  const noChores = allChores.isSuccess && allChores.data.length === 0;
  const openNew = () => setForm({ open: true, choreId: null });

  const body = () => {
    if (occurrences.isPending || allChores.isPending)
      return (
        <LoadingState>
          <SkeletonRows count={6} />
        </LoadingState>
      );
    if (occurrences.error) return <ErrorState title="Couldn't load chores" reason={errorMessage(occurrences.error)} onRetry={() => void occurrences.refetch()} />;
    if (noChores)
      return (
        <EmptyState
          icon={SprayCan}
          title="No chores yet. Share the load!"
          description="Add the jobs that keep the home running and decide who does what."
          action={
            <Button variant="primary" icon={Plus} onClick={openNew}>
              Add chore
            </Button>
          }
        />
      );
    if (tab === 'today') {
      const { overdue, pending, done } = todayGroups;
      if (!overdue.length && !pending.length && !done.length)
        return anyFilter ? <FilteredEmpty title="No chores match these filters." onClear={() => setFilters(NO_FILTERS)} /> : <EmptyState icon={SprayCan} title="Nothing due today." headingLevel={3} />;
      return (
        <>
          {overdue.length ? (
            <section className={styles.group} aria-labelledby="hc-overdue">
              <SectionHeading id="hc-overdue" title="Overdue" count={overdue.length} icon={CircleAlert} tone="danger" level={3} first />
              <ListContainer>{overdue.map((o) => row(o, true))}</ListContainer>
            </section>
          ) : null}
          {pending.length ? (
            <section className={styles.group} aria-labelledby="hc-pending">
              <SectionHeading id="hc-pending" title="Pending" count={pending.length} level={3} first={!overdue.length} />
              <ListContainer>{pending.map((o) => row(o))}</ListContainer>
            </section>
          ) : null}
          {done.length ? (
            <section className={styles.group} aria-labelledby="hc-done">
              <SectionHeading id="hc-done" title="Done" count={done.length} level={3} first={!overdue.length && !pending.length} />
              <ListContainer>{done.map((o) => row(o))}</ListContainer>
            </section>
          ) : null}
        </>
      );
    }
    if (!weekDays.length) return anyFilter ? <FilteredEmpty title="No chores match these filters." onClear={() => setFilters(NO_FILTERS)} /> : <EmptyState icon={SprayCan} title="Nothing scheduled this week." headingLevel={3} />;
    return weekDays.map((d, i) => (
      <section key={d.date} className={styles.group} aria-labelledby={`hc-${d.date}`}>
        <SectionHeading id={`hc-${d.date}`} title={d.date === today ? `Today · ${formatFullDate(d.date)}` : formatFullDate(d.date)} count={d.items.length} level={3} first={i === 0} />
        <ListContainer>{d.items.map((o) => row(o))}</ListContainer>
      </section>
    ));
  };

  return (
    <div className={page.list}>
      <PageHeader
        title="HomeCare"
        actions={
          <>
            <LinkButton variant="ghost" icon={History} to="/homecare/history">
              History
            </LinkButton>
            <NotificationBell />
          </>
        }
        primaryAction={
          <Button variant="primary" icon={Plus} onClick={openNew}>
            Add chore
          </Button>
        }
      />
      <Tabs<TabValue>
        label="Chore view"
        value={tab}
        onValueChange={setTab}
        tabs={[
          { value: 'today', label: 'Today' },
          { value: 'week', label: 'This week' },
        ]}
      >
        {!noChores ? (
          <div className={styles.filters}>
            <ChipRow label="Filter by person" showClear={anyFilter} onClear={() => setFilters(NO_FILTERS)}>
              <FilterChip label="Everyone" selected={filters.assignees.length === 0} onToggle={() => setFilters((f) => ({ ...f, assignees: [] }))} />
              {members.map((m) => (
                <FilterChip
                  key={m.userId}
                  label={m.isCurrentUser ? 'Me' : firstName(m.name)}
                  leading={<Avatar name={m.name} colourIndex={m.colourIndex} size={24} decorative />}
                  selected={filters.assignees.includes(m.isCurrentUser ? 'me' : m.userId)}
                  onToggle={() => setFilters((f) => ({ ...f, assignees: toggle(f.assignees, m.isCurrentUser ? 'me' : m.userId) }))}
                />
              ))}
              <FilterChip
                label="Unassigned"
                leading={<UserRound size={14} strokeWidth={1.75} aria-hidden />}
                selected={filters.assignees.includes('unassigned')}
                onToggle={() => setFilters((f) => ({ ...f, assignees: toggle(f.assignees, 'unassigned') }))}
              />
            </ChipRow>
            <ChipRow label="Filter by category or status">
              {(['PENDING', 'DONE', 'MISSED'] as ChoreOccurrenceStatus[]).map((s) => (
                <FilterChip key={s} label={s === 'PENDING' ? 'Pending' : s === 'DONE' ? 'Done' : 'Missed'} selected={filters.statuses.includes(s)} onToggle={() => setFilters((f) => ({ ...f, statuses: toggle(f.statuses, s) }))} />
              ))}
              {(Object.keys(CHORE_CATEGORY_LABELS) as ChoreCategory[]).map((c) => (
                <FilterChip key={c} label={CHORE_CATEGORY_LABELS[c]} selected={filters.categories.includes(c)} onToggle={() => setFilters((f) => ({ ...f, categories: toggle(f.categories, c) }))} />
              ))}
            </ChipRow>
          </div>
        ) : null}
        <TabPanel value="today">{tab === 'today' ? body() : null}</TabPanel>
        <TabPanel value="week">
          {tab === 'week' ? (
            <>
              {weekCounts.length ? (
                <ul className={styles.weekStrip} aria-label="Done this week">
                  {weekCounts.map(({ member, done }) => (
                    <li key={member.userId}>
                      <Avatar name={member.name} colourIndex={member.colourIndex} size={24} decorative />
                      <span>
                        <span className="visually-hidden">{member.name}: </span>
                        {done} done
                      </span>
                    </li>
                  ))}
                </ul>
              ) : null}
              {body()}
            </>
          ) : null}
        </TabPanel>
      </Tabs>

      <Fab label="Add chore" onClick={openNew} />
      <ChoreFormSheet
        open={form.open && (form.choreId === null || Boolean(editing.data))}
        chore={form.choreId ? editing.data : null}
        onOpenChange={(open) => setForm((f) => ({ open, choreId: open ? f.choreId : null }))}
      />
      <ChoreRescheduleSheet occurrence={rescheduling} onClose={() => setRescheduling(null)} />
    </div>
  );
}

