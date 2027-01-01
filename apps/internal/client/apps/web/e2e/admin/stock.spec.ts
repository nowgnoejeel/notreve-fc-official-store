import { expect, test, type Locator, type Page } from '@playwright/test';

import { loginAsAdmin } from '../support';

/** 예시 데이터에서 모든 사이즈가 품절이다. */
const SOLD_OUT = '1986 Retro Home Shirt';

// 같은 재고를 바꾸므로 파일 안에서는 나눠 실행하지 않는다.
test.describe.configure({ mode: 'default' });

test.beforeEach(({ page }) => loginAsAdmin(page));

function rowsOf(page: Page): Locator {
  return page.getByRole('table', { name: 'Stock', exact: true }).locator('tbody tr');
}

function rowOf(page: Page, size: string): Locator {
  return rowsOf(page).filter({ has: page.getByRole('cell', { name: size, exact: true }) });
}

/** 판매 가능 수량의 칸 */
function availableOf(row: Locator): Locator {
  return row.getByTestId('available');
}

async function searchProduct(page: Page, name: string): Promise<void> {
  await page.getByRole('searchbox', { name: 'Product name' }).fill(name);
  await page.getByRole('searchbox', { name: 'Product name' }).press('Enter');
  await expect(page).toHaveURL(new RegExp(`q=${name.replaceAll(' ', '\\+')}`));
}

async function changeStock(
  page: Page,
  size: string,
  action: 'Receive' | 'Adjust',
  quantity: number,
  reason: string,
): Promise<void> {
  await rowOf(page, size).getByRole('button', { name: action }).click();
  const dialog = page.getByRole('dialog', { name: `${action} Stock` });
  await dialog.getByRole('spinbutton').fill(String(quantity));
  await dialog.getByLabel('Reason').fill(reason);
  await dialog.getByRole('button', { name: `${action} Stock` }).click();
  await expect(dialog).toHaveCount(0);
}

test('적은_순으로_보고_입고한다', async ({ page }) => {
  await page.getByRole('navigation', { name: 'Admin' }).getByRole('link', { name: 'Stock' }).click();
  await expect(page).toHaveURL('/admin/stock');
  await expect(availableOf(rowsOf(page).first())).toHaveText(/^0\s*Sold out$/);
  const quantities = (await availableOf(rowsOf(page)).allInnerTexts()).map((text) => parseInt(text, 10));
  expect(quantities.length).toBeGreaterThan(1);
  expect(quantities).toEqual(quantities.toSorted((a, b) => a - b));

  await searchProduct(page, SOLD_OUT);
  await expect(availableOf(rowOf(page, 'S'))).toHaveText(/^0\s*Sold out$/);
  await changeStock(page, 'S', 'Receive', 3, 'Delivery received');
  try {
    await expect(availableOf(rowOf(page, 'S'))).toHaveText(/^3\s*Low$/);
    await expect(page.getByRole('status').filter({ hasText: `${SOLD_OUT}, S` })).toContainText('3 available');
    // 늘어난 만큼 아래로 내려간다.
    await expect(rowsOf(page).last()).toContainText('3');
  } finally {
    await changeStock(page, 'S', 'Adjust', -3, 'E2E clean-up');
  }
  await expect(availableOf(rowOf(page, 'S'))).toHaveText(/^0\s*Sold out$/);
});

test('잘못된_조정을_알려준다', async ({ page }) => {
  await page.goto('/admin/stock');
  await searchProduct(page, SOLD_OUT);
  await rowOf(page, 'M').getByRole('button', { name: 'Adjust' }).click();
  const dialog = page.getByRole('dialog', { name: 'Adjust Stock' });
  const quantity = dialog.getByRole('spinbutton');
  const submit = dialog.getByRole('button', { name: 'Adjust Stock' });
  await expect(dialog).toContainText(`${SOLD_OUT}, M`);

  await quantity.fill('0');
  await submit.click();
  await expect(quantity).toHaveAccessibleDescription('Adjustment cannot be zero.');
  await expect(dialog.getByLabel('Reason')).toHaveAccessibleDescription('Please enter a reason.');

  // 소수는 잘라서 저장하지 않고 그 칸에 알린다.
  await quantity.fill('1.5');
  await dialog.getByLabel('Reason').fill('Damaged');
  await submit.click();
  await expect(quantity).toHaveAccessibleDescription('Please enter a quantity.');

  await quantity.fill('-1');
  await submit.click();
  await expect(dialog.getByRole('alert')).toHaveText(
    'Stock cannot be reduced by more than the available quantity.',
  );
  await expect(quantity).toHaveValue('-1');
  await expect(dialog.getByLabel('Reason')).toHaveValue('Damaged');

  await dialog.getByRole('button', { name: 'Back' }).click();
  await expect(dialog).toHaveCount(0);
  await expect(rowOf(page, 'M').getByRole('button', { name: 'Adjust' })).toBeFocused();
});

test('재고의_이력을_본다', async ({ page }) => {
  await page.goto('/admin/stock');
  await searchProduct(page, SOLD_OUT);
  await changeStock(page, 'L', 'Receive', 3, 'Delivery for history');
  try {
    await rowOf(page, 'L').getByRole('button', { name: 'History' }).click();
    const dialog = page.getByRole('dialog', { name: 'Stock History' });
    await expect(dialog).toContainText(`${SOLD_OUT}, L`);
    const cells = dialog.locator('tbody tr').first().getByRole('cell');
    await expect(cells.nth(1)).toHaveText('Received');
    await expect(cells.nth(2)).toHaveText('Delivery for history');
    await expect(cells.nth(3)).toHaveText('+3');
    await expect(cells.nth(4)).toHaveText('3');
    await expect(cells.nth(5)).toHaveText('0');
    await dialog.getByRole('button', { name: 'Close' }).click();
    await expect(dialog).toHaveCount(0);
  } finally {
    await page.reload();
    await changeStock(page, 'L', 'Adjust', -3, 'E2E clean-up');
  }
});

test('상태로_거른다', async ({ page }) => {
  await page.goto('/admin/stock');
  await expect(page.getByLabel('Product status')).toHaveValue('');
  await searchProduct(page, 'Club Mug');
  await expect(page.getByText('No stock found.')).toBeVisible();

  // 준비 중인 상품은 지울 수 없어 테스트를 실행할 때마다 늘어나므로 이름으로도 찾는다.
  await page.getByLabel('Product status').selectOption('Draft');
  await expect(page).toHaveURL('/admin/stock?status=DRAFT&q=Club+Mug');
  await expect(rowsOf(page).filter({ hasText: 'Club Mug' })).toHaveCount(1);
  await page.reload();
  await expect(page.getByLabel('Product status')).toHaveValue('DRAFT');
  await expect(rowsOf(page).filter({ hasText: 'Club Mug' })).toHaveCount(1);

  await page.goto('/admin/stock?status=ALL&q=Club+Mug');
  await expect(rowsOf(page)).toContainText('Draft');
});

test('재고_화면이_모바일에서_가로로_넘치지_않는다', async ({ page }) => {
  await page.setViewportSize({ width: 375, height: 800 });
  const overflow = () => page.evaluate(() => document.documentElement.scrollWidth - innerWidth);
  // 이력이 있는 상품이어야 이력 창에 표가 나온다.
  await page.goto('/admin/stock?q=2026-27+Home+Replica+Shirt');
  await expect(rowsOf(page).first()).toBeVisible();
  expect(await overflow()).toBeLessThanOrEqual(0);

  for (const [button, title] of [
    ['Receive', 'Receive Stock'],
    ['History', 'Stock History'],
  ]) {
    await rowsOf(page).first().getByRole('button', { name: button }).click();
    const dialog = page.getByRole('dialog', { name: title });
    await expect(dialog).toBeVisible();
    if (button === 'History') {
      await expect(dialog.getByRole('table')).toBeVisible();
    }
    expect(await overflow()).toBeLessThanOrEqual(0);
    expect(await dialog.evaluate((element) => element.scrollWidth - element.clientWidth)).toBeLessThanOrEqual(0);
    await page.keyboard.press('Escape');
    await expect(dialog).toHaveCount(0);
  }
});
