'use client';

import { useId, useLayoutEffect, useRef, type FormEvent, type ReactNode } from 'react';

import { buttonStyles } from '@/components/button';
import { ErrorMessage } from '@/components/error-message';
import { formErrorOf } from '@/lib/form';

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
  const dialog = useRef<HTMLDialogElement>(null);
  const titleId = useId();

  useLayoutEffect(() => {
    const element = dialog.current!;
    element.showModal();
    // 닫지 않고 없애면 창을 연 버튼으로 초점이 돌아가지 않는다.
    return () => element.close();
  }, []);

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    onSubmit(new FormData(event.currentTarget));
  }

  return (
    <dialog
      ref={dialog}
      aria-labelledby={titleId}
      onCancel={(event) => pending && event.preventDefault()}
      // 개발 중에는 React가 효과를 두 번 실행해 닫았다가 다시 연다.
      onClose={(event) => !event.currentTarget.open && onClose()}
      onMouseDown={(event) => event.target === event.currentTarget && !pending && event.currentTarget.close()}
      className="modal m-auto w-[calc(100%-32px)] max-w-[440px] rounded-md bg-white p-0"
    >
      <form noValidate onSubmit={submit} className="p-6">
        <h2 id={titleId} className="mb-3.5 text-[17px] font-semibold wrap-anywhere">
          {title}
        </h2>
        {children}
        <ErrorMessage error={formErrorOf(error)} className="mt-3" />
        <div className="mt-5 grid grid-cols-2 gap-2.5">
          <button
            type="button"
            disabled={pending}
            onClick={() => dialog.current?.close()}
            className={buttonStyles.secondary}
          >
            {closeLabel}
          </button>
          <button disabled={pending} className={buttonStyles.primary}>
            {submitLabel}
          </button>
        </div>
      </form>
    </dialog>
  );
}
