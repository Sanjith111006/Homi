import { useState } from 'react';
import * as Dropdown from '@radix-ui/react-dropdown-menu';
import * as Dialog from '@radix-ui/react-dialog';
import { EllipsisVertical, type LucideIcon } from 'lucide-react';
import { IconButton } from '../IconButton';
import { useIsMobile } from '../../hooks/useMediaQuery';
import { useWriteBlocked } from '../WriteGuard';
import styles from './OverflowMenu.module.css';

export interface MenuItem {
  label: string;
  icon?: LucideIcon;
  onSelect: () => void;
  danger?: boolean;
  hidden?: boolean;
  /** Saves something at once, so it is off while offline. */
  write?: boolean;
}

export interface OverflowMenuProps {
  /** Accessible label of the trigger, naming the item: "More actions for Milk". */
  label: string;
  items: MenuItem[];
  icon?: LucideIcon;
}

/** Secondary item actions: bottom sheet list on mobile, anchored dropdown on larger screens (DESIGN §7.18). */
export function OverflowMenu({ label, items, icon = EllipsisVertical }: OverflowMenuProps) {
  const isMobile = useIsMobile();
  const [open, setOpen] = useState(false);
  const blocked = useWriteBlocked() !== null;
  const visible = items.filter((i) => !i.hidden);
  if (visible.length === 0) return null;

  const renderIcon = (Icon?: LucideIcon) => (Icon ? <Icon size={20} strokeWidth={1.75} aria-hidden /> : null);

  if (isMobile) {
    return (
      <Dialog.Root open={open} onOpenChange={setOpen}>
        <Dialog.Trigger asChild>
          <IconButton icon={icon} label={label} showTooltip={false} />
        </Dialog.Trigger>
        <Dialog.Portal>
          <Dialog.Overlay className={styles.sheetOverlay} />
          <Dialog.Content className={styles.sheet}>
            <div className={styles.handle} aria-hidden />
            <Dialog.Title className="visually-hidden">{label}</Dialog.Title>
            <Dialog.Description className="visually-hidden">Choose an action</Dialog.Description>
            <ul>
              {visible.map((item) => (
                <li key={item.label}>
                  <button
                    type="button"
                    disabled={item.write && blocked}
                    className={`${styles.item} ${item.danger ? styles.danger : ''}`}
                    onClick={() => {
                      setOpen(false);
                      item.onSelect();
                    }}
                  >
                    {renderIcon(item.icon)}
                    {item.label}
                  </button>
                </li>
              ))}
            </ul>
          </Dialog.Content>
        </Dialog.Portal>
      </Dialog.Root>
    );
  }

  return (
    <Dropdown.Root>
      <Dropdown.Trigger asChild>
        <IconButton icon={icon} label={label} />
      </Dropdown.Trigger>
      <Dropdown.Portal>
        <Dropdown.Content className={styles.content} align="end" sideOffset={4}>
          {visible.map((item) => (
            <Dropdown.Item key={item.label} className={`${styles.item} ${item.danger ? styles.danger : ''}`} disabled={item.write && blocked} onSelect={item.onSelect}>
              {renderIcon(item.icon)}
              {item.label}
            </Dropdown.Item>
          ))}
        </Dropdown.Content>
      </Dropdown.Portal>
    </Dropdown.Root>
  );
}
