import { expect, test, type Page } from '@playwright/test';

import { loginAsAdmin, signUpAndLogin } from '../support';

const TASKS = [
  'Orders to prepare',
  'Orders being prepared',
  'Orders being customised',
  'Payments to review',
  'Sizes low on stock',
];

function task(page: Page, name: string) {
  return page.getByRole('main').getByRole('link', { name });
}

test('관리자로_로그인하면_할_일이_보인다', async ({ page }) => {
  await loginAsAdmin(page);

  await expect(page.getByRole('heading', { level: 1, name: 'Dashboard' })).toBeVisible();
  for (const name of TASKS) {
    await expect(task(page, name).locator('strong')).toHaveText(/^\d+$/);
  }
  const menu = page.getByRole('navigation', { name: 'Admin' }).getByRole('link');
  await expect(menu).toHaveText([
    'Dashboard',
    /^Orders/,
    'Products',
    'Stock',
    /^Payment Reviews/,
    'Categories',
    'Badges',
    'Players',
  ]);
  await expect(menu.first()).toHaveAttribute('aria-current', 'page');
  await expect(page.getByRole('searchbox', { name: 'Search products' })).toHaveCount(0);

  await task(page, 'Orders to prepare').click();
  await expect(page).toHaveURL('/admin/orders?status=PAID');
});

test('고객은_관리자_화면을_볼_수_없다', async ({ page }) => {
  await page.goto('/admin');
  await expect(page).toHaveURL('/login?next=%2Fadmin');

  await signUpAndLogin(page);
  await expect(page.getByRole('banner').getByRole('link', { name: 'Admin', exact: true })).toHaveCount(0);

  await page.goto('/admin');
  await expect(page.getByText('You do not have access to this page.')).toBeVisible();
  await expect(page.getByRole('navigation', { name: 'Admin' })).toHaveCount(0);
  await page.getByRole('link', { name: 'Back to Store' }).click();
  await expect(page).toHaveURL('/');
});

test('관리자는_스토어와_관리_화면을_오간다', async ({ page }) => {
  await loginAsAdmin(page);

  await page.getByRole('link', { name: 'View Store' }).click();
  await expect(page).toHaveURL('/');
  await page.getByRole('banner').getByRole('link', { name: 'Admin', exact: true }).click();
  await expect(page).toHaveURL('/admin');

  await page.getByRole('button', { name: 'Sign Out' }).click();
  await expect(page).toHaveURL('/login?next=%2Fadmin');
});

test('한_항목을_못_불러와도_나머지는_보인다', async ({ page }) => {
  await page.route('**/api/admin/payment-reviews?*', (route) => route.fulfill({ status: 500 }));
  await loginAsAdmin(page);

  // 서버 오류는 몇 번 다시 시도한 뒤에 알린다.
  await expect(task(page, 'Payments to review')).toContainText('Something went wrong. Please try again.', {
    timeout: 15_000,
  });
  for (const name of TASKS.filter((name) => name !== 'Payments to review')) {
    await expect(task(page, name).locator('strong')).toHaveText(/^\d+$/);
  }
});

test('관리자_화면이_모바일에서_가로로_넘치지_않는다', async ({ page }) => {
  await page.setViewportSize({ width: 375, height: 800 });
  await loginAsAdmin(page);
  await expect(task(page, 'Sizes low on stock').locator('strong')).toHaveText(/^\d+$/);
  const overflow = () => page.evaluate(() => document.documentElement.scrollWidth - innerWidth);
  expect(await overflow()).toBeLessThanOrEqual(0);

  // 관리자에게만 보이는 링크가 고객 머리글을 밀어내지 않는다.
  await page.goto('/');
  const admin = (await page.getByRole('banner').getByRole('link', { name: 'Admin', exact: true }).boundingBox())!;
  const logo = (await page.getByRole('link', { name: 'Notreve FC Official Store' }).boundingBox())!;
  expect(admin.x).toBeGreaterThanOrEqual(logo.x + logo.width);
  expect(await overflow()).toBeLessThanOrEqual(0);
});
