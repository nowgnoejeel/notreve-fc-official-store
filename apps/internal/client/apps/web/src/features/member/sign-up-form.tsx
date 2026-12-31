'use client';

import { useRouter } from 'next/navigation';
import { useState, type FormEvent } from 'react';

import { buttonStyles } from '@/components/button';
import { ErrorMessage } from '@/components/error-message';
import { Field } from '@/components/field';
import { ApiError } from '@/lib/errors';
import { fieldErrorsOf, formErrorOf, textOf } from '@/lib/form';

import { memberMessages } from './messages';
import { loginHref } from './next-path';
import { useSignUp } from './session';
import { useLeaveWhenLoggedIn } from './use-leave-when-logged-in';

export function SignUpForm({ next }: { next: string }) {
  const signUp = useSignUp();
  const [mismatched, setMismatched] = useState(false);
  const router = useRouter();
  useLeaveWhenLoggedIn(next);

  const { error } = signUp;
  const duplicated = error instanceof ApiError && error.code === 'EMAIL_DUPLICATED';
  const errors = duplicated ? { email: error.message } : fieldErrorsOf(error);

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const matched = textOf(form, 'password') === textOf(form, 'confirmPassword');
    setMismatched(!matched);
    if (!matched) {
      // 지난 요청의 오류를 함께 보여주지 않는다.
      signUp.reset();
      return;
    }
    signUp.mutate(
      { name: textOf(form, 'name'), email: textOf(form, 'email'), password: textOf(form, 'password') },
      { onSuccess: (member) => member ?? router.replace(loginHref(next)) },
    );
  }

  return (
    <form noValidate onSubmit={submit} className="grid gap-4">
      <Field labelAbove required label={memberMessages.name} name="name" autoComplete="name" error={errors.name} />
      <Field
        labelAbove
        required
        label={memberMessages.email}
        name="email"
        type="email"
        autoComplete="username"
        error={errors.email}
      />
      <Field
        labelAbove
        required
        label={memberMessages.password}
        name="password"
        type="password"
        autoComplete="new-password"
        error={errors.password}
      />
      {!errors.password && <p className="-mt-2.5 text-[13px] text-muted">{memberMessages.passwordHint}</p>}
      <Field
        labelAbove
        required
        label={memberMessages.confirmPassword}
        name="confirmPassword"
        type="password"
        autoComplete="new-password"
        error={mismatched ? memberMessages.passwordMismatch : undefined}
      />
      {!duplicated && <ErrorMessage error={formErrorOf(error)} />}
      <button disabled={signUp.isPending} className={buttonStyles.brand}>
        {memberMessages.register}
      </button>
    </form>
  );
}
