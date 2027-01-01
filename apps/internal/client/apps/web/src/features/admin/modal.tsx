'use client';

import { useId, useLayoutEffect, useRef, type ReactNode } from 'react';

/**
 * 제목이 있는 창. 그리면 열리고, 닫으려면 onClose에서 그리지 않으면 된다.
 *
 * @param locked 처리하는 동안 닫지 못하게 한다.
 */
export function Modal({
  title,
  onClose,
  locked = false,
  wide = false,
  children,
}: {
  title: string;
  onClose: () => void;
  locked?: boolean;
  wide?: boolean;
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

  return (
    <dialog
      ref={dialog}
      aria-labelledby={titleId}
      onCancel={(event) => locked && event.preventDefault()}
      // 개발 중에는 React가 효과를 두 번 실행해 닫았다가 다시 연다.
      onClose={(event) => !event.currentTarget.open && onClose()}
      onMouseDown={(event) => event.target === event.currentTarget && !locked && event.currentTarget.close()}
      className={`modal m-auto w-[calc(100%-32px)] max-h-none overflow-hidden rounded-md bg-white p-0 ${wide ? 'max-w-[760px]' : 'max-w-[440px]'}`}
    >
      {/* 창이 직접 스크롤되면 스크롤 막대를 누를 때 바깥을 누른 것으로 보고 닫힌다. */}
      <div className="max-h-[calc(100dvh-32px)] overflow-y-auto overscroll-contain p-6">
        <h2 id={titleId} className="mb-3.5 text-[17px] font-semibold wrap-anywhere">
          {title}
        </h2>
        {children}
      </div>
    </dialog>
  );
}
