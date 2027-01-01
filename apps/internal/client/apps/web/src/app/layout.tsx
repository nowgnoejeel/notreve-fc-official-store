import type { Metadata } from 'next';
import type { ReactNode } from 'react';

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
        <Providers>{children}</Providers>
      </body>
    </html>
  );
}
