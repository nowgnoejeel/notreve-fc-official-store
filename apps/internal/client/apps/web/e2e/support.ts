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
