import type { Metadata } from 'next';
import Link from 'next/link';

import { Breadcrumb } from '@/components/breadcrumb';
import { ListOptionsForm } from '@/features/catalog/list-options-form';
import { catalogMessages } from '@/features/catalog/messages';
import { Pagination } from '@/features/catalog/pagination';
import { ProductCard } from '@/features/catalog/product-card';
import { filtersLabel, hasFilters, ProductFilters } from '@/features/catalog/product-filters';
import {
  clearFilters,
  hasSelectedFilter,
  parseProductSearch,
  productsHref,
  type ProductSearch,
} from '@/features/catalog/product-search';
import { findFilters, findProducts, type Category } from '@/features/catalog/products';
import { categoryGroupLabel, commonMessages, type CategoryGroup } from '@/lib/labels';

export async function generateMetadata({ searchParams }: PageProps<'/products'>): Promise<Metadata> {
  return { title: pageNameOf(parseProductSearch(await searchParams)) };
}

export default async function ProductsPage({ searchParams }: PageProps<'/products'>) {
  const search = parseProductSearch(await searchParams);
  const [{ items, totalCount }, filters] = await Promise.all([findProducts(search), findFilters(search)]);
  const category = filters.categories.find(({ id }) => id === search.category);
  const pageCount = Math.ceil(totalCount / search.pageSize);
  const first = search.page * search.pageSize + 1;

  return (
    <>
      <Breadcrumb {...breadcrumbOf(search, category)} />
      <div className="px-4 wide:grid wide:grid-cols-[240px_minmax(0,1fr)] wide:gap-9 wide:px-6">
        <div>
          <ListTitle group={category?.group ?? search.group} category={category} />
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
            {hasFilters(filters) && (
              <details className="w-full border border-control px-4 py-3 wide:hidden">
                <summary className="text-sm font-semibold">{filtersLabel(search)}</summary>
                <div className="pt-3">
                  <ProductFilters search={search} filters={filters} />
                </div>
              </details>
            )}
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
              <div className="flex flex-wrap gap-x-5 gap-y-2">
                {hasSelectedFilter(search) && (
                  <Link href={productsHref(clearFilters(search))} className="underline underline-offset-3">
                    {catalogMessages.clearFilters}
                  </Link>
                )}
                <Link href={productsHref()} className="underline underline-offset-3">
                  {catalogMessages.viewAllProducts}
                </Link>
              </div>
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

/** 카테고리와 관계없는 페이지의 이름 */
function pageNameOf({ q }: ProductSearch): string {
  return q ? catalogMessages.resultsFor(q) : catalogMessages.products;
}

/** 고른 카테고리까지 이어서 보여준다. 검색 결과는 여러 카테고리에 걸치므로 검색어만 보여준다. */
function breadcrumbOf(search: ProductSearch, category: Category | undefined) {
  const group = category?.group ?? search.group;
  if (search.q || !group) {
    return { current: pageNameOf(search) };
  }
  const products = { href: productsHref(), label: catalogMessages.products };
  return category
    ? { links: [products, { href: productsHref({ group }), label: categoryGroupLabel[group] }], current: category.name }
    : { links: [products], current: categoryGroupLabel[group] };
}

/** 고른 카테고리. 대상처럼 카테고리가 아닌 조건은 필터에서만 보여준다. */
function ListTitle({ group, category }: { group?: CategoryGroup; category?: Category }) {
  return (
    <h1 className="pb-4 font-semibold wrap-anywhere">
      <span className="block text-2xl">{group ? categoryGroupLabel[group] : commonMessages.allProducts}</span>{' '}
      {category && <span className="block text-sm font-normal text-muted">{category.name}</span>}
    </h1>
  );
}
