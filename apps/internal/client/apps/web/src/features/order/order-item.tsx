import type { ReactNode } from 'react';

import { Thumbnail } from '@/components/thumbnail';
import { Customisation, sizeText } from '@/features/cart/customisation';
import { formatPrice } from '@/lib/format';
import type { Size } from '@/lib/labels';

import { orderMessages } from './messages';
import type { CheckoutItem } from './orders';

export function OrderItemRow({
  item,
  imageUrl,
  children,
}: {
  item: Pick<CheckoutItem, 'productName' | 'size' | 'marking' | 'badge' | 'quantity' | 'amount'>;
  imageUrl: string | null | undefined;
  children?: ReactNode;
}) {
  return (
    <li className="grid grid-cols-[92px_minmax(0,1fr)] gap-x-4 py-2.5 wide:gap-x-5.5">
      <div className="grid self-center">
        <Thumbnail url={imageUrl} />
      </div>
      <div>
        <h3 className="text-[15px]">{item.productName}</h3>
        <Customisation marking={item.marking} badge={item.badge} />
        <p className="mt-1.5 flex gap-5 text-[13px]">
          <span>{sizeText(item.size as Size)}</span>
          <span>{orderMessages.quantity(item.quantity)}</span>
        </p>
        <p className="mt-0.5 text-[17px] font-semibold">{formatPrice(item.amount)}</p>
        {children}
      </div>
    </li>
  );
}
