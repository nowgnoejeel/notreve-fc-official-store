import { expect, test } from 'vitest';

import { formatDateTime, formatPrice } from './format';

test.each([
  [5, '£0.05'],
  [8000, '£80.00'],
  [100000, '£1,000.00'],
])('펜스 %i를 %s로 바꾼다', (pence, expected) => {
  expect(formatPrice(pence)).toBe(expected);
});

test('시각을 정한 시간대로 보여준다', () => {
  expect(formatDateTime('2026-12-31T19:17:05Z', 'Europe/London')).toBe('31 Dec 2026, 19:17');
  expect(formatDateTime('2026-12-31T19:17:05Z', 'Asia/Seoul')).toBe('1 Jan 2027, 04:17');
});
