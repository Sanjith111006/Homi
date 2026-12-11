import { describe, expect, it, vi } from 'vitest';
import { act, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Plus, TriangleAlert } from 'lucide-react';
import { expectNoAxeViolations, renderUI } from '@/test/ui';
import {
  Avatar,
  AvatarStack,
  Badge,
  Banner,
  Card,
  CardRaised,
  EmptyState,
  ErrorState,
  FilteredEmpty,
  HomiTag,
  InlineError,
  ListContainer,
  ListRow,
  LoadingState,
  MatchMeter,
  PageHeader,
  ProgressBar,
  SectionHeading,
  SkeletonCards,
  SkeletonRows,
  Spinner,
  StatusText,
  mostSevere,
} from '@/design-system';

describe('Avatar (DESIGN §7.9)', () => {
  it('names the member and shows initials', async () => {
    renderUI(<Avatar name="Asha Rao" colourIndex={2} />);
    const img = screen.getByRole('img', { name: 'Asha Rao' });
    expect(img).toHaveTextContent('AR');
    expect(img.style.background).toBe('var(--member-2)');
    await expectNoAxeViolations();
  });

  it('uses one initial for a single name and clamps the colour', () => {
    renderUI(<Avatar name="meera" colourIndex={42} />);
    const img = screen.getByRole('img', { name: 'meera' });
    expect(img).toHaveTextContent('M');
    expect(img.style.background).toBe('var(--member-10)');
  });

  it('shows "Unassigned" without a name and hides itself when decorative', () => {
    const { rerender } = renderUI(<Avatar name={null} />);
    expect(screen.getByRole('img', { name: 'Unassigned' })).toBeInTheDocument();
    rerender(<Avatar name="Ravi Kumar" decorative />);
    expect(screen.queryByRole('img')).toBeNull();
  });

  it('stacks up to three people and counts the rest', () => {
    const people = ['Asha Rao', 'Ravi Kumar', 'Meera Iyer', 'Kiran Das'].map((name, i) => ({ name, colourIndex: i + 1 }));
    renderUI(<AvatarStack people={people} />);
    const stack = screen.getByRole('img', { name: 'Asha Rao, Ravi Kumar, Meera Iyer, Kiran Das' });
    expect(stack).toHaveTextContent('+1');
  });
});

describe('Badge and StatusText (DESIGN §7.8)', () => {
  it('pairs the status with a text label', async () => {
    renderUI(
      <>
        <Badge tone="danger" icon={TriangleAlert}>
          Overdue
        </Badge>
        <StatusText tone="attention">Expires in 2 days</StatusText>
      </>,
    );
    expect(screen.getByText('Overdue')).toBeInTheDocument();
    expect(screen.getByText('Expires in 2 days')).toHaveClass('t-attention');
    await expectNoAxeViolations();
  });

  it('keeps the two most severe badges', () => {
    const items = [{ tone: 'info' as const }, { tone: 'danger' as const }, { tone: 'success' as const }, { tone: 'attention' as const }];
    expect(mostSevere(items).map((i) => i.tone)).toEqual(['danger', 'attention']);
  });
});

describe('Banner (DESIGN §7.19)', () => {
  it('is a status message that can be dismissed', async () => {
    const onDismiss = vi.fn();
    renderUI(<Banner onDismiss={onDismiss}>You're offline. Changes won't be saved.</Banner>);
    expect(screen.getByRole('status')).toHaveTextContent("You're offline");
    await userEvent.click(screen.getByRole('button', { name: 'Dismiss' }));
    expect(onDismiss).toHaveBeenCalledOnce();
    await expectNoAxeViolations();
  });
});

describe('Card and ListContainer (DESIGN §7.10)', () => {
  it('makes the whole card one named link, with raised actions still reachable', async () => {
    const onClick = vi.fn();
    renderUI(
      <Card to="/kitchen/recipes/1" linkLabel="Paneer fried rice">
        <h2>Paneer fried rice</h2>
        <CardRaised>
          <button type="button" onClick={onClick}>
            Cook this
          </button>
        </CardRaised>
      </Card>,
    );
    expect(screen.getByRole('link', { name: 'Paneer fried rice' })).toHaveAttribute('href', '/kitchen/recipes/1');
    await userEvent.click(screen.getByRole('button', { name: 'Cook this' }));
    expect(onClick).toHaveBeenCalledOnce();
    await expectNoAxeViolations();
  });

  it('labels a list', () => {
    renderUI(
      <ListContainer label="Pantry items">
        <li>Milk</li>
      </ListContainer>,
    );
    expect(screen.getByRole('list', { name: 'Pantry items' })).toContainElement(screen.getByText('Milk'));
  });
});

describe('ListRow (DESIGN §7.11)', () => {
  it('joins metadata, skips empty items and links the title', async () => {
    renderUI(
      <ListContainer label="Tasks">
        <ListRow title="Laundry" meta={['8:00 PM', null, '', 'Repeats daily']} to="/day/task/1" linkLabel="Laundry, 0 of 4 steps done" chevron />
      </ListContainer>,
    );
    const row = screen.getByRole('listitem');
    expect(within(row).getByRole('link', { name: 'Laundry, 0 of 4 steps done' })).toHaveAttribute('href', '/day/task/1');
    expect(row).toHaveTextContent('8:00 PMRepeats daily');
    await expectNoAxeViolations();
  });

  it('renders a plain title without a link', () => {
    renderUI(<ListRow as="div" title="Milk" />);
    expect(screen.queryByRole('link')).toBeNull();
    expect(screen.getByText('Milk')).toBeInTheDocument();
  });
});

describe('EmptyState and error states (DESIGN §10.2, §10.3)', () => {
  it('shows a headline, sentence and one action', async () => {
    renderUI(<EmptyState icon={Plus} title="No chores yet. Share the load!" description="Add the jobs that keep the home running." action={<button type="button">Add chore</button>} />);
    expect(screen.getByRole('heading', { level: 2, name: 'No chores yet. Share the load!' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Add chore' })).toBeInTheDocument();
    await expectNoAxeViolations();
  });

  it('offers Clear filters for an empty filter result', async () => {
    const onClear = vi.fn();
    renderUI(<FilteredEmpty title="No items match these filters." onClear={onClear} />);
    await userEvent.click(screen.getByRole('button', { name: 'Clear filters' }));
    expect(onClear).toHaveBeenCalledOnce();
  });

  it('announces a page error and retries', async () => {
    const onRetry = vi.fn();
    renderUI(<ErrorState title="Couldn't load your pantry." reason="Check your connection." onRetry={onRetry} />);
    expect(screen.getByRole('alert')).toHaveTextContent("Couldn't load your pantry.");
    await userEvent.click(screen.getByRole('button', { name: 'Try again' }));
    expect(onRetry).toHaveBeenCalledOnce();
    await expectNoAxeViolations();
  });

  it('keeps 403 and 404 states out of the alert region', () => {
    renderUI(<ErrorState kind="notFound" title="Page not found" />);
    expect(screen.queryByRole('alert')).toBeNull();
  });

  it('shows a compact card error', async () => {
    const onRetry = vi.fn();
    renderUI(<InlineError message="Couldn't load what's next." onRetry={onRetry} />);
    expect(screen.getByRole('alert')).toHaveTextContent("Couldn't load what's next.");
    await userEvent.click(screen.getByRole('button', { name: 'Try again' }));
    expect(onRetry).toHaveBeenCalledOnce();
  });
});

describe('HomiTag (DESIGN §7.13)', () => {
  it('explains why HOMI added something', async () => {
    renderUI(<HomiTag reason="Added because Paneer Fried Rice is planned for today." />);
    await userEvent.click(screen.getByRole('button', { name: 'Added by HOMI. Show why' }));
    expect(await screen.findByText('Added because Paneer Fried Rice is planned for today.')).toBeInTheDocument();
    await expectNoAxeViolations();
  });
});

describe('MatchMeter (DESIGN §7.14)', () => {
  it('speaks the percentage, rounded and clamped', async () => {
    const { rerender } = renderUI(<MatchMeter score={84.6} />);
    expect(screen.getByRole('img', { name: '85 percent match' })).toBeInTheDocument();
    rerender(<MatchMeter score={140} />);
    expect(screen.getByRole('img', { name: '100 percent match' })).toBeInTheDocument();
    await expectNoAxeViolations();
  });

  it('names missing essentials', () => {
    renderUI(<MatchMeter score={70} missingEssential={['paneer', 'rice']} />);
    const meter = screen.getByRole('img', { name: '70 percent match, missing paneer, rice' });
    expect(meter).toHaveTextContent('Missing paneer');
  });
});

describe('ProgressBar and Spinner (DESIGN §7.23)', () => {
  it('reports progress', async () => {
    const { rerender } = renderUI(<ProgressBar value={40} label="Uploading photo" />);
    const bar = screen.getByRole('progressbar', { name: 'Uploading photo' });
    expect(bar).toHaveAttribute('aria-valuenow', '40');
    rerender(<ProgressBar label="Uploading photo" />);
    expect(screen.getByRole('progressbar')).not.toHaveAttribute('aria-valuenow');
    await expectNoAxeViolations();
  });

  it('is silent unless labelled', () => {
    const { rerender } = renderUI(<Spinner />);
    expect(screen.queryByRole('status')).toBeNull();
    rerender(<Spinner label="Saving" />);
    expect(screen.getByRole('status', { name: 'Saving' })).toBeInTheDocument();
  });
});

describe('Skeletons and LoadingState (DESIGN §10.1)', () => {
  it('hides skeletons from assistive tech', () => {
    const { container } = renderUI(
      <>
        <SkeletonRows count={3} />
        <SkeletonCards count={2} />
      </>,
    );
    container.querySelectorAll('[aria-hidden="true"]').forEach((el) => expect(el).toBeInTheDocument());
    expect(screen.queryByRole('img')).toBeNull();
  });

  it('announces loading and adds "Still loading…" after 3 seconds', () => {
    vi.useFakeTimers();
    try {
      renderUI(
        <LoadingState label="Loading pantry">
          <SkeletonRows />
        </LoadingState>,
      );
      expect(screen.getByRole('status')).toHaveTextContent('Loading pantry');
      expect(screen.queryByText('Still loading…')).toBeNull();
      act(() => vi.advanceTimersByTime(3000));
      expect(screen.getByText('Still loading…')).toBeInTheDocument();
    } finally {
      vi.useRealTimers();
    }
  });
});

describe('SectionHeading (DESIGN §5.1)', () => {
  it('renders a heading with a count', async () => {
    renderUI(<SectionHeading title="Overdue" count={2} />);
    expect(screen.getByRole('heading', { level: 2, name: 'Overdue 2' })).toBeInTheDocument();
    await expectNoAxeViolations();
  });

  it('becomes a disclosure button when collapsible', async () => {
    const onToggle = vi.fn();
    renderUI(
      <>
        <SectionHeading title="Completed" count={3} level={3} collapsible={{ expanded: false, onToggle, controls: 'done' }} />
        <div id="done" />
      </>,
    );
    const toggle = screen.getByRole('button', { name: 'Completed 3' });
    expect(toggle).toHaveAttribute('aria-expanded', 'false');
    expect(toggle).toHaveAttribute('aria-controls', 'done');
    await userEvent.click(toggle);
    expect(onToggle).toHaveBeenCalledOnce();
    await expectNoAxeViolations();
  });
});

describe('PageHeader (DESIGN §7.22)', () => {
  it('sets the one h1 and the document title', async () => {
    renderUI(
      <PageHeader title="Pantry" subtitle="12 items" actions={<button type="button">Filter</button>}>
        <p>Below</p>
      </PageHeader>,
    );
    expect(screen.getByRole('heading', { level: 1, name: 'Pantry' })).toBeInTheDocument();
    expect(document.title).toBe('Pantry · HOMI');
    expect(screen.getByText('12 items')).toBeInTheDocument();
    await expectNoAxeViolations();
  });

  it('uses documentTitle when given and shows a back button', () => {
    renderUI(<PageHeader title="Laundry" documentTitle="Task: Laundry" back="/day" />);
    expect(document.title).toBe('Task: Laundry · HOMI');
    expect(screen.getByRole('button', { name: 'Back' })).toBeInTheDocument();
  });
});
