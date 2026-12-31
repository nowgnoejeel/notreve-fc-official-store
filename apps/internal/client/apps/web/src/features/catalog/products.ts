import 'server-only';

import type { components } from '@notrevefc/api-client';

import { serverApi } from '@/lib/api-server';

import type { ProductSearch } from './product-search';

export type ListedProduct = components['schemas']['ListedProductResponse'];
export type Product = components['schemas']['ProductResponse'];

export async function findProducts(search: ProductSearch) {
  const { data, response } = await serverApi.GET('/api/products', { params: { query: search } });
  if (!data) {
    throw new Error(`상품 목록을 불러오지 못했습니다: ${response.status}`);
  }
  return data;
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
