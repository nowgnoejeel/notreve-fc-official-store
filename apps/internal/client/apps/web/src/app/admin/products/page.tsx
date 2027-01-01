import type { Metadata } from 'next';
import Link from 'next/link';

import { buttonStyles } from '@/components/button';
import { parseText } from '@/features/admin/admin-search';
import { adminMessages } from '@/features/admin/messages';
import { PageTitle } from '@/features/admin/page-parts';
import { ProductList } from '@/features/admin/product-list';
import { oneOf, parsePage } from '@/features/catalog/product-search';
import { productStatusLabel } from '@/lib/labels';

export const metadata: Metadata = { title: adminMessages.products };

export default async function AdminProductsPage({ searchParams }: PageProps<'/admin/products'>) {
  const params = await searchParams;
  return (
    <>
      <PageTitle title={adminMessages.products}>
        <Link href="/admin/products/new" className={buttonStyles.primary}>
          {adminMessages.addProduct}
        </Link>
      </PageTitle>
      <ProductList
        search={{
          status: oneOf(productStatusLabel, params.status),
          q: parseText(params.q),
          page: parsePage(params.page),
        }}
      />
    </>
  );
}
