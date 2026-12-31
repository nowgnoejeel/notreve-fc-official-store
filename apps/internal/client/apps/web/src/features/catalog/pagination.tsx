import Link from 'next/link';

import { catalogMessages } from './messages';
import { productsHref, type ProductSearch } from './product-search';

export function Pagination({ search, pageCount }: { search: ProductSearch; pageCount: number }) {
  if (pageCount <= 1 || search.page >= pageCount) {
    return null;
  }
  const { page } = search;
  const link = 'grid h-9 min-w-9 place-items-center hover:underline';
  return (
    <nav aria-label={catalogMessages.pagination} className="flex items-center gap-1">
      {page > 0 && (
        <Link className={link} href={productsHref({ ...search, page: page - 1 })} aria-label={catalogMessages.previousPage}>
          ‹
        </Link>
      )}
      <span className="px-2 text-sm">
        {page + 1} / {pageCount}
      </span>
      {page < pageCount - 1 && (
        <Link className={link} href={productsHref({ ...search, page: page + 1 })} aria-label={catalogMessages.nextPage}>
          ›
        </Link>
      )}
    </nav>
  );
}
