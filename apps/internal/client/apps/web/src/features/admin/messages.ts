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
} as const;
