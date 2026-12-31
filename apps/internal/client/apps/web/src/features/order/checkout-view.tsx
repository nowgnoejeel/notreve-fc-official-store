'use client';

import { ChevronRight } from 'lucide-react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { useState, type FormEvent } from 'react';

import { buttonStyles } from '@/components/button';
import { ErrorMessage } from '@/components/error-message';
import { SelectField } from '@/components/field';
import { Loading } from '@/components/loading';
import { useCart, type Cart } from '@/features/cart/cart';
import { EmptyCart } from '@/features/cart/empty-cart';
import { useAddresses, type Address } from '@/features/member/addresses';
import { countryName } from '@/features/member/countries';
import { formatPrice } from '@/lib/format';
import { commonMessages } from '@/lib/labels';

import { AmountSummary } from './amount-summary';
import { CardChoice, DEFAULT_CARD } from './card-choice';
import { orderMessages } from './messages';
import { OrderItemRow } from './order-item';
import { problemItemsOf, useCheckout, usePlaceOrder, type Checkout, type CheckoutItem } from './orders';

/** 배송지를 추가하고 돌아오면 방금 추가한 배송지를 고른다. */
const ADD_ADDRESS_HREF = `/account/addresses/new?${new URLSearchParams({ next: '/checkout?address=latest' })}`;

const HEADING = 'mb-3 text-[15px] font-semibold';

/** @param latestAddress 기본 배송지 대신 마지막에 추가한 배송지를 먼저 고를지 */
export function CheckoutView({ latestAddress }: { latestAddress: boolean }) {
  const cart = useCart();
  const addresses = useAddresses();
  const router = useRouter();
  const placeOrder = usePlaceOrder((orderNumber) => router.push(`/orders/${orderNumber}`));
  // 주문 상세로 넘어갈 때까지는 결제가 끝나 장바구니가 비어도 주문하던 화면을 그대로 둔다.
  const ordering = placeOrder.isPending || placeOrder.isSuccess;

  if (cart.data?.items.length === 0 && !ordering) {
    return <EmptyCart />;
  }
  if (cart.data && addresses.data) {
    return (
      <CheckoutForm
        cart={cart.data}
        addresses={addresses.data}
        latestAddress={latestAddress}
        placeOrder={placeOrder}
        ordering={ordering}
      />
    );
  }
  const failed = [cart, addresses].filter(({ isError }) => isError);
  if (failed.length > 0) {
    return <LoadError error={failed[0].error} onRetry={() => failed.forEach(({ refetch }) => refetch())} />;
  }
  return <Loading />;
}

function CheckoutForm({
  cart,
  addresses,
  latestAddress,
  placeOrder,
  ordering,
}: {
  cart: Cart;
  addresses: Address[];
  latestAddress: boolean;
  placeOrder: ReturnType<typeof usePlaceOrder>;
  ordering: boolean;
}) {
  const [chosenId, setChosenId] = useState<number | null>(null);
  const [agreed, setAgreed] = useState(false);
  const [card, setCard] = useState(DEFAULT_CARD);

  const address =
    addresses.find(({ id }) => id === chosenId) ??
    (latestAddress ? addresses.at(-1) : addresses.find(({ isDefault }) => isDefault)) ??
    addresses.at(0);
  const { data: checkout, error, isPlaceholderData, refetch } = useCheckout(address?.id);

  function submit(event: FormEvent, { items, totalAmount, customised }: Checkout) {
    event.preventDefault();
    placeOrder.mutate({
      content: {
        addressId: address!.id,
        expectedTotal: totalAmount,
        customisationAgreed: customised && agreed,
        cartItems: items.map(({ cartItemId, quantity }) => ({ id: cartItemId, quantity })),
      },
      cardToken: card,
    });
  }

  return (
    <div className="mx-auto grid max-w-[946px] items-start gap-x-11 gap-y-6 px-4 pt-6 wide:grid-cols-[minmax(0,1fr)_304px]">
      <h1 className="text-xl font-semibold wide:col-span-2">{orderMessages.checkout}</h1>
      <div className="grid gap-6.5 border-t border-line pt-6.5">
        <section>
          <h2 className={HEADING}>{orderMessages.deliveryAddress}</h2>
          {address ? (
            <SelectField
              label={orderMessages.deliveryAddress}
              value={address.id}
              disabled={ordering}
              className="[&_select]:pb-1.5 [&_select]:pt-5"
              onChange={({ target }) => {
                setChosenId(Number(target.value));
                placeOrder.reset();
              }}
            >
              {addresses.map((each) => (
                <option key={each.id} value={each.id}>
                  {[each.recipient, each.address1, each.city, countryName(each.countryCode)].join(', ')}
                </option>
              ))}
            </SelectField>
          ) : (
            <p>{orderMessages.noAddress}</p>
          )}
          <Link
            href={ADD_ADDRESS_HREF}
            className="mt-2.5 inline-block text-sm underline underline-offset-3 hover:no-underline"
          >
            {orderMessages.addNewAddress}
          </Link>
          {address && address.countryCode !== 'GB' && (
            <p className="mt-3 bg-surface px-3.5 py-2.5 text-[13px]">{orderMessages.customsNotice}</p>
          )}
        </section>
        {address && !checkout && (error ? <LoadError error={error} onRetry={refetch} /> : <Loading />)}
        {checkout && (
          <>
            <CheckoutItems cart={cart} checkout={checkout} orderError={placeOrder.error} />
            <form noValidate onSubmit={(event) => submit(event, checkout)}>
              <CardChoice value={card} onChange={setCard} />
              {checkout.customised && (
                <label className="mt-5 flex cursor-pointer gap-2.5">
                  <input
                    type="checkbox"
                    checked={agreed}
                    onChange={({ target }) => setAgreed(target.checked)}
                    className="mt-px size-5 shrink-0 accent-black"
                  />
                  {orderMessages.agreement}
                </label>
              )}
              <ErrorMessage error={ordering ? null : (placeOrder.error ?? error)} className="mt-5" />
              <button
                disabled={
                  ordering || isPlaceholderData || !checkout.orderable || (checkout.customised && !agreed)
                }
                className={`${buttonStyles.primary} mt-5 w-full`}
              >
                {orderMessages.pay(formatPrice(checkout.totalAmount))}
                <ChevronRight size={18} aria-hidden="true" className="ml-1.5" />
              </button>
            </form>
          </>
        )}
      </div>
      {checkout && (
        <div className={isPlaceholderData ? 'opacity-60' : ''}>
          <AmountSummary amounts={checkout} />
        </div>
      )}
    </div>
  );
}

function CheckoutItems({
  cart,
  checkout,
  orderError,
}: {
  cart: Cart;
  checkout: Checkout;
  orderError: Error | null;
}) {
  const failed = problemItemsOf(orderError);
  const problemOf = ({ cartItemId, status }: CheckoutItem) => {
    if (status !== 'ORDERABLE') {
      return status;
    }
    return failed?.ids.includes(cartItemId) ? failed.status : null;
  };
  return (
    <section>
      <div className="mb-3 flex items-baseline justify-between">
        <h2 className="text-[15px] font-semibold">{orderMessages.delivery}</h2>
        <Link href="/cart" className="text-sm underline underline-offset-3 hover:no-underline">
          {orderMessages.editCart}
        </Link>
      </div>
      <div className="rounded-lg border border-line p-3.5 wide:p-5.5">
        <p className="mb-3 flex justify-between gap-4 rounded-[3px] border border-black p-3.5">
          <span className="font-semibold">{orderMessages.standardDelivery}</span>
          {formatPrice(checkout.shippingFee)}
        </p>
        <ul>
          {checkout.items.map((item) => {
            const problem = problemOf(item);
            return (
              <OrderItemRow
                key={item.cartItemId}
                item={item}
                imageUrl={cart.items.find(({ id }) => id === item.cartItemId)?.imageUrl}
              >
                {problem && (
                  <p className="mt-1 text-sm font-semibold text-danger">{orderMessages.itemProblem[problem]}</p>
                )}
              </OrderItemRow>
            );
          })}
        </ul>
      </div>
    </section>
  );
}

function LoadError({ error, onRetry }: { error: Error | null; onRetry: () => void }) {
  return (
    <div className="py-11 text-center">
      <ErrorMessage error={error} className="mb-4" />
      <button type="button" onClick={onRetry} className={buttonStyles.primary}>
        {commonMessages.tryAgain}
      </button>
    </div>
  );
}
