import { expect, test } from 'vitest';

import { parseProductSearch, toQueryString, type ProductSearch } from './product-search';

const DEFAULTS: ProductSearch = { sort: 'LATEST', page: 0, pageSize: 12 };

test('주소의 조건을 읽는다', () => {
  expect(
    parseProductSearch({
      category: '1',
      audience: 'WOMEN',
      kitType: 'HOME',
      size: 'M',
      q: ' shirt ',
      sort: 'PRICE_ASC',
      page: '2',
      pageSize: '24',
    }),
  ).toEqual({
    category: 1,
    audience: 'WOMEN',
    kitType: 'HOME',
    size: 'M',
    q: 'shirt',
    sort: 'PRICE_ASC',
    page: 1,
    pageSize: 24,
  });
});

test.each([
  ['없는 묶음', { group: 'FOO' }],
  ['물려받은 속성 이름', { group: 'toString' }],
  ['true가 아닌 클리어런스', { clearance: 'false' }],
  ['예전 주소의 분류', { category: 'KIT' }],
  ['0인 카테고리', { category: '0' }],
  ['음수 카테고리', { category: '-1' }],
  ['소수 카테고리', { category: '1.5' }],
  ['너무 큰 카테고리', { category: '99999999999999999999' }],
  ['없는 대상', { audience: 'BABY' }],
  ['없는 정렬', { sort: 'NAME' }],
  ['음수 페이지', { page: '-1' }],
  ['0 페이지', { page: '0' }],
  ['숫자가 아닌 페이지', { page: 'abc' }],
  ['너무 큰 페이지', { page: '99999999999' }],
  ['고를 수 없는 표시 개수', { pageSize: '1000' }],
  ['51자 검색어', { q: 'a'.repeat(51) }],
  ['빈 검색어', { q: '  ' }],
  ['두 번 온 값', { group: ['KITS', 'RETRO'], category: ['1', '2'], q: ['a', 'b'], page: ['1', '2'] }],
])('%s은(는) 무시한다', (_, params) => {
  expect(parseProductSearch(params)).toEqual(DEFAULTS);
});

test('묶음과 카테고리가 모두 있으면 카테고리만 쓴다', () => {
  expect(parseProductSearch({ group: 'KITS', category: '4' })).toEqual({ ...DEFAULTS, category: 4 });
});

test('묶음과 클리어런스를 읽는다', () => {
  expect(parseProductSearch({ group: 'KITS', clearance: 'true' })).toEqual({
    ...DEFAULTS,
    group: 'KITS',
    clearance: true,
  });
});

test('기본값은 주소에서 뺀다', () => {
  expect(toQueryString(DEFAULTS)).toBe('');
});

test('주소로 바꾼 조건을 다시 읽으면 같다', () => {
  const search: ProductSearch = {
    category: 12,
    audience: 'KIDS',
    clearance: true,
    size: 'XL',
    kitType: 'AWAY',
    q: 'a&b',
    sort: 'PRICE_DESC',
    page: 3,
    pageSize: 60,
  };

  expect(toQueryString(search)).toContain('page=4');
  expect(parseProductSearch(Object.fromEntries(new URLSearchParams(toQueryString(search))))).toEqual(search);
});
