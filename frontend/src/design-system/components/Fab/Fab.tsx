import { Plus } from 'lucide-react';
import { useScrollDirection } from '../../hooks/useScrollDirection';
import styles from './Fab.module.css';

export interface FabProps {
  /** e.g. "Add task" */
  label: string;
  onClick: () => void;
}

/** Mobile-only "Add" button; hides while scrolling down (DESIGN §7.3). */
export function Fab({ label, onClick }: FabProps) {
  const direction = useScrollDirection();
  return (
    <button type="button" className={`${styles.fab} ${direction === 'down' ? styles.hidden : ''}`} aria-label={label} onClick={onClick}>
      <Plus size={24} strokeWidth={2} aria-hidden />
    </button>
  );
}
