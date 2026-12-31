'use client';

import Link from 'next/link';
import { useEffect, useRef, useState } from 'react';

import { buttonStyles } from '@/components/button';
import { ErrorMessage } from '@/components/error-message';
import { RadioButton } from '@/components/radio-button';
import { Select } from '@/components/select';
import { sizeLabel } from '@/lib/labels';

import { CustomiseDialog } from './customise-dialog';
import { catalogMessages } from './messages';
import type { Product } from './products';
import { MAX_QUANTITY, toCartItemRequest, type MarkingInput } from './purchase';
import { useAddProduct } from './use-add-product';

const NOTICE_MS = 6000;

/**
 * @param backImage 맞춤 제작 미리보기에 쓰는 유니폼 뒷면. 유니폼이 아니면 null
 * @param badgeImages 배지 ID별 로고
 */
export function PurchaseForm({
  product,
  backImage,
  badgeImages,
}: {
  product: Product;
  backImage: string | null;
  badgeImages: Record<number, string>;
}) {
  const { variants } = product;
  const [variantId, setVariantId] = useState(variants.length === 1 && !variants[0].soldOut ? variants[0].id : null);
  const [quantity, setQuantity] = useState(1);
  const [sizeMissing, setSizeMissing] = useState(false);
  // 이어서 담아도 알림이 다시 나오도록 담은 횟수를 센다.
  const [addedCount, setAddedCount] = useState(0);
  const dialog = useRef<HTMLDialogElement>(null);
  const add = useAddProduct();
  const soldOut = variants.every((variant) => variant.soldOut);
  const customisable = product.marking !== null || product.badges.length > 0;

  function withSize(action: (variantId: number) => void) {
    setSizeMissing(variantId === null);
    if (variantId !== null) {
      action(variantId);
    }
  }

  function addPlain() {
    withSize((id) =>
      add.mutate(toCartItemRequest({ variantId: id, quantity, marking: { kind: 'none' }, badgeId: null }), {
        onSuccess: () => setAddedCount((count) => count + 1),
      }),
    );
  }

  function customisedRequest(marking: MarkingInput, badgeId: number | null) {
    return toCartItemRequest({ variantId: variantId!, quantity, marking, badgeId });
  }

  return (
    <>
      <fieldset aria-describedby={sizeMissing ? 'size-error' : undefined} className="mt-6.5">
        <legend className="mb-2.5 font-medium">{catalogMessages.size}</legend>
        <div className="grid grid-cols-4 gap-3">
          {variants.map((variant) => (
            <RadioButton
              key={variant.id}
              name="size"
              value={variant.id}
              checked={variant.id === variantId}
              disabled={variant.soldOut}
              onChange={() => {
                setVariantId(variant.id);
                setSizeMissing(false);
              }}
            >
              {variant.soldOut ? <s>{sizeLabel[variant.size]}</s> : sizeLabel[variant.size]}
              {variant.soldOut && <span className="sr-only"> {catalogMessages.soldOut}</span>}
            </RadioButton>
          ))}
        </div>
        {sizeMissing && (
          <p id="size-error" role="alert" className="mt-2 text-sm text-danger">
            {catalogMessages.chooseSize}
          </p>
        )}
      </fieldset>
      {customisable && (
        <button
          type="button"
          disabled={soldOut}
          onClick={() => withSize(() => dialog.current?.showModal())}
          className={`${buttonStyles.secondary} mt-4 w-full`}
        >
          {catalogMessages.customise}
        </button>
      )}
      <div className="mt-3.5 grid grid-cols-[80px_minmax(0,1fr)] gap-4">
        <Select
          aria-label={catalogMessages.quantity}
          value={quantity}
          disabled={soldOut}
          onChange={(event) => setQuantity(Number(event.target.value))}
        >
          {Array.from({ length: MAX_QUANTITY }, (_, index) => (
            <option key={index} value={index + 1}>
              {index + 1}
            </option>
          ))}
        </Select>
        <button
          type="button"
          disabled={soldOut || add.isPending}
          onClick={addPlain}
          className={buttonStyles.primary}
        >
          {catalogMessages.addToCart}
        </button>
      </div>
      <ErrorMessage error={add.error} className="mt-2" />
      {customisable && (
        <CustomiseDialog
          ref={dialog}
          product={product}
          backImage={backImage}
          badgeImages={badgeImages}
          quantity={quantity}
          toRequest={customisedRequest}
          onAdded={() => setAddedCount((count) => count + 1)}
        />
      )}
      <div role="status">{addedCount > 0 && <AddedNotice key={addedCount} />}</div>
    </>
  );
}

function AddedNotice() {
  const [visible, setVisible] = useState(true);
  useEffect(() => {
    const timer = setTimeout(() => setVisible(false), NOTICE_MS);
    return () => clearTimeout(timer);
  }, []);
  return (
    visible && (
      <div className="notice fixed inset-x-4 bottom-4 z-10 flex items-center justify-between gap-6 bg-black px-5 py-4 text-sm text-white shadow-lg wide:bottom-auto wide:left-auto wide:right-6 wide:top-6">
        {catalogMessages.added}
        <Link href="/cart" className="font-semibold underline underline-offset-4 hover:no-underline">
          {catalogMessages.viewCart}
        </Link>
      </div>
    )
  );
}
