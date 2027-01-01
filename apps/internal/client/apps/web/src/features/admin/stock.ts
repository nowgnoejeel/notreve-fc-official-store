import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import type { components } from '@notrevefc/api-client';

import { browserApi } from '@/lib/api-browser';
import type { ProductStatus } from '@/lib/labels';

/** 판매 가능 수량이 이 값 이하이면 재고가 부족하다고 알린다. */
export const LOW_STOCK = 5;

export type ListedStock = components['schemas']['ListedStockResponse'];
type ChangeRequest = components['schemas']['AdjustmentRequest'];
/** 정수를 입력하지 않았으면 quantity가 없다. */
export type StockChangeInput = { quantity: number | undefined; reason: string };

/** @property q 상품명의 일부. 찾지 않으면 빈 문자열 */
export type StockSearch = {
  status: ProductStatus | 'ALL';
  q: string;
  /** 0부터 시작한다. */
  page: number;
};

export function stockWarningOf(available: number): 'LOW' | 'SOLD_OUT' | null {
  if (available <= 0) {
    return 'SOLD_OUT';
  }
  return available <= LOW_STOCK ? 'LOW' : null;
}

export function formatChange(quantity: number): string {
  return quantity > 0 ? `+${quantity}` : `−${-quantity}`;
}

/** 정수가 아니면 undefined. 보내지 않으면 백엔드가 그 칸의 오류로 알려준다. */
export function parseQuantity(text: string): number | undefined {
  return /^-?\d+$/.test(text) ? Number(text) : undefined;
}

/** 판매 중인 상품에서 재고가 부족한 사이즈의 수 */
export function useLowStockCount() {
  return useQuery({
    queryKey: ['admin', 'stocks', 'low-count'],
    queryFn: async () => {
      const { data } = await browserApi.GET('/api/admin/stocks', {
        params: { query: { status: 'ON_SALE', maxAvailable: LOW_STOCK, pageSize: 1 } },
      });
      return data!.totalCount;
    },
  });
}

/** 판매 가능 수량이 적은 순 */
export function useStocks({ status, q, page }: StockSearch) {
  return useQuery({
    queryKey: ['admin', 'stocks', 'list', { status, q, page }],
    queryFn: async () => {
      const { data } = await browserApi.GET('/api/admin/stocks', {
        params: { query: { status: status === 'ALL' ? undefined : status, q: q || undefined, page } },
      });
      return data!;
    },
  });
}

/** 최신순 */
export function useStockChanges(variantId: number, page: number) {
  return useQuery({
    queryKey: ['admin', 'stocks', 'changes', variantId, page],
    queryFn: async () => {
      const { data } = await browserApi.GET('/api/admin/stocks/{variantId}/changes', {
        params: { path: { variantId }, query: { page } },
      });
      return data!;
    },
  });
}

export function useReceiveStock(variantId: number) {
  return useStockChange((body) =>
    browserApi.POST('/api/admin/stocks/{variantId}/receipts', { params: { path: { variantId } }, body }),
  );
}

export function useAdjustStock(variantId: number) {
  return useStockChange((body) =>
    browserApi.POST('/api/admin/stocks/{variantId}/adjustments', { params: { path: { variantId } }, body }),
  );
}

/** 그사이 주문이 들어와 거절됐어도 최신 수량을 보여주도록, 성공과 실패 모두 다시 불러온 뒤 끝난다. */
function useStockChange<T>(send: (body: ChangeRequest) => Promise<{ data?: T }>) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: async (input: StockChangeInput) => (await send(input as ChangeRequest)).data!,
    onSettled: () => queryClient.invalidateQueries({ queryKey: ['admin'] }),
  });
}
