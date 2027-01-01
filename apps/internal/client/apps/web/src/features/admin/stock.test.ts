import { expect, test } from 'vitest';

import { formatChange, parseQuantity, stockWarningOf } from './stock';

test('5개 이하는 부족, 0개는 품절로 알린다', () => {
  expect(stockWarningOf(6)).toBeNull();
  expect(stockWarningOf(5)).toBe('LOW');
  expect(stockWarningOf(1)).toBe('LOW');
  expect(stockWarningOf(0)).toBe('SOLD_OUT');
});

test('바뀐 수량에는 늘어도 부호를 붙인다', () => {
  expect(formatChange(3)).toBe('+3');
  expect(formatChange(-3)).toBe('−3');
});

test('정수가 아닌 수량은 보내지 않는다', () => {
  expect(parseQuantity('20')).toBe(20);
  expect(parseQuantity('-3')).toBe(-3);
  expect(parseQuantity('0')).toBe(0);
  expect(parseQuantity('1.5')).toBeUndefined();
  expect(parseQuantity('1e3')).toBeUndefined();
  expect(parseQuantity('')).toBeUndefined();
});
