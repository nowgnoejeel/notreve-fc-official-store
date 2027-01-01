import { expect, test } from 'vitest';

import { fieldsFor, toPence, toPounds, toProductRequest } from './product-input';

const AMOUNT_ERROR = 'Please enter an amount such as 19.99.';

function formOf(values: Record<string, string> = {}): FormData {
  const form = new FormData();
  const defaults = {
    name: 'Home Shirt',
    description: 'Official shirt.',
    categoryId: '1',
    audience: 'MEN',
    price: '80',
    salePrice: '',
    season: '2026-27',
    kitType: 'HOME',
    markingPrice: '15',
  };
  for (const [name, value] of Object.entries({ ...defaults, ...values })) {
    form.set(name, value);
  }
  return form;
}

test('파운드를 펜스로 바꾼다', () => {
  expect(toPence('80')).toBe(8000);
  expect(toPence('80.5')).toBe(8050);
  expect(toPence('19.99')).toBe(1999);
  expect(toPence('0.29')).toBe(29);
});

test.each(['19.999', '1,000', '£20', '-1', '1e3', '', '.5', '5.'])('금액이 아닌 %s는 NaN이다', (text) => {
  expect(toPence(text)).toBeNaN();
});

test('펜스를 입력 칸의 파운드로 바꾼다', () => {
  expect(toPounds(1999)).toBe('19.99');
  expect(toPounds(29)).toBe('0.29');
  expect(toPounds(8000)).toBe('80.00');
  expect(toPounds(null)).toBe('');
});

test('상품 유형에 따라 입력 칸을 정한다', () => {
  expect(fieldsFor('KIT_SHIRT')).toEqual({ kit: true, customisation: true });
  expect(fieldsFor('KIT_OTHER')).toEqual({ kit: true, customisation: false });
  expect(fieldsFor('GENERAL')).toEqual({ kit: false, customisation: false });
});

test('셔츠는 모든 칸을 보낸다', () => {
  expect(toProductRequest(formOf({ salePrice: '40.5', clearance: 'on' }), 'KIT_SHIRT')).toEqual({
    body: {
      name: 'Home Shirt',
      description: 'Official shirt.',
      categoryId: 1,
      audience: 'MEN',
      price: 8000,
      salePrice: 4050,
      clearance: true,
      season: '2026-27',
      kitType: 'HOME',
      markingPrice: 1500,
      sizes: null,
    },
  });
});

test('숨긴 칸은 입력이 남아 있어도 보내지 않는다', () => {
  // 숨긴 칸의 잘못된 금액은 고칠 수 없으므로 오류로 보지 않는다.
  const form = formOf({ markingPrice: 'abc' });
  expect(toProductRequest(form, 'GENERAL')).toMatchObject({
    body: { season: null, kitType: null, markingPrice: null },
  });
  expect(toProductRequest(form, 'KIT_OTHER')).toMatchObject({
    body: { season: '2026-27', kitType: 'HOME', markingPrice: null },
  });
});

test('할인가가 없으면 클리어런스가 아니다', () => {
  expect(toProductRequest(formOf({ clearance: 'on' }), 'GENERAL')).toMatchObject({
    body: { salePrice: null, clearance: false },
  });
});

test('비운 칸은 null로 보낸다', () => {
  expect(toProductRequest(formOf({ audience: '', price: ' ', markingPrice: '' }), 'KIT_SHIRT')).toMatchObject({
    body: { audience: null, price: null, markingPrice: null },
  });
});

test('고른 사이즈를 모두 보낸다', () => {
  const form = formOf();
  form.append('sizes', 'S');
  form.append('sizes', 'M');
  expect(toProductRequest(form, 'GENERAL')).toMatchObject({ body: { sizes: ['S', 'M'] } });
});

test('잘못된 금액을 모두 알린다', () => {
  expect(toProductRequest(formOf({ price: '19.999', salePrice: '£20' }), 'KIT_SHIRT')).toEqual({
    errors: { price: AMOUNT_ERROR, salePrice: AMOUNT_ERROR },
  });
});
