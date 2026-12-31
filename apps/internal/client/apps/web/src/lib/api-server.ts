import 'server-only';

import { createApiClient } from '@notrevefc/api-client';

/** 로그인이 필요 없는 조회에만 쓴다. 회원의 쿠키를 보내지 않는다. */
export const serverApi = createApiClient({
  baseUrl: process.env.API_URL ?? 'http://localhost:8080',
  fetch: (input, init) => fetch(input, { ...init, cache: 'no-store' }),
});
