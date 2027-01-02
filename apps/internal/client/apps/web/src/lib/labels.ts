import type { components, paths } from '@notrevefc/api-client';

type ProductQuery = NonNullable<paths['/api/products']['get']['parameters']['query']>;

export type CategoryGroup = components['schemas']['CategoryOptionResponse']['group'];
export type Audience = NonNullable<ProductQuery['audience']>;
export type KitType = NonNullable<ProductQuery['kitType']>;
export type Size = NonNullable<ProductQuery['size']>;
export type ProductSort = NonNullable<ProductQuery['sort']>;
export type OrderStatus = components['schemas']['OrderResponse']['status'];
export type ProductStatus = components['schemas']['ListedStockResponse']['productStatus'];
export type ProductType = components['schemas']['AdminCategoryResponse']['productType'];
export type StockChangeType = components['schemas']['StockChangeResponse']['type'];

/** 선언한 순서대로 보여준다. */
export const categoryGroupLabel: Record<CategoryGroup, string> = {
  KITS: 'Kits',
  TRAINING: 'Training',
  CLOTHING: 'Clothing',
  RETRO: 'Retro',
  ACCESSORIES: 'Accessories',
};

export const audienceLabel: Record<Audience, string> = {
  MEN: 'Men',
  WOMEN: 'Women',
  KIDS: 'Kids',
};

export const kitTypeLabel: Record<KitType, string> = {
  HOME: 'Home',
  AWAY: 'Away',
  THIRD: 'Third',
  GOALKEEPER: 'Goalkeeper',
};

export const sizeLabel: Record<Size, string> = {
  XS: 'XS',
  S: 'S',
  M: 'M',
  L: 'L',
  XL: 'XL',
  XXL: '2XL',
  XXXL: '3XL',
  XXXXL: '4XL',
  XXXXXL: '5XL',
  AGE_7_8: '7-8 Years',
  AGE_9_10: '9-10 Years',
  AGE_11_12: '11-12 Years',
  AGE_13_14: '13-14 Years',
  ONE_SIZE: 'One Size',
};

export const sortLabel: Record<ProductSort, string> = {
  LATEST: 'Newest',
  PRICE_ASC: 'Price: Low to High',
  PRICE_DESC: 'Price: High to Low',
};

export const orderStatusLabel: Record<OrderStatus, string> = {
  PENDING_PAYMENT: 'Awaiting Payment',
  PAYMENT_CONFIRMING: 'Confirming Payment',
  PAID: 'Paid',
  PREPARING: 'Preparing',
  MARKING: 'Customising',
  SHIPPED: 'Shipped',
  DELIVERED: 'Delivered',
  PAYMENT_FAILED: 'Payment Failed',
  CANCELLED: 'Cancelled',
  EXPIRED: 'Expired',
};

export const productStatusLabel: Record<ProductStatus, string> = {
  DRAFT: 'Draft',
  ON_SALE: 'On Sale',
  STOPPED: 'Stopped',
};

export const productTypeLabel: Record<ProductType, string> = {
  KIT_SHIRT: 'Kit shirt',
  KIT_OTHER: 'Other kit',
  GENERAL: 'General',
};

export const stockChangeLabel: Record<StockChangeType, string> = {
  RECEIPT: 'Received',
  ADJUSTMENT: 'Adjusted',
  RESERVATION: 'Reserved',
  RELEASE: 'Released',
  SALE: 'Sold',
  RESTOCK: 'Returned',
};

/** 여러 화면이 함께 쓰는 문구 */
export const commonMessages = {
  storeName: 'Notreve FC Official Store',
  storeDescription: 'Official Notreve FC kits, training wear and accessories.',
  skipToContent: 'Skip to content',
  menu: 'Menu',
  searchProducts: 'Search products',
  searchPlaceholder: 'What are you looking for?',
  search: 'Search',
  promotion: 'Winter Sale: up to 60% off selected items',
  shop: 'Shop',
  allProducts: 'All Products',
  deliveryAndCancellation: 'Delivery and Cancellation',
  shippingFees: 'UK £4.95 · Europe £10.00 · Rest of the world £15.00',
  cancellation: 'Cancel any time before dispatch, except for customised items',
  about: 'About',
  portfolio: 'This is a fictional store built as a portfolio project. No real payments or deliveries are made.',
  home: 'Home',
  unexpectedError: 'Something went wrong. Please try again.',
  tryAgain: 'Try Again',
  loading: 'Loading…',
  pageNotFound: 'Page not found',
  pageNotFoundDescription: 'The page may have moved, or the product may no longer be on sale.',
  continueShopping: 'Continue Shopping',
  pagination: 'Pagination',
  previousPage: 'Previous page',
  nextPage: 'Next page',
} as const;
