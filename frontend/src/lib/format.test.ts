import { describe, expect, it } from 'vitest';

import { formatRelativeTime, formatUtc } from './format';

// The exact words come from the ICU data in each Node version, so the expected text is built the same way.
const narrow = new Intl.RelativeTimeFormat('en', { numeric: 'auto', style: 'narrow' });

describe('formatRelativeTime', () => {
  const now = new Date('2026-12-13T12:00:00Z');

  it('names the largest unit that fits', () => {
    expect(formatRelativeTime('2026-12-13T11:55:00Z', now)).toBe(narrow.format(-5, 'minute'));
    expect(formatRelativeTime('2026-12-10T12:00:00Z', now)).toBe(narrow.format(-3, 'day'));
    expect(formatRelativeTime('2026-10-13T12:00:00Z', now)).toBe(narrow.format(-2, 'month'));
  });

  it('rounds to the nearest whole unit', () => {
    expect(formatRelativeTime('2026-12-13T10:20:00Z', now)).toBe(narrow.format(-2, 'hour'));
  });

  it('handles times in the future and right now', () => {
    expect(formatRelativeTime('2026-12-13T14:00:00Z', now)).toBe(narrow.format(2, 'hour'));
    expect(formatRelativeTime('2026-12-13T12:00:00Z', now)).toBe(narrow.format(0, 'second'));
  });
});

describe('formatUtc', () => {
  it('prints the time in UTC to the second', () => {
    expect(formatUtc('2026-12-13T09:05:07.123+06:00')).toBe('2026-12-13 03:05:07 UTC');
  });
});
