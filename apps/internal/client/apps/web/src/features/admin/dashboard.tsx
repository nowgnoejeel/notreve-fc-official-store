'use client';

import type { UseQueryResult } from '@tanstack/react-query';
import Link from 'next/link';

import { adminHref } from './admin-search';
import { adminMessages } from './messages';
import { useOrderCount } from './orders';
import { PageTitle } from './page-parts';
import { useOpenReviewCount } from './payment-reviews';
import { useLowStockCount } from './stock';

/** 지금 처리할 일의 건수. 한 항목을 불러오지 못해도 나머지는 보여준다. */
export function Dashboard() {
  const toPrepare = useOrderCount('PAID');
  const preparing = useOrderCount('PREPARING');
  const customising = useOrderCount('MARKING');
  const openReviews = useOpenReviewCount();
  const lowStock = useLowStockCount();
  return (
    <>
      <PageTitle title={adminMessages.dashboard} />
      <h2 className="mb-3.5 font-semibold">{adminMessages.toDo}</h2>
      <ul className="max-w-[760px] border-t border-ink">
        <Task
          count={toPrepare}
          title={adminMessages.ordersToPrepare}
          description={adminMessages.ordersToPrepareDescription}
          href={adminHref('/admin/orders', { status: 'PAID' })}
        />
        <Task
          count={preparing}
          title={adminMessages.ordersPreparing}
          description={adminMessages.ordersPreparingDescription}
          href={adminHref('/admin/orders', { status: 'PREPARING' })}
        />
        <Task
          count={customising}
          title={adminMessages.ordersCustomising}
          description={adminMessages.ordersCustomisingDescription}
          href={adminHref('/admin/orders', { status: 'MARKING' })}
        />
        <Task
          count={openReviews}
          title={adminMessages.paymentsToReview}
          description={adminMessages.paymentsToReviewDescription}
          href="/admin/payment-reviews"
        />
        <Task
          count={lowStock}
          title={adminMessages.lowStock}
          description={adminMessages.lowStockDescription}
          href="/admin/stock"
        />
      </ul>
    </>
  );
}

function Task({
  count: { data: count, error },
  title,
  description,
  href,
}: {
  count: UseQueryResult<number>;
  title: string;
  description: string;
  href: string;
}) {
  return (
    <li className="border-b border-line">
      <Link
        href={href}
        className="grid grid-cols-[56px_minmax(0,1fr)_auto] items-center gap-4 py-3.5 pr-2 transition-colors hover:bg-surface wide:grid-cols-[72px_minmax(0,1fr)_auto]"
      >
        <strong
          className={`text-right text-[28px] leading-none tabular-nums ${count ? 'font-semibold' : 'font-normal text-muted'}`}
        >
          {count ?? '–'}
        </strong>
        <span>
          <span className="block font-semibold">{title}</span>
          <span className="block text-[13px] text-muted">{description}</span>
          {count === undefined && error && (
            <span role="alert" className="block text-[13px] text-danger">
              {error.message}
            </span>
          )}
        </span>
        <span aria-hidden="true">→</span>
      </Link>
    </li>
  );
}
