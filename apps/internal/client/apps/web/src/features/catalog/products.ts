import 'server-only';

import type { components } from '@notrevefc/api-client';

import { serverApi } from '@/lib/api-server';

import type { ProductSearch } from './product-search';

export type ListedProduct = components['schemas']['ListedProductResponse'];
export type Product = components['schemas']['ProductResponse'];
export type Category = components['schemas']['CategoryOptionResponse'];
export type Filters = components['schemas']['ProductFiltersResponse'];

export async function findProducts(search: ProductSearch) {
  const { sort, page, pageSize } = search;
  const { data, response } = await serverApi.GET('/api/products', {
    params: { query: { ...conditionOf(search), sort, page, pageSize } },
  });
  if (!data) {
    throw new Error(`상품 목록을 불러오지 못했습니다: ${response.status}`);
  }
  return data;
}

/** 조건에 맞는 상품에 있는 필터 값. 이미 고른 값도 들어 있다. */
export async function findFilters(search: ProductSearch): Promise<Filters> {
  const { data, response } = await serverApi.GET('/api/products/filters', { params: { query: conditionOf(search) } });
  if (!data) {
    throw new Error(`상품 필터를 불러오지 못했습니다: ${response.status}`);
  }
  return data;
}

function conditionOf({ group, category, audience, clearance, kitType, size, q }: ProductSearch) {
  return { group, categoryId: category, audience, clearance, kitType, size, q };
}

/** @returns 없거나 판매하지 않는 상품이면 null */
export async function findProduct(id: number): Promise<Product | null> {
  const { data, response } = await serverApi.GET('/api/products/{id}', { params: { path: { id } } });
  if (response.status === 404) {
    return null;
  }
  if (!data) {
    throw new Error(`상품을 불러오지 못했습니다: ${response.status}`);
  }
  return data;
}
