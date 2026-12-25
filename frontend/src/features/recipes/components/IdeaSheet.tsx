import { useNavigate } from 'react-router-dom';
import type { RecipeIdea } from '@/api/contract';
import { Button, SectionHeading, Sheet, useToast } from '@/design-system';
import { page } from '@/app/layout/page';
import { errorMessage } from '@/lib/errors/messages';
import { CUISINE_LABELS, DIET_LABELS, DIFFICULTY_LABELS } from '@/lib/format/labels';
import { formatDuration } from '@/lib/format/time';
import { useSaveIdea } from '../api/queries';
import { AvailabilityList } from './AvailabilityList';
import { RecipeImage } from './RecipeImage';
import { haveCount } from './ideaAvailability';
import styles from './recipes.module.css';

/** One suggestion in full. Saving makes it a normal recipe of the household, so it can be edited and planned (ADR 0032). */
export function IdeaSheet({ idea, onClose }: { idea: RecipeIdea | null; onClose: () => void }) {
  const navigate = useNavigate();
  const toast = useToast();
  const save = useSaveIdea();

  const submit = async (plan: boolean) => {
    if (!idea) return;
    try {
      const recipe = await save.mutateAsync(idea);
      toast.show({ message: `Saved ${recipe.name}`, tone: 'success' });
      if (plan) navigate(`/kitchen/recipes/${recipe.id}`, { state: { plan: true } });
      else onClose();
    } catch (e) {
      toast.show({ message: errorMessage(e), tone: 'error' });
    }
  };

  return (
    <Sheet
      open={Boolean(idea)}
      onOpenChange={(o) => !o && !save.isPending && onClose()}
      title={idea?.name ?? ''}
      footer={
        <div className={styles.sheetActions}>
          <Button variant="secondary" write disabled={save.isPending} onClick={() => void submit(false)}>
            Save recipe
          </Button>
          <Button variant="primary" write loading={save.isPending} onClick={() => void submit(true)}>
            Save and plan
          </Button>
        </div>
      }
    >
      {idea ? (
        <div className={page.stackTight}>
          <RecipeImage imageUrl={null} cuisine={idea.cuisine} name={idea.name} ingredients={idea.ingredients.map((i) => i.name)} />
          <p className={styles.meta}>
            {formatDuration(idea.prepMinutes)} · {DIFFICULTY_LABELS[idea.difficulty]} · {DIET_LABELS[idea.diet]} · {CUISINE_LABELS[idea.cuisine]} · {idea.servings}{' '}
            {idea.servings === 1 ? 'serving' : 'servings'}
          </p>
          <p className="t-body">{idea.description}</p>
          <p className="t-small t-secondary">Written by AI. Check the ingredients for allergies before you cook.</p>
          <section aria-labelledby="idea-ingredients">
            <SectionHeading id="idea-ingredients" title="Ingredients" first />
            <p className="t-small t-secondary">
              You have {haveCount(idea)} of {idea.ingredients.length} ingredients
            </p>
            <AvailabilityList
              items={idea.ingredients.map((i) => ({
                ingredient: i.ingredient ?? { id: i.name, name: i.name, category: 'OTHER', canonicalUnit: i.unit, isCustom: true },
                needed: { amount: i.quantity, unit: i.unit },
                have: null,
                state: i.state,
                isEssential: i.isEssential,
              }))}
            />
          </section>
          <section aria-labelledby="idea-steps">
            <SectionHeading id="idea-steps" title="Steps" first />
            <ol className={`t-body ${styles.steps}`}>
              {idea.steps.map((s, i) => (
                <li key={i}>{s}</li>
              ))}
            </ol>
          </section>
        </div>
      ) : null}
    </Sheet>
  );
}
