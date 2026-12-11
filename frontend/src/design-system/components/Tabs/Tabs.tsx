import type { ReactNode } from 'react';
import * as RadixTabs from '@radix-ui/react-tabs';
import { NavLink } from 'react-router-dom';
import styles from './Tabs.module.css';

export interface TabsProps<T extends string> {
  label: string;
  value: T;
  onValueChange: (value: T) => void;
  tabs: { value: T; label: string; count?: number }[];
  children: ReactNode;
}

/** Underline tabs switching views of the same content (DESIGN §7.20). Max 4. */
export function Tabs<T extends string>({ label, value, onValueChange, tabs, children }: TabsProps<T>) {
  return (
    <RadixTabs.Root value={value} onValueChange={(v) => onValueChange(v as T)}>
      <RadixTabs.List aria-label={label} className={styles.list}>
        {tabs.map((t) => (
          <RadixTabs.Trigger key={t.value} value={t.value} className={styles.tab}>
            {t.label}
            {/* The space keeps the accessible name "Today 3", not "Today3"; flex layout does not render it. */}
            {t.count ? <>{' '}<span className={styles.count}>{t.count}</span></> : null}
          </RadixTabs.Trigger>
        ))}
      </RadixTabs.List>
      {children}
    </RadixTabs.Root>
  );
}

export function TabPanel({ value, children }: { value: string; children: ReactNode }) {
  return (
    <RadixTabs.Content value={value} className={styles.panel}>
      {children}
    </RadixTabs.Content>
  );
}

export interface TabLinksProps {
  label: string;
  links: { to: string; label: string; count?: number; end?: boolean }[];
}

/** The same underline look for routed sub-navigation, e.g. Kitchen: Pantry · Recipes · Shopping · Meal plan (DESIGN §8.3). */
export function TabLinks({ label, links }: TabLinksProps) {
  return (
    <nav aria-label={label}>
      <div className={styles.list}>
        {links.map((l) => (
          <NavLink key={l.to} to={l.to} end={l.end} className={styles.tab}>
            {l.label}
            {l.count ? (
              <>
                {' '}
                <span className={styles.count} aria-label={`${l.count} to buy`}>
                  {l.count}
                </span>
              </>
            ) : null}
          </NavLink>
        ))}
      </div>
    </nav>
  );
}
