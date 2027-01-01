import { useQuery } from '@tanstack/react-query';

import { browserApi } from '@/lib/api-browser';
import type { OrderStatus } from '@/lib/labels';

export function useOrderCount(status: OrderStatus) {
  return useQuery({
    queryKey: ['admin', 'orders', 'count', status],
    queryFn: async () => {
      const { data } = await browserApi.GET('/api/admin/orders', { params: { query: { status, pageSize: 1 } } });
      return data!.totalCount;
    },
  });
}
