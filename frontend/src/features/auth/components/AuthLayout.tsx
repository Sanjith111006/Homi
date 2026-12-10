import type { ReactNode } from 'react';
import { Link } from 'react-router-dom';
import { House } from 'lucide-react';
import { Card } from '@/design-system';
import { useDocumentTitle } from '@/lib/hooks/useDocumentTitle';
import styles from './auth.module.css';

/** DESIGN §9.5: centred 400 px card on the canvas, wordmark above. */
export function AuthLayout({ title, subtitle, documentTitle, children, footer }: { title: string; subtitle?: string; documentTitle: string; children: ReactNode; footer?: ReactNode }) {
  useDocumentTitle(documentTitle);
  return (
    <main className={styles.page}>
      <div className={styles.card}>
        <Link to="/" className={styles.brand} aria-label="HOMI home">
          <span className={styles.mark} aria-hidden>
            <House size={20} strokeWidth={2} />
          </span>
          HOMI
        </Link>
        <Card>
          <div className={styles.form}>
            <div className={styles.heading}>
              <h1 className="t-h2">{title}</h1>
              {subtitle ? <p className="t-body t-secondary">{subtitle}</p> : null}
            </div>
            {children}
          </div>
        </Card>
        {footer ? <p className={styles.switch}>{footer}</p> : null}
      </div>
    </main>
  );
}
