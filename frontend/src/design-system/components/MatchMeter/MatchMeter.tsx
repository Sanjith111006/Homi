import styles from './MatchMeter.module.css';

export interface MatchMeterProps {
  /** 0–100 */
  score: number;
  /** Essential ingredients missing; overrides the colour and label (DESIGN §7.14). */
  missingEssential?: string[];
}

/** Shows how well a recipe fits the pantry. The percentage is always text (DESIGN §7.14). */
export function MatchMeter({ score, missingEssential = [] }: MatchMeterProps) {
  const pct = Math.max(0, Math.min(100, Math.round(score)));
  const missing = missingEssential.length > 0;
  const tone = missing ? styles.low : pct >= 80 ? styles.high : pct >= 40 ? styles.mid : styles.low;
  const spoken = missing ? `${pct} percent match, missing ${missingEssential.join(', ')}` : `${pct} percent match`;
  return (
    <div className={styles.meter} role="img" aria-label={spoken}>
      <div className={styles.track} aria-hidden>
        <div className={`${styles.fill} ${tone}`} style={{ width: `${pct}%` }} />
      </div>
      <span className={styles.label} aria-hidden>
        {pct}%
      </span>
      {missing ? (
        <span className={`${styles.label} ${styles.missing}`} aria-hidden>
          Missing {missingEssential[0]}
        </span>
      ) : null}
    </div>
  );
}
