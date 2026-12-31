import { expect, test } from 'vitest';

import { loginHref, safeNextPath } from './next-path';

test('사이트 안의 경로는 조건까지 그대로 돌려준다', () => {
  expect(safeNextPath('/orders?page=2')).toBe('/orders?page=2');
});

test.each([
  'https://evil.example',
  '//evil.example',
  '/\\evil.example',
  '/\t/evil.example',
  '/.//evil.example',
  'javascript:alert(1)',
  'orders',
  '',
  null,
])('사이트 밖으로 나갈 수 있는 %j는 홈으로 바꾼다', (value) => {
  expect(safeNextPath(value)).toBe('/');
});

test('로그인 주소에 돌아올 경로를 담는다', () => {
  expect(loginHref('/products?q=home&page=2')).toBe('/login?next=%2Fproducts%3Fq%3Dhome%26page%3D2');
  expect(loginHref('/')).toBe('/login');
});
