import { expect, test, type Browser, type Page } from '@playwright/test';

import { loginAsAdmin, placeOrder } from '../support';

const SHIRT = { product: '2026-27 Home Replica Shirt', size: 'L' };
const ACTIONS = ['Start Preparing', 'Start Customising', 'Mark as Dispatched', 'Mark as Delivered'];

/** 고객과 관리자가 동시에 로그인하도록 브라우저의 저장소를 나눈다. */
async function newAdminPage(browser: Browser): Promise<Page> {
  const page = await (await browser.newContext()).newPage();
  await loginAsAdmin(page);
  return page;
}

async function expectStatus(page: Page, status: string): Promise<void> {
  await expect(page.getByTestId('order-status')).toHaveText(status);
}

/** 지금 할 수 있는 다음 작업 하나만 보이는지 확인한다. */
async function expectOnlyAction(page: Page, action: string | null): Promise<void> {
  for (const name of ACTIONS) {
    await expect(page.getByRole('button', { name })).toHaveCount(name === action ? 1 : 0);
  }
}

async function doAction(page: Page, action: string): Promise<void> {
  await page.getByRole('button', { name: action }).click();
}

test('마킹한_주문을_배송_완료까지_처리한다', async ({ page: customer, browser }) => {
  test.setTimeout(60_000);
  const orderNumber = await placeOrder(customer, { ...SHIRT, marking: 'PICKFORD - 1' });
  const admin = await newAdminPage(browser);

  await admin.getByRole('navigation', { name: 'Admin' }).getByRole('link', { name: 'Orders' }).click();
  await admin.getByRole('searchbox', { name: 'Order number' }).fill(orderNumber);
  await admin.getByRole('searchbox', { name: 'Order number' }).press('Enter');
  await expect(admin).toHaveURL(`/admin/orders?q=${orderNumber}`);
  const rows = admin.getByRole('table', { name: 'Orders' }).locator('tbody tr');
  await expect(rows).toHaveCount(1);
  await expect(rows).toContainText(SHIRT.product);
  await expect(rows).toContainText('Test Fan');
  await expect(rows).toContainText('£59.95');
  await rows.getByRole('link', { name: orderNumber }).click();
  await expect(admin).toHaveURL(`/admin/orders/${orderNumber}`);

  await expectStatus(admin, 'Paid');
  await expect(admin.getByRole('main')).toContainText('PICKFORD');
  await expectOnlyAction(admin, 'Start Preparing');
  await doAction(admin, 'Start Preparing');
  await expectStatus(admin, 'Preparing');
  await expectOnlyAction(admin, 'Start Customising');
  await doAction(admin, 'Start Customising');
  await expectStatus(admin, 'Customising');
  await expectOnlyAction(admin, 'Mark as Dispatched');

  await doAction(admin, 'Mark as Dispatched');
  const dialog = admin.getByRole('dialog', { name: 'Mark as Dispatched' });
  await expect(dialog).toContainText('The tracking number cannot be changed later.');
  await dialog.getByLabel('Carrier').fill('Royal Mail');
  await dialog.getByLabel('Tracking number').fill('RM123456789GB');
  await dialog.getByRole('button', { name: 'Mark as Dispatched' }).click();
  await expectStatus(admin, 'Shipped');
  await expect(dialog).toHaveCount(0);
  await expect(admin.getByRole('main')).toContainText('RM123456789GB');
  await expectOnlyAction(admin, 'Mark as Delivered');
  await expect(admin.getByRole('button', { name: 'Cancel Order' })).toHaveCount(0);

  await doAction(admin, 'Mark as Delivered');
  await expectStatus(admin, 'Delivered');
  await expectOnlyAction(admin, null);

  await customer.reload();
  await expectStatus(customer, 'Delivered');
});

test('마킹하지_않은_주문은_바로_발송한다', async ({ page: customer, browser }) => {
  test.setTimeout(60_000);
  const orderNumber = await placeOrder(customer, SHIRT);
  const admin = await newAdminPage(browser);
  await admin.goto(`/admin/orders/${orderNumber}`);
  await doAction(admin, 'Start Preparing');
  await expectStatus(admin, 'Preparing');
  await expectOnlyAction(admin, 'Mark as Dispatched');

  await doAction(admin, 'Mark as Dispatched');
  const dialog = admin.getByRole('dialog', { name: 'Mark as Dispatched' });
  await dialog.getByLabel('Carrier').fill('Royal Mail');
  await dialog.getByRole('button', { name: 'Mark as Dispatched' }).click();
  await expect(dialog.getByLabel('Tracking number')).toHaveAccessibleDescription(
    'Tracking number must be up to 50 letters, numbers or hyphens.',
  );
  await expect(dialog.getByLabel('Carrier')).toHaveValue('Royal Mail');

  await dialog.getByLabel('Tracking number').fill('RM987654321GB');
  await dialog.getByRole('button', { name: 'Mark as Dispatched' }).click();
  await expectStatus(admin, 'Shipped');
});

test('주문을_취소하고_재고를_되돌린다', async ({ page: customer, browser }) => {
  test.setTimeout(60_000);
  const orderNumber = await placeOrder(customer, SHIRT);
  const admin = await newAdminPage(browser);
  await admin.goto(`/admin/orders/${orderNumber}`);

  await admin.getByRole('button', { name: 'Cancel Order' }).click();
  const dialog = admin.getByRole('dialog', { name: 'Cancel this order?' });
  await expect(dialog).toContainText('£44.95 will be refunded in full.');
  await dialog.getByLabel('Reason').fill('Damaged in the warehouse');
  await dialog.getByRole('button', { name: 'Cancel Order' }).click();
  await expect(dialog.getByRole('alert')).toHaveText('Please choose whether to return the items to stock.');
  await expect(dialog.getByLabel('Reason')).toHaveValue('Damaged in the warehouse');

  await dialog.getByRole('radio', { name: 'Return the items to stock', exact: true }).check();
  await dialog.getByRole('button', { name: 'Cancel Order' }).click();
  await expectStatus(admin, 'Cancelled');
  await expect(admin.getByRole('region', { name: 'History' })).toContainText('Damaged in the warehouse');
  await expectOnlyAction(admin, null);

  await customer.reload();
  await expectStatus(customer, 'Cancelled');
});

test('먼저_처리된_주문은_최신_상태를_보여준다', async ({ page: customer, browser }) => {
  test.setTimeout(60_000);
  const orderNumber = await placeOrder(customer, SHIRT);
  const first = await newAdminPage(browser);
  const second = await first.context().newPage();
  for (const page of [first, second]) {
    await page.goto(`/admin/orders/${orderNumber}`);
    await expectOnlyAction(page, 'Start Preparing');
  }
  await doAction(first, 'Start Preparing');
  await expectStatus(first, 'Preparing');

  await doAction(second, 'Start Preparing');
  const refused = 'This action is not available for the current order status.';
  await expect(second.getByRole('main').getByRole('alert')).toHaveText(refused);
  await expectStatus(second, 'Preparing');
  await expectOnlyAction(second, 'Mark as Dispatched');

  // 창을 연 동안 처리됐으면 창은 닫히고 오류는 남는다.
  await doAction(second, 'Mark as Dispatched');
  await expect(second.getByRole('main').getByRole('alert')).toHaveCount(0);
  for (const page of [second, first]) {
    if (page === first) {
      await doAction(first, 'Mark as Dispatched');
    }
    const dialog = page.getByRole('dialog', { name: 'Mark as Dispatched' });
    await dialog.getByLabel('Carrier').fill('Royal Mail');
    await dialog.getByLabel('Tracking number').fill('RM111111111GB');
  }
  await first.getByRole('dialog').getByRole('button', { name: 'Mark as Dispatched' }).click();
  await expectStatus(first, 'Shipped');
  await second.getByRole('dialog').getByRole('button', { name: 'Mark as Dispatched' }).click();
  await expectStatus(second, 'Shipped');
  await expect(second.getByRole('dialog')).toHaveCount(0);
  await expect(second.getByRole('main').getByRole('alert')).toHaveText(refused);
  await expectOnlyAction(second, 'Mark as Delivered');
});

test('주문_목록을_상태와_주문_ID로_거른다', async ({ page }) => {
  await loginAsAdmin(page);
  await page.goto('/admin/orders');
  await page.getByLabel('Status').selectOption('Expired');
  await expect(page).toHaveURL('/admin/orders?status=EXPIRED');
  await page.reload();
  await expect(page.getByLabel('Status')).toHaveValue('EXPIRED');

  await page.goto('/admin/orders?orderId=999999999');
  await expect(page.getByText('No orders found.')).toBeVisible();
  await page.getByRole('link', { name: 'Show all orders' }).click();
  await expect(page).toHaveURL('/admin/orders');
});

test('없는_페이지에서_첫_페이지로_간다', async ({ page: customer, browser }) => {
  const orderNumber = await placeOrder(customer, SHIRT);
  const admin = await newAdminPage(browser);
  await admin.goto('/admin/orders?page=999');
  await admin.getByRole('link', { name: 'Back to first page' }).click();
  await expect(admin).toHaveURL('/admin/orders');
  await expect(admin.getByRole('link', { name: orderNumber })).toBeVisible();
});

test('주문_화면이_모바일에서_가로로_넘치지_않는다', async ({ page: customer, browser }) => {
  const orderNumber = await placeOrder(customer, { ...SHIRT, marking: 'PICKFORD - 1' });
  const admin = await newAdminPage(browser);
  await admin.setViewportSize({ width: 375, height: 800 });
  const overflow = () => admin.evaluate(() => document.documentElement.scrollWidth - innerWidth);

  await admin.goto('/admin/orders');
  await expect(admin.getByRole('table', { name: 'Orders' })).toBeVisible();
  expect(await overflow()).toBeLessThanOrEqual(0);

  await admin.goto(`/admin/orders/${orderNumber}`);
  await admin.getByRole('button', { name: 'Cancel Order' }).click();
  const dialog = admin.getByRole('dialog', { name: 'Cancel this order?' });
  await expect(dialog).toBeVisible();
  expect(await overflow()).toBeLessThanOrEqual(0);
  expect(await dialog.evaluate((element) => element.scrollWidth - element.clientWidth)).toBeLessThanOrEqual(0);
});
