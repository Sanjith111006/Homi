import { Spinner } from '@/design-system';
import styles from './AppLoading.module.css';

/** First app load only: wordmark with a small spinner (DESIGN §10.1). */
export function AppLoading() {
  return (
    <div className={styles.loading}>
      <span className={styles.wordmark}>HOMI</span>
      <Spinner size={20} tone="primary" label="Loading HOMI" />
    </div>
  );
}
