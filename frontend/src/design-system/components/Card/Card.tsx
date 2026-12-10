import type { HTMLAttributes, ReactNode } from 'react';
import { Link } from 'react-router-dom';
import styles from './Card.module.css';

export interface CardProps extends HTMLAttributes<HTMLElement> {
  as?: 'section' | 'article' | 'div' | 'li';
  flush?: boolean;
  /** When set the whole card opens this route; secondary actions inside use <CardRaised> (DESIGN §7.10). */
  to?: string;
  /** Accessible name for the card link. */
  linkLabel?: string;
  children: ReactNode;
}

/** White surface, radius md, subtle border. Never nested (DESIGN §7.10). */
export function Card({ as: Tag = 'div', flush, to, linkLabel, className, children, ...rest }: CardProps) {
  return (
    <Tag className={[styles.card, flush ? styles.flush : '', to ? styles.interactive : '', className ?? ''].join(' ')} {...rest}>
      {to ? <Link to={to} className={styles.overlayLink} aria-label={linkLabel} /> : null}
      {children}
    </Tag>
  );
}

/** Wraps interactive elements inside a linked card so they sit above the card link. */
export function CardRaised({ children, className }: { children: ReactNode; className?: string }) {
  return <div className={[styles.raised, className ?? ''].join(' ')}>{children}</div>;
}

export function CardHeader({ children }: { children: ReactNode }) {
  return <div className={styles.header}>{children}</div>;
}

export interface ListContainerProps extends HTMLAttributes<HTMLUListElement> {
  label?: string;
  children: ReactNode;
}

/** Default container for every list: rows separated by inset dividers (DESIGN §7.10). */
export function ListContainer({ label, className, children, ...rest }: ListContainerProps) {
  return (
    <ul aria-label={label} className={[styles.list, className ?? ''].join(' ')} {...rest}>
      {children}
    </ul>
  );
}
