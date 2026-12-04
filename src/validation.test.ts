import { describe, expect, test } from 'bun:test';

import { assertAlertOptions, assertTabTemplateOptions, stableAlertNumericId } from './validation';

describe('assertTabTemplateOptions', () => {
  test('accepts a valid tab template', () => {
    const parsed = assertTabTemplateOptions({
      tabs: [
        {
          id: 'home',
          title: 'Home',
          template: { title: 'Home', sections: [] },
        },
      ],
    });

    expect(parsed.tabs).toHaveLength(1);
    expect(parsed.tabs[0]?.id).toBe('home');
  });

  test('rejects duplicate tab ids', () => {
    expect(() =>
      assertTabTemplateOptions({
        tabs: [
          { id: 'dup', title: 'One', template: { title: 'One', sections: [] } },
          { id: 'dup', title: 'Two', template: { title: 'Two', sections: [] } },
        ],
      }),
    ).toThrow(/duplicate tab id/);
  });

  test('rejects unknown activeTabId', () => {
    expect(() =>
      assertTabTemplateOptions({
        activeTabId: 'missing',
        tabs: [{ id: 'home', title: 'Home', template: { title: 'Home', sections: [] } }],
      }),
    ).toThrow(/activeTabId/);
  });
});

describe('assertAlertOptions', () => {
  test('accepts a valid alert', () => {
    const parsed = assertAlertOptions({
      id: 'confirm',
      title: 'Confirm',
      message: 'Proceed?',
      actions: [
        { id: 'yes', title: 'Yes', style: 'default' },
        { id: 'no', title: 'Cancel', style: 'cancel' },
      ],
    });

    expect(parsed.id).toBe('confirm');
    expect(parsed.actions).toHaveLength(2);
  });

  test('rejects alerts without actions', () => {
    expect(() =>
      assertAlertOptions({
        id: 'empty',
        title: 'Empty',
        actions: [],
      }),
    ).toThrow(/actions/);
  });
});

describe('stableAlertNumericId', () => {
  test('is stable for the same alert id', () => {
    expect(stableAlertNumericId('confirm-action')).toBe(stableAlertNumericId('confirm-action'));
  });
});
