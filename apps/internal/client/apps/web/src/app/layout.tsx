import type { Metadata } from 'next';
import type { ReactNode } from 'react';

import { SiteFooter } from '@/components/site-footer';
import { SiteHeader } from '@/components/site-header';
import { brandImage } from '@/lib/brand-image';
import { commonMessages } from '@/lib/labels';

import './globals.css';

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
        <SiteHeader />
        <main id="content" className="mx-auto w-full max-w-[1600px]">
          {children}
        </main>
        <SiteFooter />
      </body>
    </html>
  );
}
