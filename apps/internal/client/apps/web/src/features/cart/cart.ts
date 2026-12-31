import { queryOptions, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import type { components } from '@notrevefc/api-client';

import { useMember } from '@/features/member/session';
import { browserApi } from '@/lib/api-browser';

export type Cart = components['schemas']['CartResponse'];
export type CartItem = components['schemas']['CartItemResponse'];
export type CartItemAddRequest = components['schemas']['CartItemAddRequest'];

const cartQuery = queryOptions({
  queryKey: ['cart'],
  queryFn: async () => {
    const { data } = await browserApi.GET('/api/cart');
    return data!;
  },
});

/** 로그인했을 때만 조회한다. */
export function useCart() {
  const { member } = useMember();
  return useQuery({ ...cartQuery, enabled: member !== null });
}

export function useAddToCart() {
  return useCartMutation((body: CartItemAddRequest) => browserApi.POST('/api/cart/items', { body }));
}

export function useChangeQuantity() {
  return useCartMutation(({ id, quantity }: { id: number; quantity: number }) =>
    browserApi.PUT('/api/cart/items/{id}', { params: { path: { id } }, body: { quantity } }),
  );
}

export function useRemoveCartItem() {
  return useCartMutation((id: number) => browserApi.DELETE('/api/cart/items/{id}', { params: { path: { id } } }));
}

/**
 * 바뀐 장바구니를 다시 받을 때까지 진행 중으로 둔다.
 * 다른 창에서 이미 바꿨을 수 있으므로 실패해도 다시 받는다.
 */
function useCartMutation<T>(mutationFn: (variables: T) => Promise<unknown>) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn,
    onSettled: () => queryClient.invalidateQueries({ queryKey: cartQuery.queryKey }),
  });
}
