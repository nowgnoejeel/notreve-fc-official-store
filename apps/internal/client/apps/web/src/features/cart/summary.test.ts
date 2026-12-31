import { expect, test } from 'vitest';

import { cartSummary } from './summary';

const item = {
  id: 1,
  productId: 1,
  productName: '2026-27 Home Replica Shirt',
  imageUrl: null,
  variantId: 1,
  size: 'M',
  price: 8000,
  salePrice: 4000,
  marking: { playerId: 3, name: 'PICKFORD', number: 1, price: 1500 },
  badge: null,
  quantity: 2,
  amount: 11000,
  onSale: true,
};

test('할인 전 합계와 할인 금액을 보여준다', () => {
  const regular = { ...item, id: 2, salePrice: null, marking: null, quantity: 1, amount: 8000 };
  expect(cartSummary({ items: [item, regular], itemsAmount: 19000 })).toEqual({
    regularAmount: 27000,
    discount: 8000,
    itemsAmount: 19000,
  });
});

test('살 수 없는 항목의 할인은 빼고 계산한다', () => {
  expect(cartSummary({ items: [{ ...item, onSale: false }], itemsAmount: 0 })).toEqual({
    regularAmount: 0,
    discount: 0,
    itemsAmount: 0,
  });
});
