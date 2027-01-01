'use client';

import Link from 'next/link';
import { usePathname, useSearchParams } from 'next/navigation';

import { memberMessages } from './messages';
import { loginHref } from './next-path';
import { useMember } from './session';

const LINK = 'block truncate py-2 underline-offset-5 hover:underline';

/** 머리글의 회원 이름. 관리자에게는 관리자 화면의 링크도 보여준다. 로그인하지 않았으면 보던 화면으로 돌아오는 로그인 링크를 보여준다. */
export function MemberMenu() {
  const { member, isPending } = useMember();
  const pathname = usePathname();
  const search = useSearchParams().toString();

  if (isPending) {
    return null;
  }
  return member ? (
    <div className="flex gap-3 wide:gap-5.5">
      {member.role === 'ADMIN' && (
        <Link href="/admin" className={`${LINK} shrink-0`}>
          {memberMessages.admin}
        </Link>
      )}
      <Link href="/account" className={`${LINK} min-w-0`}>
        {memberMessages.greeting(member.name)}
      </Link>
    </div>
  ) : (
    <Link href={loginHref(search ? `${pathname}?${search}` : pathname)} className={LINK}>
      {memberMessages.signIn}
    </Link>
  );
}
