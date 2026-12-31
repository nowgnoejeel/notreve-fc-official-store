import type { Metadata } from 'next';

import { AccountNav } from '@/features/member/account-nav';
import { orderMessages } from '@/features/order/messages';
import { OrderDetail } from '@/features/order/order-detail';

export async function generateMetadata({ params }: PageProps<'/orders/[orderNumber]'>): Promise<Metadata> {
  return { title: orderMessages.order((await params).orderNumber) };
}

export default async function OrderPage({ params }: PageProps<'/orders/[orderNumber]'>) {
  const { orderNumber } = await params;
  return (
    <>
      <AccountNav links={[{ href: '/orders', label: orderMessages.orderHistory }]} current={orderNumber} />
      <OrderDetail key={orderNumber} orderNumber={orderNumber} />
    </>
  );
}
