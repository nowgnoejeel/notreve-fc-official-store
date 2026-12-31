'use client';

import { ChevronRight, X } from 'lucide-react';
import Link from 'next/link';

import { buttonStyles } from '@/components/button';
import { ErrorMessage } from '@/components/error-message';
import { SelectField } from '@/components/field';
import { Loading } from '@/components/loading';
import { Price } from '@/features/catalog/price';
import { productsHref } from '@/features/catalog/product-search';
import { MAX_QUANTITY } from '@/features/catalog/purchase';
import { formatPrice } from '@/lib/format';
import { commonMessages, sizeLabel, type Size } from '@/lib/labels';

import { useCart, useChangeQuantity, useRemoveCartItem, type Cart, type CartItem } from './cart';
import { cartMessages } from './messages';
import { cartSummary, discountOf } from './summary';

export function CartView() {
  const { data: cart, isPending, error, refetch } = useCart();
  if (isPending) {
    return <Loading />;
  }
  if (!cart) {
    return (
      <div className="py-11 text-center">
        <ErrorMessage error={error} className="mb-4" />
        <button type="button" onClick={() => refetch()} className={buttonStyles.primary}>
          {commonMessages.tryAgain}
        </button>
      </div>
    );
  }
  if (cart.items.length === 0) {
    return (
      <div className="px-4 pt-6 wide:pl-[4%]">
        <h1 className="mb-6 text-2xl font-semibold">{cartMessages.empty}</h1>
        <Link href={productsHref()} className={`${buttonStyles.primary} w-full wide:w-75`}>
          {commonMessages.continueShopping}
        </Link>
      </div>
    );
  }
  return (
    <div className="grid items-start gap-5.5 px-4 pt-3.5 wide:grid-cols-[minmax(0,1fr)_350px] wide:gap-x-[6.5%] wide:pl-[4%] wide:pr-[6%] wide:pt-6">
      <h1 className="sr-only">{cartMessages.cart}</h1>
      <ul className="border-b border-line">
        {cart.items.map((item) => (
          <CartRow key={item.id} item={item} />
        ))}
      </ul>
      <Summary cart={cart} />
    </div>
  );
}

function CartRow({ item }: { item: CartItem }) {
  const changeQuantity = useChangeQuantity();
  const remove = useRemoveCartItem();
  const pending = changeQuantity.isPending || remove.isPending;
  const { marking, badge } = item;
  // 새 금액이 올 때까지 고른 수량을 보여주고, 실패하면 원래 수량으로 돌아간다.
  const quantity = changeQuantity.isPending ? changeQuantity.variables.quantity : item.quantity;

  return (
    <li className="grid grid-cols-[92px_minmax(0,1fr)_40px] gap-x-3.5 border-t border-line py-5 wide:grid-cols-[176px_minmax(0,1fr)_44px] wide:gap-x-13.5 wide:py-8">
      {item.imageUrl ? (
        <img src={item.imageUrl} alt="" className="aspect-square w-full object-contain" />
      ) : (
        <span className="aspect-square bg-surface" />
      )}
      <div>
        <h2 className="text-[15px]">
          {item.onSale ? (
            <Link href={`/products/${item.productId}`} className="underline-offset-4 hover:underline">
              {item.productName}
            </Link>
          ) : (
            item.productName
          )}
        </h2>
        {(marking || badge) && (
          <dl className="mt-1.5 text-[13px] text-muted">
            {marking && (
              <>
                <Choice label={cartMessages.name} value={marking.name} />
                <Choice label={cartMessages.number} value={String(marking.number)} />
              </>
            )}
            {badge && <Choice label={cartMessages.badge} value={badge.name ?? cartMessages.unknownBadge} />}
          </dl>
        )}
        <p className="mb-3 mt-1.5 text-sm">{sizeText(item.size as Size)}</p>
        {item.onSale ? (
          <>
            <Price
              price={item.amount + discountOf(item)}
              salePrice={item.salePrice === null ? null : item.amount}
            />
            <SelectField
              label={cartMessages.quantity}
              value={quantity}
              disabled={pending}
              onChange={(event) => changeQuantity.mutate({ id: item.id, quantity: Number(event.target.value) })}
              className="mt-3 w-26"
            >
              {Array.from({ length: MAX_QUANTITY }, (_, index) => (
                <option key={index} value={index + 1}>
                  {index + 1}
                </option>
              ))}
            </SelectField>
          </>
        ) : (
          <p className="text-sm font-semibold text-danger">{cartMessages.notOnSale}</p>
        )}
        <ErrorMessage error={changeQuantity.error ?? remove.error} className="mt-2" />
      </div>
      <button
        type="button"
        aria-label={cartMessages.remove(item.productName)}
        disabled={pending}
        onClick={() => remove.mutate(item.id)}
        className="grid size-10 place-items-center self-start transition-colors hover:bg-surface disabled:opacity-60 wide:size-11"
      >
        <X size={20} aria-hidden="true" />
      </button>
    </li>
  );
}

function sizeText(size: Size): string {
  return size === 'ONE_SIZE' ? sizeLabel[size] : cartMessages.size(sizeLabel[size]);
}

function Choice({ label, value }: { label: string; value: string }) {
  return (
    <div>
      <dt className="inline font-semibold text-ink">{label}:</dt> <dd className="inline wrap-anywhere">{value}</dd>
    </div>
  );
}

function Summary({ cart }: { cart: Cart }) {
  const { regularAmount, discount, itemsAmount } = cartSummary(cart);
  const orderable = cart.items.every(({ onSale }) => onSale);
  const checkout = (
    <>
      {cartMessages.checkout}
      <ChevronRight size={18} aria-hidden="true" className="ml-1.5" />
    </>
  );
  return (
    <div>
      <section className="border border-line">
        <div className="bg-surface px-4 py-5">
          <h2 className="mb-2.5 border-b border-line pb-2 text-lg font-semibold">{cartMessages.orderSummary}</h2>
          <dl className="text-sm">
            <div className="flex justify-between py-1">
              <dt>{cartMessages.itemTotal}</dt>
              <dd>{formatPrice(regularAmount)}</dd>
            </div>
            {discount > 0 && (
              <div className="flex justify-between py-1">
                <dt>{cartMessages.discount}</dt>
                <dd className="font-semibold text-success">{formatPrice(-discount)}</dd>
              </div>
            )}
            <div className="flex justify-between pt-3 text-[15px] font-semibold">
              <dt>{cartMessages.cartTotal}</dt>
              <dd data-testid="items-amount">{formatPrice(itemsAmount)}</dd>
            </div>
          </dl>
        </div>
        <div className="p-5">
          {orderable ? (
            <Link href="/checkout" className={`${buttonStyles.primary} w-full`}>
              {checkout}
            </Link>
          ) : (
            <button type="button" disabled className={`${buttonStyles.primary} w-full`}>
              {checkout}
            </button>
          )}
          <p className="mt-3 text-[13px]">{cartMessages.shippingNote}</p>
        </div>
      </section>
      <p className="p-5 text-center text-sm">
        <Link href={productsHref()} className="text-link underline-offset-4 hover:underline">
          {commonMessages.continueShopping}
        </Link>
      </p>
    </div>
  );
}
