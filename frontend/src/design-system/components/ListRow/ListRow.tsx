import { Children, Fragment, forwardRef, type ReactNode } from 'react';
import { Link } from 'react-router-dom';
import { ChevronRight } from 'lucide-react';
import styles from './ListRow.module.css';

export interface ListRowProps {
  leading?: ReactNode;
  /** A 40 px photo before the title, after `leading` (DESIGN §6.3). */
  media?: ReactNode;
  title: ReactNode;
  /** Metadata items, joined with " · " (DESIGN §7.11). */
  meta?: ReactNode[];
  trailing?: ReactNode;
  /** Opens a detail route; the whole row becomes the link. */
  to?: string;
  linkLabel?: string;
  chevron?: boolean;
  done?: boolean;
  leaving?: boolean;
  highlighted?: boolean;
  strongTitle?: boolean;
  as?: 'div' | 'li';
  className?: string;
  id?: string;
}

/** Base row for task, chore, pantry and shopping rows. Never swipe actions (DESIGN §7.11). */
export const ListRow = forwardRef<HTMLElement, ListRowProps>(function ListRow(
  { leading, media, title, meta, trailing, to, linkLabel, chevron, done, leaving, highlighted, strongTitle, as: Tag = 'li', className, id },
  ref,
) {
  const metaItems = (meta ?? []).filter((m) => m !== null && m !== undefined && m !== false && m !== '');
  return (
    <Tag
      ref={ref as never}
      id={id}
      className={[
        styles.row,
        leading ? styles.hasLeading : '',
        media ? styles.hasMedia : '',
        done ? styles.done : '',
        leaving ? styles.leaving : '',
        highlighted ? styles.highlight : '',
        to ? styles.clickable : '',
        className ?? '',
      ].join(' ')}
    >
      {leading ? <div className={`${styles.leading} ${styles.raise}`}>{leading}</div> : null}
      {media ? <div className={styles.media}>{media}</div> : null}
      <div className={styles.content}>
        {to ? (
          <Link to={to} className={`${styles.title} ${styles.link} ${strongTitle ? styles.strong : ''}`} aria-label={linkLabel}>
            {title}
          </Link>
        ) : (
          <span className={`${styles.title} ${strongTitle ? styles.strong : ''}`}>{title}</span>
        )}
        {metaItems.length ? (
          <span className={styles.meta}>
            {Children.toArray(metaItems).map((m, i) => (
              <Fragment key={i}>{i > 0 ? <span className={styles.sep}>{m}</span> : <span>{m}</span>}</Fragment>
            ))}
          </span>
        ) : null}
      </div>
      {trailing || chevron ? (
        <div className={`${styles.trailing} ${styles.raise}`}>
          {trailing}
          {chevron ? <ChevronRight size={20} strokeWidth={1.75} className={styles.chevron} aria-hidden /> : null}
        </div>
      ) : null}
    </Tag>
  );
});
