import { useId } from 'react';

import { TextareaField } from '@/components/field';
import { fieldErrorsOf, textOf } from '@/lib/form';
import { formatPrice } from '@/lib/format';

import { FormDialog } from './form-dialog';
import { adminMessages } from './messages';
import type { AdminOrder, Cancellation } from './orders';

export function CancelOrderDialog({
  order,
  onCancelOrder,
  onClose,
  pending,
  error,
}: {
  order: AdminOrder;
  onCancelOrder: (cancellation: Cancellation) => void;
  onClose: () => void;
  pending: boolean;
  error: Error | null;
}) {
  const errors = fieldErrorsOf(error);
  const restockErrorId = useId();

  function submit(form: FormData) {
    const restock = form.get('restock');
    // 고르지 않으면 값을 보내지 않아 백엔드가 알려주게 한다.
    onCancelOrder({ reason: textOf(form, 'reason'), restock: restock === null ? undefined : restock === 'true' });
  }

  return (
    <FormDialog
      title={adminMessages.cancelTitle}
      submitLabel={adminMessages.cancelOrder}
      closeLabel={adminMessages.keepOrder}
      onSubmit={submit}
      onClose={onClose}
      pending={pending}
      error={error}
    >
      <p className="mb-4 text-sm">{adminMessages.fullRefund(formatPrice(order.totalAmount))}</p>
      <TextareaField label={adminMessages.cancelReason} name="reason" rows={2} error={errors.reason} />
      <fieldset className="mt-4 grid gap-2.5 text-sm" aria-describedby={errors.restock ? restockErrorId : undefined}>
        <legend className="sr-only">{adminMessages.restock}</legend>
        <RestockOption value="true" label={adminMessages.returnToStock} />
        <RestockOption value="false" label={adminMessages.doNotReturnToStock} />
        {errors.restock && (
          <p id={restockErrorId} role="alert" className="text-[13px] text-danger">
            {errors.restock}
          </p>
        )}
      </fieldset>
      {order.status === 'MARKING' && (
        <p className="mt-3 text-[13px] text-muted">{adminMessages.customisedNotRestocked}</p>
      )}
    </FormDialog>
  );
}

function RestockOption({ value, label }: { value: string; label: string }) {
  return (
    <label className="flex cursor-pointer items-center gap-2.5">
      <input type="radio" name="restock" value={value} className="size-4.5 shrink-0 accent-black" />
      {label}
    </label>
  );
}
