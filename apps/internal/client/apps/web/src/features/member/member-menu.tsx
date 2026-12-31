'use client';

import Link from 'next/link';
import { usePathname, useSearchParams } from 'next/navigation';

import { memberMessages } from './messages';
import { loginHref } from './next-path';
import { useMember } from './session';

const LINK = 'block truncate py-2 underline-offset-5 hover:underline';

/** 머리글의 회원 이름. 로그인하지 않았으면 보던 화면으로 돌아오는 로그인 링크를 보여준다. */
export function MemberMenu() {
  const { member, isPending } = useMember();
  const pathname = usePathname();
  const search = useSearchParams().toString();

  if (isPending) {
    return null;
  }
  return member ? (
    <Link href="/account" className={LINK}>
      {memberMessages.greeting(member.name)}
    </Link>
  ) : (
    <Link href={loginHref(search ? `${pathname}?${search}` : pathname)} className={LINK}>
      {memberMessages.signIn}
    </Link>
  );
}
