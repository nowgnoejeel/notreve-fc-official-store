import { expect, test } from 'vitest';

import { createKeyHolder, type OrderContent } from './idempotency';

const content: OrderContent = {
  addressId: 1,
  expectedTotal: 4495,
  customisationAgreed: false,
  cartItems: [{ id: 10, quantity: 1 }],
};

function newHolder() {
  let count = 0;
  return createKeyHolder(() => `key-${++count}`);
}

test('내용이 같으면 같은 키를 쓴다', () => {
  const holder = newHolder();

  expect(holder.keyFor(content)).toBe('key-1');
  expect(holder.keyFor({ ...content, cartItems: [{ id: 10, quantity: 1 }] })).toBe('key-1');
});

test.each<[string, Partial<OrderContent>]>([
  ['배송지', { addressId: 2 }],
  ['총액', { expectedTotal: 5000 }],
  ['동의', { customisationAgreed: true }],
  ['수량', { cartItems: [{ id: 10, quantity: 2 }] }],
  ['항목', { cartItems: [{ id: 11, quantity: 1 }] }],
])('%s이 바뀌면 새 키를 쓴다', (_, changed) => {
  const holder = newHolder();
  holder.keyFor(content);

  expect(holder.keyFor({ ...content, ...changed })).toBe('key-2');
});

test('바꿨다가 되돌려도 이전 키를 다시 쓰지 않는다', () => {
  // 그사이 새 주문이 이전 주문을 취소했을 수 있다.
  const holder = newHolder();
  holder.keyFor(content);
  holder.keyFor({ ...content, addressId: 2 });

  expect(holder.keyFor(content)).toBe('key-3');
});

test('기본 키는 백엔드가 받는 형식이다', () => {
  expect(createKeyHolder().keyFor(content)).toMatch(/^[A-Za-z0-9-]{1,64}$/);
});
