import { expect, test } from 'vitest';

import { orderStatusLabel, type OrderStatus } from '@/lib/labels';

import { canCancel, canPay, pollingInterval, remainingTime } from './order-rules';

const plain = { marking: null, badge: null };
const marked = { marking: { name: 'PICKFORD', number: 1, price: 1500 }, badge: null };
const badged = { marking: null, badge: { name: 'Reimerp League Player', price: 700 } };

const statuses = Object.keys(orderStatusLabel) as OrderStatus[];
const cancellable: OrderStatus[] = ['PENDING_PAYMENT', 'PAID', 'PREPARING'];

test.each(statuses)('%s 주문의 결제와 취소', (status) => {
  expect(canPay({ status })).toBe(status === 'PENDING_PAYMENT');
  expect(canCancel({ status, items: [plain] })).toBe(cancellable.includes(status));
  // 마킹이나 배지가 하나라도 있으면 결제하기 전에만 취소할 수 있다.
  expect(canCancel({ status, items: [plain, marked] })).toBe(status === 'PENDING_PAYMENT');
  expect(canCancel({ status, items: [badged] })).toBe(status === 'PENDING_PAYMENT');
});

const now = new Date('2026-12-31T10:00:00Z');

test.each([
  ['2026-12-31T10:09:41Z', '09:41'],
  ['2026-12-31T10:09:41.900Z', '09:41'],
  ['2026-12-31T10:00:00Z', '00:00'],
  ['2026-12-31T09:59:00Z', '00:00'],
])('%s까지 남은 시간은 %s', (expiresAt, expected) => {
  expect(remainingTime(expiresAt, now)).toBe(expected);
});

test('결과를 기다리는 주문만 다시 조회한다', () => {
  const expiresAt = '2026-12-31T10:05:00Z';
  expect(pollingInterval({ status: 'PAYMENT_CONFIRMING', expiresAt }, now)).toBe(3000);
  expect(pollingInterval({ status: 'PENDING_PAYMENT', expiresAt }, now)).toBe(false);
  expect(pollingInterval({ status: 'PAID', expiresAt }, now)).toBe(false);
  // 만료는 1분마다 처리되므로 시간이 지난 뒤에도 잠시 결제 대기로 남는다.
  expect(pollingInterval({ status: 'PENDING_PAYMENT', expiresAt: '2026-12-31T09:59:59Z' }, now)).toBe(3000);
});
