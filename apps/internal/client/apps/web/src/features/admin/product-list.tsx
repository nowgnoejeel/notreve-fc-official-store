'use client';

import Link from 'next/link';

import { ErrorMessage } from '@/components/error-message';
import { Loading } from '@/components/loading';
import { PageLinks } from '@/components/page-links';
import { Thumbnail } from '@/components/thumbnail';
import { formatPrice } from '@/lib/format';
import { productStatusLabel } from '@/lib/labels';

import { adminHref } from './admin-search';
import { AdminTable, EmptyList, ListTools } from './list';
import { adminMessages, stockWarningLabel } from './messages';
import { categoryLabel } from './product-form';
import { ProductStatusBadge } from './product-status-badge';
import { useAdminProducts, type AdminProductSearch } from './products';

const PATH = '/admin/products';

const STATUS_OPTIONS = [
  { value: '', label: adminMessages.allStatuses },
  ...Object.entries(productStatusLabel).map(([value, label]) => ({ value, label })),
];

export function ProductList({ search }: { search: AdminProductSearch }) {
  const { status, q } = search;
  return (
    <>
      <ListTools
        path={PATH}
        statusLabel={adminMessages.status}
        options={STATUS_OPTIONS}
        status={status ?? ''}
        searchLabel={adminMessages.productName}
        q={q}
      />
      <Products search={search} />
    </>
  );
}

function Products({ search }: { search: AdminProductSearch }) {
  const { data: products, error } = useAdminProducts(search);
  const { page, ...filters } = search;
  const hrefOf = (page: number) => adminHref(PATH, { ...filters, page: page + 1 });
  if (!products) {
    return error ? <ErrorMessage error={error} /> : <Loading />;
  }
  if (products.items.length === 0) {
    return <EmptyList totalCount={products.totalCount} message={adminMessages.noProducts} firstPageHref={hrefOf(0)} />;
  }
  return (
    <>
      <AdminTable
        label={adminMessages.products}
        columns={[
          { label: adminMessages.product },
          { label: adminMessages.category },
          { label: adminMessages.status },
          { label: adminMessages.price, align: 'right' },
          { label: adminMessages.available, align: 'right' },
        ]}
      >
        {products.items.map(({ id, name, category, status, price, salePrice, imageUrl, available }) => (
          <tr key={id} className="border-b border-line *:py-2.5 *:pr-3">
            <td>
              <div className="flex min-w-50 items-center gap-3">
                <span className="grid w-11 shrink-0">
                  <Thumbnail url={imageUrl} />
                </span>
                <Link
                  href={`${PATH}/${id}`}
                  className="text-link underline-offset-4 wrap-anywhere hover:underline"
                >
                  {name}
                </Link>
              </div>
            </td>
            <td className="max-wide:min-w-40">{categoryLabel(category)}</td>
            <td>
              <ProductStatusBadge status={status} />
            </td>
            <td className="text-right tabular-nums">
              {formatPrice(salePrice ?? price)}
              {salePrice !== null && <s className="block text-[13px] text-muted">{formatPrice(price)}</s>}
            </td>
            <td className="whitespace-nowrap text-right tabular-nums">
              {available > 0 ? available : <span className="text-danger">{stockWarningLabel.SOLD_OUT}</span>}
            </td>
          </tr>
        ))}
      </AdminTable>
      <div className="mt-5 flex justify-center empty:hidden">
        <PageLinks page={page} pageCount={Math.ceil(products.totalCount / products.pageSize)} hrefOf={hrefOf} />
      </div>
    </>
  );
}
