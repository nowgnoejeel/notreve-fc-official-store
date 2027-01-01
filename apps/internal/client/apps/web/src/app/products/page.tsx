import type { Metadata } from 'next';
import Link from 'next/link';
import { cache } from 'react';

import { Breadcrumb } from '@/components/breadcrumb';
import { ListOptionsForm } from '@/features/catalog/list-options-form';
import { catalogMessages } from '@/features/catalog/messages';
import { Pagination } from '@/features/catalog/pagination';
import { ProductCard } from '@/features/catalog/product-card';
import { ProductFilters } from '@/features/catalog/product-filters';
import {
  parseProductSearch,
  productsHref,
  toQueryString,
  type ProductSearch,
} from '@/features/catalog/product-search';
import { findFilters, findProducts, type Filters } from '@/features/catalog/products';
import { categoryGroupLabel, commonMessages, menuLabel } from '@/lib/labels';

/** 제목과 본문이 같은 요청에서 한 번만 조회하도록 객체 대신 주소로 구분한다. */
const getFilters = cache((query: string) =>
  findFilters(parseProductSearch(Object.fromEntries(new URLSearchParams(query)))),
);

export async function generateMetadata({ searchParams }: PageProps<'/products'>): Promise<Metadata> {
  const search = parseProductSearch(await searchParams);
  return { title: titleOf(search, await getFilters(toQueryString(search))) };
}

export default async function ProductsPage({ searchParams }: PageProps<'/products'>) {
  const search = parseProductSearch(await searchParams);
  const [{ items, totalCount }, filters] = await Promise.all([
    findProducts(search),
    getFilters(toQueryString(search)),
  ]);
  const title = titleOf(search, filters);
  const pageCount = Math.ceil(totalCount / search.pageSize);
  const first = search.page * search.pageSize + 1;

  return (
    <>
      <Breadcrumb current={title} />
      <div className="px-4 wide:grid wide:grid-cols-[240px_minmax(0,1fr)] wide:gap-9 wide:px-6">
        <div>
          <h1 className="pb-4 text-2xl font-semibold wrap-anywhere">{title}</h1>
          <aside className="hidden wide:block">
            <ProductFilters search={search} filters={filters} />
          </aside>
        </div>
        <div>
          <div className="flex flex-wrap items-center justify-between gap-3 pb-4">
            <div className="flex flex-wrap items-center gap-3 text-sm">
              {items.length > 0 && catalogMessages.range(first, first + items.length - 1, totalCount)}
              <ListOptionsForm search={search} />
            </div>
            <Pagination search={search} pageCount={pageCount} />
            <details className="w-full border border-control px-4 py-3 wide:hidden">
              <summary className="text-sm font-semibold">{catalogMessages.filters}</summary>
              <div className="pt-3">
                <ProductFilters search={search} filters={filters} />
              </div>
            </details>
          </div>
          {items.length > 0 ? (
            <ul className="grid grid-cols-2 wide:grid-cols-3">
              {items.map((product) => (
                <li key={product.id} className="border-t border-line px-1.5 pb-4.5 pt-3 wide:px-4 wide:pb-6.5 wide:pt-4.5">
                  <ProductCard product={product} />
                </li>
              ))}
            </ul>
          ) : (
            <div className="border-t border-line py-11">
              <p className="mb-3 font-semibold">{catalogMessages.noProducts}</p>
              <Link href={productsHref()} className="underline underline-offset-3">
                {catalogMessages.viewAllProducts}
              </Link>
            </div>
          )}
          {pageCount > 1 && (
            <div className="flex justify-center border-t border-line pt-5">
              <Pagination search={search} pageCount={pageCount} />
            </div>
          )}
        </div>
      </div>
    </>
  );
}

function titleOf({ menu, category, q }: ProductSearch, { categories }: Filters): string {
  if (q) {
    return catalogMessages.resultsFor(q);
  }
  const selected = categories.find(({ id }) => id === category);
  if (selected) {
    return `${categoryGroupLabel[selected.group]} > ${selected.name}`;
  }
  return menu ? menuLabel[menu] : commonMessages.allProducts;
}
