import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import type { components } from '@notrevefc/api-client';

import { browserApi } from '@/lib/api-browser';
import type { ProductStatus, Size } from '@/lib/labels';

import type { ProductRequest } from './product-input';

export type AdminProduct = components['schemas']['AdminProductResponse'];

/** @property q 상품명의 일부. 찾지 않으면 빈 문자열 */
export type AdminProductSearch = {
  status: ProductStatus | undefined;
  q: string;
  /** 0부터 시작한다. */
  page: number;
};

export type UploadFailure = { name: string; message: string };

/** 최신순 */
export function useAdminProducts({ status, q, page }: AdminProductSearch) {
  return useQuery({
    queryKey: ['admin', 'products', 'list', { status, q, page }],
    queryFn: async () => {
      const { data } = await browserApi.GET('/api/admin/products', {
        params: { query: { status, q: q || undefined, page } },
      });
      return data!;
    },
  });
}

export function useAdminProduct(id: number) {
  return useQuery({
    queryKey: ['admin', 'products', 'detail', id],
    queryFn: async () => (await browserApi.GET('/api/admin/products/{id}', { params: { path: { id } } })).data!,
  });
}

export function useCreateProduct() {
  return useProductChange(async (body: ProductRequest) => (await browserApi.POST('/api/admin/products', { body })).data!);
}

export function useChangeProduct(id: number) {
  return useProductChange(
    async (body: ProductRequest) =>
      (await browserApi.PUT('/api/admin/products/{id}', { params: { path: { id } }, body })).data!,
  );
}

export function useChangeProductStatus(id: number) {
  return useProductChange((status: ProductStatus) =>
    browserApi.PUT('/api/admin/products/{id}/status', { params: { path: { id } }, body: { status } }),
  );
}

/** 연결된 배지를 모두 교체한다. */
export function useChangeProductBadges(id: number) {
  return useProductChange((badgeIds: number[]) =>
    browserApi.PUT('/api/admin/products/{id}/badges', { params: { path: { id } }, body: { badgeIds } }),
  );
}

export function useAddSize(id: number) {
  return useProductChange((size: Size) =>
    browserApi.POST('/api/admin/products/{id}/variants', { params: { path: { id } }, body: { size } }),
  );
}

/** 결과는 올리지 못한 사진이다. */
export function useUploadImages(id: number) {
  return useProductChange((files: File[]) => uploadImages(id, files));
}

export function useDeleteImage(id: number) {
  return useProductChange((imageId: number) =>
    browserApi.DELETE('/api/admin/products/{id}/images/{imageId}', { params: { path: { id, imageId } } }),
  );
}

/** 모든 사진의 ID를 새 순서대로 보낸다. */
export function useChangeImageOrder(id: number) {
  return useProductChange((imageIds: number[]) =>
    browserApi.PUT('/api/admin/products/{id}/images/order', { params: { path: { id } }, body: { imageIds } }),
  );
}

/** 고른 순서대로 저장되도록 한 장씩 올린다. 실패해도 나머지를 계속 올리고, 실패한 것만 돌려준다. */
async function uploadImages(id: number, files: File[]): Promise<UploadFailure[]> {
  const failures: UploadFailure[] = [];
  for (const file of files) {
    try {
      await browserApi.POST('/api/admin/products/{id}/images', {
        params: { path: { id } },
        // API 문서의 타입은 파일도 문자열이라, 파일은 직접 담는다.
        body: { file: file.name },
        bodySerializer: () => {
          const form = new FormData();
          form.append('file', file);
          return form;
        },
      });
    } catch (error) {
      failures.push({ name: file.name, message: (error as Error).message });
    }
  }
  return failures;
}

/** 다른 관리자가 먼저 바꿔 거절됐어도 최신 내용을 보여주도록, 성공과 실패 모두 다시 불러온 뒤 끝난다. */
function useProductChange<V, T>(send: (value: V) => Promise<T>) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: send,
    onSettled: () => queryClient.invalidateQueries({ queryKey: ['admin'] }),
  });
}
