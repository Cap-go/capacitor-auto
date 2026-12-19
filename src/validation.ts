/* eslint-disable preserve-caught-error -- validation wraps inner errors with tab/action indices */
import type {
  AutoAlertAction,
  AutoAlertActionStyle,
  AutoAlertOptions,
  AutoTabDefinition,
  AutoTabTemplateOptions,
  AutoTemplateOptions,
} from './definitions';

const ALERT_STYLES: AutoAlertActionStyle[] = ['default', 'cancel', 'destructive'];

export function assertAutoTemplateOptions(raw: unknown): AutoTemplateOptions {
  if (raw === null || typeof raw !== 'object') {
    throw new Error('template must be an object');
  }

  const value = raw as Record<string, unknown>;
  const title = value.title;
  if (typeof title !== 'string' || title.length === 0) {
    throw new Error('template.title is required');
  }

  const sections = Array.isArray(value.sections) ? value.sections : [];
  return {
    title,
    sections: sections as AutoTemplateOptions['sections'],
    emptyText: typeof value.emptyText === 'string' ? value.emptyText : undefined,
  };
}

export function assertTabDefinition(raw: unknown): AutoTabDefinition {
  if (raw === null || typeof raw !== 'object') {
    throw new Error('tab must be an object');
  }

  const value = raw as Record<string, unknown>;
  const id = value.id;
  const title = value.title;
  if (typeof id !== 'string' || id.length === 0) {
    throw new Error('tab.id is required');
  }
  if (typeof title !== 'string' || title.length === 0) {
    throw new Error('tab.title is required');
  }
  if (!('template' in value)) {
    throw new Error('tab.template is required');
  }

  return {
    id,
    title,
    icon: typeof value.icon === 'string' && value.icon.length > 0 ? value.icon : undefined,
    template: assertAutoTemplateOptions(value.template),
  };
}

export function assertTabTemplateOptions(raw: unknown): AutoTabTemplateOptions {
  if (raw === null || typeof raw !== 'object') {
    throw new Error('tab template options must be an object');
  }

  const value = raw as Record<string, unknown>;
  if (!Array.isArray(value.tabs) || value.tabs.length === 0) {
    throw new Error('tabs must be a non-empty array');
  }

  const tabs = value.tabs.map((tab, index) => {
    try {
      return assertTabDefinition(tab);
    } catch (error) {
      const message = error instanceof Error ? error.message : String(error);
      throw new Error(`tabs[${index}]: ${message}`);
    }
  });

  const ids = new Set<string>();
  for (const tab of tabs) {
    if (ids.has(tab.id)) {
      throw new Error(`duplicate tab id: ${tab.id}`);
    }
    ids.add(tab.id);
  }

  const activeTabId = value.activeTabId;
  if (activeTabId !== undefined) {
    if (typeof activeTabId !== 'string' || activeTabId.length === 0) {
      throw new Error('activeTabId must be a non-empty string');
    }
    if (!ids.has(activeTabId)) {
      throw new Error(`activeTabId is not a tab id: ${activeTabId}`);
    }
  }

  return {
    tabs,
    activeTabId: typeof activeTabId === 'string' ? activeTabId : undefined,
  };
}

export function assertAlertAction(raw: unknown): AutoAlertAction {
  if (raw === null || typeof raw !== 'object') {
    throw new Error('alert action must be an object');
  }

  const value = raw as Record<string, unknown>;
  const id = value.id;
  const title = value.title;
  if (typeof id !== 'string' || id.length === 0) {
    throw new Error('alert action id is required');
  }
  if (typeof title !== 'string' || title.length === 0) {
    throw new Error('alert action title is required');
  }

  const style = value.style;
  if (style !== undefined && (typeof style !== 'string' || !ALERT_STYLES.includes(style as AutoAlertActionStyle))) {
    throw new Error(`alert action style must be one of: ${ALERT_STYLES.join(', ')}`);
  }

  return {
    id,
    title,
    style: (style as AutoAlertActionStyle | undefined) ?? 'default',
  };
}

export function assertAlertOptions(raw: unknown): AutoAlertOptions {
  if (raw === null || typeof raw !== 'object') {
    throw new Error('alert options must be an object');
  }

  const value = raw as Record<string, unknown>;
  const id = value.id;
  const title = value.title;
  if (typeof id !== 'string' || id.length === 0) {
    throw new Error('alert id is required');
  }
  if (typeof title !== 'string' || title.length === 0) {
    throw new Error('alert title is required');
  }

  if (!Array.isArray(value.actions) || value.actions.length === 0) {
    throw new Error('alert actions must be a non-empty array');
  }

  const actions = value.actions.map((action, index) => {
    try {
      return assertAlertAction(action);
    } catch (error) {
      const message = error instanceof Error ? error.message : String(error);
      throw new Error(`actions[${index}]: ${message}`);
    }
  });

  const actionIds = new Set<string>();
  for (const action of actions) {
    if (actionIds.has(action.id)) {
      throw new Error(`duplicate alert action id: ${action.id}`);
    }
    actionIds.add(action.id);
  }

  return {
    id,
    title,
    message: typeof value.message === 'string' && value.message.length > 0 ? value.message : undefined,
    actions,
  };
}

export function stableAlertNumericId(alertId: string): number {
  let hash = 0;
  for (let index = 0; index < alertId.length; index += 1) {
    hash = (hash * 31 + alertId.charCodeAt(index)) | 0;
  }
  return Math.abs(hash) || 1;
}
