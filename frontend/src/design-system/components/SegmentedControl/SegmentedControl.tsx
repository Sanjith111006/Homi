import { useEffect, useId, useRef, type KeyboardEvent } from 'react';
import styles from './SegmentedControl.module.css';

export interface SegmentedOption<T extends string> {
  value: T;
  label: string;
}

export interface SegmentedControlProps<T extends string> {
  label: string;
  hideLabel?: boolean;
  options: SegmentedOption<T>[];
  value: T;
  onChange: (value: T) => void;
}

/** 2–5 options on a sunken track; a radio group for assistive tech (DESIGN §7.5, §13.4). */
export function SegmentedControl<T extends string>({ label, hideLabel, options, value, onChange }: SegmentedControlProps<T>) {
  const id = useId();
  const refs = useRef<(HTMLButtonElement | null)[]>([]);
  const selectedIndex = options.findIndex((o) => o.value === value);
  const trackRef = useRef<HTMLDivElement>(null);

  // When the options don't all fit, keep the selected one in view (only the track scrolls, not the page).
  useEffect(() => {
    const track = trackRef.current;
    const selected = refs.current[selectedIndex];
    if (!track || !selected || track.scrollWidth <= track.clientWidth) return;
    track.scrollLeft = selected.offsetLeft - track.offsetLeft - (track.clientWidth - selected.offsetWidth) / 2;
  }, [selectedIndex]);

  const handleKey = (e: KeyboardEvent, index: number) => {
    const delta = e.key === 'ArrowRight' || e.key === 'ArrowDown' ? 1 : e.key === 'ArrowLeft' || e.key === 'ArrowUp' ? -1 : 0;
    if (!delta) return;
    e.preventDefault();
    const next = (index + delta + options.length) % options.length;
    onChange(options[next].value);
    refs.current[next]?.focus();
  };
  return (
    <div>
      <span id={id} className={hideLabel ? 'visually-hidden' : styles.label}>
        {label}
      </span>
      <div ref={trackRef} role="radiogroup" aria-labelledby={id} className={styles.track}>
        {options.map((o, i) => {
          const selected = o.value === value;
          return (
            <button
              key={o.value}
              ref={(el) => {
                refs.current[i] = el;
              }}
              type="button"
              role="radio"
              aria-checked={selected}
              tabIndex={selected ? 0 : -1}
              className={styles.option}
              onClick={() => onChange(o.value)}
              onKeyDown={(e) => handleKey(e, i)}
            >
              {o.label}
            </button>
          );
        })}
      </div>
    </div>
  );
}
