import { PageLinks } from '@/components/page-links';

import { productsHref, type ProductSearch } from './product-search';

export function Pagination({ search, pageCount }: { search: ProductSearch; pageCount: number }) {
  if (search.page >= pageCount) {
    return null;
  }
  return <PageLinks page={search.page} pageCount={pageCount} hrefOf={(page) => productsHref({ ...search, page })} />;
}
