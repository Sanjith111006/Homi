import { describe, expect, it, vi } from 'vitest';
import { act, fireEvent, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { useState } from 'react';
import { Bell, Pencil, Plus, Trash2 } from 'lucide-react';
import { expectNoAxeViolations, mockMediaQuery, renderUI } from '@/test/ui';
import {
  Button,
  ChipGroup,
  ChipRow,
  DateStrip,
  Fab,
  FilterChip,
  IconButton,
  IconLink,
  InputChip,
  LinkButton,
  OverflowMenu,
  QuickPickChip,
  SegmentedControl,
  TabLinks,
  TabPanel,
  Tabs,
  Toggle,
  Tooltip,
} from '@/design-system';

describe('Button (DESIGN §7.1)', () => {
  it('is a plain button by default and calls onClick', async () => {
    const onClick = vi.fn();
    renderUI(
      <Button icon={Plus} onClick={onClick}>
        Add task
      </Button>,
    );
    const button = screen.getByRole('button', { name: 'Add task' });
    expect(button).toHaveAttribute('type', 'button');
    await userEvent.click(button);
    expect(onClick).toHaveBeenCalledOnce();
    await expectNoAxeViolations();
  });

  it('is busy and disabled while loading', async () => {
    const onClick = vi.fn();
    renderUI(
      <Button loading onClick={onClick}>
        Save
      </Button>,
    );
    const button = screen.getByRole('button', { name: 'Save' });
    expect(button).toBeDisabled();
    expect(button).toHaveAttribute('aria-busy', 'true');
    await userEvent.click(button);
    expect(onClick).not.toHaveBeenCalled();
  });

  it('can submit a form', async () => {
    const onSubmit = vi.fn((e: React.FormEvent) => e.preventDefault());
    renderUI(
      <form onSubmit={onSubmit}>
        <Button type="submit">Create household</Button>
      </form>,
    );
    await userEvent.click(screen.getByRole('button', { name: 'Create household' }));
    expect(onSubmit).toHaveBeenCalledOnce();
  });

  it('renders LinkButton as a router link', async () => {
    renderUI(<LinkButton to="/home">Go to Home</LinkButton>);
    expect(screen.getByRole('link', { name: 'Go to Home' })).toHaveAttribute('href', '/home');
    await expectNoAxeViolations();
  });
});

describe('IconButton and IconLink (DESIGN §7.2)', () => {
  it('is named by its label and adds the unread count', async () => {
    const onClick = vi.fn();
    renderUI(<IconButton icon={Bell} label="Notifications" badge={3} onClick={onClick} />);
    const button = screen.getByRole('button', { name: 'Notifications, 3 unread' });
    expect(button).toHaveTextContent('3');
    await userEvent.click(button);
    expect(onClick).toHaveBeenCalledOnce();
    await expectNoAxeViolations();
  });

  it('caps the visible badge at 99+', () => {
    renderUI(<IconButton icon={Bell} label="Notifications" badge={150} showTooltip={false} />);
    expect(screen.getByRole('button', { name: 'Notifications, 150 unread' })).toHaveTextContent('99+');
  });

  it('shows its label as a tooltip on focus', async () => {
    renderUI(<IconButton icon={Pencil} label="Edit" />);
    await userEvent.tab();
    expect(await screen.findByRole('tooltip')).toHaveTextContent('Edit');
  });

  it('links with IconLink', async () => {
    renderUI(<IconLink icon={Bell} label="Notifications" to="/notifications" />);
    expect(screen.getByRole('link', { name: 'Notifications' })).toHaveAttribute('href', '/notifications');
    await expectNoAxeViolations();
  });
});

describe('Tooltip (DESIGN §6.1)', () => {
  it('opens on keyboard focus, not only hover', async () => {
    renderUI(
      <Tooltip content="Notifications are blocked">
        <button type="button">Why?</button>
      </Tooltip>,
    );
    await userEvent.tab();
    expect(await screen.findByRole('tooltip')).toHaveTextContent('Notifications are blocked');
  });
});

describe('Fab (DESIGN §7.3)', () => {
  it('is named and hides while scrolling down', async () => {
    const onClick = vi.fn();
    renderUI(<Fab label="Add task" onClick={onClick} />);
    const fab = screen.getByRole('button', { name: 'Add task' });
    await userEvent.click(fab);
    expect(onClick).toHaveBeenCalledOnce();
    const visibleClass = fab.className;
    act(() => {
      Object.defineProperty(window, 'scrollY', { value: 400, configurable: true });
      window.dispatchEvent(new Event('scroll'));
    });
    expect(fab.className).not.toBe(visibleClass);
    act(() => {
      Object.defineProperty(window, 'scrollY', { value: 0, configurable: true });
      window.dispatchEvent(new Event('scroll'));
    });
    expect(fab.className).toBe(visibleClass);
    await expectNoAxeViolations();
  });
});

describe('Toggle (DESIGN §7.5)', () => {
  function Harness({ disabled }: { disabled?: boolean }) {
    const [on, setOn] = useState(true);
    return <Toggle label="Task reminders" description="A push before each task." checked={on} onChange={setOn} disabled={disabled} />;
  }

  it('is a labelled, described switch', async () => {
    renderUI(<Harness />);
    const sw = screen.getByRole('switch', { name: 'Task reminders' });
    expect(sw).toHaveAccessibleDescription('A push before each task.');
    expect(sw).toBeChecked();
    await userEvent.click(sw);
    expect(sw).not.toBeChecked();
    await userEvent.keyboard(' ');
    expect(sw).toBeChecked();
    await expectNoAxeViolations();
  });

  it('does not change when disabled', async () => {
    renderUI(<Harness disabled />);
    const sw = screen.getByRole('switch', { name: 'Task reminders' });
    await userEvent.click(sw);
    expect(sw).toBeChecked();
  });

  it('uses the label as aria-label when bare', () => {
    renderUI(<Toggle bare label="Kitchen light" checked={false} onChange={() => undefined} />);
    expect(screen.getByRole('switch', { name: 'Kitchen light' })).not.toBeChecked();
  });
});

describe('SegmentedControl (DESIGN §7.5, §13.4)', () => {
  function Harness() {
    const [v, setV] = useState<'LOW' | 'MEDIUM' | 'HIGH'>('MEDIUM');
    return (
      <SegmentedControl
        label="Priority"
        value={v}
        onChange={setV}
        options={[
          { value: 'LOW', label: 'Low' },
          { value: 'MEDIUM', label: 'Medium' },
          { value: 'HIGH', label: 'High' },
        ]}
      />
    );
  }

  it('is a radio group with one Tab stop and arrow keys that wrap', async () => {
    renderUI(<Harness />);
    const group = screen.getByRole('radiogroup', { name: 'Priority' });
    expect(within(group).getByRole('radio', { name: 'Medium' })).toBeChecked();
    expect(within(group).getByRole('radio', { name: 'Low' })).toHaveAttribute('tabindex', '-1');
    await userEvent.tab();
    expect(within(group).getByRole('radio', { name: 'Medium' })).toHaveFocus();
    await userEvent.keyboard('{ArrowRight}');
    expect(within(group).getByRole('radio', { name: 'High' })).toBeChecked();
    expect(within(group).getByRole('radio', { name: 'High' })).toHaveFocus();
    await userEvent.keyboard('{ArrowRight}');
    expect(within(group).getByRole('radio', { name: 'Low' })).toBeChecked();
    await userEvent.click(within(group).getByRole('radio', { name: 'High' }));
    expect(within(group).getByRole('radio', { name: 'High' })).toBeChecked();
    await expectNoAxeViolations();
  });
});

describe('Chips (DESIGN §7.7)', () => {
  it('toggles a filter chip and reads its count with a space', async () => {
    const onToggle = vi.fn();
    renderUI(
      <ChipRow label="Filter by status" showClear onClear={() => undefined}>
        <FilterChip label="Pending" count={4} selected onToggle={onToggle} />
      </ChipRow>,
    );
    const group = screen.getByRole('group', { name: 'Filter by status' });
    const chip = within(group).getByRole('button', { name: 'Pending 4' });
    expect(chip).toHaveAttribute('aria-pressed', 'true');
    await userEvent.click(chip);
    expect(onToggle).toHaveBeenCalledOnce();
    expect(within(group).getByRole('button', { name: 'Clear filters' })).toBeInTheDocument();
    await expectNoAxeViolations();
  });

  it('hides Clear filters when nothing is filtered', () => {
    renderUI(
      <ChipRow label="Filter by person">
        <FilterChip label="Everyone" selected={false} onToggle={() => undefined} />
      </ChipRow>,
    );
    expect(screen.queryByRole('button', { name: 'Clear filters' })).toBeNull();
  });

  it('marks a quick pick as current only for assistive tech', async () => {
    const onPick = vi.fn();
    renderUI(
      <ChipGroup label="Date">
        <QuickPickChip label="Today" current onPick={onPick} />
        <QuickPickChip label="Tomorrow" onPick={onPick} />
      </ChipGroup>,
    );
    expect(screen.getByRole('button', { name: 'Today' })).toHaveAttribute('aria-pressed', 'true');
    expect(screen.getByRole('button', { name: 'Tomorrow' })).not.toHaveAttribute('aria-pressed');
    await userEvent.click(screen.getByRole('button', { name: 'Tomorrow' }));
    expect(onPick).toHaveBeenCalledOnce();
    await expectNoAxeViolations();
  });

  it('removes an input chip', async () => {
    const onRemove = vi.fn();
    renderUI(<InputChip label="Indian" onRemove={onRemove} />);
    await userEvent.click(screen.getByRole('button', { name: 'Remove Indian' }));
    expect(onRemove).toHaveBeenCalledOnce();
  });
});

describe('Tabs (DESIGN §7.20)', () => {
  function Harness() {
    const [tab, setTab] = useState<'today' | 'week'>('today');
    return (
      <Tabs
        label="Chore view"
        value={tab}
        onValueChange={setTab}
        tabs={[
          { value: 'today', label: 'Today', count: 3 },
          { value: 'week', label: 'This week' },
        ]}
      >
        <TabPanel value="today">Today's chores</TabPanel>
        <TabPanel value="week">This week's chores</TabPanel>
      </Tabs>
    );
  }

  it('switches panels with click and arrow keys', async () => {
    renderUI(<Harness />);
    const list = screen.getByRole('tablist', { name: 'Chore view' });
    expect(within(list).getByRole('tab', { name: 'Today 3' })).toHaveAttribute('aria-selected', 'true');
    expect(screen.getByRole('tabpanel')).toHaveTextContent("Today's chores");
    await userEvent.click(within(list).getByRole('tab', { name: 'This week' }));
    expect(screen.getByRole('tabpanel')).toHaveTextContent("This week's chores");
    await userEvent.keyboard('{ArrowLeft}');
    expect(within(list).getByRole('tab', { name: 'Today 3' })).toHaveFocus();
    await expectNoAxeViolations();
  });

  it('marks the current route in TabLinks', async () => {
    renderUI(
      <TabLinks
        label="Kitchen"
        links={[
          { to: '/kitchen/pantry', label: 'Pantry' },
          { to: '/kitchen/shopping', label: 'Shopping', count: 5 },
        ]}
      />,
      { route: '/kitchen/shopping' },
    );
    const nav = screen.getByRole('navigation', { name: 'Kitchen' });
    expect(within(nav).getByRole('link', { name: 'Shopping 5 to buy' })).toHaveAttribute('aria-current', 'page');
    expect(within(nav).getByRole('link', { name: 'Pantry' })).not.toHaveAttribute('aria-current');
    await expectNoAxeViolations();
  });
});

describe('DateStrip (DESIGN §7.21)', () => {
  function Harness({ start = '2026-12-11' }: { start?: string }) {
    const [date, setDate] = useState(start);
    return <DateStrip selected={date} today="2026-12-11" onSelect={setDate} overdueDates={['2026-12-09']} />;
  }

  it('shows seven days whose names start with their visible text', async () => {
    renderUI(<Harness />);
    const strip = screen.getByRole('listbox', { name: 'Choose a day' });
    const options = within(strip).getAllByRole('option');
    expect(options).toHaveLength(7);
    expect(options[3]).toHaveAccessibleName('Fri 11 December, today');
    expect(options[3]).toHaveAttribute('aria-selected', 'true');
    expect(within(strip).getByRole('option', { name: 'Wed 9 December, has overdue items' })).toBeInTheDocument();
    await expectNoAxeViolations();
  });

  it('has one Tab stop and moves with the arrow keys', async () => {
    renderUI(<Harness />);
    const strip = screen.getByRole('listbox');
    expect(within(strip).getAllByRole('option').filter((o) => o.tabIndex === 0)).toHaveLength(1);
    await userEvent.tab();
    expect(within(strip).getByRole('option', { name: /^Fri 11/ })).toHaveFocus();
    await userEvent.keyboard('{ArrowRight}');
    const sat = within(strip).getByRole('option', { name: /^Sat 12/ });
    expect(sat).toHaveAttribute('aria-selected', 'true');
    expect(sat).toHaveFocus();
    await userEvent.keyboard('{ArrowLeft}{ArrowLeft}');
    expect(within(strip).getByRole('option', { name: /^Thu 10/ })).toHaveFocus();
  });

  it('offers a Today shortcut away from today', async () => {
    renderUI(<Harness start="2026-12-20" />);
    await userEvent.click(screen.getByRole('button', { name: 'Today' }));
    expect(screen.getByRole('option', { name: /^Fri 11 December, today/ })).toHaveAttribute('aria-selected', 'true');
    expect(screen.queryByRole('button', { name: 'Today' })).toBeNull();
  });

  it('accepts a date from the picker', () => {
    const onSelect = vi.fn();
    const { container } = renderUI(<DateStrip selected="2026-12-11" today="2026-12-11" onSelect={onSelect} />);
    const input = container.querySelector('input[type="date"]');
    if (!input) throw new Error('missing date input');
    fireEvent.change(input, { target: { value: '2027-01-05' } });
    expect(onSelect).toHaveBeenCalledWith('2027-01-05');
  });
});

describe('OverflowMenu (DESIGN §7.18)', () => {
  const items = (onEdit: () => void, onDelete: () => void) => [
    { label: 'Edit', icon: Pencil, onSelect: onEdit },
    { label: 'Hidden', onSelect: () => undefined, hidden: true },
    { label: 'Delete', icon: Trash2, onSelect: onDelete, danger: true },
  ];

  it('opens a menu of visible actions on desktop', async () => {
    const onEdit = vi.fn();
    renderUI(<OverflowMenu label="More actions for Milk" items={items(onEdit, vi.fn())} />);
    await userEvent.click(screen.getByRole('button', { name: 'More actions for Milk' }));
    const menu = await screen.findByRole('menu');
    expect(within(menu).getAllByRole('menuitem').map((i) => i.textContent)).toEqual(['Edit', 'Delete']);
    await userEvent.click(within(menu).getByRole('menuitem', { name: 'Edit' }));
    expect(onEdit).toHaveBeenCalledOnce();
  });

  it('opens a bottom sheet list on mobile', async () => {
    const restore = mockMediaQuery('max-width: 599px');
    try {
      const onDelete = vi.fn();
      renderUI(<OverflowMenu label="More actions for Milk" items={items(vi.fn(), onDelete)} />);
      await userEvent.click(screen.getByRole('button', { name: 'More actions for Milk' }));
      const sheet = await screen.findByRole('dialog', { name: 'More actions for Milk' });
      await userEvent.click(within(sheet).getByRole('button', { name: 'Delete' }));
      expect(onDelete).toHaveBeenCalledOnce();
      expect(screen.queryByRole('dialog')).toBeNull();
    } finally {
      restore();
    }
  });

  it('renders nothing when every item is hidden', () => {
    const { container } = renderUI(<OverflowMenu label="More" items={[{ label: 'x', onSelect: () => undefined, hidden: true }]} />);
    expect(container).toBeEmptyDOMElement();
  });
});
