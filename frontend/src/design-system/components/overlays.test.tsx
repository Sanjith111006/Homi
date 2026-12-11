import { describe, expect, it, vi } from 'vitest';
import { act, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { useState } from 'react';
import { Package } from 'lucide-react';
import { expectNoAxeViolations, renderUI } from '@/test/ui';
import { Button, ConfirmDialog, Sheet, useToast, type ToastOptions } from '@/design-system';

describe('Sheet (DESIGN §7.18)', () => {
  function Harness({ dirty = false, onSubmit }: { dirty?: boolean; onSubmit?: (e: React.FormEvent<HTMLFormElement>) => void }) {
    const [open, setOpen] = useState(false);
    return (
      <>
        <Button onClick={() => setOpen(true)}>New chore</Button>
        <Sheet open={open} onOpenChange={setOpen} title="New chore" dirty={dirty} onSubmit={onSubmit} footer={<Button type="submit">Add chore</Button>}>
          <label>
            Chore <input />
          </label>
        </Sheet>
      </>
    );
  }

  it('opens as a named dialog and returns focus to the trigger on close', async () => {
    renderUI(<Harness />);
    const trigger = screen.getByRole('button', { name: 'New chore' });
    await userEvent.click(trigger);
    const dialog = screen.getByRole('dialog', { name: 'New chore' });
    await expectNoAxeViolations();
    await userEvent.click(within(dialog).getByRole('button', { name: 'Close' }));
    expect(screen.queryByRole('dialog')).toBeNull();
    await waitFor(() => expect(trigger).toHaveFocus());
  });

  it('closes on Escape when clean', async () => {
    renderUI(<Harness />);
    await userEvent.click(screen.getByRole('button', { name: 'New chore' }));
    await userEvent.keyboard('{Escape}');
    expect(screen.queryByRole('dialog')).toBeNull();
  });

  it('asks before discarding changes', async () => {
    renderUI(<Harness dirty />);
    await userEvent.click(screen.getByRole('button', { name: 'New chore' }));
    await userEvent.keyboard('{Escape}');
    const prompt = screen.getByRole('alertdialog', { name: 'Discard changes?' });
    await userEvent.click(within(prompt).getByRole('button', { name: 'Keep editing' }));
    expect(screen.getByRole('dialog', { name: 'New chore' })).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Close' }));
    await userEvent.click(screen.getByRole('button', { name: 'Discard' }));
    expect(screen.queryByRole('dialog')).toBeNull();
  });

  it('wraps body and footer in a form when onSubmit is given', async () => {
    const onSubmit = vi.fn((e: React.FormEvent<HTMLFormElement>) => e.preventDefault());
    renderUI(<Harness onSubmit={onSubmit} />);
    await userEvent.click(screen.getByRole('button', { name: 'New chore' }));
    await userEvent.type(screen.getByRole('textbox', { name: 'Chore' }), 'Dust shelves{Enter}');
    expect(onSubmit).toHaveBeenCalledOnce();
  });
});

describe('ConfirmDialog (DESIGN §7.18)', () => {
  function Harness({ onConfirm }: { onConfirm: () => void }) {
    const [open, setOpen] = useState(true);
    return <ConfirmDialog open={open} onOpenChange={setOpen} title="Delete ‘Clean bathroom’?" description="Its history stays." confirmLabel="Delete" onConfirm={onConfirm} />;
  }

  it('is a named, described alert dialog with Cancel and the action', async () => {
    const onConfirm = vi.fn();
    renderUI(<Harness onConfirm={onConfirm} />);
    const dialog = screen.getByRole('alertdialog', { name: 'Delete ‘Clean bathroom’?' });
    expect(dialog).toHaveAccessibleDescription('Its history stays.');
    await expectNoAxeViolations();
    await userEvent.click(within(dialog).getByRole('button', { name: 'Delete' }));
    expect(onConfirm).toHaveBeenCalledOnce();
    await userEvent.click(within(dialog).getByRole('button', { name: 'Cancel' }));
    expect(screen.queryByRole('alertdialog')).toBeNull();
  });

  it('disables the action while loading or blocked', () => {
    renderUI(<ConfirmDialog open onOpenChange={() => undefined} title="Delete household?" description="Type its name." confirmLabel="Delete" onConfirm={() => undefined} confirmDisabled />);
    expect(screen.getByRole('button', { name: 'Delete' })).toBeDisabled();
  });
});

describe('Toast (DESIGN §7.19, §13.4)', () => {
  function Trigger({ options }: { options: ToastOptions }) {
    const toast = useToast();
    return <Button onClick={() => toast.show(options)}>Show</Button>;
  }

  it('announces feedback politely and leaves after 3 seconds', async () => {
    vi.useFakeTimers({ shouldAdvanceTime: true });
    try {
      renderUI(<Trigger options={{ message: 'Task added', tone: 'success' }} />, { toasts: true });
      await userEvent.click(screen.getByRole('button', { name: 'Show' }));
      expect(screen.getByRole('status')).toHaveTextContent('Task added');
      expect(screen.getByRole('alert')).toBeEmptyDOMElement();
      act(() => vi.advanceTimersByTime(3300));
      expect(screen.getByRole('status')).toBeEmptyDOMElement();
    } finally {
      vi.useRealTimers();
    }
  });

  it('announces errors assertively', async () => {
    renderUI(<Trigger options={{ message: "Couldn't save. Try again.", tone: 'error' }} />, { toasts: true });
    await userEvent.click(screen.getByRole('button', { name: 'Show' }));
    expect(screen.getByRole('alert')).toHaveTextContent("Couldn't save. Try again.");
    expect(screen.getByRole('status')).toBeEmptyDOMElement();
  });

  it('runs Undo once and lists linked changes', async () => {
    const onAction = vi.fn();
    renderUI(<Trigger options={{ message: 'Done', lines: [{ icon: Package, text: 'Pantry: milk −1 L' }], action: { label: 'Undo', onAction, isUndo: true } }} />, { toasts: true });
    await userEvent.click(screen.getByRole('button', { name: 'Show' }));
    const status = screen.getByRole('status');
    expect(within(status).getByRole('listitem')).toHaveTextContent('Pantry: milk −1 L');
    await userEvent.click(within(status).getByRole('button', { name: 'Undo' }));
    expect(onAction).toHaveBeenCalledOnce();
    await expectNoAxeViolations();
  });

  it('can be dismissed, and a new toast replaces the old one', async () => {
    function Two() {
      const toast = useToast();
      return (
        <>
          <Button onClick={() => toast.show({ message: 'First' })}>One</Button>
          <Button onClick={() => toast.show({ message: 'Second' })}>Two</Button>
        </>
      );
    }
    renderUI(<Two />, { toasts: true });
    await userEvent.click(screen.getByRole('button', { name: 'One' }));
    await userEvent.click(screen.getByRole('button', { name: 'Two' }));
    expect(screen.getByRole('status')).toHaveTextContent('Second');
    expect(screen.queryByText('First')).toBeNull();
    await userEvent.click(screen.getByRole('button', { name: 'Dismiss' }));
    await act(() => new Promise((r) => setTimeout(r, 250)));
    expect(screen.getByRole('status')).toBeEmptyDOMElement();
  });

  it('throws outside the provider', () => {
    vi.spyOn(console, 'error').mockImplementation(() => undefined);
    expect(() => renderUI(<Trigger options={{ message: 'x' }} />)).toThrow('useToast must be used inside ToastProvider');
    vi.mocked(console.error).mockRestore();
  });
});
