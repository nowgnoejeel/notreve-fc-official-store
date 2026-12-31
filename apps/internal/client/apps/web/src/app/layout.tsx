import type { Metadata } from 'next';
import type { ReactNode } from 'react';

import { SiteFooter } from '@/components/site-footer';
import { SiteFrame } from '@/components/site-frame';
import { CheckoutHeader, SiteHeader } from '@/components/site-header';
import { brandImage } from '@/lib/brand-image';
import { commonMessages } from '@/lib/labels';

import './globals.css';
import { Providers } from './providers';

export const metadata: Metadata = {
  title: { default: commonMessages.storeName, template: `%s | ${commonMessages.storeName}` },
  description: commonMessages.storeDescription,
  icons: brandImage('emblem'),
};

export default function RootLayout({ children }: { children: ReactNode }) {
  return (
    <html lang="en-GB">
      <body className="flex min-h-dvh flex-col">
        <a href="#content" className="sr-only focus:not-sr-only focus:p-3">
          {commonMessages.skipToContent}
        </a>
        <Providers>
          <SiteFrame header={<SiteHeader />} checkoutHeader={<CheckoutHeader />} footer={<SiteFooter />}>
            {children}
          </SiteFrame>
        </Providers>
      </body>
    </html>
  );
}
