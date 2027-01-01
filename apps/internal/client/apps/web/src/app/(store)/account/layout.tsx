import type { ReactNode } from 'react';

import { RequireLogin } from '@/features/member/require-login';

export default function AccountLayout({ children }: { children: ReactNode }) {
  return (
    <div className="mx-auto max-w-[802px] px-4 pt-5">
      <RequireLogin>{children}</RequireLogin>
    </div>
  );
}
