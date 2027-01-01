import { useQuery } from '@tanstack/react-query';
import type { components } from '@notrevefc/api-client';

import { browserApi } from '@/lib/api-browser';

export type Category = components['schemas']['AdminCategoryResponse'];

/** 묶음과 묶음 안의 순서대로 */
export function useCategories() {
  return useQuery({
    queryKey: ['admin', 'categories'],
    queryFn: async () => (await browserApi.GET('/api/admin/categories')).data!,
  });
}

export function useBadges() {
  return useQuery({
    queryKey: ['admin', 'badges'],
    queryFn: async () => (await browserApi.GET('/api/admin/badges')).data!,
  });
}
