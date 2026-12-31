import type { Cart, CartItem } from './cart';

/** 백엔드가 계산한 금액에 할인 전 금액과 할인 금액을 더해 보여준다. */
export function cartSummary({ items, itemsAmount }: Cart): {
  regularAmount: number;
  discount: number;
  itemsAmount: number;
} {
  const discount = items.filter(({ onSale }) => onSale).reduce((sum, item) => sum + discountOf(item), 0);
  return { regularAmount: itemsAmount + discount, discount, itemsAmount };
}

export function discountOf({ price, salePrice, quantity }: CartItem): number {
  return salePrice === null ? 0 : (price - salePrice) * quantity;
}
