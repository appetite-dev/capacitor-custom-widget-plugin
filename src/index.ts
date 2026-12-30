import { registerPlugin } from '@capacitor/core';

import type { WidgetConfigPlugin } from './definitions';

const WidgetConfig = registerPlugin<WidgetConfigPlugin>('WidgetConfig');

export * from './definitions';
export { WidgetConfig };
