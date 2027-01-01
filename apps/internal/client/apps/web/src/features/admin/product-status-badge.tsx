import { productStatusLabel, type ProductStatus } from '@/lib/labels';

export function ProductStatusBadge({ status }: { status: ProductStatus }) {
  return (
    <span
      data-testid="product-status"
      className={`inline-block whitespace-nowrap border px-2.5 py-0.5 text-[13px] font-semibold ${status === 'ON_SALE' ? 'border-ink' : 'border-line text-muted'}`}
    >
      {productStatusLabel[status]}
    </span>
  );
}
