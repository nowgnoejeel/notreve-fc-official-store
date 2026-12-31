import { expect, test } from 'vitest';

import { toApiError } from './errors';

const UNEXPECTED = 'Something went wrong. Please try again.';

function problem(status: number, body: object): Response {
  return new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/problem+json' } });
}

test('입력 오류를 칸별 문구로 바꾼다', async () => {
  const error = await toApiError(
    problem(400, {
      title: 'Bad Request',
      status: 400,
      detail: 'Please check your details.',
      code: 'INVALID_INPUT',
      errors: [
        { field: 'email', message: 'Please enter a valid email address.' },
        { field: 'email', message: 'Email address must be 254 characters or fewer.' },
        { field: 'name', message: 'Please enter your name.' },
      ],
    }),
  );

  expect(error).toMatchObject({ status: 400, code: 'INVALID_INPUT', message: 'Please check your details.' });
  expect(error.fieldErrors).toEqual({
    email: 'Please enter a valid email address.',
    name: 'Please enter your name.',
  });
});

test('오류에 담긴 추가 값을 남긴다', async () => {
  const error = await toApiError(
    problem(409, { status: 409, detail: 'The total has changed.', code: 'PRICE_CHANGED', totalAmount: 11195 }),
  );

  expect(error.properties).toEqual({ totalAmount: 11195 });
  expect(error.fieldErrors).toEqual({});
});

test.each([
  ['HTML', new Response('<html></html>', { status: 502 })],
  ['코드가 없는 JSON', problem(404, { status: 404, detail: 'No static resource.' })],
  ['객체가 아닌 JSON', new Response('null', { status: 500 })],
])('형식이 다른 %s 응답은 공통 문구로 바꾼다', async (_, response) => {
  const error = await toApiError(response);

  expect(error).toMatchObject({ status: response.status, code: null, message: UNEXPECTED });
});
