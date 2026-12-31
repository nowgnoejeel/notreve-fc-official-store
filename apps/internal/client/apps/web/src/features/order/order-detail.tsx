'use client';

import { useQueryClient } from '@tanstack/react-query';
import { ChevronRight, LoaderCircle } from 'lucide-react';
import Link from 'next/link';
import { useEffect, useState, type FormEvent } from 'react';

import { buttonStyles } from '@/components/button';
import { cardStyle } from '@/components/card';
import { ErrorMessage } from '@/components/error-message';
import { Loading } from '@/components/loading';
import { AddressText } from '@/features/member/address-text';
import { formatDateTime, formatPrice } from '@/lib/format';

import { AmountSummary } from './amount-summary';
import { CancelDialog } from './cancel-dialog';
import { CardChoice, DEFAULT_CARD } from './card-choice';
import { orderMessages, statusDescription } from './messages';
import { OrderItemRow } from './order-item';
import { canCancel, canPay, remainingTime } from './order-rules';
import { useOrder, usePayOrder, type Order } from './orders';
import { StatusBadge } from './status-badge';

export function OrderDetail({ orderNumber }: { orderNumber: string }) {
  const { data: order, error, refetch } = useOrder(orderNumber);
  const queryClient = useQueryClient();
  // 주문 API는 결제했던 주문인지 알려주지 않아, 이 화면에서 취소했을 때만 환불을 안내한다.
  const [paidBeforeCancel, setPaidBeforeCancel] = useState(false);
  const paid = order?.status === 'PAID';

  useEffect(() => {
    if (paid) {
      // 결제가 완료되면 백엔드가 주문한 항목을 장바구니에서 뺀다.
      queryClient.invalidateQueries({ queryKey: ['cart'] });
    }
  }, [paid, queryClient]);

  if (!order) {
    return error ? (
      <>
        <ErrorMessage error={error} className="mb-6" />
        <Link href="/orders" className={buttonStyles.primary}>
          {orderMessages.viewOrders}
        </Link>
      </>
    ) : (
      <Loading />
    );
  }
  const { status, items, address } = order;
  const description = status === 'CANCELLED' && paidBeforeCancel ? orderMessages.refund : statusDescription[status];
  return (
    <>
      <div className="flex flex-wrap items-center gap-x-3 gap-y-2">
        <h1 className="text-lg font-semibold wrap-anywhere">{orderMessages.order(order.orderNumber)}</h1>
        <StatusBadge status={status} />
      </div>
      <p className="mt-1 text-[13px] text-muted">{orderMessages.placedOn(formatDateTime(order.createdAt))}</p>
      <div role="status" className="mb-6 mt-3">
        {description && (
          <p className="flex items-center gap-2">
            {status === 'PAYMENT_CONFIRMING' && (
              <LoaderCircle size={18} aria-hidden="true" className="shrink-0 animate-spin" />
            )}
            {description}
          </p>
        )}
      </div>
      {canPay(order) && <PayForm order={order} onTimeUp={refetch} />}
      <section className="rounded-lg border border-line px-3.5 wide:px-5.5">
        <h2 className="sr-only">{orderMessages.items}</h2>
        <ul className="divide-y divide-line *:py-4.5">
          {items.map((item, index) => (
            <OrderItemRow key={index} item={item} imageUrl={item.imageUrl} />
          ))}
        </ul>
      </section>
      <div className="mt-6 grid gap-3.5 wide:grid-cols-2 wide:gap-6">
        <section className={cardStyle}>
          <h2 className="mb-1.5 text-base font-semibold">{orderMessages.deliveryAddress}</h2>
          <AddressText address={address} />
        </section>
        <AmountSummary amounts={order} />
      </div>
      {canCancel(order) && (
        <CancelDialog
          orderNumber={order.orderNumber}
          onConfirm={() => setPaidBeforeCancel(status !== 'PENDING_PAYMENT')}
        />
      )}
    </>
  );
}

function PayForm({ order, onTimeUp }: { order: Order; onTimeUp: () => void }) {
  const [card, setCard] = useState(DEFAULT_CARD);
  const pay = usePayOrder(order.orderNumber);

  function submit(event: FormEvent) {
    event.preventDefault();
    pay.mutate(card);
  }

  return (
    <form noValidate onSubmit={submit} className="mb-8">
      <p className="mb-5 font-semibold">
        {orderMessages.timeLeft} <RemainingTime expiresAt={order.expiresAt} onTimeUp={onTimeUp} />
      </p>
      <CardChoice value={card} onChange={setCard} />
      <ErrorMessage error={pay.error} className="mt-5" />
      <button disabled={pay.isPending} className={`${buttonStyles.primary} mt-5 w-full`}>
        {orderMessages.pay(formatPrice(order.totalAmount))}
        <ChevronRight size={18} aria-hidden="true" className="ml-1.5" />
      </button>
    </form>
  );
}

function RemainingTime({ expiresAt, onTimeUp }: { expiresAt: string; onTimeUp: () => void }) {
  const [now, setNow] = useState(() => new Date());
  const timeUp = Date.parse(expiresAt) <= now.getTime();

  useEffect(() => {
    if (timeUp) {
      onTimeUp();
      return;
    }
    const timer = setInterval(() => setNow(new Date()), 1000);
    return () => clearInterval(timer);
  }, [timeUp, onTimeUp]);

  return (
    <span data-testid="remaining-time" className="tabular-nums">
      {remainingTime(expiresAt, now)}
    </span>
  );
}
