import type { Metadata } from 'next';

import { AccountNav } from '@/features/member/account-nav';
import { AddressForm } from '@/features/member/address-form';
import { memberMessages } from '@/features/member/messages';
import { singleParam } from '@/lib/search-params';

export const metadata: Metadata = { title: memberMessages.addNewAddress };

export default async function NewAddressPage({ searchParams }: PageProps<'/account/addresses/new'>) {
  return (
    <>
      <AccountNav
        links={[{ href: '/account/addresses', label: memberMessages.addressBook }]}
        current={memberMessages.addAddress}
      />
      <h1 className="mb-6.5 text-lg font-semibold">{memberMessages.addNewAddress}</h1>
      <AddressForm next={singleParam((await searchParams).next)} />
    </>
  );
}
