'use client';

import { LockKeyhole, UserRound } from 'lucide-react';
import type { FormEvent } from 'react';

import { buttonStyles } from '@/components/button';
import { ErrorMessage } from '@/components/error-message';
import { Field } from '@/components/field';
import { fieldErrorsOf, formErrorOf, textOf } from '@/lib/form';

import { memberMessages } from './messages';
import { useLogin } from './session';
import { useLeaveWhenLoggedIn } from './use-leave-when-logged-in';

export function LoginForm({ next }: { next: string | null }) {
  const login = useLogin();
  useLeaveWhenLoggedIn(next);
  const errors = fieldErrorsOf(login.error);

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    login.mutate({ email: textOf(form, 'email'), password: textOf(form, 'password') });
  }

  return (
    <form noValidate onSubmit={submit} className="grid gap-3">
      <Field
        label={memberMessages.email}
        name="email"
        type="email"
        autoComplete="username"
        icon={<UserRound size={17} />}
        error={errors.email}
      />
      <Field
        label={memberMessages.password}
        name="password"
        type="password"
        autoComplete="current-password"
        icon={<LockKeyhole size={17} />}
        error={errors.password}
      />
      <ErrorMessage error={formErrorOf(login.error)} />
      <button disabled={login.isPending} className={buttonStyles.brand}>
        {memberMessages.signIn}
      </button>
    </form>
  );
}
