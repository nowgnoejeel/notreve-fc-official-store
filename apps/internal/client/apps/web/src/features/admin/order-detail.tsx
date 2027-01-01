'use client';

import { useState } from 'react';

import { buttonStyles } from '@/components/button';
import { ErrorMessage } from '@/components/error-message';
import { Loading } from '@/components/loading';
import { AddressText } from '@/features/member/address-text';
import { OrderItemRow } from '@/features/order/order-item';
import { StatusBadge } from '@/features/order/status-badge';
import { formatDateTime, formatPrice } from '@/lib/format';
import { orderStatusLabel } from '@/lib/labels';

import { CancelOrderDialog } from './cancel-order-dialog';
import { adminMessages, nextActionText, paymentStatusLabel, refundStatusLabel } from './messages';
import { canCancel, nextActionOf } from './next-action';
import { useAdminOrder, useOrderAction, type AdminOrder, type OrderAction } from './orders';
import { BackLink, Notice, PageTitle, Section } from './page-parts';
import { ShipDialog } from './ship-dialog';

export function OrderDetail({ orderNumber }: { orderNumber: string }) {
  const { data: order, error } = useAdminOrder(orderNumber);
  return (
    <>
      <BackLink href="/admin/orders">{adminMessages.orders}</BackLink>
      {order ? <LoadedOrder order={order} /> : error ? <ErrorMessage error={error} /> : <Loading />}
    </>
  );
}

function LoadedOrder({ order }: { order: AdminOrder }) {
  const { status, items, address } = order;
  const [dialog, setDialog] = useState<'SHIP' | 'CANCEL' | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const action = useOrderAction(order.orderNumber);
  const next = nextActionOf(status, items.some(({ marking, badge }) => marking !== null || badge !== null));
  const cancellable = canCancel(status);
  // 창을 연 동안 다른 관리자가 처리했으면 더는 할 수 없는 작업의 창을 닫는다.
  const shipping = dialog === 'SHIP' && next === 'SHIP';
  const cancelling = dialog === 'CANCEL' && cancellable;

  function run(request: OrderAction) {
    setNotice(null);
    action.mutate(request, {
      onSuccess: () => {
        setDialog(null);
        setNotice(adminMessages.actionDone[request.type]);
      },
    });
  }

  function open(name: 'SHIP' | 'CANCEL') {
    action.reset();
    setNotice(null);
    setDialog(name);
  }

  function close() {
    action.reset();
    setDialog(null);
  }

  return (
    <>
      <PageTitle title={adminMessages.order(order.orderNumber)}>
        <StatusBadge status={status} />
      </PageTitle>
      <Notice message={notice} />
      {!shipping && !cancelling && <ErrorMessage error={action.error} className="mb-4.5" />}
      <div className="grid gap-x-10 wide:grid-cols-[minmax(0,1fr)_320px]">
        <aside className="wide:order-last">
          {next && (
            <div className="mb-6 bg-surface p-5">
              <h2 className="mb-3.5 font-semibold">{adminMessages.nextStep}</h2>
              <p className="mb-3.5 text-sm">{nextActionText[next].description}</p>
              <button
                type="button"
                disabled={action.isPending}
                onClick={() => (next === 'SHIP' ? open('SHIP') : run({ type: next }))}
                className={`${buttonStyles.primary} w-full`}
              >
                {nextActionText[next].label}
              </button>
              {cancellable && (
                <button
                  type="button"
                  disabled={action.isPending}
                  onClick={() => open('CANCEL')}
                  className={`${buttonStyles.secondary} mt-2.5 w-full`}
                >
                  {adminMessages.cancelOrder}
                </button>
              )}
            </div>
          )}
          <PaymentSection order={order} />
          <ShipmentSection shipment={order.shipment} />
          <Section title={adminMessages.deliveryAddress}>
            <div className="text-sm">
              <AddressText address={address} />
            </div>
          </Section>
        </aside>
        <div>
          <Section title={adminMessages.items}>
            <ul className="divide-y divide-line">
              {items.map((item, index) => (
                <OrderItemRow key={index} item={item} imageUrl={item.imageUrl} />
              ))}
            </ul>
          </Section>
          <HistorySection changes={order.statusChanges} />
        </div>
      </div>
      {shipping && (
        <ShipDialog
          onShip={(shipment) => run({ type: 'SHIP', shipment })}
          onClose={close}
          pending={action.isPending}
          error={action.error}
        />
      )}
      {cancelling && (
        <CancelOrderDialog
          order={order}
          onCancelOrder={(cancellation) => run({ type: 'CANCEL', cancellation })}
          onClose={close}
          pending={action.isPending}
          error={action.error}
        />
      )}
    </>
  );
}

function PaymentSection({ order: { itemsAmount, shippingFee, totalAmount, payment } }: { order: AdminOrder }) {
  return (
    <Section title={adminMessages.payment}>
      <Details
        rows={[
          [adminMessages.items, formatPrice(itemsAmount)],
          [adminMessages.delivery, formatPrice(shippingFee)],
          [adminMessages.total, formatPrice(totalAmount)],
          [adminMessages.paymentStatus, payment ? paymentStatusLabel(payment.status) : adminMessages.notPaid],
          // 승인된 금액이 다르면 환불할 금액도 다르다.
          payment !== null &&
            payment.approvedAmount !== null &&
            payment.approvedAmount !== payment.amount && [
              adminMessages.approvedAmount,
              formatPrice(payment.approvedAmount),
            ],
          payment !== null &&
            payment.refundStatus !== null && [adminMessages.refund, refundStatusLabel(payment.refundStatus)],
          payment !== null &&
            payment.refundAmount !== null && [adminMessages.refundAmount, formatPrice(payment.refundAmount)],
        ]}
      />
    </Section>
  );
}

function ShipmentSection({ shipment }: { shipment: AdminOrder['shipment'] }) {
  return (
    shipment && (
      <Section title={adminMessages.shipment}>
        <Details
          rows={[
            [adminMessages.carrier, shipment.carrier],
            [adminMessages.trackingNumber, shipment.trackingNumber],
            [adminMessages.dispatchedAt, formatDateTime(shipment.shippedAt)],
            shipment.deliveredAt !== null && [adminMessages.deliveredAt, formatDateTime(shipment.deliveredAt)],
          ]}
        />
      </Section>
    )
  );
}

/** @param rows 이름과 값. 보여주지 않을 줄은 false */
function Details({ rows }: { rows: ([label: string, value: string] | false)[] }) {
  return (
    <dl className="grid grid-cols-[auto_minmax(0,1fr)] gap-x-4.5 gap-y-1.5 text-sm">
      {rows
        .filter((row) => row !== false)
        .map(([label, value]) => (
          <div key={label} className="contents">
            <dt className="text-muted">{label}</dt>
            <dd className="text-right wrap-anywhere">{value}</dd>
          </div>
        ))}
    </dl>
  );
}

function HistorySection({ changes }: { changes: AdminOrder['statusChanges'] }) {
  return (
    <Section title={adminMessages.history}>
      <ol className="grid gap-2.5 text-sm">
        {changes.map(({ to, reason, createdAt }, index) => {
          const label = orderStatusLabel[to];
          return (
            <li key={index} className="grid gap-x-3 wide:grid-cols-[150px_minmax(0,1fr)]">
              <span className="text-muted">{formatDateTime(createdAt)}</span>
              <span className="wrap-anywhere">
                {label}
                {reason && reason !== label && <span className="block text-[13px] text-muted">{reason}</span>}
              </span>
            </li>
          );
        })}
      </ol>
    </Section>
  );
}
