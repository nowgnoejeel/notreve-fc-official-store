import { describe, expect, test } from 'vitest';

import type { Product } from './products';
import { estimateAmount, toCartItemRequest } from './purchase';

const product: Product = {
  id: 1,
  name: '2026-27 Home Replica Shirt',
  description: '',
  price: 8000,
  salePrice: null,
  category: { id: 1, group: 'KITS', name: 'Shirts' },
  season: '2026-27',
  kitType: 'HOME',
  images: [],
  variants: [],
  marking: { price: 1500, players: [{ id: 3, name: 'PICKFORD', number: 1 }] },
  badges: [{ id: 5, name: 'Reimerp League Player', price: 700 }],
};

describe('estimateAmount', () => {
  const pickford = { kind: 'player', playerId: 3 } as const;

  test('마킹과 배지를 더해 수량을 곱한다', () => {
    expect(estimateAmount(product, { marking: pickford, badgeId: 5, quantity: 2 })).toBe(20400);
  });

  test('할인가가 있으면 할인가로 계산한다', () => {
    const discounted = { ...product, salePrice: 4000 };
    expect(estimateAmount(discounted, { marking: pickford, badgeId: 5, quantity: 2 })).toBe(12400);
  });

  test('배지만 골라도 더한다', () => {
    expect(estimateAmount(product, { marking: { kind: 'none' }, badgeId: 5, quantity: 1 })).toBe(8700);
  });

  test('직접 입력하면 마킹 금액을 더한다', () => {
    const marking = { kind: 'custom', name: '', number: '' } as const;
    expect(estimateAmount(product, { marking, badgeId: null, quantity: 1 })).toBe(9500);
  });

  test('선수를 고르기 전에는 마킹 금액을 더하지 않는다', () => {
    const marking = { kind: 'player', playerId: null } as const;
    expect(estimateAmount(product, { marking, badgeId: null, quantity: 1 })).toBe(8000);
  });
});

describe('toCartItemRequest', () => {
  const item = { variantId: 7, badgeId: null, quantity: 1 };

  test('마킹과 배지가 없으면 보내지 않는다', () => {
    expect(json(toCartItemRequest({ ...item, marking: { kind: 'none' } }))).toEqual({ variantId: 7, quantity: 1 });
  });

  test('선수를 고르면 선수의 번호만 보낸다', () => {
    expect(json(toCartItemRequest({ ...item, badgeId: 5, marking: { kind: 'player', playerId: 3 } }))).toEqual({
      variantId: 7,
      quantity: 1,
      badgeId: 5,
      marking: { playerId: 3 },
    });
  });

  test('직접 입력하면 이름을 대문자로 바꿔 번호와 함께 보낸다', () => {
    const marking = { kind: 'custom', name: "o'brien", number: '15' } as const;
    expect(json(toCartItemRequest({ ...item, marking }))).toEqual({
      variantId: 7,
      quantity: 1,
      marking: { name: "O'BRIEN", number: 15 },
    });
  });

  test('고르거나 입력하지 않은 값은 빼서 백엔드가 알리게 한다', () => {
    expect(json(toCartItemRequest({ ...item, marking: { kind: 'player', playerId: null } })).marking).toEqual({});
    const marking = { kind: 'custom', name: 'KEANE', number: '' } as const;
    expect(json(toCartItemRequest({ ...item, marking })).marking).toEqual({ name: 'KEANE' });
  });
});

/** 실제로 보내는 형태 */
function json<T>(value: T): T {
  return JSON.parse(JSON.stringify(value)) as T;
}
