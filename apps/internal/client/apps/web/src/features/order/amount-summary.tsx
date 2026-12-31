import type { ReactNode } from 'react';

import { formatPrice } from '@/lib/format';

import { orderMessages } from './messages';
import type { Order } from './orders';

export function AmountSummary({
  amounts: { itemsAmount, shippingFee, totalAmount },
}: {
  amounts: Pick<Order, 'itemsAmount' | 'shippingFee' | 'totalAmount'>;
}) {
  return (
    <section className="border border-line bg-surface px-4 py-5">
      <h2 className="mb-2.5 border-b border-line pb-2 text-lg font-semibold">{orderMessages.orderSummary}</h2>
      <dl className="text-sm">
        <Line label={orderMessages.itemTotal}>{formatPrice(itemsAmount)}</Line>
        <Line label={orderMessages.shipping}>
          <span data-testid="shipping-fee">{formatPrice(shippingFee)}</span>
        </Line>
        <div className="flex justify-between pt-3 text-[15px] font-semibold">
          <dt>{orderMessages.total}</dt>
          <dd data-testid="total-amount">{formatPrice(totalAmount)}</dd>
        </div>
      </dl>
    </section>
  );
}

function Line({ label, children }: { label: string; children: ReactNode }) {
  return (
    <div className="flex justify-between py-1">
      <dt>{label}</dt>
      <dd>{children}</dd>
    </div>
  );
}
