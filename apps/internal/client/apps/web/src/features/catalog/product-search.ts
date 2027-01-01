import {
  audienceLabel,
  categoryGroupLabel,
  kitTypeLabel,
  sizeLabel,
  sortLabel,
  type Audience,
  type CategoryGroup,
  type KitType,
  type ProductSort,
  type Size,
} from '@/lib/labels';

/** 백엔드가 받는 값의 한도 */
export const MAX_QUERY_LENGTH = 50;
const MAX_PAGE = 100_000;

/** PC의 3열과 모바일의 2열이 모두 채워지는 개수. 백엔드는 60개까지 받는다. */
export const PAGE_SIZES = [12, 24, 36, 60];
const DEFAULT_PAGE_SIZE = PAGE_SIZES[0];

export type ProductSearch = {
  /** 묶음과 카테고리는 둘 중 하나만 고른다. */
  group?: CategoryGroup;
  /** 카테고리의 ID */
  category?: number;
  audience?: Audience;
  /** 클리어런스 상품만 보는지 */
  clearance?: true;
  kitType?: KitType;
  size?: Size;
  q?: string;
  sort: ProductSort;
  /** 0부터 시작한다. 주소의 page는 1부터 시작한다. */
  page: number;
  pageSize: number;
};

export type SearchParams = Record<string, string | string[] | undefined>;

/** 주소는 누구나 고칠 수 있으므로 잘못된 조건은 오류로 다루지 않고 뺀다. */
export function parseProductSearch(params: SearchParams): ProductSearch {
  const category = parseId(params.category);
  const group = category ? undefined : oneOf(categoryGroupLabel, params.group);
  const audience = oneOf(audienceLabel, params.audience);
  const kitType = oneOf(kitTypeLabel, params.kitType);
  const size = oneOf(sizeLabel, params.size);
  const q = typeof params.q === 'string' ? params.q.trim() : '';
  return {
    ...(group && { group }),
    ...(category && { category }),
    ...(audience && { audience }),
    ...(params.clearance === 'true' && { clearance: true }),
    ...(kitType && { kitType }),
    ...(size && { size }),
    ...(q && q.length <= MAX_QUERY_LENGTH && { q }),
    sort: oneOf(sortLabel, params.sort) ?? 'LATEST',
    page: parsePage(params.page),
    pageSize: PAGE_SIZES.find((size) => String(size) === params.pageSize) ?? DEFAULT_PAGE_SIZE,
  };
}

/** 기본값은 뺀다. */
export function toQueryString({ page, pageSize, sort, ...filters }: ProductSearch): string {
  const params = new URLSearchParams();
  for (const [name, value] of Object.entries(filters)) {
    if (value) {
      params.set(name, String(value));
    }
  }
  if (sort !== 'LATEST') {
    params.set('sort', sort);
  }
  if (pageSize !== DEFAULT_PAGE_SIZE) {
    params.set('pageSize', String(pageSize));
  }
  if (page > 0) {
    params.set('page', String(page + 1));
  }
  return params.toString();
}

export function productsHref(search: Partial<ProductSearch> = {}): string {
  const query = toQueryString({ sort: 'LATEST', page: 0, pageSize: DEFAULT_PAGE_SIZE, ...search });
  return query ? `/products?${query}` : '/products';
}

/** 안전하게 다룰 수 있는 크기의 양의 정수만 읽는다. */
export function parseId(value: string | string[] | undefined): number | undefined {
  return typeof value === 'string' && /^[1-9]\d{0,14}$/.test(value) ? Number(value) : undefined;
}

/** 카테고리와 검색어는 두고 필터만 지운다. */
export function clearFilters(search: ProductSearch): ProductSearch {
  return { ...search, audience: undefined, clearance: undefined, kitType: undefined, size: undefined, page: 0 };
}

export function hasSelectedFilter({ audience, clearance, kitType, size }: ProductSearch): boolean {
  return Boolean(audience || clearance || kitType || size);
}

export function oneOf<T extends string>(labels: Record<T, string>, value: string | string[] | undefined): T | undefined {
  return typeof value === 'string' && Object.hasOwn(labels, value) ? (value as T) : undefined;
}

/** 주소의 page를 0부터 시작하는 값으로 바꾼다. 잘못된 값은 첫 페이지로 본다. */
export function parsePage(value: string | string[] | undefined): number {
  if (typeof value !== 'string' || !/^\d{1,6}$/.test(value)) {
    return 0;
  }
  const page = Number(value) - 1;
  return page >= 0 && page <= MAX_PAGE ? page : 0;
}
