import {
  queryOptions,
  useMutation,
  useQuery,
  useQueryClient,
  type QueryClient,
} from '@tanstack/react-query';
import type { components } from '@notrevefc/api-client';

import { apiFetch, browserApi } from '@/lib/api-browser';
import { ApiError } from '@/lib/errors';

export type Member = components['schemas']['MemberResponse'];
export type LoginRequest = components['schemas']['LoginRequest'];
export type SignUpRequest = components['schemas']['SignUpRequest'];

const LOGIN_REQUIRED = 'LOGIN_REQUIRED';

const memberQuery = queryOptions({
  queryKey: ['member'],
  queryFn: async (): Promise<Member | null> => {
    try {
      const { data } = await browserApi.GET('/api/members/me');
      return data!;
    } catch (error) {
      if (isLoginRequired(error)) {
        return null;
      }
      throw error;
    }
  },
});

/** 로그인하지 않았으면 member가 null이다. 확인하지 못했으면 error가 있다. */
export function useMember() {
  const { data, isPending, error, refetch } = useQuery(memberQuery);
  return { member: data ?? null, isPending, error, refetch };
}

export function useLogin() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: logIn,
    onSuccess: (member) => changeMember(queryClient, member),
  });
}

/** 가입 API는 로그인까지 하지 않으므로 이어서 로그인한다. 가입만 됐으면 null을 돌려준다. */
export function useSignUp() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: async (request: SignUpRequest) => {
      await browserApi.POST('/api/members', { body: request });
      return logIn(request).catch(() => null);
    },
    onSuccess: (member) => member && changeMember(queryClient, member),
  });
}

export function useLogout() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: () => apiFetch('/api/auth/logout', { method: 'POST' }),
    onSuccess: () => changeMember(queryClient, null),
  });
}

/** 화면을 쓰는 중에 세션이 끝났으면 회원 정보를 비운다. 로그인 화면으로는 RequireLogin이 보낸다. */
export function forgetMemberIfLoginRequired(queryClient: QueryClient, error: Error): void {
  if (isLoginRequired(error)) {
    queryClient.setQueryData(memberQuery.queryKey, null);
  }
}

async function logIn({ email, password }: LoginRequest): Promise<Member> {
  const { data } = await browserApi.POST('/api/auth/login', { body: { email, password } });
  return data!;
}

/** 이전 회원의 정보가 남지 않도록 저장해 둔 응답을 모두 비운다. */
async function changeMember(queryClient: QueryClient, member: Member | null): Promise<void> {
  // 바뀌기 전에 보낸 조회가 늦게 끝나 새 회원 정보를 덮어쓰지 않게 한다.
  await queryClient.cancelQueries();
  queryClient.setQueryData(memberQuery.queryKey, member);
  queryClient.removeQueries({ predicate: ({ queryKey }) => queryKey[0] !== memberQuery.queryKey[0] });
}

export function isLoginRequired(error: unknown): boolean {
  return error instanceof ApiError && error.code === LOGIN_REQUIRED;
}
