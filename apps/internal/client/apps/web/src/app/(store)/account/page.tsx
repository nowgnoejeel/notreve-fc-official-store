import type { Metadata } from 'next';

import { AccountHome } from '@/features/member/account-home';
import { memberMessages } from '@/features/member/messages';

export const metadata: Metadata = { title: memberMessages.account };

export default function AccountPage() {
  return <AccountHome />;
}
