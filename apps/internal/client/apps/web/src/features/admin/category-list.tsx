'use client';

import { useId, type ReactNode } from 'react';

import { buttonStyles } from '@/components/button';
import { ErrorMessage } from '@/components/error-message';
import { Field, SelectField } from '@/components/field';
import { Loading } from '@/components/loading';
import { fieldErrorsOf, textOf } from '@/lib/form';
import { categoryGroupLabel, productTypeLabel, type CategoryGroup, type ProductType } from '@/lib/labels';

import { FormDialog } from './form-dialog';
import { adminMessages } from './messages';
import { LabelOptions } from './product-form';
import { useCategories, useDeleteCategory, useMoveCategory, useSaveCategory, type Category } from './settings';
import { SettingsPage, type SaveDialogProps } from './settings-page';

const GROUPS = Object.keys(categoryGroupLabel) as CategoryGroup[];

export function CategoryList() {
  const { data: categories, error } = useCategories();
  const remove = useDeleteCategory();
  return (
    <SettingsPage<Category>
      title={adminMessages.categories}
      addLabel={adminMessages.addCategory}
      remove={remove}
      renderDialog={(props) => <CategoryDialog {...props} />}
    >
      {(rowActions, onNotice) =>
        categories ? (
          GROUPS.map((group) => (
            <CategoryGroupSection
              key={group}
              group={group}
              categories={categories.filter((category) => category.group === group)}
              rowActions={rowActions}
              onNotice={onNotice}
            />
          ))
        ) : error ? (
          <ErrorMessage error={error} />
        ) : (
          <Loading />
        )
      }
    </SettingsPage>
  );
}

function CategoryGroupSection({
  group,
  categories,
  rowActions,
  onNotice,
}: {
  group: CategoryGroup;
  categories: Category[];
  rowActions: (category: Category) => ReactNode;
  onNotice: (message: string | null) => void;
}) {
  const titleId = useId();
  // 묶음마다 따로 두어, 옮기는 동안 그 묶음의 버튼만 막는다.
  const change = useMoveCategory();

  function move(index: number, to: number) {
    onNotice(null);
    const categoryIds = categories.map(({ id }) => id);
    categoryIds.splice(to, 0, ...categoryIds.splice(index, 1));
    change.mutate({ group, categoryIds }, { onSuccess: () => onNotice(adminMessages.orderSaved) });
  }

  return (
    <section aria-labelledby={titleId} className="mb-6.5">
      <h2 id={titleId} className="border-b border-ink pb-2 font-semibold">
        {categoryGroupLabel[group]}
      </h2>
      <ErrorMessage error={change.error} className="mt-2.5" />
      {categories.length === 0 ? (
        <p className="py-2.5 text-sm text-muted">{adminMessages.noCategories}</p>
      ) : (
        <table aria-labelledby={titleId} className="w-full border-collapse text-sm">
          <tbody>
            {categories.map((category, index) => (
              <tr key={category.id} className="border-b border-line *:py-2.5 *:pr-3">
                <td className="w-22 whitespace-nowrap">
                  <div className="flex gap-1">
                    <button
                      type="button"
                      aria-label={adminMessages.moveUp(category.name)}
                      disabled={change.isPending || index === 0}
                      onClick={() => move(index, index - 1)}
                      className={buttonStyles.small}
                    >
                      ↑
                    </button>
                    <button
                      type="button"
                      aria-label={adminMessages.moveDown(category.name)}
                      disabled={change.isPending || index === categories.length - 1}
                      onClick={() => move(index, index + 1)}
                      className={buttonStyles.small}
                    >
                      ↓
                    </button>
                  </div>
                </td>
                <td className="wrap-anywhere">
                  <span className="font-semibold">{category.name}</span>
                  <span className="block text-muted wide:hidden">{productTypeLabel[category.productType]}</span>
                </td>
                <td className="w-37.5 text-muted max-wide:hidden">{productTypeLabel[category.productType]}</td>
                <td className="w-30">{rowActions(category)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  );
}

function CategoryDialog({ item: category, onSaved, onClose }: SaveDialogProps<Category>) {
  const save = useSaveCategory(category?.id);
  const errors = fieldErrorsOf(save.error);

  function submit(form: FormData) {
    save.mutate(
      {
        group: textOf(form, 'group') as CategoryGroup,
        name: textOf(form, 'name'),
        productType: (textOf(form, 'productType') || undefined) as ProductType | undefined,
      },
      { onSuccess: ({ name }) => onSaved(name) },
    );
  }

  return (
    <FormDialog
      title={category ? adminMessages.editCategory : adminMessages.addCategory}
      submitLabel={adminMessages.save}
      closeLabel={adminMessages.back}
      onSubmit={submit}
      onClose={onClose}
      pending={save.isPending}
      error={save.error}
    >
      <div className="grid gap-4">
        <SelectField
          labelAbove
          label={adminMessages.group}
          name="group"
          defaultValue={category?.group}
          error={errors.group}
        >
          <LabelOptions labels={categoryGroupLabel} />
        </SelectField>
        <Field
          labelAbove
          label={adminMessages.name}
          name="name"
          autoComplete="off"
          defaultValue={category?.name}
          error={errors.name}
        />
        {!category && (
          <div>
            <SelectField
              labelAbove
              label={adminMessages.productType}
              name="productType"
              defaultValue=""
              error={errors.productType}
            >
              <option value="">{adminMessages.chooseProductType}</option>
              <LabelOptions labels={productTypeLabel} />
            </SelectField>
            <p className="mt-1.5 text-[13px] text-muted">{adminMessages.productTypeFixed}</p>
          </div>
        )}
      </div>
    </FormDialog>
  );
}
