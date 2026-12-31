import Link from 'next/link';

import { buttonStyles } from '@/components/button';
import { productsHref } from '@/features/catalog/product-search';
import { commonMessages } from '@/lib/labels';

import { cartMessages } from './messages';

export function EmptyCart() {
  return (
    <div className="px-4 pt-6 wide:pl-[4%]">
      <h1 className="mb-6 text-2xl font-semibold">{cartMessages.empty}</h1>
      <Link href={productsHref()} className={`${buttonStyles.primary} w-full wide:w-75`}>
        {commonMessages.continueShopping}
      </Link>
    </div>
  );
}
