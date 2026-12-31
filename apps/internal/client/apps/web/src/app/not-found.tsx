import type { Metadata } from 'next';
import Link from 'next/link';

import { buttonStyles } from '@/components/button';
import { productsHref } from '@/features/catalog/product-search';
import { commonMessages } from '@/lib/labels';

export const metadata: Metadata = { title: commonMessages.pageNotFound };

export default function NotFound() {
  return (
    <div className="px-4 pt-11 wide:px-10">
      <h1 className="text-2xl font-semibold">{commonMessages.pageNotFound}</h1>
      <p className="mb-6 mt-2">{commonMessages.pageNotFoundDescription}</p>
      <Link href={productsHref()} className={buttonStyles.primary}>
        {commonMessages.continueShopping}
      </Link>
    </div>
  );
}
