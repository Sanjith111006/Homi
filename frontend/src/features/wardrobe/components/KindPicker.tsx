import type { ClothingCategory, ClothingType } from '@/api/contract';
import { ChipGroup, FilterChip } from '@/design-system';
import { FieldGroup } from '@/components/forms/FieldGroup';
import { CLOTHING_CATEGORY_LABELS, CLOTHING_TYPE_LABELS } from '@/lib/format/labels';
import { TYPE_GROUPS } from './clothingTypes';
import styles from './wardrobe.module.css';

interface KindPickerProps {
  legend: string;
  category: ClothingCategory | null;
  type: ClothingType | null;
  onChange: (category: ClothingCategory, type: ClothingType | null) => void;
  errors?: { category?: string; type?: string };
}

/** Which part of the outfit a garment is, then exactly what it is where that helps: a top, then a crop top. */
export function KindPicker({ legend, category, type, onChange, errors = {} }: KindPickerProps) {
  const groups = category ? TYPE_GROUPS[category] : undefined;
  return (
    <>
      <FieldGroup legend={legend} error={errors.category}>
        <ChipGroup label="Category">
          {(Object.keys(CLOTHING_CATEGORY_LABELS) as ClothingCategory[]).map((c) => (
            <FilterChip key={c} label={CLOTHING_CATEGORY_LABELS[c]} selected={category === c} onToggle={() => onChange(c, c === category ? type : null)} />
          ))}
        </ChipGroup>
      </FieldGroup>
      {category && groups ? (
        <FieldGroup legend={`What kind of ${CLOTHING_CATEGORY_LABELS[category].toLowerCase()}?`} error={errors.type}>
          {groups.map((group) => (
            <div key={group.label} className={styles.typeGroup}>
              {groups.length > 1 ? <span className="t-caption t-secondary">{group.label}</span> : null}
              <ChipGroup label={group.label}>
                {group.types.map((t) => (
                  <FilterChip key={t} label={CLOTHING_TYPE_LABELS[t]} selected={type === t} onToggle={() => onChange(category, t)} />
                ))}
              </ChipGroup>
            </div>
          ))}
        </FieldGroup>
      ) : null}
    </>
  );
}
