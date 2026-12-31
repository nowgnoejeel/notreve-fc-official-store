import { afterEach, beforeEach, expect, test, vi } from 'vitest';

import { apiFetch } from './api-browser';
import { ApiError } from './errors';

const URL = 'http://localhost/api/members/me/addresses';
const page = { cookie: '' };
const send = vi.fn<typeof fetch>();

beforeEach(() => {
  page.cookie = '';
  send.mockReset().mockImplementation(async () => new Response(null, { status: 204 }));
  vi.stubGlobal('document', page);
  vi.stubGlobal('fetch', send);
});

afterEach(() => vi.unstubAllGlobals());

function sentRequest(index: number): Request {
  return send.mock.calls[index][0] as Request;
}

test('쿠키의 CSRF 토큰을 헤더로 보낸다', async () => {
  page.cookie = 'theme=light; XSRF-TOKEN=token-1';

  await apiFetch(new Request(URL, { method: 'POST' }));

  expect(send).toHaveBeenCalledTimes(1);
  expect(sentRequest(0).headers.get('X-XSRF-TOKEN')).toBe('token-1');
});

test('쿠키가 없으면 조회를 한 번 보내 받은 뒤 보낸다', async () => {
  send.mockImplementationOnce(async () => {
    page.cookie = 'XSRF-TOKEN=token-2';
    return new Response(null, { status: 401 });
  });

  await apiFetch(new Request(URL, { method: 'DELETE' }));

  expect(send).toHaveBeenCalledTimes(2);
  expect(send.mock.calls[0][0]).toBe('/api/members/me');
  expect(sentRequest(1).method).toBe('DELETE');
  expect(sentRequest(1).headers.get('X-XSRF-TOKEN')).toBe('token-2');
});

test('조회에는 CSRF 헤더를 넣지 않는다', async () => {
  page.cookie = 'XSRF-TOKEN=token-1';

  await apiFetch(new Request(URL));

  expect(send).toHaveBeenCalledTimes(1);
  expect(sentRequest(0).headers.has('X-XSRF-TOKEN')).toBe(false);
});

test('성공이 아닌 응답은 ApiError로 던진다', async () => {
  send.mockResolvedValue(
    new Response(JSON.stringify({ code: 'LOGIN_REQUIRED', detail: 'Please sign in to continue.' }), { status: 401 }),
  );

  const error = await apiFetch(new Request(URL)).catch((thrown: unknown) => thrown);

  expect(error).toBeInstanceOf(ApiError);
  expect(error).toMatchObject({ status: 401, code: 'LOGIN_REQUIRED', message: 'Please sign in to continue.' });
});

test('응답을 받지 못하면 상태가 0인 ApiError를 던진다', async () => {
  send.mockRejectedValue(new TypeError('Failed to fetch'));

  const error = await apiFetch(new Request(URL, { method: 'POST' })).catch((thrown: unknown) => thrown);

  expect(error).toBeInstanceOf(ApiError);
  expect(error).toMatchObject({ status: 0, code: null, message: 'Something went wrong. Please try again.' });
});
