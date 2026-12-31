import { orderStatusLabel, type OrderStatus } from '@/lib/labels';

const EMPHASIS: Partial<Record<OrderStatus, string>> = {
  PENDING_PAYMENT: 'border-[#ffa800] bg-[#ffa800]',
  PAYMENT_CONFIRMING: 'border-[#ffa800] bg-[#ffa800]',
  PAID: 'border-black bg-black text-white',
};

export function StatusBadge({ status }: { status: OrderStatus }) {
  return (
    <span
      data-testid="order-status"
      className={`inline-block whitespace-nowrap border px-2.5 py-0.5 text-[13px] font-semibold ${EMPHASIS[status] ?? 'border-ink'}`}
    >
      {orderStatusLabel[status]}
    </span>
  );
}
