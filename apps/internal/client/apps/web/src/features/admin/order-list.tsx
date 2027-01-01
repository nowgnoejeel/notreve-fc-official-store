'use client';

import Link from 'next/link';

import { ErrorMessage } from '@/components/error-message';
import { Loading } from '@/components/loading';
import { PageLinks } from '@/components/page-links';
import { Thumbnail } from '@/components/thumbnail';
import { StatusBadge } from '@/features/order/status-badge';
import { formatDateTime, formatPrice } from '@/lib/format';
import { orderStatusLabel } from '@/lib/labels';

import { adminHref } from './admin-search';
import { AdminTable, EmptyList, ListTools } from './list';
import { adminMessages } from './messages';
import { useAdminOrders, type AdminOrderSearch } from './orders';

const PATH = '/admin/orders';

const STATUS_OPTIONS = [
  { value: '', label: adminMessages.allStatuses },
  ...Object.entries(orderStatusLabel).map(([value, label]) => ({ value, label })),
];

export function OrderList({ search }: { search: AdminOrderSearch }) {
  const { status, q, orderId } = search;
  return (
    <>
      <ListTools
        path={PATH}
        statusLabel={adminMessages.status}
        options={STATUS_OPTIONS}
        status={status ?? ''}
        searchLabel={adminMessages.orderNumber}
        q={q}
      />
      {orderId !== undefined && (
        <p className="mb-4 text-sm">
          {adminMessages.oneOrderShown}{' '}
          <Link href={PATH} className="text-link underline underline-offset-4 hover:no-underline">
            {adminMessages.showAllOrders}
          </Link>
        </p>
      )}
      <Orders search={search} />
    </>
  );
}

function Orders({ search }: { search: AdminOrderSearch }) {
  const { data: orders, error } = useAdminOrders(search);
  const { page, ...filters } = search;
  const hrefOf = (page: number) => adminHref(PATH, { ...filters, page: page + 1 });
  if (!orders) {
    return error ? <ErrorMessage error={error} /> : <Loading />;
  }
  if (orders.items.length === 0) {
    return <EmptyList totalCount={orders.totalCount} message={adminMessages.noOrders} firstPageHref={hrefOf(0)} />;
  }
  return (
    <>
      <AdminTable
        label={adminMessages.orders}
        columns={[
          { label: adminMessages.orderNumber },
          { label: adminMessages.items },
          { label: adminMessages.recipient },
          { label: adminMessages.status },
          { label: adminMessages.total, align: 'right' },
          { label: adminMessages.placed, align: 'right' },
        ]}
      >
        {orders.items.map((order) => (
          <tr key={order.orderNumber} className="border-b border-line *:py-2.5 *:pr-3">
            <td className="whitespace-nowrap">
              <Link
                href={`${PATH}/${order.orderNumber}`}
                className="font-semibold text-link underline-offset-4 hover:underline"
              >
                {order.orderNumber}
              </Link>
            </td>
            <td>
              <div className="flex min-w-50 items-center gap-3">
                <span className="grid w-11 shrink-0">
                  <Thumbnail url={order.imageUrl} />
                </span>
                <span>
                  {order.firstProductName}
                  {order.itemCount > 1 && (
                    <span className="block text-[13px] text-muted">{adminMessages.andMore(order.itemCount - 1)}</span>
                  )}
                </span>
              </div>
            </td>
            <td className="wrap-anywhere max-wide:min-w-30">{order.recipient}</td>
            <td>
              <StatusBadge status={order.status} />
            </td>
            <td className="text-right tabular-nums">{formatPrice(order.totalAmount)}</td>
            <td className="whitespace-nowrap text-right tabular-nums">{formatDateTime(order.createdAt)}</td>
          </tr>
        ))}
      </AdminTable>
      <div className="mt-5 flex justify-center empty:hidden">
        <PageLinks page={page} pageCount={Math.ceil(orders.totalCount / orders.pageSize)} hrefOf={hrefOf} />
      </div>
    </>
  );
}
