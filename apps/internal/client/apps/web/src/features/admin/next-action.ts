import type { OrderStatus } from '@/lib/labels';

export type NextAction = 'PREPARE' | 'START_MARKING' | 'SHIP' | 'DELIVER';

/**
 * 어떤 버튼을 보일지만 정한다. 할 수 있는지는 백엔드가 다시 확인한다.
 *
 * @param customised 마킹이나 배지가 하나라도 있는지
 */
export function nextActionOf(status: OrderStatus, customised: boolean): NextAction | null {
  switch (status) {
    case 'PAID':
      return 'PREPARE';
    case 'PREPARING':
      return customised ? 'START_MARKING' : 'SHIP';
    case 'MARKING':
      return 'SHIP';
    case 'SHIPPED':
      return 'DELIVER';
    default:
      return null;
  }
}

export function canCancel(status: OrderStatus): boolean {
  return status === 'PAID' || status === 'PREPARING' || status === 'MARKING';
}
