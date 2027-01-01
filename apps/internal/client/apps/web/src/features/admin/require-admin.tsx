'use client';

import Link from 'next/link';
import type { ReactNode } from 'react';

import { buttonStyles } from '@/components/button';
import { RequireLogin } from '@/features/member/require-login';
import { useMember } from '@/features/member/session';

import { adminMessages } from './messages';

/** 관리자가 아니면 안내만 보여준다. 데이터는 백엔드가 따로 막는다. */
export function RequireAdmin({ children }: { children: ReactNode }) {
  return (
    <RequireLogin>
      <AdminOnly>{children}</AdminOnly>
    </RequireLogin>
  );
}

function AdminOnly({ children }: { children: ReactNode }) {
  const { member } = useMember();
  if (member?.role === 'ADMIN') {
    return children;
  }
  return (
    <main id="content" className="px-4 py-11 text-center">
      <h1 className="mb-6 text-lg font-semibold">{adminMessages.noAccess}</h1>
      <Link href="/" className={buttonStyles.primary}>
        {adminMessages.backToStore}
      </Link>
    </main>
  );
}
