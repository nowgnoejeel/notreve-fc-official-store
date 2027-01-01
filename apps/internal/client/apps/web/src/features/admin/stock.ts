import { useQuery } from '@tanstack/react-query';

import { browserApi } from '@/lib/api-browser';

/** 판매 가능 수량이 이 값 이하이면 재고가 부족하다고 알린다. */
export const LOW_STOCK = 5;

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
