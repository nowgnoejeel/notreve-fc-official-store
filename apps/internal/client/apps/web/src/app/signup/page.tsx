import type { Metadata } from 'next';

import { AuthLayout } from '@/features/member/auth-layout';
import { memberMessages } from '@/features/member/messages';
import { loginHref, safeNextPath } from '@/features/member/next-path';
import { SignUpForm } from '@/features/member/sign-up-form';
import { singleParam } from '@/lib/search-params';

export const metadata: Metadata = { title: memberMessages.register };

export default async function SignUpPage({ searchParams }: PageProps<'/signup'>) {
  const next = safeNextPath(singleParam((await searchParams).next));
  return (
    <AuthLayout
      title={memberMessages.createAccount}
      other={{ question: memberMessages.haveAccount, label: memberMessages.signIn, href: loginHref(next) }}
    >
      <SignUpForm next={next} />
    </AuthLayout>
  );
}
