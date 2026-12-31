import type { components } from '@notrevefc/api-client';

import type { Product } from './products';

export type CartItemAddRequest = components['schemas']['CartItemAddRequest'];

export type MarkingInput =
  | { kind: 'none' }
  /** 아직 고르지 않았으면 null */
  | { kind: 'player'; playerId: number | null }
  | { kind: 'custom'; name: string; number: string };

export const MAX_QUANTITY = 10;

/** 담기 전에 보여주는 예상 금액. 장바구니부터는 백엔드가 계산한 금액을 쓴다. */
export function estimateAmount(
  product: Product,
  { marking, badgeId, quantity }: { marking: MarkingInput; badgeId: number | null; quantity: number },
): number {
  const marked = marking.kind === 'custom' || (marking.kind === 'player' && marking.playerId !== null);
  const markingPrice = marked ? (product.marking?.price ?? 0) : 0;
  const badgePrice = product.badges.find(({ id }) => id === badgeId)?.price ?? 0;
  return ((product.salePrice ?? product.price) + markingPrice + badgePrice) * quantity;
}

/** 잘못되거나 빠진 값은 백엔드가 알리므로 그대로 보낸다. */
export function toCartItemRequest({
  variantId,
  quantity,
  marking,
  badgeId,
}: {
  variantId: number;
  quantity: number;
  marking: MarkingInput;
  badgeId: number | null;
}): CartItemAddRequest {
  return { variantId, quantity, marking: toMarkingChoice(marking), badgeId: badgeId ?? undefined };
}

function toMarkingChoice(marking: MarkingInput): CartItemAddRequest['marking'] {
  switch (marking.kind) {
    case 'none':
      return undefined;
    case 'player':
      return { playerId: marking.playerId ?? undefined };
    case 'custom':
      return {
        name: marking.name.toUpperCase(),
        number: marking.number === '' ? undefined : Number(marking.number),
      };
  }
}
