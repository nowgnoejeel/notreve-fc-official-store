import { X } from 'lucide-react';
import { useId, useState, type FormEvent, type Ref } from 'react';

import { buttonStyles } from '@/components/button';
import { ErrorMessage } from '@/components/error-message';
import { Field, SelectField } from '@/components/field';
import { RadioButton } from '@/components/radio-button';
import type { CartItemAddRequest } from '@/features/cart/cart';
import { fieldErrorsOf } from '@/lib/form';
import { formatPrice } from '@/lib/format';

import { catalogMessages } from './messages';
import { Price } from './price';
import type { Product } from './products';
import { estimateAmount, type MarkingInput } from './purchase';
import { ShirtPreview } from './shirt-preview';
import { useAddProduct } from './use-add-product';

const EMPTY_MARKING = {
  player: { kind: 'player', playerId: null },
  custom: { kind: 'custom', name: '', number: '' },
  none: { kind: 'none' },
} as const satisfies Record<MarkingInput['kind'], MarkingInput>;

/** 백엔드가 받는 이름의 한도 */
const MAX_NAME_LENGTH = 12;

const MARKING_KINDS = Object.keys(EMPTY_MARKING) as MarkingInput['kind'][];

/** 이름과 번호, 배지를 고르는 창. ref의 showModal()로 연다. 닫아도 고른 값은 남는다. */
export function CustomiseDialog({
  ref,
  product,
  backImage,
  badgeImages,
  quantity,
  toRequest,
  onAdded,
}: {
  ref: Ref<HTMLDialogElement>;
  product: Product;
  backImage: string | null;
  badgeImages: Record<number, string>;
  quantity: number;
  toRequest: (marking: MarkingInput, badgeId: number | null) => CartItemAddRequest;
  onAdded: () => void;
}) {
  const [marking, setMarking] = useState<MarkingInput>(product.marking ? EMPTY_MARKING.player : EMPTY_MARKING.none);
  const [badgeId, setBadgeId] = useState<number | null>(null);
  const add = useAddProduct();
  const titleId = useId();

  const errors = fieldErrorsOf(add.error);
  const shownOnField = errors.marking || errors['marking.name'] || errors['marking.number'];
  const selection = { marking, badgeId, quantity };
  const badge = product.badges.find(({ id }) => id === badgeId);
  const printed = printedMarking(product, marking);

  function changeMarking(changed: MarkingInput) {
    setMarking(changed);
    // 다른 방법을 고르면 앞에서 고른 방법의 오류를 지운다.
    if (changed.kind !== marking.kind) {
      add.reset();
    }
  }

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const dialog = event.currentTarget.closest('dialog');
    add.mutate(toRequest(marking, badgeId), {
      onSuccess: () => {
        dialog?.close();
        onAdded();
      },
    });
  }

  return (
    <dialog
      ref={ref}
      aria-labelledby={titleId}
      onMouseDown={(event) => event.target === event.currentTarget && event.currentTarget.close()}
      className="modal m-auto w-full max-w-[1280px] rounded-md bg-white p-0 max-wide:max-h-none max-wide:max-w-none max-wide:rounded-none wide:w-[calc(100%-32px)]"
    >
      <form
        noValidate
        onSubmit={submit}
        className="relative grid max-h-[calc(100dvh-64px)] gap-x-12 gap-y-4 overflow-y-auto overscroll-contain px-4 py-4.5 max-wide:h-dvh max-wide:max-h-none max-wide:content-start wide:grid-cols-2 wide:p-8"
      >
        <button
          type="button"
          aria-label={catalogMessages.close}
          onClick={(event) => event.currentTarget.closest('dialog')?.close()}
          className="absolute right-2.5 top-2.5 grid size-11 place-items-center transition-colors hover:bg-surface"
        >
          <X size={22} aria-hidden="true" />
        </button>
        <h2 id={titleId} className="text-[17px] font-semibold wide:col-span-2">
          {catalogMessages.customise}
        </h2>
        <ShirtPreview
          image={backImage ?? product.images[0]}
          kitType={backImage === null ? null : product.kitType}
          marking={printed}
          badge={badge && { name: badge.name, image: badgeImages[badge.id] }}
        />
        <div>
          {product.marking && (
            <fieldset className="mb-6.5">
              <legend className="mb-2.5 font-medium">
                {catalogMessages.nameAndNumber} (+{formatPrice(product.marking.price)})
              </legend>
              <div className="mb-2.5 grid grid-cols-3 gap-2">
                {MARKING_KINDS.map((kind) => (
                  <RadioButton
                    key={kind}
                    name="markingKind"
                    checked={kind === marking.kind}
                    onChange={() => changeMarking(EMPTY_MARKING[kind])}
                  >
                    {catalogMessages.markingKind[kind]}
                  </RadioButton>
                ))}
              </div>
              {marking.kind === 'player' && (
                <SelectField
                  label={catalogMessages.selectPlayer}
                  value={marking.playerId ?? ''}
                  className="select-six-rows"
                  error={errors.marking}
                  onChange={({ target }) =>
                    changeMarking({ kind: 'player', playerId: target.value === '' ? null : Number(target.value) })
                  }
                >
                  <option value="" hidden>
                    {catalogMessages.choosePlayer}
                  </option>
                  {product.marking.players.map(({ id, name, number }) => (
                    <option key={id} value={id}>
                      {name} - {number}
                    </option>
                  ))}
                </SelectField>
              )}
              {marking.kind === 'custom' && (
                <div className="grid grid-cols-[minmax(0,1fr)_110px] gap-2.5">
                  <div>
                    <Field
                      label={catalogMessages.markingName}
                      value={marking.name}
                      autoComplete="off"
                      maxLength={MAX_NAME_LENGTH}
                      error={errors['marking.name'] ?? errors.marking}
                      onChange={({ target }) => changeMarking({ ...marking, name: target.value })}
                      style={{ textTransform: 'uppercase' }}
                    />
                    <p className="mt-1 text-xs text-muted">{catalogMessages.nameHint}</p>
                  </div>
                  <div>
                    <Field
                      label={catalogMessages.markingNumber}
                      value={marking.number}
                      autoComplete="off"
                      inputMode="numeric"
                      error={errors['marking.number']}
                      onChange={({ target }) =>
                        changeMarking({ ...marking, number: target.value.replace(/\D/g, '').slice(0, 3) })
                      }
                    />
                    <p className="mt-1 text-xs text-muted">{catalogMessages.numberHint}</p>
                  </div>
                </div>
              )}
            </fieldset>
          )}
          {product.badges.length > 0 && (
            <fieldset>
              <legend className="mb-2.5 font-medium">
                {catalogMessages.sleeveBadge}
                {badge && ` (+${formatPrice(badge.price)})`}
              </legend>
              <div className="grid gap-2">
                <RadioButton name="badge" checked={badgeId === null} onChange={() => setBadgeId(null)}>
                  {catalogMessages.noBadge}
                </RadioButton>
                {product.badges.map(({ id, name }) => (
                  <RadioButton key={id} name="badge" checked={id === badgeId} onChange={() => setBadgeId(id)}>
                    {name}
                  </RadioButton>
                ))}
              </div>
            </fieldset>
          )}
          <div className="mb-3.5 mt-5.5 flex gap-2 border-t border-line pt-3.5 text-[17px] font-semibold">
            <span>{catalogMessages.totalPrice}</span>
            <Price
              price={estimateAmount({ ...product, salePrice: null }, selection)}
              salePrice={product.salePrice === null ? null : estimateAmount(product, selection)}
            />
          </div>
          {(printed || badge) && (
            <p className="mb-3.5 bg-surface px-3.5 py-2.5 text-[13px]">{catalogMessages.notCancellable}</p>
          )}
          {!shownOnField && <ErrorMessage error={add.error} className="mb-3.5" />}
          <button disabled={add.isPending} className={`${buttonStyles.primary} w-full`}>
            {catalogMessages.addToCart}
          </button>
          <button
            type="button"
            onClick={(event) => event.currentTarget.closest('dialog')?.close()}
            className={`${buttonStyles.secondary} mt-2.5 w-full`}
          >
            {catalogMessages.cancel}
          </button>
        </div>
      </form>
    </dialog>
  );
}

/** 유니폼에 새길 이름과 번호. 아직 정하지 않았으면 null */
function printedMarking(product: Product, marking: MarkingInput): { name: string; number: string } | null {
  if (marking.kind === 'player') {
    const player = product.marking?.players.find(({ id }) => id === marking.playerId);
    return player ? { name: player.name, number: String(player.number) } : null;
  }
  if (marking.kind === 'custom' && (marking.name || marking.number)) {
    return { name: marking.name.toUpperCase(), number: marking.number };
  }
  return null;
}
