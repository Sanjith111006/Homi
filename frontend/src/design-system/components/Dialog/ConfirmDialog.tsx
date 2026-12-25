import type { ReactNode } from 'react';
import * as Dialog from '@radix-ui/react-dialog';
import { Button } from '../Button';
import styles from './Dialog.module.css';
import { useReturnFocus } from '../../hooks/useReturnFocus';

export interface ConfirmDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  /** The question, naming the item: "Delete 'Clean bathroom'?" (DESIGN §13.3). */
  title: string;
  /** One sentence of consequence. */
  description: ReactNode;
  confirmLabel: string;
  /** The button that changes nothing. Name it when "Cancel" would be unclear, as in "Cancel this meal?". */
  dismissLabel?: string;
  onConfirm: () => void;
  tone?: 'primary' | 'danger';
  loading?: boolean;
  confirmDisabled?: boolean;
  /** Confirming saves something, so it is off while offline. */
  write?: boolean;
  /** Extra content, e.g. a "type the household name" field. */
  children?: ReactNode;
}

/** Confirmations only: permanent, destructive or multi-item changes (DESIGN §2.6, §7.18). */
export function ConfirmDialog({ open, onOpenChange, title, description, confirmLabel, dismissLabel = 'Cancel', onConfirm, tone = 'danger', loading, confirmDisabled, write = true, children }: ConfirmDialogProps) {
  const onCloseAutoFocus = useReturnFocus(open);
  return (
    <Dialog.Root open={open} onOpenChange={onOpenChange}>
      <Dialog.Portal>
        <Dialog.Overlay className={styles.overlay} />
        <Dialog.Content className={styles.dialog} role="alertdialog" onCloseAutoFocus={onCloseAutoFocus}>
          <Dialog.Title className={styles.title}>{title}</Dialog.Title>
          <Dialog.Description className={styles.text}>{description}</Dialog.Description>
          {children}
          <div className={styles.actions}>
            <Dialog.Close asChild>
              <Button variant="secondary">{dismissLabel}</Button>
            </Dialog.Close>
            <Button variant={tone} write={write} onClick={onConfirm} loading={loading} disabled={confirmDisabled}>
              {confirmLabel}
            </Button>
          </div>
        </Dialog.Content>
      </Dialog.Portal>
    </Dialog.Root>
  );
}
