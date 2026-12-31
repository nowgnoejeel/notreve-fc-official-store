import type { Order } from './orders';

const POLLING_MS = 3000;

export function canPay({ status }: Pick<Order, 'status'>): boolean {
  return status === 'PENDING_PAYMENT';
}

/** 버튼을 보일지만 정한다. 취소할 수 있는지는 백엔드가 다시 확인한다. */
export function canCancel({
  status,
  items,
}: Pick<Order, 'status'> & { items: Pick<Order['items'][number], 'marking' | 'badge'>[] }): boolean {
  switch (status) {
    case 'PENDING_PAYMENT':
      return true;
    case 'PAID':
    case 'PREPARING':
      return items.every(({ marking, badge }) => marking === null && badge === null);
    default:
      return false;
  }
}

/** 분과 초. 지났으면 00:00 */
export function remainingTime(expiresAt: string, now: Date): string {
  const seconds = Math.max(0, Math.floor((Date.parse(expiresAt) - now.getTime()) / 1000));
  return [Math.floor(seconds / 60), seconds % 60].map((value) => String(value).padStart(2, '0')).join(':');
}

/** 결제 결과나 만료 처리를 기다리는 동안만 주문을 다시 조회한다. */
export function pollingInterval(
  { status, expiresAt }: Pick<Order, 'status' | 'expiresAt'>,
  now: Date,
): number | false {
  const waiting =
    status === 'PAYMENT_CONFIRMING' || (status === 'PENDING_PAYMENT' && Date.parse(expiresAt) <= now.getTime());
  return waiting ? POLLING_MS : false;
}
