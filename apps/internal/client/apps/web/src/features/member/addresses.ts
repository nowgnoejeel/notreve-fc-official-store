import { queryOptions, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import type { components } from '@notrevefc/api-client';

import { browserApi } from '@/lib/api-browser';

export type Address = components['schemas']['AddressResponse'];
export type AddressRequest = components['schemas']['AddressRequest'];

const addressesQuery = queryOptions({
  queryKey: ['addresses'],
  queryFn: async () => {
    const { data } = await browserApi.GET('/api/members/me/addresses');
    return data!;
  },
});

/** 추가한 순서로 온다. */
export function useAddresses() {
  return useQuery(addressesQuery);
}

/** id가 없으면 추가하고, 있으면 수정한다. */
export function useSaveAddress(id: number | undefined) {
  return useAddressMutation((body: AddressRequest) =>
    id === undefined
      ? browserApi.POST('/api/members/me/addresses', { body })
      : browserApi.PUT('/api/members/me/addresses/{id}', { params: { path: { id } }, body }),
  );
}

export function useDeleteAddress() {
  return useAddressMutation((id: number) =>
    browserApi.DELETE('/api/members/me/addresses/{id}', { params: { path: { id } } }),
  );
}

export function useChangeDefaultAddress() {
  return useAddressMutation((id: number) =>
    browserApi.PUT('/api/members/me/addresses/{id}/default', { params: { path: { id } } }),
  );
}

/** 바뀐 목록을 다시 받을 때까지 진행 중으로 둔다. */
function useAddressMutation<T>(mutationFn: (variables: T) => Promise<unknown>) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: addressesQuery.queryKey }),
  });
}
