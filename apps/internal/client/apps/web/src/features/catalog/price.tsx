import { formatPrice } from '@/lib/format';

import { catalogMessages } from './messages';

export function Price({ price, salePrice }: { price: number; salePrice: number | null }) {
  return (
    <p className="text-[17px] font-semibold">
      <span data-testid="selling-price">{formatPrice(salePrice ?? price)}</span>
      {salePrice !== null && (
        <>
          <s className="ml-1.5 text-sm font-normal text-muted">{formatPrice(price)}</s>
          <span className="block text-sm">{catalogMessages.sale}</span>
        </>
      )}
    </p>
  );
}
