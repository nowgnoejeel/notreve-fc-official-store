import { expect, test } from 'vitest';

import { homePathOf } from './home-path';
import type { Member } from './session';

const admin: Member = { id: 1, email: 'admin@notrevefc.local', name: 'Store Admin', role: 'ADMIN' };
const customer: Member = { ...admin, role: 'CUSTOMER' };

test.each([
  [admin, null, '/admin'],
  [customer, null, '/'],
  [admin, '/cart', '/cart'],
  [customer, '/cart', '/cart'],
])('%o가 %j에서 로그인하면 %s로 간다', (member, next, expected) => {
  expect(homePathOf(member, next)).toBe(expected);
});
