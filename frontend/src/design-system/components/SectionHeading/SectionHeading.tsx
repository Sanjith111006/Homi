import type { ReactNode } from 'react';
import { ChevronRight, type LucideIcon } from 'lucide-react';
import styles from './SectionHeading.module.css';

export interface SectionHeadingProps {
  title: string;
  count?: number;
  icon?: LucideIcon;
  tone?: 'default' | 'danger' | 'attention';
  action?: ReactNode;
  first?: boolean;
  /** Makes the heading a disclosure button (e.g. the collapsed Completed group). */
  collapsible?: { expanded: boolean; onToggle: () => void; controls: string };
  level?: 2 | 3;
  id?: string;
}

/** Section heading inside a page: type.h2 with an optional count (DESIGN §5.1, §15.3). */
export function SectionHeading({ title, count, icon: Icon, tone = 'default', action, first, collapsible, level = 2, id }: SectionHeadingProps) {
  const Tag = level === 2 ? 'h2' : 'h3';
  const toneClass = tone === 'danger' ? styles.danger : tone === 'attention' ? styles.attention : '';
  const inner = (
    <>
      {Icon ? <Icon size={20} strokeWidth={1.75} aria-hidden /> : null}
      <span>{title}</span>
      {/* The space keeps the accessible name "Overdue 2", not "Overdue2"; flex layout does not render it. */}
      {count !== undefined ? <>{' '}<span className={styles.count}>{count}</span></> : null}
    </>
  );
  return (
    <div className={`${styles.heading} ${first ? styles.first : ''}`}>
      <Tag id={id} className={`${styles.title} ${toneClass}`}>
        {collapsible ? (
          <button type="button" className={styles.toggle} aria-expanded={collapsible.expanded} aria-controls={collapsible.controls} onClick={collapsible.onToggle}>
            <ChevronRight size={20} strokeWidth={1.75} className={styles.chev} aria-hidden />
            {inner}
          </button>
        ) : (
          inner
        )}
      </Tag>
      {action}
    </div>
  );
}
