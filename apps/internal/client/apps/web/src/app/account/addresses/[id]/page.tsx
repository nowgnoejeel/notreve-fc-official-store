import type { Metadata } from 'next';

import { AccountNav } from '@/features/member/account-nav';
import { EditAddressForm } from '@/features/member/address-form';
import { memberMessages } from '@/features/member/messages';
import { singleParam } from '@/lib/search-params';

export const metadata: Metadata = { title: memberMessages.editAddress };

export default async function EditAddressPage({ params, searchParams }: PageProps<'/account/addresses/[id]'>) {
  return (
    <>
      <AccountNav
        links={[{ href: '/account/addresses', label: memberMessages.addressBook }]}
        current={memberMessages.editAddress}
      />
      <h1 className="mb-6.5 text-lg font-semibold">{memberMessages.editAddress}</h1>
      <EditAddressForm id={Number((await params).id)} next={singleParam((await searchParams).next)} />
    </>
  );
}
