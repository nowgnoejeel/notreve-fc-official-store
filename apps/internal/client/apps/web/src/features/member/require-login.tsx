'use client';

import { useRouter } from 'next/navigation';
import { useEffect, type ReactNode } from 'react';

import { buttonStyles } from '@/components/button';
import { ErrorMessage } from '@/components/error-message';
import { Loading } from '@/components/loading';
import { commonMessages } from '@/lib/labels';

import { loginHref } from './next-path';
import { useMember } from './session';

/** 로그인하지 않았거나 화면을 쓰는 중에 세션이 끝나면, 돌아올 경로를 담아 로그인 화면으로 보낸다. */
export function RequireLogin({ children }: { children: ReactNode }) {
  const { member, isPending, error, refetch } = useMember();
  const router = useRouter();
  const needsLogin = !isPending && !error && !member;

  useEffect(() => {
    if (needsLogin) {
      router.replace(loginHref(window.location.pathname + window.location.search));
    }
  }, [needsLogin, router]);

  if (member) {
    return children;
  }
  if (error) {
    return (
      <div className="py-11 text-center">
        <ErrorMessage error={error} className="mb-4" />
        <button type="button" onClick={() => refetch()} className={buttonStyles.primary}>
          {commonMessages.tryAgain}
        </button>
      </div>
    );
  }
  return <Loading />;
}
