import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import type { components } from '@notrevefc/api-client';

import { browserApi } from '@/lib/api-browser';

export type PaymentReview = components['schemas']['PaymentReviewResponse'];

export type PaymentReviewSearch = {
  /** 닫힌 항목을 볼지 */
  resolved: boolean;
  /** 0부터 시작한다. */
  page: number;
};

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

/** 최신순 */
export function usePaymentReviews({ resolved, page }: PaymentReviewSearch) {
  return useQuery({
    queryKey: ['admin', 'payment-reviews', 'list', { resolved, page }],
    queryFn: async () => {
      const { data } = await browserApi.GET('/api/admin/payment-reviews', {
        params: { query: { resolved, page } },
      });
      return data!;
    },
  });
}

/** 환불은 서버가 잠시 뒤에 처리하므로, 성공은 다시 시도하도록 요청했다는 뜻이다. */
export function useRetryRefund() {
  return useReviewAction((id: number) =>
    browserApi.POST('/api/admin/payment-reviews/{id}/retry-refund', { params: { path: { id } } }),
  );
}

export function useResolveReview(id: number) {
  return useReviewAction((body: components['schemas']['ResolveReviewRequest']) =>
    browserApi.POST('/api/admin/payment-reviews/{id}/resolve', { params: { path: { id } }, body }),
  );
}

/** 다른 관리자가 먼저 처리해 거절됐어도 최신 내용을 보여주도록, 성공과 실패 모두 다시 불러온 뒤 끝난다. */
function useReviewAction<T>(send: (input: T) => Promise<unknown>) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: send,
    onSettled: () => queryClient.invalidateQueries({ queryKey: ['admin'] }),
  });
}
