import { useQuery } from '@tanstack/react-query';

import { browserApi } from '@/lib/api-browser';

/** 아직 닫지 않은 결제 확인 항목의 수 */
export function useOpenReviewCount() {
  return useQuery({
    queryKey: ['admin', 'payment-reviews', 'open-count'],
    queryFn: async () => {
      const { data } = await browserApi.GET('/api/admin/payment-reviews', {
        params: { query: { resolved: false, pageSize: 1 } },
      });
      return data!.totalCount;
    },
  });
}
