import { expect, test } from 'vitest';

import { MENUS } from './menus';
import { productsHref } from './product-search';

test('메뉴마다 정해진 필터를 고른 목록으로 연결한다', () => {
  expect(Object.values(MENUS).map(({ label, search }) => [label, productsHref(search)])).toEqual([
    ['Kits', '/products?group=KITS'],
    ['Training', '/products?group=TRAINING'],
    ['Men', '/products?audience=MEN'],
    ['Women', '/products?audience=WOMEN'],
    ['Kids', '/products?audience=KIDS'],
    ['Retro', '/products?group=RETRO'],
    ['Accessories', '/products?group=ACCESSORIES'],
    ['Clearance', '/products?clearance=true'],
  ]);
});
