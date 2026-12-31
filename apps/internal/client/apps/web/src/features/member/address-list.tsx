'use client';

import Link from 'next/link';

import { cardStyle } from '@/components/card';
import { ErrorMessage } from '@/components/error-message';
import { Loading } from '@/components/loading';

import { AddressText, DefaultAddressMark } from './address-text';
import { useAddresses, useChangeDefaultAddress, useDeleteAddress, type Address } from './addresses';
import { memberMessages } from './messages';

export function AddressList() {
  const { data: addresses, isPending, error } = useAddresses();
  if (isPending) {
    return <Loading />;
  }
  return (
    <>
      <ErrorMessage error={error} className="mb-4" />
      <ul className="grid gap-3.5 wide:grid-cols-2 wide:gap-6">
        <li className="grid">
          <Link
            href="/account/addresses/new"
            className={`${cardStyle} items-center justify-center transition-colors hover:border-ink`}
          >
            <span>
              <span aria-hidden="true">+ </span>
              {memberMessages.addNewAddress}
            </span>
          </Link>
        </li>
        {addresses?.map((address) => (
          <AddressCard key={address.id} address={address} />
        ))}
      </ul>
    </>
  );
}

function AddressCard({ address }: { address: Address }) {
  const remove = useDeleteAddress();
  const changeDefault = useChangeDefaultAddress();
  const pending = remove.isPending || changeDefault.isPending;
  const action = 'p-2 underline underline-offset-3 hover:no-underline';
  const description = `${address.recipient}, ${address.address1}`;
  return (
    <li className={cardStyle}>
      <div className="-mr-2 -mt-5 mb-1 flex justify-end gap-1 text-[13px]">
        <Link
          href={`/account/addresses/${address.id}`}
          aria-label={`${memberMessages.edit} ${description}`}
          className={action}
        >
          {memberMessages.edit}
        </Link>
        <button
          type="button"
          aria-label={`${memberMessages.delete} ${description}`}
          disabled={pending}
          onClick={() => remove.mutate(address.id)}
          className={action}
        >
          {memberMessages.delete}
        </button>
      </div>
      <AddressText address={address} />
      {address.isDefault ? (
        <DefaultAddressMark />
      ) : (
        <label className="mt-2.5 flex w-fit cursor-pointer items-center gap-2">
          <input
            type="checkbox"
            className="size-4.5 accent-black"
            checked={changeDefault.isPending}
            disabled={pending}
            onChange={() => changeDefault.mutate(address.id)}
          />
          {memberMessages.setAsDefault}
        </label>
      )}
      <ErrorMessage error={remove.error ?? changeDefault.error} className="mt-2" />
    </li>
  );
}
