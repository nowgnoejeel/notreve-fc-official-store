import type { OrderStatus } from '@/lib/labels';

export const orderMessages = {
  checkout: 'Checkout',
  deliveryAddress: 'Delivery Address',
  addNewAddress: 'Add New Address',
  noAddress: 'Please add a delivery address to continue.',
  customsNotice: 'Orders shipped outside the UK may be subject to customs charges, payable by the recipient.',
  delivery: 'Delivery',
  standardDelivery: 'Standard Delivery',
  payment: 'Payment',
  testCardNotice: 'These are test cards. No real payment is made.',
  agreement: 'I understand that customised items cannot be cancelled after payment.',
  pay: (amount: string) => `Pay ${amount}`,
  editCart: 'Edit Cart',
  itemProblem: {
    OUT_OF_STOCK: 'Not enough stock.',
    NOT_ON_SALE: 'This item is no longer available.',
  },
  quantity: (quantity: number) => `Quantity ${quantity}`,
  orderSummary: 'Order Summary',
  itemTotal: 'Item Total',
  shipping: 'Shipping',
  total: 'Total',
  orderHistory: 'Order History',
  orderHistoryDescription: 'View your past orders, complete a payment or cancel an order.',
  viewOrders: 'View Orders',
  noOrders: 'You have not placed any orders yet.',
  andMore: (count: number) => ` and ${count} more`,
  order: (orderNumber: string) => `Order ${orderNumber}`,
  placedOn: (date: string) => `Placed on ${date}`,
  items: 'Items',
  timeLeft: 'Time left to pay',
  cancelOrder: 'Cancel Order',
  cancelTitle: 'Cancel this order?',
  cancelDescription: 'This cannot be undone.',
  keepOrder: 'Keep Order',
  refund: 'Your payment will be refunded in full to your original payment method.',
} as const;

/** 상태마다 고객이 알아야 할 내용. 상태 이름만으로 충분하면 넣지 않는다. */
export const statusDescription: Partial<Record<OrderStatus, string>> = {
  PENDING_PAYMENT: 'Your items are reserved until the time below runs out.',
  PAYMENT_CONFIRMING: 'We are confirming your payment. This page updates automatically.',
  PAID: 'Thank you for your order. We will send you a confirmation email.',
  PAYMENT_FAILED: 'Your payment did not go through. Your items are still in your cart.',
  EXPIRED: 'The time to pay for this order has run out.',
};
