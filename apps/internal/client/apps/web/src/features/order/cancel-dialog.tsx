import { useId, useRef } from 'react';

import { buttonStyles } from '@/components/button';
import { ErrorMessage } from '@/components/error-message';

import { orderMessages } from './messages';
import { useCancelOrder } from './orders';

/** 취소 버튼과 확인 창 */
export function CancelDialog({ orderNumber, onConfirm }: { orderNumber: string; onConfirm: () => void }) {
  const dialog = useRef<HTMLDialogElement>(null);
  const titleId = useId();
  const cancel = useCancelOrder(orderNumber);
  return (
    <>
      <button
        type="button"
        onClick={() => {
          cancel.reset();
          dialog.current?.showModal();
        }}
        className={`${buttonStyles.secondary} mt-6 w-full`}
      >
        {orderMessages.cancelOrder}
      </button>
      <dialog
        ref={dialog}
        aria-labelledby={titleId}
        onMouseDown={(event) => event.target === event.currentTarget && event.currentTarget.close()}
        className="modal m-auto w-[calc(100%-32px)] max-w-[420px] rounded-md bg-white p-0"
      >
        <div className="p-6">
          <h2 id={titleId} className="text-[17px] font-semibold">
            {orderMessages.cancelTitle}
          </h2>
          <p className="mt-2 text-sm">{orderMessages.cancelDescription}</p>
          <ErrorMessage error={cancel.error} className="mt-3" />
          <div className="mt-5 grid grid-cols-2 gap-2.5">
            <button type="button" onClick={() => dialog.current?.close()} className={buttonStyles.secondary}>
              {orderMessages.keepOrder}
            </button>
            <button
              type="button"
              disabled={cancel.isPending}
              onClick={() => {
                onConfirm();
                cancel.mutate();
              }}
              className={buttonStyles.primary}
            >
              {orderMessages.cancelOrder}
            </button>
          </div>
        </div>
      </dialog>
    </>
  );
}
