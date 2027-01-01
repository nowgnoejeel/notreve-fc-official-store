import { expect, test, type Locator, type Page } from '@playwright/test';

import { loginAsAdmin, placeOrder } from '../support';

const PATH = '/admin/payment-reviews';

/** 환불이 실패로 끝나려면 2시간 넘게 걸려 응답을 흉내 낸다. */
const FAILED_REFUND = {
  id: 2,
  type: 'REFUND_FAILED',
  orderId: 999_999_998,
  amount: 5995,
  approvedAmount: 5995,
  refundStatus: 'FAILED',
  createdAt: '2027-01-01T09:00:00Z',
  resolvedAt: null,
  resolvedBy: null,
  note: null,
};
const UNKNOWN_RESULT = {
  ...FAILED_REFUND,
  id: 1,
  type: 'RESULT_UNKNOWN',
  orderId: 999_999_999,
  approvedAmount: null,
  refundStatus: null,
};

async function mockReviews(page: Page, reviews: () => object[]): Promise<void> {
  await page.route('**/api/admin/payment-reviews?*', (route) => {
    const items = reviews();
    return route.fulfill({ json: { items, page: 0, pageSize: 24, totalCount: items.length } });
  });
}

function reviewOf(page: Page, type: string): Locator {
  return page.getByRole('main').getByRole('listitem').filter({ has: page.getByRole('heading', { name: type }) });
}

test('금액이_다른_결제를_확인하고_닫는다', async ({ page: customer, browser }) => {
  test.setTimeout(60_000);
  const orderNumber = await placeOrder(
    customer,
    { product: '2026-27 Home Replica Shirt', size: 'L' },
    'Amount mismatch',
  );
  const admin = await (await browser.newContext()).newPage();
  await loginAsAdmin(admin);
  await admin.getByRole('navigation', { name: 'Admin' }).getByRole('link', { name: 'Payment Reviews' }).click();
  await expect(admin).toHaveURL(PATH);

  // 최신순이고, 관리자 테스트 가운데 금액이 다른 결제는 여기서만 만든다.
  const newest = reviewOf(admin, 'Amount mismatch').first();
  await expect(newest).toContainText('Requested £44.95');
  await expect(newest).toContainText('Approved £45.95');
  const orderHref = (await newest.getByRole('link', { name: 'View Order' }).getAttribute('href'))!;
  await newest.getByRole('link', { name: 'View Order' }).click();
  await expect(admin).toHaveURL(orderHref);
  const orders = admin.getByRole('table', { name: 'Orders' }).locator('tbody tr');
  await expect(orders).toHaveCount(1);
  await expect(orders).toContainText(orderNumber);

  await admin.goBack();
  const review = admin.getByRole('listitem').filter({ has: admin.locator(`a[href="${orderHref}"]`) });
  await review.getByRole('button', { name: 'Close Review' }).click();
  const dialog = admin.getByRole('dialog', { name: 'Close Review' });
  await dialog.getByRole('button', { name: 'Close Review' }).click();
  await expect(dialog.getByLabel('Note')).toHaveAccessibleDescription('Please enter a note.');

  await dialog.getByLabel('Note').fill('Checked with the payment provider');
  await dialog.getByRole('button', { name: 'Close Review' }).click();
  await expect(dialog).toHaveCount(0);
  await expect(admin.getByRole('status').filter({ hasText: 'Review closed.' })).toBeVisible();
  await expect(review).toHaveCount(0);

  await admin.getByLabel('Show').selectOption('Closed');
  await expect(admin).toHaveURL(`${PATH}?resolved=true`);
  await expect(review).toContainText('Checked with the payment provider');
  await expect(review.getByRole('button')).toHaveCount(0);
});

test('실패한_환불만_다시_시도한다', async ({ page }) => {
  let refundStatus = 'FAILED';
  await mockReviews(page, () => [{ ...FAILED_REFUND, refundStatus }, UNKNOWN_RESULT]);
  await page.route('**/api/admin/payment-reviews/2/retry-refund', (route) => {
    refundStatus = 'PENDING';
    return route.fulfill({ status: 204 });
  });
  await loginAsAdmin(page);
  await page.goto(PATH);

  await expect(reviewOf(page, 'Result unknown')).toContainText('Not approved');
  await expect(reviewOf(page, 'Result unknown').getByRole('button', { name: 'Retry Refund' })).toHaveCount(0);
  const failed = reviewOf(page, 'Refund failed');
  await failed.getByRole('button', { name: 'Retry Refund' }).click();
  await expect(page.getByRole('status').filter({ hasText: 'The refund will be retried shortly.' })).toBeVisible();
  // 다시 불러온 상태가 실패가 아니면 버튼도 사라진다.
  await expect(failed).toContainText('Refund in progress');
  await expect(failed.getByRole('button', { name: 'Retry Refund' })).toHaveCount(0);
});

test('닫은_항목에서도_실패한_환불을_다시_시도한다', async ({ page }) => {
  let refundStatus = 'FAILED';
  const closed = { ...FAILED_REFUND, resolvedAt: '2027-01-01T10:00:00Z', resolvedBy: 1, note: 'Closed by mistake' };
  await mockReviews(page, () => [{ ...closed, refundStatus }]);
  await page.route('**/api/admin/payment-reviews/2/retry-refund', (route) => {
    refundStatus = 'PENDING';
    return route.fulfill({ status: 204 });
  });
  await loginAsAdmin(page);
  await page.goto(`${PATH}?resolved=true`);

  const review = reviewOf(page, 'Refund failed');
  await expect(review).toContainText('Closed by mistake');
  await expect(review.getByRole('button', { name: 'Close Review' })).toHaveCount(0);
  await review.getByRole('button', { name: 'Retry Refund' }).click();
  await expect(page.getByRole('status').filter({ hasText: 'The refund will be retried shortly.' })).toBeVisible();
  await expect(review.getByRole('button')).toHaveCount(0);
});

test('아래쪽에서_처리해도_결과가_보인다', async ({ page }) => {
  await page.setViewportSize({ width: 1200, height: 500 });
  const reviews = Array.from({ length: 12 }, (_, index) => ({ ...FAILED_REFUND, id: index + 1 }));
  await mockReviews(page, () => reviews);
  let refused = true;
  await page.route('**/api/admin/payment-reviews/*/retry-refund', (route) =>
    refused
      ? route.fulfill({
          status: 409,
          json: { code: 'REFUND_NOT_RETRYABLE', detail: 'Only failed refunds can be retried.' },
        })
      : route.fulfill({ status: 204 }),
  );
  await loginAsAdmin(page);
  await page.goto(PATH);
  const retry = reviewOf(page, 'Refund failed').last().getByRole('button', { name: 'Retry Refund' });

  await retry.click();
  const error = page.getByRole('main').getByRole('alert');
  await expect(error).toHaveText('Only failed refunds can be retried.');
  await expect(error).toBeInViewport();

  refused = false;
  await retry.click();
  await expect(page.getByText('The refund will be retried shortly.')).toBeInViewport();
  await expect(error).toHaveCount(0);
});

test('결제_확인이_모바일에서_가로로_넘치지_않는다', async ({ page }) => {
  await page.setViewportSize({ width: 375, height: 800 });
  await mockReviews(page, () => [FAILED_REFUND, UNKNOWN_RESULT]);
  await loginAsAdmin(page);
  await page.goto(PATH);
  const review = reviewOf(page, 'Refund failed');
  await expect(review).toBeVisible();
  const overflow = () => page.evaluate(() => document.documentElement.scrollWidth - innerWidth);
  expect(await overflow()).toBeLessThanOrEqual(0);

  await review.getByRole('button', { name: 'Close Review' }).click();
  const dialog = page.getByRole('dialog', { name: 'Close Review' });
  await expect(dialog).toBeVisible();
  expect(await overflow()).toBeLessThanOrEqual(0);
  expect(await dialog.evaluate((element) => element.scrollWidth - element.clientWidth)).toBeLessThanOrEqual(0);
});
