import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import type { components } from '@notrevefc/api-client';

import { browserApi } from '@/lib/api-browser';
import type { OrderStatus } from '@/lib/labels';

export type AdminOrder = components['schemas']['AdminOrderResponse'];
export type Shipment = components['schemas']['ShipOrderRequest'];
/** 재고를 되돌릴지 고르지 않았으면 restock이 없다. */
export type Cancellation = { reason: string; restock: boolean | undefined };

/** @property q 주문번호 전체. 찾지 않으면 빈 문자열 */
export type AdminOrderSearch = {
  status: OrderStatus | undefined;
  q: string;
  orderId: number | undefined;
  /** 0부터 시작한다. */
  page: number;
};

export type OrderAction =
  | { type: 'PREPARE' | 'START_MARKING' | 'DELIVER' }
  | { type: 'SHIP'; shipment: Shipment }
  | { type: 'CANCEL'; cancellation: Cancellation };

export function useOrderCount(status: OrderStatus) {
  return useQuery({
    queryKey: ['admin', 'orders', 'count', status],
    queryFn: async () => {
      const { data } = await browserApi.GET('/api/admin/orders', { params: { query: { status, pageSize: 1 } } });
      return data!.totalCount;
    },
  });
}

export function useAdminOrders({ status, q, orderId, page }: AdminOrderSearch) {
  return useQuery({
    queryKey: ['admin', 'orders', 'list', { status, q, orderId, page }],
    queryFn: async () => {
      const { data } = await browserApi.GET('/api/admin/orders', {
        params: { query: { status, orderNumber: q || undefined, orderId, page } },
      });
      return data!;
    },
  });
}

export function useAdminOrder(orderNumber: string) {
  return useQuery({
    queryKey: ['admin', 'orders', 'detail', orderNumber],
    queryFn: async () => {
      const { data } = await browserApi.GET('/api/admin/orders/{orderNumber}', {
        params: { path: { orderNumber } },
      });
      return data!;
    },
  });
}

/** 다른 관리자가 먼저 처리해 거절됐어도 최신 상태를 보여주도록, 성공과 실패 모두 다시 불러온 뒤 끝난다. */
export function useOrderAction(orderNumber: string) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (action: OrderAction) => send(orderNumber, action),
    onSettled: () => queryClient.invalidateQueries({ queryKey: ['admin'] }),
  });
}

function send(orderNumber: string, action: OrderAction) {
  const params = { path: { orderNumber } };
  switch (action.type) {
    case 'PREPARE':
      return browserApi.POST('/api/admin/orders/{orderNumber}/prepare', { params });
    case 'START_MARKING':
      return browserApi.POST('/api/admin/orders/{orderNumber}/start-marking', { params });
    case 'SHIP':
      return browserApi.POST('/api/admin/orders/{orderNumber}/ship', { params, body: action.shipment });
    case 'DELIVER':
      return browserApi.POST('/api/admin/orders/{orderNumber}/deliver', { params });
    case 'CANCEL':
      return browserApi.POST('/api/admin/orders/{orderNumber}/cancel', {
        params,
        body: action.cancellation as components['schemas']['AdminCancelOrderRequest'],
      });
  }
}
