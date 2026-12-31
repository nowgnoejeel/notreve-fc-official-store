'use client';

import { ShoppingCart } from 'lucide-react';
import Link from 'next/link';

import { useCart } from './cart';
import { cartMessages } from './messages';

/** 머리글의 장바구니와 항목 수 */
export function CartLink() {
  const count = useCart().data?.items.length ?? 0;
  return (
    <Link
      href="/cart"
      aria-label={cartMessages.cartWithItems(count)}
      className="flex h-10 shrink-0 items-center gap-1.5 border border-ink px-2.5 transition-colors hover:bg-surface"
    >
      <ShoppingCart size={18} aria-hidden="true" />
      {count > 0 && (
        <span className="grid size-5 place-items-center rounded-full bg-black text-xs text-white">{count}</span>
      )}
    </Link>
  );
}
