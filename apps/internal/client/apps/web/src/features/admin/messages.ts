import type { NextAction } from './next-action';
import { LOW_STOCK } from './stock';

export const adminMessages = {
  title: 'Notreve FC Admin',
  menu: 'Admin',
  viewStore: 'View Store',
  noAccess: 'You do not have access to this page.',
  backToStore: 'Back to Store',

  dashboard: 'Dashboard',
  orders: 'Orders',
  products: 'Products',
  stock: 'Stock',
  paymentReviews: 'Payment Reviews',
  settings: 'Settings',
  categories: 'Categories',
  badges: 'Badges',
  players: 'Players',

  toDo: 'To do',
  ordersToPrepare: 'Orders to prepare',
  ordersToPrepareDescription: 'Paid and waiting to be started',
  ordersPreparing: 'Orders being prepared',
  ordersPreparingDescription: 'Customise or dispatch next',
  ordersCustomising: 'Orders being customised',
  ordersCustomisingDescription: 'Dispatch when finished',
  paymentsToReview: 'Payments to review',
  paymentsToReviewDescription: 'Failed refunds, unknown results and amount mismatches',
  lowStock: 'Sizes low on stock',
  lowStockDescription: `${LOW_STOCK} or fewer available, on sale only`,

  search: 'Search',
  emptyPage: 'There is nothing on this page.',
  backToFirstPage: 'Back to first page',
  back: 'Back',
  status: 'Status',
  allStatuses: 'All statuses',

  product: 'Product',
  productName: 'Product name',
  productStatus: 'Product status',
  size: 'Size',
  onHand: 'On hand',
  reserved: 'Reserved',
  available: 'Available',
  actions: 'Actions',
  stockOrder: 'Lowest available first. Available = on hand − reserved.',
  noStock: 'No stock found.',
  receive: 'Receive',
  adjust: 'Adjust',
  receiveStock: 'Receive Stock',
  adjustStock: 'Adjust Stock',
  availableNow: (quantity: number) => `${quantity} available now`,
  quantityReceived: 'Quantity received',
  quantityChange: 'Change (use − to reduce)',
  reason: 'Reason',
  stockUpdated: (product: string, size: string, available: number) =>
    `Stock updated. ${product}, ${size}: ${available} available.`,
  stockHistory: 'Stock History',
  noStockChanges: 'No stock changes yet.',
  when: 'When',
  type: 'Type',
  change: 'Change',
  close: 'Close',

  orderNumber: 'Order number',
  items: 'Items',
  recipient: 'Recipient',
  total: 'Total',
  placed: 'Placed',
  andMore: (count: number) => `and ${count} more`,
  noOrders: 'No orders found.',
  oneOrderShown: 'Showing the order linked from a payment review.',
  showAllOrders: 'Show all orders',
  order: (orderNumber: string) => `Order ${orderNumber}`,
  nextStep: 'Next step',
  payment: 'Payment',
  delivery: 'Delivery',
  paymentStatus: 'Payment status',
  notPaid: 'Not paid',
  approvedAmount: 'Approved amount',
  refund: 'Refund',
  refundAmount: 'Refund amount',
  shipment: 'Shipment',
  carrier: 'Carrier',
  trackingNumber: 'Tracking number',
  dispatchedAt: 'Dispatched',
  deliveredAt: 'Delivered',
  deliveryAddress: 'Delivery address',
  history: 'History',
  ship: 'Mark as Dispatched',
  shipNotice: 'The customer will be emailed these details.',
  trackingNumberFixed: 'The tracking number cannot be changed later.',
  cancelOrder: 'Cancel Order',
  keepOrder: 'Keep Order',
  cancelTitle: 'Cancel this order?',
  fullRefund: (amount: string) => `${amount} will be refunded in full.`,
  cancelReason: 'Reason (shown to the customer)',
  restock: 'Return to stock',
  returnToStock: 'Return the items to stock',
  doNotReturnToStock: 'Do not return the items to stock',
  customisedNotRestocked: 'Customised items are never returned to stock once customising has started.',
  actionDone: {
    PREPARE: 'The order is now being prepared.',
    START_MARKING: 'The order is now being customised.',
    SHIP: 'The order has been dispatched.',
    DELIVER: 'The order has been delivered.',
    CANCEL: 'The order has been cancelled. The refund has been requested.',
  },
} as const;

export const nextActionText: Record<NextAction, { label: string; description: string }> = {
  PREPARE: { label: 'Start Preparing', description: 'The customer has paid. Start picking the items.' },
  START_MARKING: {
    label: 'Start Customising',
    description: 'This order has customised items. Customise them before dispatch.',
  },
  SHIP: { label: adminMessages.ship, description: 'Add the carrier and tracking number. The customer is emailed.' },
  DELIVER: { label: 'Mark as Delivered', description: 'Confirm once the parcel has arrived.' },
};

export const stockWarningLabel = { LOW: 'Low', SOLD_OUT: 'Sold out' } as const;

const PAYMENT_STATUS: Record<string, string> = {
  REQUESTED: 'Waiting for the result',
  APPROVED: 'Approved',
  DECLINED: 'Declined',
  FAILED: 'Failed',
  UNKNOWN: 'Result unknown',
};

const REFUND_STATUS: Record<string, string> = {
  PENDING: 'Refund in progress',
  COMPLETED: 'Refunded',
  FAILED: 'Refund failed',
};

/** API 문서에 값의 목록이 없어, 모르는 값은 그대로 보여준다. */
export function paymentStatusLabel(status: string): string {
  return PAYMENT_STATUS[status] ?? status;
}

export function refundStatusLabel(status: string): string {
  return REFUND_STATUS[status] ?? status;
}
