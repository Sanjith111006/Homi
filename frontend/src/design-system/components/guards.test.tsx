import { describe, expect, it, vi } from 'vitest';
import { act, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { useState } from 'react';
import { expectNoAxeViolations, renderUI } from '@/test/ui';
import { Button, Checkbox, LoadMore, Sheet, Toggle, TooltipProvider, WriteGuard } from '..';

const REASON = "You're offline. Changes won't be saved.";

describe('WriteGuard (DESIGN §10.3)', () => {
  it('blocks saving controls, says why, and leaves the others alone', async () => {
    const save = vi.fn();
    const open = vi.fn();
    const view = vi.fn();
    renderUI(
      <WriteGuard reason={REASON}>
        <Button write onClick={save}>Save outfit</Button>
        <Button onClick={open}>Add task</Button>
        <Toggle label="Fan" checked={false} onChange={save} />
        <Toggle write={false} label="Show all" checked={false} onChange={view} />
        <Checkbox label="Mop floor" checked={false} onChange={save} />
      </WriteGuard>,
    );
    const button = screen.getByRole('button', { name: 'Save outfit' });
    expect(button).toHaveAttribute('aria-disabled', 'true');
    await userEvent.click(button);
    expect((await screen.findAllByText(REASON)).length).toBeGreaterThan(0);
    await userEvent.click(screen.getByRole('switch', { name: 'Fan' }));
    await userEvent.click(screen.getByRole('checkbox', { name: 'Mop floor' }));
    expect(save).not.toHaveBeenCalled();
    await userEvent.click(screen.getByRole('button', { name: 'Add task' }));
    await userEvent.click(screen.getByRole('switch', { name: 'Show all' }));
    expect(open).toHaveBeenCalledTimes(1);
    expect(view).toHaveBeenCalledTimes(1);
  });

  it('does not submit a form while blocked', async () => {
    const submit = vi.fn((e: React.FormEvent) => e.preventDefault());
    renderUI(
      <WriteGuard reason={REASON}>
        <form onSubmit={submit}>
          <Button type="submit">Add task</Button>
        </form>
      </WriteGuard>,
    );
    await userEvent.click(screen.getByRole('button', { name: 'Add task' }));
    expect(submit).not.toHaveBeenCalled();
  });
});

describe('LoadMore', () => {
  it('shows nothing at the end, a button for more, and a retry after a failure', async () => {
    const more = vi.fn();
    const { rerender, container } = render(<LoadMore hasMore={false} loading={false} onLoadMore={more} />);
    expect(container).toBeEmptyDOMElement();
    rerender(<LoadMore hasMore loading={false} onLoadMore={more} />);
    await userEvent.click(screen.getByRole('button', { name: 'Show more' }));
    rerender(<LoadMore hasMore loading={false} failed onLoadMore={more} />);
    expect(screen.getByText("Couldn't load more.")).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: /try again/i }));
    expect(more).toHaveBeenCalledTimes(2);
    await expectNoAxeViolations(container);
  });
});

describe('Browser Back and sheets (DESIGN §8.6)', () => {
  function Harness({ dirty = false }: { dirty?: boolean }) {
    const [open, setOpen] = useState(false);
    return (
      <TooltipProvider>
        <button type="button" onClick={() => setOpen(true)}>
          Open
        </button>
        <Sheet open={open} onOpenChange={setOpen} title="New task" dirty={dirty}>
          <p>Form</p>
        </Sheet>
      </TooltipProvider>
    );
  }

  it('closes the sheet and stays on the page', async () => {
    const url = window.location.href;
    render(<Harness />);
    await userEvent.click(screen.getByRole('button', { name: 'Open' }));
    expect(screen.getByRole('dialog', { name: 'New task' })).toBeInTheDocument();
    act(() => window.history.back());
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
    expect(window.location.href).toBe(url);
  });

  it('asks before losing unsaved changes', async () => {
    render(<Harness dirty />);
    await userEvent.click(screen.getByRole('button', { name: 'Open' }));
    act(() => window.history.back());
    expect(await screen.findByRole('alertdialog')).toBeInTheDocument();
  });
});
