'use client';

import Link from 'next/link';

import { buttonStyles } from '@/components/button';
import { ErrorMessage } from '@/components/error-message';
import { Loading } from '@/components/loading';
import { Thumbnail } from '@/components/thumbnail';
import { productsHref } from '@/features/catalog/product-search';
import { formatDateTime, formatPrice } from '@/lib/format';
import { commonMessages } from '@/lib/labels';

import { orderMessages } from './messages';
import { useOrders } from './orders';
import { StatusBadge } from './status-badge';

/** @param page 0부터 시작한다. */
export function OrderList({ page }: { page: number }) {
  const { data: orders, error } = useOrders(page);
  if (!orders) {
    return error ? <ErrorMessage error={error} /> : <Loading />;
  }
  if (orders.totalCount === 0) {
    return (
      <div className="py-11 text-center">
        <p className="mb-6">{orderMessages.noOrders}</p>
        <Link href={productsHref()} className={buttonStyles.primary}>
          {commonMessages.continueShopping}
        </Link>
      </div>
    );
  }
  return (
    <>
      <ul className="border-b border-line">
        {orders.items.map(({ orderNumber, status, firstProductName, imageUrl, itemCount, totalAmount, createdAt }) => (
          <li key={orderNumber}>
            <Link
              href={`/orders/${orderNumber}`}
              className="grid grid-cols-[64px_minmax(0,1fr)_auto] items-center gap-x-3.5 gap-y-1 border-t border-line py-3.5 transition-colors hover:bg-surface wide:grid-cols-[92px_minmax(0,1fr)_auto_90px] wide:gap-x-5.5 wide:px-2"
            >
              <span className="grid max-wide:row-span-2">
                <Thumbnail url={imageUrl} />
              </span>
              <span className="max-wide:row-span-2">
                {firstProductName}
                {itemCount > 1 && orderMessages.andMore(itemCount - 1)}
                <span className="block text-[13px] text-muted">
                  {orderNumber} · {formatDateTime(createdAt)}
                </span>
              </span>
              <span className="justify-self-end">
                <StatusBadge status={status} />
              </span>
              <span className="text-right font-semibold">{formatPrice(totalAmount)}</span>
            </Link>
          </li>
        ))}
      </ul>
      <OrderPagination page={page} pageCount={Math.ceil(orders.totalCount / orders.pageSize)} />
    </>
  );
}

function OrderPagination({ page, pageCount }: { page: number; pageCount: number }) {
  if (pageCount <= 1) {
    return null;
  }
  const link = 'grid h-9 min-w-9 place-items-center hover:underline';
  return (
    <nav aria-label={orderMessages.pagination} className="mt-5 flex items-center justify-center gap-1">
      {page > 0 && (
        <Link className={link} href={ordersHref(Math.min(page, pageCount) - 1)} aria-label={orderMessages.previousPage}>
          ‹
        </Link>
      )}
      <span className="px-2 text-sm">
        {page + 1} / {pageCount}
      </span>
      {page < pageCount - 1 && (
        <Link className={link} href={ordersHref(page + 1)} aria-label={orderMessages.nextPage}>
          ›
        </Link>
      )}
    </nav>
  );
}

/** 주소의 page는 1부터 시작한다. */
function ordersHref(page: number): string {
  return page === 0 ? '/orders' : `/orders?page=${page + 1}`;
}
