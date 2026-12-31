import { usePathname, useRouter } from 'next/navigation';

import { useAddToCart, type CartItemAddRequest } from '@/features/cart/cart';
import { loginHref } from '@/features/member/next-path';
import { isLoginRequired } from '@/features/member/session';

/** 로그인하지 않았으면 보던 상품으로 돌아오도록 로그인 화면으로 보낸다. */
export function useAddProduct() {
  const add = useAddToCart();
  const router = useRouter();
  const pathname = usePathname();
  return {
    isPending: add.isPending,
    error: isLoginRequired(add.error) ? null : add.error,
    reset: add.reset,
    mutate: (request: CartItemAddRequest, { onSuccess }: { onSuccess: () => void }) =>
      add.mutate(request, {
        onSuccess,
        onError: (error) => {
          if (isLoginRequired(error)) {
            router.push(loginHref(pathname));
          }
        },
      }),
  };
}
