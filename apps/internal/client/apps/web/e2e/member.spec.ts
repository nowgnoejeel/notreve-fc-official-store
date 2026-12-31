import { randomUUID } from 'node:crypto';

import { expect, test } from '@playwright/test';

import { addAddress, fillAddress, fillNewPassword, login, PASSWORD, signUpAndLogin } from './support';

test('가입하고_로그인한다', async ({ page }) => {
  const { email, name } = await signUpAndLogin(page);
  await expect(page).toHaveURL('/');

  await page.getByRole('link', { name: `Hi, ${name}` }).click();
  await expect(page.getByRole('heading', { level: 1, name: `Welcome, ${name}` })).toBeVisible();
  await expect(page.getByRole('main').getByText(email)).toBeVisible();

  // 로그아웃하면 CSRF 쿠키도 사라진다. 새로고침 없이 다시 로그인할 수 있어야 한다.
  await page.getByRole('button', { name: 'Sign Out' }).click();
  await expect(page).toHaveURL('/login?next=%2Faccount');
  await login(page, email);
  await expect(page.getByRole('heading', { level: 1, name: `Welcome, ${name}` })).toBeVisible();
});

test('입력_오류를_칸_아래에_보여준다', async ({ page, browser }) => {
  await page.goto('/signup');
  await page.getByLabel('Name').fill('Test Fan');
  await page.getByLabel('Email').fill('short-password@notrevefc.local');
  await fillNewPassword(page, 'short');
  await page.getByRole('button', { name: 'Register' }).click();
  await expect(page.getByLabel('Password', { exact: true })).toHaveAccessibleDescription(
    'Password must be 8 to 64 letters, numbers or symbols, with no spaces.',
  );
  await expect(page.getByLabel('Email')).not.toHaveAttribute('aria-invalid', 'true');

  const other = await browser.newPage();
  const { email } = await signUpAndLogin(other);
  await other.close();
  await page.getByLabel('Email').fill(email);
  await fillNewPassword(page, PASSWORD);
  await page.getByRole('button', { name: 'Register' }).click();
  await expect(page.getByLabel('Email')).toHaveAccessibleDescription('This email address is already registered.');

  await page.goto('/login');
  await login(page, email, 'wrong-password');
  await expect(page.getByRole('main').getByRole('alert')).toHaveText('Incorrect email address or password.');
});

test('비밀번호_확인이_다르면_가입하지_않는다', async ({ page }) => {
  let signUpRequests = 0;
  page.on('request', (request) => {
    if (request.method() === 'POST' && request.url().endsWith('/api/members')) {
      signUpRequests++;
    }
  });
  await page.goto('/signup');
  await page.getByLabel('Name').fill('Test Fan');
  await page.getByLabel('Email').fill(`e2e-${randomUUID()}@notrevefc.local`);
  await fillNewPassword(page, PASSWORD, 'password2!');
  await page.getByRole('button', { name: 'Register' }).click();
  await expect(page.getByLabel('Confirm Password')).toHaveAccessibleDescription('Passwords do not match.');
  expect(signUpRequests).toBe(0);

  await page.getByLabel('Confirm Password').fill(PASSWORD);
  await page.getByRole('button', { name: 'Register' }).click();
  await expect(page.getByRole('link', { name: 'Hi, Test Fan' })).toBeVisible();
  expect(signUpRequests).toBe(1);
});

test('로그인하면_원래_화면으로_돌아온다', async ({ page, context }) => {
  const { email } = await signUpAndLogin(page);
  await context.clearCookies();

  await page.goto('/account/addresses');
  await expect(page).toHaveURL('/login?next=%2Faccount%2Faddresses');
  await login(page, email);
  await expect(page).toHaveURL('/account/addresses');

  await context.clearCookies();
  await page.goto('/products?q=scarf');
  await page.getByRole('link', { name: 'Sign In' }).click();
  await login(page, email);
  await expect(page).toHaveURL('/products?q=scarf');

  await context.clearCookies();
  await page.goto('/login?next=https://evil.example');
  await login(page, email);
  await expect(page).toHaveURL('/');
});

test('세션이_끝나면_로그인_화면으로_간다', async ({ page, context }) => {
  const { email } = await signUpAndLogin(page);
  await page.goto('/account/addresses/new');
  await fillAddress(page, 'GB', 'Test Fan');

  await context.clearCookies({ name: 'SESSION' });
  await page.getByRole('button', { name: 'Save' }).click();
  await expect(page).toHaveURL('/login?next=%2Faccount%2Faddresses%2Fnew');

  await login(page, email);
  await expect(page).toHaveURL('/account/addresses/new');
  await expect(page.getByRole('heading', { name: 'Add New Address' })).toBeVisible();
});

test('다른_회원으로_로그인하면_이전_회원의_배송지가_남지_않는다', async ({ page, browser }) => {
  const other = await browser.newPage();
  const { email } = await signUpAndLogin(other);
  await other.close();
  await signUpAndLogin(page);
  await addAddress(page, 'GB', 'Previous Member');

  await page.getByRole('button', { name: 'Sign Out' }).click();
  // 응답을 늦춰 저장해 둔 내용을 먼저 보여주는지 확인한다.
  await page.route('**/api/members/me/addresses', async (route) => {
    await new Promise((resolve) => setTimeout(resolve, 1000));
    await route.continue();
  });
  await login(page, email);
  await expect(page).toHaveURL('/account/addresses');
  await expect(page.getByRole('status')).toBeVisible();
  await expect(page.getByText('Previous Member')).toHaveCount(0);
  await expect(page.getByRole('link', { name: 'Add New Address' })).toBeVisible();
});

test('배송지를_관리한다', async ({ page }) => {
  await signUpAndLogin(page);
  await page.goto('/account/addresses/new');
  await page.getByRole('button', { name: 'Save' }).click();
  await expect(page.getByLabel('Recipient')).toHaveAccessibleDescription("Please enter the recipient's name.");

  await addAddress(page, 'GB', 'First Fan');
  await addAddress(page, 'KR', 'Second Fan');
  const first = page.getByRole('main').getByRole('listitem').filter({ hasText: /First Fan|Changed Fan/ });
  const second = page.getByRole('main').getByRole('listitem').filter({ hasText: 'Second Fan' });
  await expect(first).toContainText('United Kingdom');
  await expect(first).toContainText('Default Address');
  await expect(second).toContainText('South Korea');

  await first.getByRole('link', { name: 'Edit' }).click();
  await expect(page.getByLabel('Address Line 1')).toHaveValue('1 Example Street');
  await page.getByLabel('Recipient').fill('Changed Fan');
  await page.getByRole('button', { name: 'Save' }).click();
  await expect(first).toContainText('Changed Fan');

  await second.getByLabel('Set as default').click();
  await expect(second).toContainText('Default Address');
  await expect(first).not.toContainText('Default Address');

  await second.getByRole('button', { name: 'Delete' }).click();
  await expect(second).toHaveCount(0);
  await expect(first).toContainText('Default Address');
});

test('없는_배송지는_찾을_수_없다고_알린다', async ({ page }) => {
  await signUpAndLogin(page);
  await page.goto('/account/addresses/999999999');

  await expect(page.getByText('Address not found.')).toBeVisible();
});

test('회원_화면이_모바일에서_가로로_넘치지_않는다', async ({ page }) => {
  await page.setViewportSize({ width: 375, height: 800 });
  const expectNoOverflow = async () =>
    expect(await page.evaluate(() => document.documentElement.scrollWidth - innerWidth)).toBeLessThanOrEqual(0);

  for (const path of ['/login', '/signup']) {
    await page.goto(path);
    await expect(page.getByLabel('Password', { exact: true })).toBeVisible();
    await expectNoOverflow();
  }

  await signUpAndLogin(page);
  await expectNoOverflow();
  await addAddress(page, 'GB', 'L'.repeat(100));
  await expect(page.getByText('Default Address')).toBeVisible();
  await expectNoOverflow();
  for (const path of ['/account', '/account/addresses/new']) {
    await page.goto(path);
    await expect(page.getByRole('button', { name: 'Sign Out' })).toBeVisible();
    await expectNoOverflow();
  }
});
