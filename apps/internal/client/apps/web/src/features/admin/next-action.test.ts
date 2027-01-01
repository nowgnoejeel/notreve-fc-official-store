import { expect, test } from 'vitest';

import type { OrderStatus } from '@/lib/labels';

import { canCancel, nextActionOf } from './next-action';

/** 상태, 마킹이 없을 때의 다음 작업, 마킹이 있을 때의 다음 작업, 취소할 수 있는지 */
const CASES: [OrderStatus, string | null, string | null, boolean][] = [
  ['PENDING_PAYMENT', null, null, false],
  ['PAYMENT_CONFIRMING', null, null, false],
  ['PAID', 'PREPARE', 'PREPARE', true],
  ['PREPARING', 'SHIP', 'START_MARKING', true],
  ['MARKING', 'SHIP', 'SHIP', true],
  ['SHIPPED', 'DELIVER', 'DELIVER', false],
  ['DELIVERED', null, null, false],
  ['PAYMENT_FAILED', null, null, false],
  ['CANCELLED', null, null, false],
  ['EXPIRED', null, null, false],
];

test.each(CASES)('%s인 주문의 다음 작업과 취소 가능 여부', (status, plain, customised, cancellable) => {
  expect(nextActionOf(status, false)).toBe(plain);
  expect(nextActionOf(status, true)).toBe(customised);
  expect(canCancel(status)).toBe(cancellable);
});
