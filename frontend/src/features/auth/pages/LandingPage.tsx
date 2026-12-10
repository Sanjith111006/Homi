import type { ReactNode } from 'react';
import { Link } from 'react-router-dom';
import { Bell, CalendarClock, Check, ChefHat, House, ListChecks, ShoppingBasket, SprayCan, TriangleAlert, Utensils, type LucideIcon } from 'lucide-react';
import { buttonClassName } from '@/design-system';
import { useDocumentTitle } from '@/lib/hooks/useDocumentTitle';
import styles from './LandingPage.module.css';

/**
 * S1 Landing (DESIGN §15.1). The phone frames show HOMI's own screens rebuilt as static markup
 * with sample data, not stock imagery. No testimonials, pricing or statistics.
 */
export function LandingPage() {
  useDocumentTitle('HOMI · Your home, in one place');
  return (
    <div className={styles.page}>
      <a href="#main" className={styles.skip}>
        Skip to content
      </a>
      <header className={styles.topbar}>
        <div className={styles.wrap}>
          <Link to="/" className={styles.brand} aria-label="HOMI home">
            <span className={styles.mark} aria-hidden>
              <House size={18} strokeWidth={2} />
            </span>
            HOMI
          </Link>
          <nav className={styles.nav} aria-label="Account">
            <Link to="/login" className={buttonClassName('ghost', 'md')}>
              Log in
            </Link>
            <Link to="/signup" className={buttonClassName('primary', 'md')}>
              Sign up
            </Link>
          </nav>
        </div>
      </header>

      <main id="main">
        <section className={styles.hero} aria-labelledby="hero-h">
          <div className={`${styles.wrap} ${styles.heroGrid}`}>
            <div className={styles.heroText}>
              <h1 id="hero-h" className={styles.display}>
                Your home, in one place
              </h1>
              <p className={styles.lede}>Tasks, chores, the pantry, meals and clothes for everyone you live with. When one changes, HOMI updates the rest.</p>
              <div className={styles.heroActions}>
                <Link to="/signup" className={buttonClassName('primary', 'lg')}>
                  Get started
                </Link>
                <Link to="/login" className={buttonClassName('secondary', 'lg')}>
                  Log in
                </Link>
              </div>
              <p className={styles.note}>Free to use. Works in your browser on phone and desktop.</p>
            </div>
            <div className={styles.heroVisual}>
              <Phone label="HOMI home screen showing three next actions">
                <DashboardScreen />
              </Phone>
            </div>
          </div>
        </section>

        <section className={styles.features} aria-labelledby="features-h">
          <div className={styles.wrap}>
            <h2 id="features-h" className={styles.sectionTitle}>
              What HOMI handles
            </h2>
            <Feature icon={Utensils} title="Cook with what you have" text="Recipes are ranked by what's already in your pantry, and the ones that use up food about to expire come first." visual={<PantryScreen />} visualLabel="Pantry list with items expiring soon" />
            <Feature icon={SprayCan} title="Share the chores" text="Set who does what and how often. Everyone sees the same board, and missed chores can be moved instead of forgotten." visual={<ChoreScreen />} visualLabel="Chore board for the week" flip />
            <Feature icon={ListChecks} title="Never forget the next step" text="Break a job into steps, get a reminder before it's due, and see the one thing to do next on your home screen." visual={<TaskScreen />} visualLabel="Task with three steps, one done" />
          </div>
        </section>

        <section className={styles.connects} aria-labelledby="connects-h">
          <div className={styles.wrap}>
            <h2 id="connects-h" className={styles.sectionTitle}>
              How it connects
            </h2>
            <p className={styles.sectionLede}>Plan one dinner and four things happen. Each one can be undone.</p>
            <ol className={styles.steps}>
              <Step n={1} icon={ChefHat} title="You tap Cook this" text="Paneer fried rice at 8 PM for two." />
              <Step n={2} icon={ShoppingBasket} title="Missing items go on the list" text="No spring onions? They're added to shopping." />
              <Step n={3} icon={CalendarClock} title="A cooking task appears" text="On My Day at 7:30 PM, with a reminder." />
              <Step n={4} icon={Check} title="The pantry updates" text="After dinner, the rice and paneer you used come off." />
            </ol>
          </div>
        </section>

        <section className={styles.cta} aria-labelledby="cta-h">
          <div className={`${styles.wrap} ${styles.ctaInner}`}>
            <h2 id="cta-h" className={styles.ctaTitle}>
              Set up your home in two minutes
            </h2>
            <p className={styles.ctaText}>Create a household, share the six-letter code, and you're in it together.</p>
            <Link to="/signup" className={buttonClassName('primary', 'lg')}>
              Create your household
            </Link>
          </div>
        </section>
      </main>

      <footer className={styles.footer}>
        <div className={`${styles.wrap} ${styles.footerInner}`}>
          <span className={styles.brandSmall}>
            <span className={styles.markSmall} aria-hidden>
              <House size={14} strokeWidth={2} />
            </span>
            HOMI
          </span>
          <span className={styles.credit}>A household app built as a team project.</span>
          <nav className={styles.footerLinks} aria-label="Footer">
            <Link to="/signup">Sign up</Link>
            <Link to="/login">Log in</Link>
          </nav>
        </div>
      </footer>
    </div>
  );
}

function Feature({ icon: Icon, title, text, visual, visualLabel, flip }: { icon: LucideIcon; title: string; text: string; visual: ReactNode; visualLabel: string; flip?: boolean }) {
  return (
    <article className={`${styles.feature} ${flip ? styles.flip : ''}`}>
      <div className={styles.featureText}>
        <span className={styles.featureIcon} aria-hidden>
          <Icon size={22} strokeWidth={1.75} />
        </span>
        <h3 className={styles.featureTitle}>{title}</h3>
        <p className={styles.featureBody}>{text}</p>
      </div>
      <div className={styles.featureVisual}>
        <Phone label={visualLabel} small>
          {visual}
        </Phone>
      </div>
    </article>
  );
}

function Step({ n, icon: Icon, title, text }: { n: number; icon: LucideIcon; title: string; text: string }) {
  return (
    <li className={styles.step}>
      <span className={styles.stepHead}>
        <span className={styles.stepNumber}>{n}</span>
        <Icon size={20} strokeWidth={1.75} aria-hidden />
      </span>
      <span className={styles.stepTitle}>{title}</span>
      <span className={styles.stepText}>{text}</span>
    </li>
  );
}

/* ---------- Static product screens (sample data) ---------- */

function Phone({ label, small, children }: { label: string; small?: boolean; children: ReactNode }) {
  return (
    <figure className={`${styles.phone} ${small ? styles.phoneSmall : ''}`} role="img" aria-label={label}>
      <div className={styles.notch} aria-hidden />
      <div className={styles.screen} aria-hidden>
        {children}
      </div>
    </figure>
  );
}

function ScreenHeader({ title, sub }: { title: string; sub?: string }) {
  return (
    <div className={styles.sHead}>
      <div>
        <div className={styles.sTitle}>{title}</div>
        {sub ? <div className={styles.sSub}>{sub}</div> : null}
      </div>
      <Bell size={16} strokeWidth={1.75} />
    </div>
  );
}

function DashboardScreen() {
  return (
    <>
      <ScreenHeader title="Good evening, Asha" sub="Wednesday, 10 December" />
      <div className={styles.sCard}>
        <div className={styles.sCardTitle}>What's next</div>
        {[
          { t: 'Start cooking paneer fried rice', r: 'Due in 40 min', tone: styles.tAttention },
          { t: 'Use the spinach', r: 'Expires tomorrow', tone: styles.tDanger },
          { t: 'Water the plants', r: 'Your chore today', tone: styles.tInfo },
        ].map((x, i) => (
          <div key={x.t} className={styles.sRow}>
            <span className={styles.sRank}>{i + 1}</span>
            <span className={styles.sRowText}>
              <span className={styles.sStrong}>{x.t}</span>
              <span className={x.tone}>{x.r}</span>
            </span>
            <span className={styles.sCheck} />
          </div>
        ))}
      </div>
      <div className={styles.sCard}>
        <div className={styles.sCardTitle}>Today</div>
        <div className={styles.sProgress}>
          <span className={styles.sStrong}>3 of 7</span> done
        </div>
        <div className={styles.sBar}>
          <span style={{ width: '43%' }} />
        </div>
      </div>
      <div className={styles.sCard}>
        <div className={styles.sCardTitle}>Kitchen</div>
        <div className={styles.sLine}>
          <TriangleAlert size={14} strokeWidth={1.75} /> Milk · <span className={styles.tAttention}>Expires in 2 days</span>
        </div>
        <div className={styles.sLine}>
          <ChefHat size={14} strokeWidth={1.75} /> Vegetable pulao · <span className={styles.tSuccess}>85% match</span>
        </div>
      </div>
    </>
  );
}

function PantryScreen() {
  return (
    <>
      <ScreenHeader title="Kitchen" />
      <div className={styles.sTabs}>
        <span className={styles.sTabOn}>Pantry</span>
        <span>Recipes</span>
        <span>Shopping</span>
      </div>
      <div className={styles.sGroup}>Use soon</div>
      {[
        ['Spinach', 'Expires tomorrow', styles.tDanger],
        ['Milk', 'Expires in 2 days', styles.tAttention],
        ['Paneer', 'Expires in 3 days', styles.tAttention],
      ].map(([n, s, t]) => (
        <div key={n} className={styles.sItem}>
          <span className={styles.sStrong}>{n}</span>
          <span className={t}>{s}</span>
        </div>
      ))}
      <div className={styles.sGroup}>Grains</div>
      {[
        ['Basmati rice', '2 kg'],
        ['Atta', '1.5 kg'],
      ].map(([n, q]) => (
        <div key={n} className={styles.sItem}>
          <span className={styles.sStrong}>{n}</span>
          <span className={styles.sMuted}>{q}</span>
        </div>
      ))}
    </>
  );
}

function ChoreScreen() {
  return (
    <>
      <ScreenHeader title="HomeCare" />
      <div className={styles.sTabs}>
        <span className={styles.sTabOn}>Today</span>
        <span>This week</span>
      </div>
      {[
        { n: 'Take out the trash', who: 'A', c: 1, done: true },
        { n: 'Water the plants', who: 'R', c: 2, done: false },
        { n: 'Clean the bathroom', who: 'M', c: 3, done: false },
        { n: 'Run the laundry', who: 'A', c: 1, done: false },
      ].map((x) => (
        <div key={x.n} className={styles.sItem}>
          <span className={styles.sChoreLeft}>
            <span className={`${styles.sCheck} ${x.done ? styles.sChecked : ''}`}>{x.done ? <Check size={10} strokeWidth={3} /> : null}</span>
            <span className={x.done ? styles.sDone : styles.sStrong}>{x.n}</span>
          </span>
          <span className={styles.sAvatar} data-c={x.c}>
            {x.who}
          </span>
        </div>
      ))}
    </>
  );
}

function TaskScreen() {
  return (
    <>
      <ScreenHeader title="Laundry" sub="Today · 6:00 PM" />
      <div className={styles.sBar}>
        <span style={{ width: '33%' }} />
      </div>
      <div className={styles.sMuted} style={{ margin: '6px 0 10px' }}>
        1 of 3 steps done
      </div>
      {[
        ['Load the machine', true],
        ['Hang the clothes', false],
        ['Fold and put away', false],
      ].map(([n, d], i) => (
        <div key={String(n)} className={styles.sItem}>
          <span className={styles.sChoreLeft}>
            <span className={`${styles.sCheck} ${d ? styles.sChecked : ''}`}>{d ? <Check size={10} strokeWidth={3} /> : null}</span>
            <span className={d ? styles.sDone : styles.sStrong}>
              {i + 1}. {n}
            </span>
          </span>
        </div>
      ))}
      <div className={styles.sReminder}>
        <Bell size={12} strokeWidth={2} /> Reminder 15 min before
      </div>
    </>
  );
}
