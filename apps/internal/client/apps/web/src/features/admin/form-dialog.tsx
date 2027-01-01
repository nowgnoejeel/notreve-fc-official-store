'use client';

import type { FormEvent, ReactNode } from 'react';

import { buttonStyles } from '@/components/button';
import { ErrorMessage } from '@/components/error-message';
import { formErrorOf } from '@/lib/form';

import { Modal } from './modal';

/**
 * 입력을 받는 창. 그리면 열리고, 닫으려면 onClose에서 그리지 않으면 된다.
 * 실패하면 입력을 남긴 채 오류를 보여준다. 칸마다의 오류는 children이 보여준다.
 */
export function FormDialog({
  title,
  submitLabel,
  closeLabel,
  onSubmit,
  onClose,
  pending,
  error,
  children,
}: {
  title: string;
  submitLabel: string;
  closeLabel: string;
  onSubmit: (form: FormData) => void;
  onClose: () => void;
  pending: boolean;
  error: Error | null;
  children: ReactNode;
}) {
  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    onSubmit(new FormData(event.currentTarget));
  }

  return (
    <Modal title={title} onClose={onClose} locked={pending}>
      <form noValidate onSubmit={submit}>
        {children}
        <ErrorMessage error={formErrorOf(error)} className="mt-3" />
        <div className="mt-5 grid grid-cols-2 gap-2.5">
          <button type="button" disabled={pending} onClick={onClose} className={buttonStyles.secondary}>
            {closeLabel}
          </button>
          <button disabled={pending} className={buttonStyles.primary}>
            {submitLabel}
          </button>
        </div>
      </form>
    </Modal>
  );
}
