import { randomUUID } from 'node:crypto';

import { expect, type Page } from '@playwright/test';

export const PASSWORD = 'password1!';

/** 테스트끼리 배송지, 장바구니, 주문이 섞이지 않게 매번 새로 가입한다. 끝나면 홈에 있다. */
export async function signUpAndLogin(page: Page): Promise<{ email: string; name: string }> {
  const member = { email: `e2e-${randomUUID()}@notrevefc.local`, name: 'Test Fan' };
  await page.goto('/signup');
  await page.getByLabel('Name').fill(member.name);
  await page.getByLabel('Email').fill(member.email);
  await fillNewPassword(page, PASSWORD);
  await page.getByRole('button', { name: 'Register' }).click();
  await expect(page.getByRole('link', { name: `Hi, ${member.name}` })).toBeVisible();
  return member;
}

export async function fillNewPassword(page: Page, password: string, confirmation = password): Promise<void> {
  await page.getByLabel('Password', { exact: true }).fill(password);
  await page.getByLabel('Confirm Password').fill(confirmation);
}

/** 로그인 화면에서 로그인한다. */
export async function login(page: Page, email: string, password = PASSWORD): Promise<void> {
  await page.getByLabel('Email').fill(email);
  await page.getByLabel('Password').fill(password);
  await page.getByRole('button', { name: 'Sign In' }).click();
}

/** 예시 관리자로 로그인한다. 끝나면 관리자 첫 화면에 있다. */
export async function loginAsAdmin(page: Page): Promise<void> {
  await page.goto('/login');
  await login(page, 'admin@notrevefc.local');
  await expect(page).toHaveURL('/admin');
}

/** 배송지를 추가하고 배송지 목록에서 끝난다. */
export async function addAddress(page: Page, countryCode: string, recipient = 'Test Fan'): Promise<void> {
  await page.goto('/account/addresses/new');
  await fillAddress(page, countryCode, recipient);
  await page.getByRole('button', { name: 'Save' }).click();
  await expect(page).toHaveURL('/account/addresses');
}

export async function fillAddress(page: Page, countryCode: string, recipient: string): Promise<void> {
  await page.getByLabel('Country').selectOption(countryCode);
  await page.getByLabel('Recipient').fill(recipient);
  await page.getByLabel('Phone').fill('0151 000 0000');
  await page.getByLabel('Address Line 1').fill('1 Example Street');
  await page.getByLabel('Town or City').fill('Liverpool');
  await page.getByLabel('Postcode').fill('L1 1AA');
}

/** 상품 화면으로 간다. */
export async function openProduct(page: Page, product: string): Promise<void> {
  await page.goto(`/products?${new URLSearchParams({ q: product })}`);
  await page.getByRole('main').getByRole('link', { name: product }).first().click();
  await expect(page.getByRole('heading', { level: 1, name: product, exact: true })).toBeVisible();
}

export async function chooseSize(page: Page, size: string): Promise<void> {
  await page.getByRole('radio', { name: size, exact: true }).check();
}

/** 로그인한 회원의 장바구니에 담는다. 마킹은 `PICKFORD - 1`처럼 선수로 고른다. */
export async function addToCart(
  page: Page,
  { product, size, marking, badge }: { product: string; size: string; marking?: string; badge?: string },
): Promise<void> {
  await openProduct(page, product);
  await chooseSize(page, size);
  if (marking || badge) {
    await page.getByRole('button', { name: 'Customise' }).click();
    const dialog = page.getByRole('dialog', { name: 'Customise' });
    if (marking) {
      await dialog.getByLabel('Select Player').selectOption(marking);
    } else {
      await dialog.getByRole('radio', { name: 'None', exact: true }).check();
    }
    if (badge) {
      await dialog.getByRole('radio', { name: badge, exact: true }).check();
    }
    await dialog.getByRole('button', { name: 'Add to Cart' }).click();
    await expect(dialog).toBeHidden();
  } else {
    await page.getByRole('button', { name: 'Add to Cart' }).click();
  }
  await expect(page.getByRole('status')).toContainText('Added to your cart.');
}

/** 새로 가입한 고객으로 상품 하나를 주문하고 결제한다. 끝나면 주문 상세에 있다. */
export async function placeOrder(
  page: Page,
  item: Parameters<typeof addToCart>[1],
  card = 'Approved',
): Promise<string> {
  await signUpAndLogin(page);
  await addAddress(page, 'GB');
  await addToCart(page, item);
  await page.goto('/checkout');
  await page.getByRole('radio', { name: card, exact: true }).check();
  if (item.marking || item.badge) {
    await page.getByRole('checkbox', { name: 'I understand that customised items' }).check();
  }
  await page.getByRole('button', { name: /^Pay £/ }).click();
  await expect(page).toHaveURL(/\/orders\/[^/]+$/);
  return page.url().split('/').at(-1)!;
}
