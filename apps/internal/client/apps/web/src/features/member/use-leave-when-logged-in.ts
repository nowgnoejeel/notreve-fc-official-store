import { useRouter } from 'next/navigation';
import { useEffect } from 'react';

import { homePathOf } from './home-path';
import { useMember } from './session';

/** 로그인했거나 이미 로그인한 회원이면 보던 화면으로, 없으면 회원의 첫 화면으로 보낸다. */
export function useLeaveWhenLoggedIn(next: string | null): void {
  const { member } = useMember();
  const router = useRouter();

  useEffect(() => {
    if (member) {
      router.replace(homePathOf(member, next));
    }
  }, [member, next, router]);
}
