import Link from 'next/link';
import { useState } from 'react';

import { buttonStyles } from '@/components/button';
import { SelectField } from '@/components/field';
import { MAX_QUERY_LENGTH } from '@/features/catalog/product-search';
import { fieldErrorsOf, textOf } from '@/lib/form';
import { sizeLabel, type Size } from '@/lib/labels';

import { adminHref } from './admin-search';
import { FormDialog } from './form-dialog';
import { AdminTable } from './list';
import { adminMessages } from './messages';
import { Section } from './page-parts';
import { useAddSize, type AdminProduct } from './products';

/** 사이즈는 더할 수만 있다. 수량은 재고 화면에서 바꾼다. */
export function ProductSizes({
  product,
  onNotice,
}: {
  product: AdminProduct;
  onNotice: (message: string | null) => void;
}) {
  const [adding, setAdding] = useState(false);
  const missing = (Object.keys(sizeLabel) as Size[]).filter((size) =>
    product.variants.every((variant) => variant.size !== size),
  );
  // 상품명은 검색어보다 길 수 있다.
  const stockHref = adminHref('/admin/stock', { status: 'ALL', q: product.name.slice(0, MAX_QUERY_LENGTH).trim() });

  return (
    <Section title={adminMessages.sizesAndStock}>
      <AdminTable
        label={adminMessages.sizesAndStock}
        columns={[
          { label: adminMessages.size },
          { label: adminMessages.available, align: 'right' },
          { label: adminMessages.stock, align: 'right' },
        ]}
      >
        {product.variants.map(({ id, size, available }) => (
          <tr key={id} className="border-b border-line *:py-2.5 *:pr-3">
            <td>{sizeLabel[size]}</td>
            <td className="text-right tabular-nums">{available}</td>
            <td className="text-right">
              <Link
                href={stockHref}
                aria-label={adminMessages.manageStock(sizeLabel[size])}
                className="text-link underline-offset-4 hover:underline"
              >
                {adminMessages.manage}
              </Link>
            </td>
          </tr>
        ))}
      </AdminTable>
      {missing.length > 0 && (
        <button
          type="button"
          onClick={() => {
            onNotice(null);
            setAdding(true);
          }}
          className={`${buttonStyles.small} mt-3.5`}
        >
          {adminMessages.addSize}
        </button>
      )}
      {adding && (
        <AddSizeDialog
          productId={product.id}
          sizes={missing}
          onAdded={(size) => {
            setAdding(false);
            onNotice(adminMessages.sizeAdded(sizeLabel[size]));
          }}
          onClose={() => setAdding(false)}
        />
      )}
    </Section>
  );
}

function AddSizeDialog({
  productId,
  sizes,
  onAdded,
  onClose,
}: {
  productId: number;
  sizes: Size[];
  onAdded: (size: Size) => void;
  onClose: () => void;
}) {
  const add = useAddSize(productId);

  function submit(form: FormData) {
    const size = textOf(form, 'size') as Size;
    add.mutate(size, { onSuccess: () => onAdded(size) });
  }

  return (
    <FormDialog
      title={adminMessages.addSize}
      submitLabel={adminMessages.addSize}
      closeLabel={adminMessages.back}
      onSubmit={submit}
      onClose={onClose}
      pending={add.isPending}
      error={add.error}
    >
      <SelectField labelAbove label={adminMessages.size} name="size" error={fieldErrorsOf(add.error).size}>
        {sizes.map((size) => (
          <option key={size} value={size}>
            {sizeLabel[size]}
          </option>
        ))}
      </SelectField>
    </FormDialog>
  );
}
