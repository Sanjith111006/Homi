import { useEffect, useState, type FormEvent, type ReactNode } from 'react';
import * as Dialog from '@radix-ui/react-dialog';
import { X } from 'lucide-react';
import { Button } from '../Button';
import { useBackToClose } from '../../hooks/useBackToClose';
import { useReturnFocus } from '../../hooks/useReturnFocus';
import { IconButton } from '../IconButton';
import styles from './Sheet.module.css';

export interface SheetProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  title: string;
  description?: ReactNode;
  children: ReactNode;
  /** Buttons pinned to the bottom (primary last; on mobile it is full width at the bottom). */
  footer?: ReactNode;
  /** When true, closing asks "Discard changes?" first (DESIGN §7.18). */
  dirty?: boolean;
  /** Wraps body and footer in a <form>. */
  onSubmit?: (e: FormEvent<HTMLFormElement>) => void;
}

/**
 * Bottom sheet on mobile, centred modal (560px) from tablet up (DESIGN §7.18, §12.2).
 * Focus is trapped while open and returns to the trigger on close (Radix Dialog).
 * The discard prompt is shown inside the sheet, so two overlays never stack.
 */
export function Sheet({ open, onOpenChange, title, description, children, footer, dirty, onSubmit }: SheetProps) {
  const [confirmDiscard, setConfirmDiscard] = useState(false);
  const onCloseAutoFocus = useReturnFocus(open);

  useEffect(() => {
    if (!open) setConfirmDiscard(false);
  }, [open]);

  const requestClose = () => {
    if (dirty) setConfirmDiscard(true);
    else onOpenChange(false);
  };

  useBackToClose(open, () => {
    requestClose();
    return !dirty;
  });

  const inner = (
    <>
      <div className={styles.body}>{children}</div>
      {confirmDiscard ? (
        <div className={styles.footer} role="alertdialog" aria-label="Discard changes?">
          <div className={styles.discard}>
            <p className={styles.discardText}>Discard changes?</p>
            <div className={styles.discardActions}>
              <Button variant="secondary" onClick={() => setConfirmDiscard(false)}>
                Keep editing
              </Button>
              <Button variant="danger" onClick={() => onOpenChange(false)}>
                Discard
              </Button>
            </div>
          </div>
        </div>
      ) : footer ? (
        <div className={styles.footer}>{footer}</div>
      ) : null}
    </>
  );

  return (
    <Dialog.Root
      open={open}
      onOpenChange={(next) => {
        if (next) onOpenChange(true);
        else requestClose();
      }}
    >
      <Dialog.Portal>
        <Dialog.Overlay className={styles.overlay} />
        <Dialog.Content
          className={styles.sheet}
          onCloseAutoFocus={onCloseAutoFocus}
          onOpenAutoFocus={(e) => {
            // Autofocus the first field on desktop only, so the keyboard doesn't cover the form on mobile (DESIGN §9.1).
            if (window.matchMedia('(max-width: 599px)').matches) {
              e.preventDefault();
              (e.currentTarget as HTMLElement | null)?.focus();
            }
          }}
        >
          <div className={styles.handle} aria-hidden />
          <div className={styles.header}>
            <Dialog.Title className={styles.title}>{title}</Dialog.Title>
            <IconButton icon={X} label="Close" onClick={requestClose} showTooltip={false} />
          </div>
          {description ? <Dialog.Description className={styles.description}>{description}</Dialog.Description> : <Dialog.Description className="visually-hidden">{title}</Dialog.Description>}
          {onSubmit ? (
            <form onSubmit={onSubmit} noValidate style={{ display: 'contents' }}>
              {inner}
            </form>
          ) : (
            inner
          )}
        </Dialog.Content>
      </Dialog.Portal>
    </Dialog.Root>
  );
}
