import Form from 'next/form';
import Link from 'next/link';

import { DragScrollList } from '@/components/drag-scroll-list';
import { MAX_QUERY_LENGTH, productsHref } from '@/features/catalog/product-search';
import { brandImage } from '@/lib/brand-image';
import { categoryLabel, commonMessages, type Category } from '@/lib/labels';

export function SiteHeader() {
  return (
    <header className="mx-auto w-full max-w-[1600px]">
      <div className="grid items-center gap-3 px-4 py-3 wide:h-27 wide:grid-cols-[1fr_minmax(0,544px)_1fr] wide:gap-5 wide:px-6">
        <Link href="/" aria-label={commonMessages.storeName} className="flex items-center gap-1.5 justify-self-start">
          <img src={brandImage('emblem')} alt="" className="w-10.5 wide:w-13" />
          <img src={brandImage('wordmark')} alt="" className="w-28 wide:w-33.5" />
        </Link>
        <Form action="/products" role="search" className="flex h-12 border border-control p-[3px]">
          <input
            type="search"
            name="q"
            maxLength={MAX_QUERY_LENGTH}
            aria-label={commonMessages.searchProducts}
            placeholder={commonMessages.searchPlaceholder}
            className="min-w-0 flex-1 px-3"
          />
          <button
            aria-label={commonMessages.search}
            className="grid w-10.5 place-items-center bg-[#e8e9e9] transition-colors hover:bg-line"
          >
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" aria-hidden="true">
              <circle cx="10" cy="10" r="7" />
              <path d="m15 15 7 7" />
            </svg>
          </button>
        </Form>
      </div>
      <nav aria-label={commonMessages.categories} className="border-y border-line">
        <DragScrollList className="flex gap-5.5 px-4 text-sm font-semibold wide:gap-8">
          {(Object.keys(categoryLabel) as Category[]).map((category) => (
            <li key={category} className="shrink-0 first:ml-auto last:mr-auto">
              <Link
                href={productsHref({ category })}
                className="block py-3.5 underline-offset-5 hover:underline focus-visible:-outline-offset-3 wide:py-4"
              >
                {categoryLabel[category]}
              </Link>
            </li>
          ))}
        </DragScrollList>
      </nav>
      <p className="p-2 text-center text-[13px] wide:text-sm">{commonMessages.promotion}</p>
    </header>
  );
}
