import type { Metadata } from 'next';

import { CartView } from '@/features/cart/cart-view';
import { cartMessages } from '@/features/cart/messages';
import { RequireLogin } from '@/features/member/require-login';

export const metadata: Metadata = { title: cartMessages.cart };

export default function CartPage() {
  return (
    <RequireLogin>
      <CartView />
    </RequireLogin>
  );
}
