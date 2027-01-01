import type { Metadata } from 'next';
import { notFound } from 'next/navigation';

import { adminMessages } from '@/features/admin/messages';
import { ProductDetail } from '@/features/admin/product-detail';
import { parseId } from '@/features/catalog/product-search';

export const metadata: Metadata = { title: adminMessages.product };

export default async function AdminProductPage({ params }: PageProps<'/admin/products/[id]'>) {
  const id = parseId((await params).id) ?? notFound();
  return <ProductDetail key={id} id={id} />;
}
