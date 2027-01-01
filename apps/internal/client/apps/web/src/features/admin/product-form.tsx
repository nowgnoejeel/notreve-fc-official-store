'use client';

import { useRouter } from 'next/navigation';
import { useId, useState, type FormEvent } from 'react';

import { buttonStyles } from '@/components/button';
import { ErrorMessage } from '@/components/error-message';
import { Field, SelectField, TextareaField } from '@/components/field';
import { Loading } from '@/components/loading';
import { fieldErrorsOf, formErrorOf } from '@/lib/form';
import { audienceLabel, categoryGroupLabel, kitTypeLabel, sizeLabel, type CategoryGroup } from '@/lib/labels';

import { adminMessages } from './messages';
import { CheckOption, Section } from './page-parts';
import { fieldsFor, toPounds, toProductRequest } from './product-input';
import { useChangeProduct, useCreateProduct, type AdminProduct } from './products';
import { useCategories, type Category } from './settings';

/** 묶음이 다르면 이름이 같을 수 있어 묶음도 함께 적는다. */
export function categoryLabel({ group, name }: Pick<Category, 'group' | 'name'>): string {
  return `${categoryGroupLabel[group]} > ${name}`;
}

/** 저장하면 사진과 재고를 더할 수 있게 상세 화면으로 간다. */
export function NewProductForm() {
  const router = useRouter();
  const create = useCreateProduct();
  return (
    <ProductForm
      save={create}
      // 뒤로 가서 같은 상품을 다시 등록하지 않게 이 화면의 기록을 남기지 않는다.
      onSaved={({ id }) => router.replace(`/admin/products/${id}`)}
    />
  );
}

/** @param onNotice 화면 위쪽에 알릴 문구. 지우려면 null */
export function EditProductForm({
  product,
  onNotice,
}: {
  product: AdminProduct;
  onNotice: (message: string | null) => void;
}) {
  const change = useChangeProduct(product.id);
  return (
    <ProductForm
      product={product}
      save={change}
      onSubmit={() => onNotice(null)}
      onSaved={() => onNotice(adminMessages.changesSaved)}
    />
  );
}

type Props = {
  /** 새 상품이면 없다. */
  product?: AdminProduct;
  save: ReturnType<typeof useCreateProduct>;
  onSubmit?: () => void;
  onSaved: (product: AdminProduct) => void;
};

function ProductForm(props: Props) {
  const { data: categories, error } = useCategories();
  if (!categories) {
    return error ? <ErrorMessage error={error} /> : <Loading />;
  }
  return <LoadedForm {...props} categories={categories} />;
}

function LoadedForm({ product, save, onSubmit, onSaved, categories }: Props & { categories: Category[] }) {
  const [categoryId, setCategoryId] = useState(product?.category.id ?? categories[0]?.id);
  const [onSalePrice, setOnSalePrice] = useState(product ? product.salePrice !== null : false);
  const [clearance, setClearance] = useState(product?.clearance ?? false);
  const [amountErrors, setAmountErrors] = useState<Record<string, string>>({});
  const productType = categories.find(({ id }) => id === categoryId)?.productType ?? 'GENERAL';
  const fields = fieldsFor(productType);
  const errors = { ...fieldErrorsOf(save.error), ...amountErrors };

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    onSubmit?.();
    const request = toProductRequest(new FormData(event.currentTarget), productType);
    if ('errors' in request) {
      save.reset();
      setAmountErrors(request.errors);
      return;
    }
    setAmountErrors({});
    save.mutate(request.body, { onSuccess: onSaved });
  }

  return (
    <form noValidate autoComplete="off" onSubmit={submit}>
      <Section title={adminMessages.details}>
        <div className="grid gap-4 wide:grid-cols-2">
          <Field
            labelAbove
            required
            label={adminMessages.name}
            name="name"
            defaultValue={product?.name}
            error={errors.name}
            className="wide:col-span-2"
          />
          <TextareaField
            required
            label={adminMessages.description}
            name="description"
            rows={3}
            defaultValue={product?.description}
            error={errors.description}
            className="wide:col-span-2"
          />
          <SelectField
            labelAbove
            label={adminMessages.category}
            name="categoryId"
            value={categoryId}
            onChange={({ target }) => setCategoryId(Number(target.value))}
            error={errors.categoryId}
            className="select-six-rows"
          >
            <CategoryOptions categories={categories} />
          </SelectField>
          <SelectField
            labelAbove
            label={adminMessages.gender}
            name="audience"
            defaultValue={product?.audience ?? ''}
            error={errors.audience}
          >
            <option value="">{adminMessages.none}</option>
            <LabelOptions labels={audienceLabel} />
          </SelectField>
          {/* 카테고리를 잘못 골랐다가 돌아와도 입력이 남도록 없애지 않고 숨긴다. */}
          <div hidden={!fields.kit}>
            <Field
              labelAbove
              required
              label={adminMessages.season}
              name="season"
              placeholder={adminMessages.seasonExample}
              defaultValue={product?.season ?? ''}
              error={errors.season}
            />
          </div>
          <div hidden={!fields.kit}>
            <SelectField
              labelAbove
              label={adminMessages.kitType}
              name="kitType"
              defaultValue={product?.kitType ?? undefined}
              error={errors.kitType}
            >
              <LabelOptions labels={kitTypeLabel} />
            </SelectField>
          </div>
        </div>
      </Section>
      <Section title={adminMessages.price}>
        <div className="grid gap-4 wide:grid-cols-2">
          <Field
            labelAbove
            required
            label={adminMessages.regularPrice}
            name="price"
            inputMode="decimal"
            defaultValue={toPounds(product?.price ?? null)}
            error={errors.price}
          />
          <Field
            labelAbove
            label={adminMessages.salePrice}
            name="salePrice"
            inputMode="decimal"
            defaultValue={toPounds(product?.salePrice ?? null)}
            onChange={({ target }) => setOnSalePrice(target.value.trim() !== '')}
            error={errors.salePrice}
          />
          <div hidden={!fields.customisation}>
            <Field
              labelAbove
              label={adminMessages.markingPrice}
              name="markingPrice"
              inputMode="decimal"
              defaultValue={toPounds(product?.markingPrice ?? null)}
              error={errors.markingPrice}
            />
          </div>
        </div>
        <div className="mt-4">
          <CheckOption
            name="clearance"
            label={adminMessages.clearance}
            description={adminMessages.clearanceNotice}
            disabled={!onSalePrice}
            checked={clearance && onSalePrice}
            onChange={({ target }) => setClearance(target.checked)}
          />
        </div>
      </Section>
      {!product && <SizeChoices error={errors.sizes} />}
      <ErrorMessage error={formErrorOf(save.error)} className="mb-3.5" />
      <button disabled={save.isPending || (!product && save.isSuccess)} className={buttonStyles.primary}>
        {product ? adminMessages.saveChanges : adminMessages.saveAsDraft}
      </button>
      {!product && <p className="mt-2.5 text-sm text-muted">{adminMessages.saveAsDraftNotice}</p>}
    </form>
  );
}

function CategoryOptions({ categories }: { categories: Category[] }) {
  return (Object.keys(categoryGroupLabel) as CategoryGroup[]).map((group) => {
    const inGroup = categories.filter((category) => category.group === group);
    return (
      inGroup.length > 0 && (
        <optgroup key={group} label={categoryGroupLabel[group]}>
          {inGroup.map((category) => (
            <option key={category.id} value={category.id}>
              {categoryLabel(category)}
            </option>
          ))}
        </optgroup>
      )
    );
  });
}

export function LabelOptions({ labels }: { labels: Record<string, string> }) {
  return Object.entries(labels).map(([value, label]) => (
    <option key={value} value={value}>
      {label}
    </option>
  ));
}

function SizeChoices({ error }: { error: string | undefined }) {
  const errorId = useId();
  return (
    <Section title={adminMessages.sizes}>
      <div
        role="group"
        aria-label={adminMessages.sizes}
        aria-describedby={error ? errorId : undefined}
        className="flex flex-wrap gap-x-5.5 gap-y-2.5"
      >
        {Object.entries(sizeLabel).map(([size, label]) => (
          <CheckOption key={size} name="sizes" value={size} label={label} />
        ))}
      </div>
      {error && (
        <p id={errorId} role="alert" className="mt-2.5 text-[13px] text-danger">
          {error}
        </p>
      )}
    </Section>
  );
}
