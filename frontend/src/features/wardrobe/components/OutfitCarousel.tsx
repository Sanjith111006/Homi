import { Children, useRef, useState, type ReactNode } from 'react';
import { ChevronLeft, ChevronRight } from 'lucide-react';
import { IconButton, useIsMobile, useReducedMotion } from '@/design-system';
import styles from './wardrobe.module.css';

/** Outfit cards: a swipeable row with dots and buttons on phones, a grid from tablet up (DESIGN §12.2, §13.2). */
export function OutfitCarousel({ label, children, live }: { label: string; children: ReactNode; live?: boolean }) {
  const isMobile = useIsMobile();
  const reducedMotion = useReducedMotion();
  const listRef = useRef<HTMLUListElement>(null);
  const [index, setIndex] = useState(0);
  const count = Children.count(children);
  const current = Math.min(index, count - 1);

  const slides = () => Array.from(listRef.current?.children ?? []) as HTMLElement[];
  const onScroll = () => {
    const list = listRef.current;
    if (!list) return;
    // At the far end the last card can't reach the left edge, so the end counts as the last card.
    if (list.scrollLeft + list.clientWidth >= list.scrollWidth - 2) return setIndex(count - 1);
    const first = slides()[0]?.offsetLeft ?? 0;
    const distances = slides().map((s) => Math.abs(s.offsetLeft - first - list.scrollLeft));
    setIndex(distances.indexOf(Math.min(...distances)));
  };
  const goTo = (i: number) => {
    const all = slides();
    if (!all[i]) return;
    listRef.current?.scrollTo({ left: all[i].offsetLeft - all[0].offsetLeft, behavior: reducedMotion ? 'auto' : 'smooth' });
  };

  return (
    <>
      <ul ref={listRef} className={isMobile ? styles.carousel : styles.outfits} aria-label={label} aria-live={live ? 'polite' : undefined} onScroll={isMobile ? onScroll : undefined}>
        {children}
      </ul>
      {isMobile && count > 1 ? (
        <div className={styles.carouselNav}>
          <IconButton icon={ChevronLeft} label="Previous outfit" disabled={current === 0} onClick={() => goTo(current - 1)} showTooltip={false} />
          {count <= 8 ? (
            <span className={styles.dots} aria-hidden>
              {Array.from({ length: count }, (_, i) => (
                <span key={i} className={i === current ? styles.dotOn : undefined} />
              ))}
            </span>
          ) : null}
          <span className={count <= 8 ? 'visually-hidden' : 't-small t-secondary'} aria-live="polite">
            {current + 1} of {count}
          </span>
          <IconButton icon={ChevronRight} label="Next outfit" disabled={current === count - 1} onClick={() => goTo(current + 1)} showTooltip={false} />
        </div>
      ) : null}
    </>
  );
}
