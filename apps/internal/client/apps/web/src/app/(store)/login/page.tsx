import type { Metadata } from 'next';

import { AuthLayout } from '@/features/member/auth-layout';
import { LoginForm } from '@/features/member/login-form';
import { memberMessages } from '@/features/member/messages';
import { safeNextPath, signUpHref } from '@/features/member/next-path';
import { singleParam } from '@/lib/search-params';

export const metadata: Metadata = { title: memberMessages.signIn };

export default async function LoginPage({ searchParams }: PageProps<'/login'>) {
  const param = singleParam((await searchParams).next);
  const next = param === null ? null : safeNextPath(param);
  return (
    <AuthLayout
      title={memberMessages.welcome}
      other={{ question: memberMessages.noAccount, label: memberMessages.register, href: signUpHref(next ?? '/') }}
    >
      <LoginForm next={next} />
    </AuthLayout>
  );
}
