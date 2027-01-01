import { MAX_QUERY_LENGTH } from '@/features/catalog/product-search';

type Param = string | string[] | undefined;

/** 관리자 목록의 주소. 빈 조건과 첫 페이지는 넣지 않는다. 주소의 page는 1부터 시작한다. */
export function adminHref(path: string, params: Record<string, string | number | undefined>): string {
  const query = new URLSearchParams();
  for (const [name, value] of Object.entries(params)) {
    if (value !== undefined && value !== '' && !(name === 'page' && value === 1)) {
      query.set(name, String(value));
    }
  }
  return query.size === 0 ? path : `${path}?${query}`;
}

/** 검색어. 없거나 너무 길면 빈 문자열 */
export function parseText(value: Param): string {
  const text = typeof value === 'string' ? value.trim() : '';
  return text.length <= MAX_QUERY_LENGTH ? text : '';
}
