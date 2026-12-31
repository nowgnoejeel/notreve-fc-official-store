'use client';

import { useRouter } from 'next/navigation';
import type { FormEvent } from 'react';

import { buttonStyles } from '@/components/button';
import { ErrorMessage } from '@/components/error-message';
import { Field, SelectField } from '@/components/field';
import { Loading } from '@/components/loading';
import { fieldErrorsOf, formErrorOf, textOf } from '@/lib/form';

import { useAddresses, useSaveAddress, type Address } from './addresses';
import { countries } from './countries';
import { memberMessages } from './messages';
import { safeNextPath } from './next-path';

/** 저장하면 next로, 없으면 배송지 목록으로 간다. */
export function AddressForm({ address, next }: { address?: Address; next: string | null }) {
  const router = useRouter();
  const save = useSaveAddress(address?.id);
  const errors = fieldErrorsOf(save.error);

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    save.mutate(
      {
        countryCode: textOf(form, 'countryCode'),
        recipient: textOf(form, 'recipient'),
        phone: textOf(form, 'phone'),
        address1: textOf(form, 'address1'),
        address2: textOf(form, 'address2'),
        city: textOf(form, 'city'),
        state: textOf(form, 'state'),
        postalCode: textOf(form, 'postalCode'),
      },
      { onSuccess: () => router.push(next === null ? '/account/addresses' : safeNextPath(next)) },
    );
  }

  return (
    <form noValidate onSubmit={submit} className="grid gap-x-7.5 gap-y-3 wide:grid-cols-2">
      <SelectField
        label={memberMessages.country}
        name="countryCode"
        autoComplete="country"
        defaultValue={address?.countryCode ?? 'GB'}
        error={errors.countryCode}
        className="wide:col-span-2"
      >
        {countries.map(({ code, name }) => (
          <option key={code} value={code}>
            {name}
          </option>
        ))}
      </SelectField>
      <Field
        label={memberMessages.recipient}
        name="recipient"
        autoComplete="name"
        required
        defaultValue={address?.recipient}
        error={errors.recipient}
      />
      <Field
        label={memberMessages.phone}
        name="phone"
        type="tel"
        autoComplete="tel"
        required
        defaultValue={address?.phone}
        error={errors.phone}
      />
      <Field
        label={memberMessages.address1}
        name="address1"
        autoComplete="address-line1"
        required
        defaultValue={address?.address1}
        error={errors.address1}
        className="wide:col-span-2"
      />
      <Field
        label={memberMessages.address2}
        name="address2"
        autoComplete="address-line2"
        defaultValue={address?.address2 ?? ''}
        error={errors.address2}
        className="wide:col-span-2"
      />
      <Field
        label={memberMessages.city}
        name="city"
        autoComplete="address-level2"
        required
        defaultValue={address?.city}
        error={errors.city}
      />
      <Field
        label={memberMessages.state}
        name="state"
        autoComplete="address-level1"
        defaultValue={address?.state ?? ''}
        error={errors.state}
      />
      <Field
        label={memberMessages.postalCode}
        name="postalCode"
        autoComplete="postal-code"
        defaultValue={address?.postalCode ?? ''}
        error={errors.postalCode}
      />
      <ErrorMessage error={formErrorOf(save.error)} className="wide:col-span-2" />
      <button disabled={save.isPending} className={`${buttonStyles.primary} mt-4 wide:col-start-1`}>
        {memberMessages.save}
      </button>
    </form>
  );
}

export function EditAddressForm({ id, next }: { id: number; next: string | null }) {
  const { data: addresses, isPending, error } = useAddresses();
  if (isPending) {
    return <Loading />;
  }
  const address = addresses?.find((each) => each.id === id);
  if (address) {
    return <AddressForm address={address} next={next} />;
  }
  return error ? <ErrorMessage error={error} /> : <p>{memberMessages.addressNotFound}</p>;
}
