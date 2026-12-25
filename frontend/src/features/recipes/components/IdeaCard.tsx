import type { RecipeIdea } from '@/api/contract';
import { Card, MatchMeter } from '@/design-system';
import { DIET_LABELS, DIFFICULTY_LABELS } from '@/lib/format/labels';
import { formatDuration } from '@/lib/format/time';
import { RecipeImage } from './RecipeImage';
import { haveCount } from './ideaAvailability';
import styles from './recipes.module.css';

/** A suggested recipe, laid out like a saved one; opens the idea instead of a page. */
export function IdeaCard({ idea, onOpen }: { idea: RecipeIdea; onOpen: () => void }) {
  const score = Math.round((haveCount(idea) / idea.ingredients.length) * 100);
  return (
    <Card as="li" className={styles.ideaCard}>
      <button type="button" className={styles.ideaButton} aria-label={`${idea.name}, ${score}% match`} onClick={onOpen} />
      <div className={styles.card}>
        <RecipeImage imageUrl={null} cuisine={idea.cuisine} name={idea.name} ingredients={idea.ingredients.map((i) => i.name)} />
        <h3 className={`t-h3 ${styles.name}`}>{idea.name}</h3>
        <p className={styles.meta}>
          {formatDuration(idea.prepMinutes)} · {DIFFICULTY_LABELS[idea.difficulty]} · {DIET_LABELS[idea.diet]}
        </p>
        <MatchMeter score={score} />
      </div>
    </Card>
  );
}
