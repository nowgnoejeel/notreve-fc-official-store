import Link from 'next/link';

import { commonMessages } from '@/lib/labels';

/**
 * @param page 0부터 시작한다.
 * @param hrefOf 0부터 시작하는 페이지의 주소
 */
export function PageLinks({
  page,
  pageCount,
  hrefOf,
}: {
  page: number;
  pageCount: number;
  hrefOf: (page: number) => string;
}) {
  if (pageCount <= 1) {
    return null;
  }
  const link = 'grid h-9 min-w-9 place-items-center hover:underline';
  return (
    <nav aria-label={commonMessages.pagination} className="flex items-center gap-1">
      {page > 0 && (
        <Link className={link} href={hrefOf(Math.min(page, pageCount) - 1)} aria-label={commonMessages.previousPage}>
          ‹
        </Link>
      )}
      <span className="px-2 text-sm">
        {page + 1} / {pageCount}
      </span>
      {page < pageCount - 1 && (
        <Link className={link} href={hrefOf(page + 1)} aria-label={commonMessages.nextPage}>
          ›
        </Link>
      )}
    </nav>
  );
}
