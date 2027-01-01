import type { ReactNode } from 'react';

import { SiteFooter } from './site-footer';
import { SiteFrame } from './site-frame';
import { CheckoutHeader, SiteHeader } from './site-header';

/** 고객 화면의 머리글과 바닥글 */
export function StoreFrame({ children }: { children: ReactNode }) {
  return (
    <SiteFrame header={<SiteHeader />} checkoutHeader={<CheckoutHeader />} footer={<SiteFooter />}>
      {children}
    </SiteFrame>
  );
}
