import type { Metadata } from 'next';

import { parseText } from '@/features/admin/admin-search';
import { adminMessages } from '@/features/admin/messages';
import { PageTitle } from '@/features/admin/page-parts';
import { StockList } from '@/features/admin/stock-list';
import { oneOf, parsePage } from '@/features/catalog/product-search';
import { productStatusLabel } from '@/lib/labels';

export const metadata: Metadata = { title: adminMessages.stock };

export default async function AdminStockPage({ searchParams }: PageProps<'/admin/stock'>) {
  const params = await searchParams;
  return (
    <>
      <PageTitle title={adminMessages.stock} />
      <StockList
        search={{
          status: params.status === 'ALL' ? 'ALL' : (oneOf(productStatusLabel, params.status) ?? 'ON_SALE'),
          q: parseText(params.q),
          page: parsePage(params.page),
        }}
      />
    </>
  );
}
