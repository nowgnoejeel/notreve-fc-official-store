import { createApiClient } from '@notrevefc/api-client';

import { ApiError, toApiError } from './errors';

const READ_METHODS = new Set(['GET', 'HEAD']);

/** 상태를 바꾸는 요청에 CSRF 헤더를 넣고, 성공이 아닌 응답은 {@link ApiError}로 던진다. */
export async function apiFetch(input: RequestInfo | URL, init?: RequestInit): Promise<Response> {
  const request = new Request(input, init);
  if (!READ_METHODS.has(request.method)) {
    if (!csrfToken()) {
      // 처음 방문했거나 로그아웃한 뒤에는 쿠키가 없다. 로그인하지 않아도 응답에 쿠키가 담긴다.
      await send('/api/members/me');
    }
    request.headers.set('X-XSRF-TOKEN', csrfToken() ?? '');
  }
  const response = await send(request);
  if (!response.ok) {
    throw await toApiError(response);
  }
  return response;
}

/** 브라우저에서만 쓴다. 문서에 없는 로그아웃은 {@link apiFetch}로 호출한다. */
export const browserApi = createApiClient({ baseUrl: '', fetch: apiFetch });

async function send(input: RequestInfo): Promise<Response> {
  try {
    return await fetch(input);
  } catch {
    throw new ApiError(0);
  }
}

function csrfToken(): string | undefined {
  return document.cookie
    .split('; ')
    .find((cookie) => cookie.startsWith('XSRF-TOKEN='))
    ?.slice('XSRF-TOKEN='.length);
}
