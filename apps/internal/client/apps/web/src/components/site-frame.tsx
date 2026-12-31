'use client';

import { usePathname } from 'next/navigation';
import type { ReactNode } from 'react';

const FULL_SCREEN_PATHS = ['/login', '/signup'];
const CHECKOUT_PATH = '/checkout';

/** 로그인과 가입 화면에는 머리글과 바닥글을 두지 않고, 주문 화면에는 간단한 머리글을 둔다. */
export function SiteFrame({
  header,
  checkoutHeader,
  footer,
  children,
}: {
  header: ReactNode;
  checkoutHeader: ReactNode;
  footer: ReactNode;
  children: ReactNode;
}) {
  const pathname = usePathname();
  if (FULL_SCREEN_PATHS.includes(pathname)) {
    return (
      <main id="content" className="grid flex-1">
        {children}
      </main>
    );
  }
  return (
    <>
      {pathname === CHECKOUT_PATH ? checkoutHeader : header}
      <main id="content" className="mx-auto w-full max-w-[1600px]">
        {children}
      </main>
      {footer}
    </>
  );
}
