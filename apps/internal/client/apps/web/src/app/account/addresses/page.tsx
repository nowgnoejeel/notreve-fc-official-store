import type { Metadata } from 'next';

import { AccountNav } from '@/features/member/account-nav';
import { AddressList } from '@/features/member/address-list';
import { memberMessages } from '@/features/member/messages';

export const metadata: Metadata = { title: memberMessages.addressBook };

export default function AddressesPage() {
  return (
    <>
      <AccountNav current={memberMessages.addressBook} />
      <h1 className="mb-6.5 text-lg font-semibold">{memberMessages.addressBook}</h1>
      <AddressList />
    </>
  );
}
