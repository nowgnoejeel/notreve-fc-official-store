import { randomUUID } from 'node:crypto';
import { readFileSync } from 'node:fs';
import { join } from 'node:path';

import { expect, test, type Locator, type Page } from '@playwright/test';

import { loginAsAdmin } from '../support';

const FRONT = join(__dirname, 'files', 'front.png');
const BACK = join(__dirname, 'files', 'back.png');

test.beforeEach(({ page }) => loginAsAdmin(page));

/** 새 상품의 필수 칸을 채운다. 사이즈는 S만 고른다. */
async function fillNewProduct(page: Page, category: string): Promise<string> {
  const name = `E2E Product ${randomUUID().slice(0, 8)}`;
  await page.goto('/admin/products/new');
  await page.getByLabel('Category', { exact: true }).selectOption(category);
  await page.getByLabel('Name', { exact: true }).fill(name);
  await page.getByLabel('Description').fill('Created by an E2E test.');
  await page.getByLabel('Regular price').fill('80');
  await page.getByRole('checkbox', { name: 'S', exact: true }).check();
  return name;
}

/** 저장하면 준비 중인 상품의 상세 화면에 있다. */
async function saveAsDraft(page: Page, name: string): Promise<string> {
  await page.getByRole('button', { name: 'Save as Draft' }).click();
  await expect(page).toHaveURL(/\/admin\/products\/\d+$/);
  await expect(page.getByRole('heading', { level: 1, name })).toBeVisible();
  await expect(page.getByTestId('product-status')).toHaveText('Draft');
  return page.url().split('/').at(-1)!;
}

async function createShirt(page: Page): Promise<{ id: string; name: string }> {
  const name = await fillNewProduct(page, 'Kits > Shirts');
  await page.getByLabel('Season').fill('2026-27');
  await page.getByLabel('Kit type').selectOption('Home');
  return { id: await saveAsDraft(page, name), name };
}

function imagesOf(page: Page): Locator {
  return page.getByRole('region', { name: 'Images' }).getByRole('img');
}

function notice(page: Page, message: string): Locator {
  return page.getByRole('status').filter({ hasText: message });
}

test('상품을_등록해_판매하고_중지한다', async ({ page }) => {
  await page.getByRole('navigation', { name: 'Admin' }).getByRole('link', { name: 'Products' }).click();
  await page.getByRole('link', { name: 'Add Product' }).click();
  await expect(page).toHaveURL('/admin/products/new');
  const { id, name } = await createShirt(page);

  const images = page.getByRole('region', { name: 'Images' });
  await page.getByRole('button', { name: 'Put on Sale' }).click();
  await expect(page.getByRole('alert').filter({ hasText: 'Products on sale must have at least one image.' })).toBeVisible();

  await images.getByLabel('Add Images').setInputFiles([FRONT, BACK]);
  await expect(imagesOf(page)).toHaveCount(2);
  const second = (await imagesOf(page).nth(1).getAttribute('src'))!;
  await expect(images.getByRole('button', { name: 'Move image 1 earlier' })).toBeDisabled();
  await images.getByRole('button', { name: 'Move image 2 earlier' }).click();
  await expect(imagesOf(page).first()).toHaveAttribute('src', second);

  await page.getByRole('link', { name: 'Manage stock, S' }).click();
  await expect(page).toHaveURL(`/admin/stock?${new URLSearchParams({ status: 'ALL', q: name })}`);
  await page.getByRole('button', { name: `Receive ${name}, S` }).click();
  const dialog = page.getByRole('dialog', { name: 'Receive Stock' });
  await dialog.getByLabel('Quantity received').fill('20');
  await dialog.getByLabel('Reason').fill('First delivery');
  await dialog.getByRole('button', { name: 'Receive Stock' }).click();
  await expect(dialog).toHaveCount(0);

  await page.getByRole('link', { name }).click();
  await expect(page.getByRole('row', { name: /^S 20/ })).toBeVisible();
  await page.getByRole('button', { name: 'Put on Sale' }).click();
  await expect(page.getByTestId('product-status')).toHaveText('On Sale');
  try {
    await page.goto(`/products/${id}`);
    await expect(page.getByRole('heading', { level: 1, name })).toBeVisible();
    await expect(page.getByTestId('selling-price').first()).toHaveText('£80.00');
  } finally {
    await page.goto(`/admin/products/${id}`);
    await page.getByRole('button', { name: 'Stop Selling' }).click();
    await expect(page.getByTestId('product-status')).toHaveText('Stopped');
  }
  expect((await page.goto(`/products/${id}`))!.status()).toBe(404);
});

test('카테고리에_따라_입력_칸이_바뀐다', async ({ page }) => {
  const season = page.getByLabel('Season');
  const kitType = page.getByLabel('Kit type');
  const markingPrice = page.getByLabel('Name and number price');
  const category = page.getByLabel('Category', { exact: true });

  const name = await fillNewProduct(page, 'Kits > Shirts');
  await season.fill('2026-27');
  await kitType.selectOption('Away');
  await markingPrice.fill('15');

  await category.selectOption('Kits > Socks');
  await expect(season).toBeVisible();
  await expect(kitType).toBeVisible();
  await expect(markingPrice).toBeHidden();

  await category.selectOption('Accessories > Headwear');
  await expect(season).toBeHidden();
  await expect(kitType).toBeHidden();
  await expect(markingPrice).toBeHidden();

  // 잘못 골랐다가 돌아와도 입력이 남아 있다.
  await category.selectOption('Kits > Shirts');
  await expect(markingPrice).toHaveValue('15');

  await category.selectOption('Accessories > Headwear');
  await saveAsDraft(page, name);
  await expect(category.locator('option:checked')).toHaveText('Accessories > Headwear');
  await expect(page.getByRole('region', { name: 'Badges' })).toHaveCount(0);
});

test('배지를_연결한_상품은_셔츠가_아닌_카테고리로_옮길_수_없다', async ({ page }) => {
  await createShirt(page);
  const badges = page.getByRole('region', { name: 'Badges' });
  const badge = badges.getByRole('checkbox', { name: 'Reimerp League Player' });
  await badge.check();
  await badges.getByRole('button', { name: 'Save Badges' }).click();
  await expect(notice(page, 'Badges saved.')).toBeVisible();

  const category = page.getByLabel('Category', { exact: true });
  await category.selectOption('Accessories > Headwear');
  await page.getByLabel('Description').fill('Now a hat.');
  await page.getByRole('button', { name: 'Save Changes' }).click();
  await expect(
    page.getByRole('alert').filter({
      hasText: 'Please unlink all badges before moving the product out of kit shirts.',
    }),
  ).toBeVisible();
  await expect(category.locator('option:checked')).toHaveText('Accessories > Headwear');
  await expect(page.getByLabel('Description')).toHaveValue('Now a hat.');

  await badge.uncheck();
  await badges.getByRole('button', { name: 'Save Badges' }).click();
  await expect(notice(page, 'Badges saved.')).toBeVisible();
  await expect(page.getByLabel('Description')).toHaveValue('Now a hat.');
  await page.getByRole('button', { name: 'Save Changes' }).click();
  await expect(notice(page, 'Changes saved.')).toBeVisible();
  await page.reload();
  await expect(page.getByLabel('Description')).toHaveValue('Now a hat.');
  await expect(category.locator('option:checked')).toHaveText('Accessories > Headwear');
});

test('잘못된_사진만_실패한다', async ({ page }) => {
  await createShirt(page);
  const images = page.getByRole('region', { name: 'Images' });
  const text = { name: 'notes.txt', mimeType: 'text/plain', buffer: Buffer.from('not an image') };
  const [front, back] = [FRONT, BACK].map((path) => ({ name: path, mimeType: 'image/png', buffer: readFileSync(path) }));
  await images.getByLabel('Add Images').setInputFiles([front, text, back]);
  await expect(images.getByRole('alert')).toContainText('notes.txt');
  await expect(images.getByRole('alert')).toContainText(
    'Please upload a JPEG or PNG image no larger than 4000 x 4000 pixels.',
  );
  await expect(imagesOf(page)).toHaveCount(2);

  // 지우기 전에는 한 번 더 묻는다.
  const remaining = (await imagesOf(page).nth(1).getAttribute('src'))!;
  await images.getByRole('button', { name: 'Delete image 1' }).click();
  const dialog = page.getByRole('dialog', { name: 'Delete this image?' });
  await dialog.getByRole('button', { name: 'Back' }).click();
  await expect(imagesOf(page)).toHaveCount(2);
  await images.getByRole('button', { name: 'Delete image 1' }).click();
  await dialog.getByRole('button', { name: 'Delete' }).click();
  await expect(imagesOf(page)).toHaveCount(1);
  await expect(imagesOf(page)).toHaveAttribute('src', remaining);
});

test('사이즈를_더한다', async ({ page }) => {
  await createShirt(page);
  await page.getByRole('button', { name: 'Add Size' }).click();
  const dialog = page.getByRole('dialog', { name: 'Add Size' });
  // 이미 있는 사이즈는 고를 수 없다.
  await expect(dialog.getByLabel('Size').getByRole('option', { name: 'S', exact: true, includeHidden: true })).toHaveCount(0);
  await dialog.getByLabel('Size').selectOption('M');
  await dialog.getByRole('button', { name: 'Add Size' }).click();
  await expect(dialog).toHaveCount(0);
  await expect(page.getByRole('link', { name: 'Manage stock, M' })).toBeVisible();
});

test('잘못된_금액을_칸_아래에_알려준다', async ({ page }) => {
  await fillNewProduct(page, 'Accessories > Headwear');
  const sent: string[] = [];
  page.on('request', (request) => request.method() === 'POST' && sent.push(request.url()));
  const price = page.getByLabel('Regular price');
  const salePrice = page.getByLabel('Sale price');
  const save = page.getByRole('button', { name: 'Save as Draft' });

  const clearance = page.getByRole('checkbox', { name: 'Clearance' });
  await expect(clearance).toBeDisabled();
  await price.fill('19.999');
  await save.click();
  await expect(price).toHaveAccessibleDescription('Please enter an amount such as 19.99.');
  await expect(price).toHaveValue('19.999');
  expect(sent).toEqual([]);

  await price.fill('20');
  await salePrice.fill('30');
  await expect(clearance).toBeEnabled();
  await save.click();
  await expect(
    page.getByRole('alert').filter({ hasText: 'The sale price must be lower than the regular price.' }),
  ).toBeVisible();
  await expect(price).toHaveAccessibleDescription('');
  await expect(page).toHaveURL('/admin/products/new');
});

test('다시_열면_그사이_바뀐_값으로_수정한다', async ({ page }) => {
  const { name } = await createShirt(page);
  await page.getByRole('main').getByRole('link', { name: 'Products' }).click();
  await expect(page).toHaveURL('/admin/products');

  const other = await page.context().newPage();
  await other.goto('/admin/products');
  await other.getByRole('link', { name }).click();
  await other.getByLabel('Regular price').fill('60');
  await other.getByRole('button', { name: 'Save Changes' }).click();
  await expect(notice(other, 'Changes saved.')).toBeVisible();

  // 새로고침하지 않고 목록에서 다시 연다.
  await page.getByRole('link', { name }).click();
  await expect(page.getByLabel('Regular price')).toHaveValue('60.00');
});

test('상품을_찾는다', async ({ page }) => {
  await page.goto('/admin/products');
  await page.getByRole('searchbox', { name: 'Product name' }).fill('Club Mug');
  await page.getByRole('searchbox', { name: 'Product name' }).press('Enter');
  await expect(page).toHaveURL('/admin/products?q=Club+Mug');
  const rows = page.getByRole('table', { name: 'Products' }).locator('tbody tr');
  await expect(rows).toHaveCount(1);
  await expect(rows).toContainText('Accessories > Mugs & Glassware');
  await expect(rows).toContainText('Draft');
  await expect(rows).toContainText('£12.00');

  await page.getByLabel('Status').selectOption('On Sale');
  await expect(page).toHaveURL('/admin/products?status=ON_SALE&q=Club+Mug');
  await expect(page.getByText('No products found.')).toBeVisible();
});

test('상품_화면이_모바일에서_가로로_넘치지_않는다', async ({ page }) => {
  await page.setViewportSize({ width: 375, height: 800 });
  const overflow = () => page.evaluate(() => document.documentElement.scrollWidth - innerWidth);

  await page.goto('/admin/products?q=2026-27+Home+Replica+Shirt');
  const product = page.getByRole('link', { name: '2026-27 Home Replica Shirt', exact: true });
  await expect(product).toBeVisible();
  expect(await overflow()).toBeLessThanOrEqual(0);
  await product.click();
  await expect(page.getByRole('button', { name: 'Save Changes' })).toBeVisible();
  await expect(page.getByRole('button', { name: 'Save Badges' })).toBeVisible();
  expect(await overflow()).toBeLessThanOrEqual(0);

  await page.goto('/admin/products/new');
  await expect(page.getByRole('button', { name: 'Save as Draft' })).toBeVisible();
  expect(await overflow()).toBeLessThanOrEqual(0);
});
