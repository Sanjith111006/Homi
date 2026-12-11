import { expect, type Locator } from '@playwright/test';
import { Screen } from './base';

/** S26 Outfit suggestions. */
export class OutfitsPage extends Screen {
  async open(): Promise<this> {
    await this.page.goto('/wardrobe/outfits');
    await expect(this.page.getByRole('radiogroup', { name: 'Occasion' })).toBeVisible();
    return this;
  }

  async occasion(name: string): Promise<void> {
    await this.page.getByRole('radio', { name }).click();
  }

  get ideas(): Locator {
    return this.page.getByRole('list', { name: 'Outfit ideas' }).getByRole('listitem');
  }

  /** "Outfit: Blue kurta, Black jeans, White sneakers" on each idea. */
  outfitPicture(idea: Locator): Locator {
    return idea.getByRole('img', { name: /^Outfit: / });
  }
}
