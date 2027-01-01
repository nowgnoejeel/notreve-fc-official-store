import type { components } from '@notrevefc/api-client';

import { textOf } from '@/lib/form';
import type { Audience, KitType, Size } from '@/lib/labels';

import { adminMessages } from './messages';

export type ProductType = components['schemas']['AdminCategoryResponse']['productType'];
export type ProductRequest = components['schemas']['ProductRequest'];

/** 금액의 칸 이름 */
type AmountField = 'price' | 'salePrice' | 'markingPrice';

/** 상품 유형에 따라 보여줄 칸. kit은 시즌과 유니폼 종류, customisation은 마킹 금액이다. */
export function fieldsFor(productType: ProductType): { kit: boolean; customisation: boolean } {
  return { kit: productType !== 'GENERAL', customisation: productType === 'KIT_SHIRT' };
}

/** 파운드로 적은 금액을 펜스로 바꾼다. 소수점 아래 두 자리까지의 숫자가 아니면 NaN */
export function toPence(text: string): number {
  const match = /^(\d+)(?:\.(\d{1,2}))?$/.exec(text);
  return match ? Number(match[1]) * 100 + Number((match[2] ?? '').padEnd(2, '0')) : NaN;
}

/** 입력 칸에 넣을 파운드. 금액이 없으면 빈 문자열 */
export function toPounds(pence: number | null): string {
  return pence === null ? '' : (pence / 100).toFixed(2);
}

/**
 * 비운 칸과 유형에 맞지 않아 숨긴 칸은 null로 보내고, 필수인지는 백엔드가 검사한다.
 * 잘못된 금액이 있으면 칸 이름별 오류를 돌려준다.
 */
export function toProductRequest(
  form: FormData,
  productType: ProductType,
): { body: ProductRequest } | { errors: Record<string, string> } {
  const { kit, customisation } = fieldsFor(productType);
  const errors: Record<string, string> = {};

  function amountOf(name: AmountField): number | null {
    const text = textOf(form, name).trim();
    if (text === '') {
      return null;
    }
    const pence = toPence(text);
    if (Number.isNaN(pence)) {
      errors[name] = adminMessages.invalidAmount;
    }
    return pence;
  }

  const price = amountOf('price');
  const salePrice = amountOf('salePrice');
  const markingPrice = customisation ? amountOf('markingPrice') : null;
  if (Object.keys(errors).length > 0) {
    return { errors };
  }
  const body = {
    name: textOf(form, 'name'),
    description: textOf(form, 'description'),
    categoryId: Number(textOf(form, 'categoryId')) || null,
    audience: (textOf(form, 'audience') || null) as Audience | null,
    price,
    salePrice,
    clearance: salePrice !== null && form.has('clearance'),
    season: kit ? textOf(form, 'season').trim() : null,
    kitType: kit ? (textOf(form, 'kitType') as KitType) : null,
    markingPrice,
    // 등록할 때만 고를 수 있다.
    sizes: form.has('sizes') ? (form.getAll('sizes') as Size[]) : null,
  };
  // API 문서의 타입에는 null이 없지만 백엔드는 비운 값으로 받는다.
  return { body: body as ProductRequest };
}
