import type { Metadata } from 'next';

import { adminMessages } from '@/features/admin/messages';
import { OrderDetail } from '@/features/admin/order-detail';

export async function generateMetadata({ params }: PageProps<'/admin/orders/[orderNumber]'>): Promise<Metadata> {
  return { title: adminMessages.order((await params).orderNumber) };
}

export default async function AdminOrderPage({ params }: PageProps<'/admin/orders/[orderNumber]'>) {
  const { orderNumber } = await params;
  return <OrderDetail key={orderNumber} orderNumber={orderNumber} />;
}
