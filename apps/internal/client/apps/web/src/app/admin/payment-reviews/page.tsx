import type { Metadata } from 'next';

import { adminMessages } from '@/features/admin/messages';
import { PageTitle } from '@/features/admin/page-parts';
import { PaymentReviewList } from '@/features/admin/payment-review-list';
import { parsePage } from '@/features/catalog/product-search';

export const metadata: Metadata = { title: adminMessages.paymentReviews };

export default async function AdminPaymentReviewsPage({ searchParams }: PageProps<'/admin/payment-reviews'>) {
  const params = await searchParams;
  return (
    <>
      <PageTitle title={adminMessages.paymentReviews} />
      <PaymentReviewList search={{ resolved: params.resolved === 'true', page: parsePage(params.page) }} />
    </>
  );
}
