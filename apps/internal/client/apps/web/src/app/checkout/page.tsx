import type { Metadata } from 'next';

import { RequireLogin } from '@/features/member/require-login';
import { CheckoutView } from '@/features/order/checkout-view';
import { orderMessages } from '@/features/order/messages';

export const metadata: Metadata = { title: orderMessages.checkout };

export default async function CheckoutPage({ searchParams }: PageProps<'/checkout'>) {
  return (
    <RequireLogin>
      <CheckoutView latestAddress={(await searchParams).address === 'latest'} />
    </RequireLogin>
  );
}
