'use client';

import Link from 'next/link';

import { cardStyle } from '@/components/card';
import { ErrorMessage } from '@/components/error-message';
import { orderMessages } from '@/features/order/messages';

import { SignOutButton } from './account-nav';
import { AddressText, DefaultAddressMark } from './address-text';
import { useAddresses } from './addresses';
import { memberMessages } from './messages';
import { useMember } from './session';

export function AccountHome() {
  const { member } = useMember();
  const { data: addresses, isPending, error } = useAddresses();
  const defaultAddress = addresses?.find(({ isDefault }) => isDefault);
  if (!member) {
    return null;
  }
  return (
    <>
      <div className="mb-8 flex items-center justify-between gap-4 border-b border-line pb-4.5">
        <h1 className="min-w-0 text-[26px] font-bold wrap-anywhere wide:text-[34px]">
          {memberMessages.welcomeMember(member.name)}
        </h1>
        <SignOutButton />
      </div>
      <div className="grid gap-3.5 wide:grid-cols-2 wide:gap-6">
        <section className={cardStyle}>
          <h2 className="mb-1.5 text-base font-semibold">{orderMessages.orderHistory}</h2>
          <p>{orderMessages.orderHistoryDescription}</p>
          <Link href="/orders" className="mt-auto self-end pt-3 text-link underline-offset-4 hover:underline">
            {orderMessages.viewOrders}
          </Link>
        </section>
        <section className={cardStyle}>
          <h2 className="mb-1.5 text-base font-semibold">{memberMessages.addressBook}</h2>
          <ErrorMessage error={error} />
          {defaultAddress && (
            <>
              <AddressText address={defaultAddress} />
              <DefaultAddressMark />
            </>
          )}
          {!isPending && !error && !defaultAddress && <p>{memberMessages.noAddress}</p>}
          <Link
            href="/account/addresses"
            aria-label={`${memberMessages.manage} ${memberMessages.addressBook}`}
            className="mt-auto self-end pt-3 text-link underline-offset-4 hover:underline"
          >
            {memberMessages.manage}
          </Link>
        </section>
        <section className={cardStyle}>
          <h2 className="mb-1.5 text-base font-semibold">{memberMessages.profile}</h2>
          <p className="wrap-anywhere">{member.name}</p>
          <p className="wrap-anywhere">{member.email}</p>
        </section>
      </div>
    </>
  );
}
