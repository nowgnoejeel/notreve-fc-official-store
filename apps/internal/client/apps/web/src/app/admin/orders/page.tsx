import type { Metadata } from 'next';

import { parseText } from '@/features/admin/admin-search';
import { adminMessages } from '@/features/admin/messages';
import { OrderList } from '@/features/admin/order-list';
import { PageTitle } from '@/features/admin/page-parts';
import { oneOf, parseId, parsePage } from '@/features/catalog/product-search';
import { orderStatusLabel } from '@/lib/labels';

export const metadata: Metadata = { title: adminMessages.orders };

export default async function AdminOrdersPage({ searchParams }: PageProps<'/admin/orders'>) {
  const params = await searchParams;
  return (
    <>
      <PageTitle title={adminMessages.orders} />
      <OrderList
        search={{
          status: oneOf(orderStatusLabel, params.status),
          q: parseText(params.q),
          orderId: parseId(params.orderId),
          page: parsePage(params.page),
        }}
      />
    </>
  );
}
