import type { Metadata } from 'next';

import { PageNotFound } from '@/components/page-not-found';
import { commonMessages } from '@/lib/labels';

export const metadata: Metadata = { title: commonMessages.pageNotFound };

export default function NotFound() {
  return <PageNotFound />;
}
