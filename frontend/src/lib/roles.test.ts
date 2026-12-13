import { describe, expect, it } from 'vitest';

import { hasRole } from './roles';

describe('hasRole', () => {
  it('finds a role the member holds', () => {
    expect(hasRole(['MAINTAINER', 'REVIEWER'], 'REVIEWER')).toBe(true);
  });

  it('gives a reviewer no maintainer rights', () => {
    expect(hasRole(['REVIEWER'], 'MAINTAINER')).toBe(false);
    expect(hasRole(['REVIEWER'], 'ADMIN')).toBe(false);
  });

  it('treats missing roles as none', () => {
    expect(hasRole(undefined, 'REVIEWER')).toBe(false);
    expect(hasRole([], 'REVIEWER')).toBe(false);
  });
});
