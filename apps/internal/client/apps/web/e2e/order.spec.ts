import { expect, test, type Locator, type Page } from '@playwright/test';

import { addAddress, addToCart, fillAddress, signUpAndLogin } from './support';

const HOME_SHIRT = '2026-27 Home Replica Shirt';
const AGREEMENT = 'I understand that customised items cannot be cancelled after payment.';
const ORDER_URL = /\/orders\/[^/]+$/;

/** 결제 결과를 다시 조회해 확정할 때까지 걸리는 시간 */
const CONFIRMATION = { timeout: 40_000 };

/** 마킹 없는 상품을 담고 주문 화면으로 간다. */
async function openCheckout(page: Page, countryCode = 'GB'): Promise<void> {
  await signUpAndLogin(page);
  await addAddress(page, countryCode);
  await addToCart(page, { product: HOME_SHIRT, size: 'L' });
  await page.goto('/checkout');
  await expect(payButton(page)).toBeEnabled();
}

function payButton(page: Page) {
  return page.getByRole('button', { name: /^Pay £/ });
}

function status(page: Page) {
  return page.getByTestId('order-status');
}

/** 항목의 사진이 깨지지 않고 보이는지 확인한다. */
async function expectPhoto(item: Locator): Promise<void> {
  const photo = item.locator('img');
  await expect(photo).toBeVisible();
  await expect.poll(() => photo.evaluate((image: HTMLImageElement) => image.naturalWidth)).toBeGreaterThan(0);
}

test('마킹한_유니폼을_주문하고_결제한다', async ({ page }) => {
  await signUpAndLogin(page);
  await addAddress(page, 'GB');
  await addToCart(page, { product: HOME_SHIRT, size: 'M', marking: 'PICKFORD - 1' });
  await page.goto('/cart');
  await page.getByRole('link', { name: 'Checkout' }).click();
  await expect(page).toHaveURL('/checkout');

  await expect(page.getByRole('main').getByText('PICKFORD')).toBeVisible();
  await expect(page.getByTestId('total-amount')).toHaveText('£59.95');
  await expect(payButton(page)).toBeDisabled();
  await page.getByRole('checkbox', { name: AGREEMENT }).check();
  await page.getByRole('button', { name: 'Pay £59.95' }).click();

  await expect(page).toHaveURL(ORDER_URL);
  await expect(status(page)).toHaveText('Paid');
  await expect(page.getByRole('main').getByText('PICKFORD')).toBeVisible();
  await expect(page.getByRole('button', { name: 'Cancel Order' })).toHaveCount(0);
  await expectPhoto(page.getByRole('main').getByRole('listitem').filter({ hasText: HOME_SHIRT }));
  await expect(page.getByRole('link', { name: 'Cart, 0 items' })).toBeVisible();
  const orderNumber = page.url().split('/').at(-1)!;

  await page.goto('/account');
  await page.getByRole('link', { name: 'View Orders' }).click();
  await expect(page).toHaveURL('/orders');
  const row = page.getByRole('main').getByRole('listitem').filter({ hasText: orderNumber });
  await expect(row).toContainText(HOME_SHIRT);
  await expect(row).toContainText('Paid');
  await expect(row).toContainText('£59.95');
  await expectPhoto(row);
});

test('배송지에_따라_배송비가_바뀐다', async ({ page }) => {
  await signUpAndLogin(page);
  await addAddress(page, 'GB', 'British Fan');
  await addAddress(page, 'FR', 'French Fan');
  await addAddress(page, 'KR', 'Korean Fan');
  await addToCart(page, { product: HOME_SHIRT, size: 'L' });
  await page.goto('/checkout');

  const address = page.getByLabel('Delivery Address', { exact: true });
  const duty = page.getByText('Orders shipped outside the UK may be subject to customs charges');
  await expect(address.locator('option:checked')).toContainText('British Fan');
  for (const [recipient, fee, total, abroad] of [
    ['French Fan', '£10.00', '£50.00', true],
    ['Korean Fan', '£15.00', '£55.00', true],
    ['British Fan', '£4.95', '£44.95', false],
  ] as const) {
    const label = await address.locator('option', { hasText: recipient }).textContent();
    await address.selectOption({ label: label! });
    await expect(page.getByTestId('shipping-fee')).toHaveText(fee);
    await expect(page.getByRole('button', { name: `Pay ${total}` })).toBeEnabled();
    await expect(duty).toHaveCount(abroad ? 1 : 0);
  }
});

test('주문_화면에서_배송지를_추가한다', async ({ page }) => {
  await signUpAndLogin(page);
  await addToCart(page, { product: HOME_SHIRT, size: 'L' });
  await page.goto('/checkout');
  const address = page.getByLabel('Delivery Address', { exact: true });

  for (const recipient of ['First Fan', 'Second Fan']) {
    await page.getByRole('link', { name: 'Add New Address' }).click();
    await fillAddress(page, 'GB', recipient);
    await page.getByRole('button', { name: 'Save' }).click();
    await expect(page).toHaveURL(/\/checkout/);
    // 기본 배송지가 따로 있어도 방금 추가한 배송지를 고른다.
    await expect(address.locator('option:checked')).toContainText(recipient);
  }
  await expect(payButton(page)).toBeEnabled();
});

test('거절되면_장바구니가_남는다', async ({ page }) => {
  await openCheckout(page);
  await page.getByRole('radio', { name: 'Declined', exact: true }).check();
  await payButton(page).click();

  await expect(page).toHaveURL(ORDER_URL);
  await expect(status(page)).toHaveText('Payment Failed');
  await expect(payButton(page)).toHaveCount(0);
  await expect(page.getByRole('link', { name: 'Cart, 1 item' })).toBeVisible();
});

test('응답이_유실돼도_결제_완료가_된다', async ({ page }) => {
  test.setTimeout(90_000);
  await openCheckout(page);
  await page.getByRole('radio', { name: 'Approved, response lost' }).check();
  await payButton(page).click();

  await expect(status(page)).toHaveText('Confirming Payment', CONFIRMATION);
  await expect(payButton(page)).toHaveCount(0);
  await expect(status(page)).toHaveText('Paid', CONFIRMATION);
  await expect(page.getByRole('link', { name: 'Cart, 0 items' })).toBeVisible();
});

test('결제한_주문을_취소한다', async ({ page }) => {
  await openCheckout(page);
  await payButton(page).click();
  await expect(status(page)).toHaveText('Paid');

  const cancel = page.getByRole('main').getByRole('button', { name: 'Cancel Order' });
  await cancel.click();
  const dialog = page.getByRole('dialog', { name: 'Cancel this order?' });
  await dialog.getByRole('button', { name: 'Keep Order' }).click();
  await expect(dialog).toBeHidden();
  await expect(status(page)).toHaveText('Paid');

  await cancel.click();
  await dialog.getByRole('button', { name: 'Cancel Order' }).click();
  await expect(status(page)).toHaveText('Cancelled');
  await expect(
    page.getByText('Your payment will be refunded in full to your original payment method.'),
  ).toBeVisible();
  await expect(cancel).toHaveCount(0);
});

test('결제하는_동안_다른_탭에_다녀와도_주문_상세로_간다', async ({ page }) => {
  await openCheckout(page);
  await page.route('**/api/orders/*/payment', async (route) => {
    const response = await route.fetch();
    // 결제가 끝나 장바구니가 비었지만 응답은 아직 오지 않은 때에 돌아온다.
    const refreshed = page.waitForResponse('**/api/cart');
    await page.evaluate(() => document.dispatchEvent(new Event('visibilitychange', { bubbles: true })));
    await refreshed;
    await expect(page.getByRole('link', { name: 'Cart, 0 items' })).toBeVisible();
    await expect(page.getByRole('heading', { name: 'Your cart is empty.' })).toHaveCount(0);
    await route.fulfill({ response });
  });
  await payButton(page).click();

  await expect(page).toHaveURL(ORDER_URL);
  await expect(status(page)).toHaveText('Paid');
});

test('나중에_이어서_결제한다', async ({ page }) => {
  await openCheckout(page);
  await page.route('**/api/orders/*/payment', (route) => route.abort());
  await payButton(page).click();

  await expect(page).toHaveURL(ORDER_URL);
  await expect(status(page)).toHaveText('Awaiting Payment');
  await expect(page.getByTestId('remaining-time')).toHaveText(/^0\d:[0-5]\d$/);

  // 요청이 또 끊겨도 다시 결제할 수 있다.
  await payButton(page).click();
  await expect(page.getByRole('main').getByRole('alert')).toHaveText('Something went wrong. Please try again.');
  await expect(status(page)).toHaveText('Awaiting Payment');

  await page.unroute('**/api/orders/*/payment');
  await page.getByRole('radio', { name: 'Duplicate notification' }).check();
  await payButton(page).click();
  await expect(status(page)).toHaveText('Paid');
  await expect(page.getByRole('link', { name: 'Cart, 0 items' })).toBeVisible();
});

test('결제_응답을_받지_못하면_주문을_다시_조회한다', async ({ page }) => {
  await openCheckout(page);
  await page.route('**/api/orders/*/payment', (route) => route.abort());
  await payButton(page).click();
  await expect(status(page)).toHaveText('Awaiting Payment');

  await page.unroute('**/api/orders/*/payment');
  await page.route('**/api/orders/*/payment', async (route) => {
    await route.fetch();
    await route.abort();
  });
  await payButton(page).click();

  await expect(status(page)).toHaveText('Paid');
  await expect(page.getByRole('main').getByRole('alert')).toHaveCount(0);
});

test('결제하기_전에_취소한다', async ({ page }) => {
  await openCheckout(page);
  await page.route('**/api/orders/*/payment', (route) => route.abort());
  await payButton(page).click();
  await page.getByRole('main').getByRole('button', { name: 'Cancel Order' }).click();
  await page.getByRole('dialog').getByRole('button', { name: 'Cancel Order' }).click();

  await expect(status(page)).toHaveText('Cancelled');
  await expect(page.getByText('Your payment will be refunded in full')).toHaveCount(0);
  await expect(page.getByRole('link', { name: 'Cart, 1 item' })).toBeVisible();
});

test('결제_시간이_지나면_만료를_알려준다', async ({ page }) => {
  await openCheckout(page);
  await page.route('**/api/orders/*/payment', (route) => route.abort());
  let reads = 0;
  const expiresAt = new Date(Date.now() + 8000).toISOString();
  await page.route(/\/api\/orders\/[^/]+$/, async (route) => {
    const response = await route.fetch();
    // 시간이 지난 뒤 처음 조회할 때는 아직 만료 처리 전이다.
    const expired = Date.now() >= Date.parse(expiresAt) && ++reads > 1;
    const status = expired ? 'EXPIRED' : 'PENDING_PAYMENT';
    await route.fulfill({ response, json: { ...(await response.json()), status, expiresAt } });
  });
  await payButton(page).click();

  await expect(status(page)).toHaveText('Awaiting Payment');
  await expect(status(page)).toHaveText('Expired', { timeout: 20_000 });
  await expect(payButton(page)).toHaveCount(0);
  await expect(page.getByRole('button', { name: 'Cancel Order' })).toHaveCount(0);
});

test('금액이_바뀌면_다시_확인받는다', async ({ page }) => {
  await openCheckout(page);
  let orderRequests = 0;
  await page.route('**/api/orders', async (route) => {
    orderRequests++;
    await route.fulfill({
      status: 409,
      contentType: 'application/problem+json',
      json: {
        status: 409,
        code: 'ORDER_AMOUNT_CHANGED',
        detail: 'The order total has changed. Please check the new total.',
        totalAmount: 8495,
      },
    });
  });
  await page.route('**/api/checkout?*', async (route) => {
    const response = await route.fetch();
    await route.fulfill({ response, json: { ...(await response.json()), itemsAmount: 8000, totalAmount: 8495 } });
  });
  await page.getByRole('button', { name: 'Pay £44.95' }).click();

  await expect(page.getByRole('main').getByRole('alert')).toHaveText(
    'The order total has changed. Please check the new total.',
  );
  await expect(page.getByTestId('total-amount')).toHaveText('£84.95');
  await expect(page.getByRole('button', { name: 'Pay £84.95' })).toBeEnabled();
  await expect(page).toHaveURL('/checkout');
  expect(orderRequests).toBe(1);
});

test('주문_응답을_받지_못하면_다시_시도한다', async ({ page }) => {
  await signUpAndLogin(page);
  await addAddress(page, 'GB', 'British Fan');
  await addAddress(page, 'FR', 'French Fan');
  await addToCart(page, { product: HOME_SHIRT, size: 'L' });
  await page.goto('/checkout');

  // 서버는 처리했지만 응답만 받지 못한다.
  const created: string[] = [];
  let lost = true;
  await page.route('**/api/orders', async (route) => {
    const response = await route.fetch();
    created.push((await response.json()).orderNumber);
    await (lost ? route.abort() : route.fulfill({ response }));
  });
  await page.route('**/api/orders/*/payment', (route) => route.abort());

  await payButton(page).click();
  await expect(page.getByRole('main').getByRole('alert')).toHaveText('Something went wrong. Please try again.');
  await expect(page).toHaveURL('/checkout');
  await payButton(page).click();
  await expect.poll(() => created.length).toBe(2);
  expect(created[1]).toBe(created[0]);

  lost = false;
  await expect(payButton(page)).toBeEnabled();
  const address = page.getByLabel('Delivery Address', { exact: true });
  const label = await address.locator('option', { hasText: 'French Fan' }).textContent();
  await address.selectOption({ label: label! });
  await page.getByRole('button', { name: 'Pay £50.00' }).click();

  await expect(page).toHaveURL(ORDER_URL);
  expect(created).toHaveLength(3);
  expect(created[2]).not.toBe(created[0]);
  expect(page.url()).toContain(created[2]);
  await expect(page.getByRole('main')).toContainText('French Fan');
  await expect(page.getByTestId('total-amount')).toHaveText('£50.00');
});

test('재고가_모자란_항목을_알려준다', async ({ page }) => {
  await openCheckout(page);
  await page.route('**/api/checkout?*', async (route) => {
    const response = await route.fetch();
    const checkout = await response.json();
    checkout.items[0].status = 'OUT_OF_STOCK';
    await route.fulfill({ response, json: { ...checkout, orderable: false } });
  });
  await page.reload();

  await expect(page.getByText('Not enough stock.')).toBeVisible();
  await expect(payButton(page)).toBeDisabled();
});

test('주문하는_사이_품절되면_항목에_표시한다', async ({ page }) => {
  await openCheckout(page);
  const { items } = await (await page.request.get('/api/cart')).json();
  await page.route('**/api/orders', (route) =>
    route.fulfill({
      status: 409,
      contentType: 'application/problem+json',
      json: {
        status: 409,
        code: 'OUT_OF_STOCK',
        detail: 'Some items do not have enough stock.',
        cartItemIds: [items[0].id],
      },
    }),
  );
  await payButton(page).click();

  await expect(page.getByRole('main').getByRole('alert')).toHaveText('Some items do not have enough stock.');
  await expect(page.getByRole('main').getByRole('listitem')).toContainText('Not enough stock.');
});

test('다른_회원의_주문은_볼_수_없다', async ({ page, browser }) => {
  await openCheckout(page);
  await payButton(page).click();
  await expect(page).toHaveURL(ORDER_URL);
  const path = new URL(page.url()).pathname;

  const other = await browser.newPage();
  await signUpAndLogin(other);
  await other.goto(path);
  await expect(other.getByRole('main').getByRole('alert')).toHaveText('Order not found.');
  await other.close();
});

test('빈_장바구니로는_주문할_수_없다', async ({ page }) => {
  await signUpAndLogin(page);
  await page.goto('/checkout');
  await expect(page.getByRole('heading', { name: 'Your cart is empty.' })).toBeVisible();

  await page.goto('/orders');
  await expect(page.getByText('You have not placed any orders yet.')).toBeVisible();
});

test('주문_화면이_모바일에서_가로로_넘치지_않는다', async ({ page }) => {
  await page.setViewportSize({ width: 375, height: 800 });
  const expectNoOverflow = async () =>
    expect(await page.evaluate(() => document.documentElement.scrollWidth - innerWidth)).toBeLessThanOrEqual(0);
  await signUpAndLogin(page);
  await addAddress(page, 'KR', 'A Very Long Recipient Name');
  await addToCart(page, {
    product: HOME_SHIRT,
    size: 'M',
    marking: 'MAITLAND-NILES - 2',
    badge: 'RL Player And No Room For Racism',
  });
  await page.goto('/checkout');
  await page.getByRole('checkbox', { name: AGREEMENT }).check();
  await expectNoOverflow();
  // 긴 배송지가 여러 줄이 돼도 칸 밖으로 나가거나 라벨과 겹치지 않는다.
  const address = page.getByLabel('Delivery Address', { exact: true });
  expect(await address.evaluate((element) => element.scrollHeight - element.clientHeight)).toBeLessThanOrEqual(0);

  await payButton(page).click();
  await expect(status(page)).toHaveText('Paid');
  await expectNoOverflow();

  await page.goto('/orders');
  await expect(page.getByRole('main').getByRole('listitem').filter({ hasText: HOME_SHIRT })).toHaveCount(1);
  await expectNoOverflow();
});
