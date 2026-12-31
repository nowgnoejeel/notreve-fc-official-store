import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import type { components } from '@notrevefc/api-client';
import { useState } from 'react';

import { browserApi } from '@/lib/api-browser';
import { ApiError } from '@/lib/errors';

import { createKeyHolder, type OrderContent } from './idempotency';
import { pollingInterval } from './order-rules';

export type Checkout = components['schemas']['CheckoutResponse'];
export type CheckoutItem = components['schemas']['CheckoutItemResponse'];
export type Order = components['schemas']['OrderResponse'];
export type OrderSummary = components['schemas']['OrderSummaryResponse'];

const ORDERS_PER_PAGE = 10;

const orderKey = (orderNumber: string) => ['order', orderNumber];

/** 배송지를 바꾸면 새 금액이 올 때까지 이전 금액을 돌려주고 isPlaceholderData로 알린다. */
export function useCheckout(addressId: number | undefined) {
  return useQuery({
    queryKey: ['checkout', addressId],
    queryFn: async () => {
      const { data } = await browserApi.GET('/api/checkout', { params: { query: { addressId: addressId! } } });
      return data!;
    },
    enabled: addressId !== undefined,
    placeholderData: keepPreviousData,
  });
}

/** 주문을 만들고 이어서 결제한다. 주문을 만들었으면 결제 결과와 상관없이 주문 번호를 돌려준다. */
export function usePlaceOrder(onPlaced: (orderNumber: string) => void) {
  const queryClient = useQueryClient();
  const [keyHolder] = useState(createKeyHolder);
  return useMutation({
    mutationFn: async ({ content, cardToken }: { content: OrderContent; cardToken: string }) => {
      const { addressId, expectedTotal, customisationAgreed } = content;
      const { data } = await browserApi.POST('/api/orders', {
        params: { header: { 'Idempotency-Key': keyHolder.keyFor(content) } },
        body: { addressId, expectedTotal, customisationAgreed },
      });
      const { orderNumber } = data!;
      // 결제가 어떻게 됐는지는 주문 상세가 다시 조회해 보여준다.
      await pay(orderNumber, cardToken).catch(() => undefined);
      return orderNumber;
    },
    onSuccess: onPlaced,
    // 바뀐 금액과 재고를 보여준다. 다시 주문할지는 회원이 정한다.
    onError: () =>
      Promise.all([
        queryClient.invalidateQueries({ queryKey: ['checkout'] }),
        queryClient.invalidateQueries({ queryKey: ['cart'] }),
      ]),
  });
}

export function useOrder(orderNumber: string) {
  return useQuery({
    queryKey: orderKey(orderNumber),
    queryFn: async () => {
      const { data } = await browserApi.GET('/api/orders/{orderNumber}', { params: { path: { orderNumber } } });
      return data!;
    },
    refetchInterval: ({ state }) => (state.data ? pollingInterval(state.data, new Date()) : false),
  });
}

/** @param page 0부터 시작한다. */
export function useOrders(page: number) {
  return useQuery({
    queryKey: ['orders', page],
    queryFn: async () => {
      const { data } = await browserApi.GET('/api/orders', {
        params: { query: { page, pageSize: ORDERS_PER_PAGE } },
      });
      return data!;
    },
  });
}

export function usePayOrder(orderNumber: string) {
  return useOrderMutation(orderNumber, (cardToken: string) => pay(orderNumber, cardToken));
}

export function useCancelOrder(orderNumber: string) {
  return useOrderMutation(orderNumber, () =>
    browserApi.POST('/api/orders/{orderNumber}/cancel', { params: { path: { orderNumber } } }),
  );
}

/** 응답을 받지 못했어도 처리됐을 수 있으므로, 실패해도 주문을 다시 조회할 때까지 진행 중으로 둔다. */
function useOrderMutation<T>(orderNumber: string, mutationFn: (variables: T) => Promise<unknown>) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn,
    onSettled: () => queryClient.invalidateQueries({ queryKey: orderKey(orderNumber) }),
  });
}

function pay(orderNumber: string, cardToken: string) {
  return browserApi.POST('/api/orders/{orderNumber}/payment', {
    params: { path: { orderNumber } },
    body: { cardToken },
  });
}

/** 주문하지 못한 원인이 된 장바구니 항목 */
export function problemItemsOf(error: Error | null): { ids: number[]; status: 'OUT_OF_STOCK' | 'NOT_ON_SALE' } | null {
  if (!(error instanceof ApiError) || !Array.isArray(error.properties.cartItemIds)) {
    return null;
  }
  return {
    ids: error.properties.cartItemIds,
    status: error.code === 'CART_ITEM_NOT_ON_SALE' ? 'NOT_ON_SALE' : 'OUT_OF_STOCK',
  };
}
