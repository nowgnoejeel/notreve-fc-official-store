import { useQuery } from '@tanstack/react-query';
import type { components } from '@notrevefc/api-client';

import { browserApi } from '@/lib/api-browser';
import type { CategoryGroup, ProductType } from '@/lib/labels';

import { useAdminMutation } from './admin-mutation';

export type Category = components['schemas']['AdminCategoryResponse'];
export type Badge = components['schemas']['BadgeResponse'];
export type Player = components['schemas']['PlayerResponse'];

/** 비우거나 잘못 적은 칸은 없는 값으로 보내 백엔드가 알려주게 한다. */
type CategoryInput = { group: CategoryGroup; name: string; productType: ProductType | undefined };
type BadgeInput = { name: string; price: number | undefined };
type PlayerInput = { name: string; number: number | undefined };

/** 묶음과 묶음 안의 순서대로 */
export function useCategories() {
  return useQuery({
    queryKey: ['admin', 'categories'],
    queryFn: async () => (await browserApi.GET('/api/admin/categories')).data!,
  });
}

/** @param id 새로 추가하면 없다. 수정할 때는 상품 유형을 보내지 않는다. */
export function useSaveCategory(id?: number) {
  return useAdminMutation(async ({ group, name, productType }: CategoryInput) =>
    id === undefined
      ? (
          await browserApi.POST('/api/admin/categories', {
            body: { group, name, productType } as components['schemas']['CategoryAddRequest'],
          })
        ).data!
      : (await browserApi.PUT('/api/admin/categories/{id}', { params: { path: { id } }, body: { group, name } })).data!,
  );
}

/** 묶음의 모든 카테고리를 새 순서대로 보낸다. */
export function useMoveCategory() {
  return useAdminMutation((body: components['schemas']['CategoryOrderRequest']) =>
    browserApi.PUT('/api/admin/categories/order', { body }),
  );
}

export function useDeleteCategory() {
  return useAdminMutation((id: number) =>
    browserApi.DELETE('/api/admin/categories/{id}', { params: { path: { id } } }).then(() => undefined),
  );
}

export function useBadges() {
  return useQuery({
    queryKey: ['admin', 'badges'],
    queryFn: async () => (await browserApi.GET('/api/admin/badges')).data!,
  });
}

/** @param id 새로 추가하면 없다. */
export function useSaveBadge(id?: number) {
  return useAdminMutation(async (input: BadgeInput) => {
    const body = input as components['schemas']['BadgeAddRequest'];
    return id === undefined
      ? (await browserApi.POST('/api/admin/badges', { body })).data!
      : (await browserApi.PUT('/api/admin/badges/{id}', { params: { path: { id } }, body })).data!;
  });
}

export function useDeleteBadge() {
  return useAdminMutation((id: number) =>
    browserApi.DELETE('/api/admin/badges/{id}', { params: { path: { id } } }).then(() => undefined),
  );
}

export function usePlayers() {
  return useQuery({
    queryKey: ['admin', 'players'],
    queryFn: async () => (await browserApi.GET('/api/admin/players')).data!,
  });
}

/** @param id 새로 추가하면 없다. */
export function useSavePlayer(id?: number) {
  return useAdminMutation(async (input: PlayerInput) => {
    const body = input as components['schemas']['PlayerAddRequest'];
    return id === undefined
      ? (await browserApi.POST('/api/admin/players', { body })).data!
      : (await browserApi.PUT('/api/admin/players/{id}', { params: { path: { id } }, body })).data!;
  });
}

export function useDeletePlayer() {
  return useAdminMutation((id: number) =>
    browserApi.DELETE('/api/admin/players/{id}', { params: { path: { id } } }).then(() => undefined),
  );
}
