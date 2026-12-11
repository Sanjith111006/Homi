import * as Popover from '@radix-ui/react-popover';
import { Link2 } from 'lucide-react';
import styles from './HomiTag.module.css';

export interface HomiTagProps {
  /** Why HOMI created this: "Added because Paneer Fried Rice is planned for today." */
  reason: string;
}

/** Marks anything HOMI created automatically. Replaces any "AI" styling (DESIGN §7.13). */
export function HomiTag({ reason }: HomiTagProps) {
  return (
    <Popover.Root>
      <Popover.Trigger className={styles.tag} aria-label="Added by HOMI. Show why">
        <Link2 size={14} strokeWidth={2} aria-hidden />
        HOMI
      </Popover.Trigger>
      <Popover.Portal>
        <Popover.Content side="top" align="end" sideOffset={6} className={styles.popover} aria-label="Added by HOMI">
          <p className={styles.popoverTitle}>
            <Link2 size={14} strokeWidth={2} aria-hidden /> Added by HOMI
          </p>
          <p>{reason}</p>
        </Popover.Content>
      </Popover.Portal>
    </Popover.Root>
  );
}
