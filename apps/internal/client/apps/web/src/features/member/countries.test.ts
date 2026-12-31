import { expect, test } from 'vitest';

import { countries, countryName } from './countries';

test('영국과 대한민국을 맨 위에 두고 나머지는 이름순으로 보여준다', () => {
  expect(countries.slice(0, 3)).toEqual([
    { code: 'GB', name: 'United Kingdom' },
    { code: 'KR', name: 'South Korea' },
    { code: 'AF', name: 'Afghanistan' },
  ]);
  expect(countries).toHaveLength(249);
  expect(new Set(countries.map(({ code }) => code)).size).toBe(249);
});

test('모든 국가에 이름이 있다', () => {
  expect(countries.filter(({ code, name }) => code === name)).toEqual([]);
  expect(countryName('JP')).toBe('Japan');
});
