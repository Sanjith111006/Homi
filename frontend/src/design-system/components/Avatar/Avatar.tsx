import { User } from 'lucide-react';
import styles from './Avatar.module.css';

export interface AvatarProps {
  name: string | null;
  /** Member colour 1–10, assigned in join order (DESIGN §3.5). */
  colourIndex?: number | null;
  size?: 24 | 32 | 40;
  /** Decorative when the name is shown next to it. */
  decorative?: boolean;
}

function initialsOf(name: string): string {
  const parts = name.trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return '?';
  if (parts.length === 1) return parts[0].slice(0, 1).toUpperCase();
  return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
}

/** Member avatar: colour fill with initials; dashed circle when unassigned (DESIGN §7.9). */
export function Avatar({ name, colourIndex, size = 32, decorative }: AvatarProps) {
  const sizeClass = styles[`s${size}` as 's24' | 's32' | 's40'];
  if (!name) {
    return (
      <span className={`${styles.avatar} ${sizeClass} ${styles.unassigned}`} role={decorative ? undefined : 'img'} aria-label={decorative ? undefined : 'Unassigned'} aria-hidden={decorative || undefined}>
        <User size={size === 24 ? 12 : 16} strokeWidth={1.75} aria-hidden />
      </span>
    );
  }
  const idx = Math.min(10, Math.max(1, colourIndex ?? 9));
  return (
    <span
      className={`${styles.avatar} ${sizeClass}`}
      style={{ background: `var(--member-${idx})` }}
      role={decorative ? undefined : 'img'}
      aria-label={decorative ? undefined : name}
      aria-hidden={decorative || undefined}
    >
      {initialsOf(name)}
    </span>
  );
}

export interface AvatarStackProps {
  people: { name: string; colourIndex: number }[];
  size?: 24 | 32;
}

/** Up to 3 avatars, then "+N". */
export function AvatarStack({ people, size = 24 }: AvatarStackProps) {
  const shown = people.slice(0, 3);
  const extra = people.length - shown.length;
  return (
    <span className={styles.stack} role="img" aria-label={people.map((p) => p.name).join(', ')}>
      {shown.map((p) => (
        <Avatar key={p.name} name={p.name} colourIndex={p.colourIndex} size={size} decorative />
      ))}
      {extra > 0 ? <span className={`${styles.avatar} ${styles[`s${size}` as 's24' | 's32']} ${styles.more}`}>+{extra}</span> : null}
    </span>
  );
}
