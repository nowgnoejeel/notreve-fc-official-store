import { useMutation, useQueryClient } from '@tanstack/react-query';

/** 다른 관리자가 먼저 바꿔 거절됐어도 최신 내용을 보여주도록, 성공과 실패 모두 다시 불러온 뒤 끝난다. */
export function useAdminMutation<V, T>(send: (value: V) => Promise<T>) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: send,
    onSettled: () => queryClient.invalidateQueries({ queryKey: ['admin'] }),
  });
}
