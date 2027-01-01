import { expect, test } from 'vitest';

import { adminHref, parseText } from './admin-search';

test('첫 페이지와 빈 조건은 주소에 넣지 않는다', () => {
  expect(adminHref('/admin/orders', { status: 'PAID', page: 1 })).toBe('/admin/orders?status=PAID');
  expect(adminHref('/admin/orders', { status: '', q: undefined, page: 1 })).toBe('/admin/orders');
  expect(adminHref('/admin/orders', { page: 2 })).toBe('/admin/orders?page=2');
});

test('특수 문자가 있어도 다시 읽으면 같다', () => {
  const q = 'Scarves & Gloves 100% #1';

  const url = new URL(adminHref('/admin/products', { q }), 'http://localhost');

  expect(url.searchParams.get('q')).toBe(q);
});

test('검색어의 공백을 빼고 너무 길면 버린다', () => {
  expect(parseText('  scarf ')).toBe('scarf');
  expect(parseText('a'.repeat(51))).toBe('');
  expect(parseText(undefined)).toBe('');
});
