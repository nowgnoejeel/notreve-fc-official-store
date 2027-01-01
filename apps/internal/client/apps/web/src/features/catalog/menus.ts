import type { ProductSearch } from './product-search';

type Menu = { label: string; search: Partial<ProductSearch> };

/** 메뉴는 카테고리와 필터 조건의 조합에 붙인 이름이다. 선언한 순서대로 보여준다. */
export const MENUS = {
  kits: { label: 'Kits', search: { group: 'KITS' } },
  training: { label: 'Training', search: { group: 'TRAINING' } },
  men: { label: 'Men', search: { audience: 'MEN' } },
  women: { label: 'Women', search: { audience: 'WOMEN' } },
  kids: { label: 'Kids', search: { audience: 'KIDS' } },
  retro: { label: 'Retro', search: { group: 'RETRO' } },
  accessories: { label: 'Accessories', search: { group: 'ACCESSORIES' } },
  clearance: { label: 'Clearance', search: { clearance: true } },
} satisfies Record<string, Menu>;
