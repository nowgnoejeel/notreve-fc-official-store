import { Field } from '@/components/field';
import { fieldErrorsOf, textOf } from '@/lib/form';
import { sizeLabel } from '@/lib/labels';

import { FormDialog } from './form-dialog';
import { adminMessages } from './messages';
import { parseQuantity, useAdjustStock, useReceiveStock, type ListedStock } from './stock';

type Props = {
  stock: ListedStock;
  /** @param available 바뀐 뒤의 판매 가능 수량 */
  onDone: (available: number) => void;
  onClose: () => void;
};

export function ReceiveStockDialog(props: Props) {
  const receive = useReceiveStock(props.stock.variantId);
  return (
    <StockChangeDialog
      {...props}
      title={adminMessages.receiveStock}
      quantityLabel={adminMessages.quantityReceived}
      change={receive}
    />
  );
}

export function AdjustStockDialog(props: Props) {
  const adjust = useAdjustStock(props.stock.variantId);
  return (
    <StockChangeDialog
      {...props}
      title={adminMessages.adjustStock}
      quantityLabel={adminMessages.quantityChange}
      change={adjust}
    />
  );
}

function StockChangeDialog({
  stock,
  title,
  quantityLabel,
  change,
  onDone,
  onClose,
}: Props & { title: string; quantityLabel: string; change: ReturnType<typeof useReceiveStock> }) {
  const errors = fieldErrorsOf(change.error);

  function submit(form: FormData) {
    change.mutate(
      { quantity: parseQuantity(textOf(form, 'quantity')), reason: textOf(form, 'reason') },
      { onSuccess: ({ available }) => onDone(available) },
    );
  }

  return (
    <FormDialog
      title={title}
      submitLabel={title}
      closeLabel={adminMessages.back}
      onSubmit={submit}
      onClose={onClose}
      pending={change.isPending}
      error={change.error}
    >
      <p className="mb-4 text-sm wrap-anywhere">
        {stock.productName}, {sizeLabel[stock.size]}
        <span className="block text-muted">{adminMessages.availableNow(stock.available)}</span>
      </p>
      <div className="grid gap-4">
        <Field
          labelAbove
          label={quantityLabel}
          name="quantity"
          type="number"
          step={1}
          autoComplete="off"
          error={errors.quantity}
        />
        <Field labelAbove label={adminMessages.reason} name="reason" autoComplete="off" error={errors.reason} />
      </div>
    </FormDialog>
  );
}
