import type { Metadata } from 'next';

import { adminMessages } from '@/features/admin/messages';
import { BackLink, PageTitle } from '@/features/admin/page-parts';
import { NewProductForm } from '@/features/admin/product-form';

export const metadata: Metadata = { title: adminMessages.addProduct };

export default function NewProductPage() {
  return (
    <>
      <BackLink href="/admin/products">{adminMessages.products}</BackLink>
      <PageTitle title={adminMessages.addProduct} />
      <NewProductForm />
    </>
  );
}
