import Link from 'next/link';

import { productsHref } from '@/features/catalog/product-search';
import { commonMessages } from '@/lib/labels';

import { buttonStyles } from './button';

export function PageNotFound() {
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
