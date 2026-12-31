import { useRouter } from 'next/navigation';
import { useEffect } from 'react';

import { useMember } from './session';

/** 로그인했거나 이미 로그인한 회원이면 next로 보낸다. */
export function useLeaveWhenLoggedIn(next: string): void {
  const { member } = useMember();
  const router = useRouter();
  const loggedIn = member !== null;

  useEffect(() => {
    if (loggedIn) {
      router.replace(next);
    }
  }, [loggedIn, next, router]);
}
