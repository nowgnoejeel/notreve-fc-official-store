import { Field } from '@/components/field';
import { fieldErrorsOf, textOf } from '@/lib/form';

import { FormDialog } from './form-dialog';
import { adminMessages } from './messages';
import type { Shipment } from './orders';

export function ShipDialog({
  onShip,
  onClose,
  pending,
  error,
}: {
  onShip: (shipment: Shipment) => void;
  onClose: () => void;
  pending: boolean;
  error: Error | null;
}) {
  const errors = fieldErrorsOf(error);
  return (
    <FormDialog
      title={adminMessages.ship}
      submitLabel={adminMessages.ship}
      closeLabel={adminMessages.back}
      onSubmit={(form) => onShip({ carrier: textOf(form, 'carrier'), trackingNumber: textOf(form, 'trackingNumber') })}
      onClose={onClose}
      pending={pending}
      error={error}
    >
      <div className="grid gap-4">
        <p className="text-sm">
          {adminMessages.shipNotice} <strong className="font-semibold">{adminMessages.trackingNumberFixed}</strong>
        </p>
        <Field labelAbove label={adminMessages.carrier} name="carrier" autoComplete="off" error={errors.carrier} />
        <Field
          labelAbove
          label={adminMessages.trackingNumber}
          name="trackingNumber"
          autoComplete="off"
          error={errors.trackingNumber}
        />
      </div>
    </FormDialog>
  );
}
