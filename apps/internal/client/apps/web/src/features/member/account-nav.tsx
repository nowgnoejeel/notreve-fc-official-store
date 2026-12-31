'use client';

import Link from 'next/link';

import { ErrorMessage } from '@/components/error-message';

import { memberMessages } from './messages';
import { useLogout } from './session';

/** 회원 화면 위의 현재 위치와 로그아웃 버튼 */
export function AccountNav({ links = [], current }: { links?: { href: string; label: string }[]; current: string }) {
  return (
    <div className="mb-5 flex items-center justify-between gap-4">
      <nav aria-label={memberMessages.account} className="text-[13px]">
        <ol className="flex flex-wrap gap-x-1.5">
          {[{ href: '/account', label: memberMessages.account }, ...links].map(({ href, label }) => (
            <li key={href} className="after:ml-1.5 after:content-['/']">
              <Link href={href} className="border-b border-[#aaa] hover:border-ink">
                {label}
              </Link>
            </li>
          ))}
          <li aria-current="page">{current}</li>
        </ol>
      </nav>
      <SignOutButton />
    </div>
  );
}

export function SignOutButton() {
  const logout = useLogout();
  return (
    <div className="shrink-0 text-right">
      <button
        type="button"
        disabled={logout.isPending}
        onClick={() => logout.mutate()}
        className="py-2 text-sm text-link underline-offset-4 hover:underline"
      >
        {memberMessages.signOut}
      </button>
      <ErrorMessage error={logout.error} />
    </div>
  );
}
