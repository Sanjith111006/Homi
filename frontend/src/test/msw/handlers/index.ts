import { accountHandlers } from './account';
import { kitchenHandlers } from './kitchen';
import { miscHandlers } from './misc';
import { smartWardrobeHandlers } from './smartWardrobe';
import { taskHandlers } from './tasks';

export const handlers = [...accountHandlers, ...taskHandlers, ...kitchenHandlers, ...smartWardrobeHandlers, ...miscHandlers];
