import type { Metadata } from 'next';

import { parsePage } from '@/features/catalog/product-search';
import { AccountNav } from '@/features/member/account-nav';
import { orderMessages } from '@/features/order/messages';
import { OrderList } from '@/features/order/order-list';

export const metadata: Metadata = { title: orderMessages.orderHistory };

export default async function OrdersPage({ searchParams }: PageProps<'/orders'>) {
  return (
    <>
      <AccountNav current={orderMessages.orderHistory} />
      <h1 className="mb-6.5 text-lg font-semibold">{orderMessages.orderHistory}</h1>
      <OrderList page={parsePage((await searchParams).page)} />
    </>
  );
}
