'use client';

import { useState } from 'react';

import { ErrorMessage } from '@/components/error-message';
import { Field } from '@/components/field';
import { Loading } from '@/components/loading';
import { fieldErrorsOf, textOf } from '@/lib/form';
import { formatPrice } from '@/lib/format';

import { FormDialog } from './form-dialog';
import { AdminTable, EmptyList } from './list';
import { adminMessages } from './messages';
import { toPence, toPounds } from './product-input';
import { useBadges, useDeleteBadge, useSaveBadge, type Badge } from './settings';
import { SettingsPage, type SaveDialogProps } from './settings-page';

export function BadgeList() {
  const { data: badges, error } = useBadges();
  const remove = useDeleteBadge();
  return (
    <SettingsPage<Badge>
      title={adminMessages.badges}
      addLabel={adminMessages.addBadge}
      remove={remove}
      renderDialog={(props) => <BadgeDialog {...props} />}
    >
      {(rowActions) =>
        !badges ? (
          error ? (
            <ErrorMessage error={error} />
          ) : (
            <Loading />
          )
        ) : badges.length === 0 ? (
          <EmptyList totalCount={0} message={adminMessages.noBadges} firstPageHref="/admin/badges" />
        ) : (
          <AdminTable
            label={adminMessages.badges}
            columns={[
              { label: adminMessages.name },
              { label: adminMessages.price, align: 'right' },
              { label: adminMessages.actions, align: 'right' },
            ]}
          >
            {badges.map((badge) => (
              <tr key={badge.id} className="border-b border-line *:py-2.5 *:pr-3">
                <td className="wrap-anywhere">{badge.name}</td>
                <td className="text-right tabular-nums">{formatPrice(badge.price)}</td>
                <td>{rowActions(badge)}</td>
              </tr>
            ))}
          </AdminTable>
        )
      }
    </SettingsPage>
  );
}

function BadgeDialog({ item: badge, onSaved, onClose }: SaveDialogProps<Badge>) {
  const save = useSaveBadge(badge?.id);
  const [amountError, setAmountError] = useState<string>();
  const errors = fieldErrorsOf(save.error);

  function submit(form: FormData) {
    const amount = textOf(form, 'price').trim();
    const price = amount === '' ? undefined : toPence(amount);
    if (Number.isNaN(price)) {
      save.reset();
      setAmountError(adminMessages.invalidAmount);
      return;
    }
    setAmountError(undefined);
    save.mutate({ name: textOf(form, 'name'), price }, { onSuccess: ({ name }) => onSaved(name) });
  }

  return (
    <FormDialog
      title={badge ? adminMessages.editBadge : adminMessages.addBadge}
      submitLabel={adminMessages.save}
      closeLabel={adminMessages.back}
      onSubmit={submit}
      onClose={onClose}
      pending={save.isPending}
      error={save.error}
    >
      <div className="grid gap-4">
        <Field
          labelAbove
          label={adminMessages.name}
          name="name"
          autoComplete="off"
          defaultValue={badge?.name}
          error={errors.name}
        />
        <Field
          labelAbove
          label={adminMessages.badgeAmount}
          name="price"
          inputMode="decimal"
          autoComplete="off"
          defaultValue={toPounds(badge?.price ?? null)}
          error={amountError ?? errors.price}
        />
      </div>
    </FormDialog>
  );
}
