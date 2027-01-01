import { expect, test } from '@playwright/test';

import { openProduct } from './support';

test('분류와_정렬로_상품을_찾는다', async ({ page }) => {
  await page.goto('/');
  await page.getByRole('navigation', { name: 'Categories' }).getByRole('link', { name: 'Kits' }).click();
  await expect(page).toHaveURL(/menu=KITS/);
  await expect(page.getByRole('heading', { level: 1, name: 'Kits', exact: true })).toBeVisible();

  const filters = page.getByRole('complementary');
  await filters.getByRole('link', { name: 'Shirts', exact: true }).click();
  await expect(page.getByRole('heading', { level: 1, name: 'Kits > Shirts' })).toBeVisible();
  await filters.getByRole('link', { name: 'Socks', exact: true }).click();
  await expect(page.getByRole('heading', { level: 1, name: 'Kits > Socks' })).toBeVisible();
  await expect(page).toHaveURL(/menu=KITS/);

  await page.getByLabel('Sort by').selectOption('Price: Low to High');
  await expect(page).toHaveURL(/sort=PRICE_ASC/);

  const prices = page.getByRole('main').getByTestId('selling-price');
  await expect(prices.first()).toHaveText('£15.00');
  await filters.getByRole('link', { name: 'All', exact: true }).first().click();
  await expect(page.getByRole('heading', { level: 1, name: 'Kits', exact: true })).toBeVisible();
  await expect(page).toHaveURL(/sort=PRICE_ASC/);
  const values = (await prices.allTextContents()).map((text) => Number(text.replace(/[£,]/g, '')));
  expect(values.length).toBeGreaterThan(1);
  expect(values).toEqual([...values].sort((a, b) => a - b));
});

test('메뉴마다_맞는_필터를_보여준다', async ({ page }) => {
  const filters = page.getByRole('complementary');
  const heading = (name: string) => filters.getByRole('heading', { name, exact: true });

  await page.goto('/products?menu=ACCESSORIES');
  await expect(heading('Category')).toBeVisible();
  await expect(filters.getByRole('link', { name: 'Headwear' })).toBeVisible();
  // 준비 중인 상품만 있는 카테고리다.
  await expect(filters.getByRole('link', { name: 'Mugs & Glassware' })).toHaveCount(0);
  await expect(heading('Accessories')).toHaveCount(0);
  await expect(heading('Gender')).toHaveCount(0);
  await expect(heading('Kit Type')).toHaveCount(0);

  await page.goto('/products?menu=WOMEN');
  await expect(heading('Kits')).toBeVisible();
  await expect(heading('Clothing')).toBeVisible();
  await expect(heading('Kit Type')).toBeVisible();
  await expect(heading('Gender')).toHaveCount(0);

  await page.goto('/products?menu=KITS');
  await expect(heading('Gender')).toBeVisible();
  await expect(heading('Kits')).toHaveCount(0);
});

test('상품의_이동_경로로_목록에_돌아간다', async ({ page }) => {
  const breadcrumb = page.getByRole('navigation', { name: 'Breadcrumb' });

  await openProduct(page, '2026-27 Home Replica Shirt');
  await breadcrumb.getByRole('link', { name: 'Shirts' }).click();
  await expect(page.getByRole('heading', { level: 1, name: 'Kits > Shirts' })).toBeVisible();
  await expect(page).not.toHaveURL(/menu=/);

  await page.goBack();
  await breadcrumb.getByRole('link', { name: 'Kits' }).click();
  await expect(page).toHaveURL(/menu=KITS/);
  await expect(page.getByRole('heading', { level: 1, name: 'Kits', exact: true })).toBeVisible();

  // Clothing은 메뉴가 없어 연결할 목록이 없다.
  await openProduct(page, 'Crest Hoodie');
  await expect(breadcrumb).toContainText('Clothing');
  await expect(breadcrumb.getByRole('link', { name: 'Clothing' })).toHaveCount(0);
  await expect(breadcrumb.getByRole('link', { name: 'Hoodies & Sweatshirts' })).toBeVisible();
});

test('검색한_상품의_상세를_본다', async ({ page }) => {
  await page.goto('/');
  await page.getByRole('searchbox', { name: 'Search products' }).fill('scarf');
  await page.getByRole('button', { name: 'Search' }).click();
  await page.getByRole('main').getByRole('link', { name: /Classic Scarf/ }).click();

  await expect(page.getByRole('heading', { level: 1, name: 'Classic Scarf' })).toBeVisible();
  await expect(page.getByTestId('selling-price')).toHaveText('£15.00');
  await expect(page.getByText('One Size')).toBeVisible();
});

test('할인가와_품절을_보여준다', async ({ page }) => {
  await page.goto('/products?q=2025-26');
  const discounted = page.getByRole('link', { name: /2025-26 Training T-Shirt/ });
  await expect(discounted.getByTestId('selling-price')).toHaveText('£15.00');
  await expect(discounted.locator('s')).toHaveText('£30.00');

  await page.goto('/products?q=1986');
  await expect(page.getByRole('link', { name: /1986 Retro Home Shirt/ })).toContainText('Sold Out');
});

test('잘못된_주소도_목록을_보여준다', async ({ page }) => {
  await page.goto('/products?category=KIT&page=-1');
  await expect(page.getByRole('link', { name: /2026-27 Home Replica Shirt/ }).first()).toBeVisible();

  await page.goto('/products?category=999999');
  await expect(page.getByText('No products found.')).toBeVisible();

  await page.goto('/products?q=nothing-like-this');
  await expect(page.getByText('No products found.')).toBeVisible();
});

test('조건을_바꾸면_첫_페이지로_간다', async ({ page }) => {
  await page.goto('/products');
  await page.getByRole('link', { name: 'Next page' }).first().click();
  await expect(page).toHaveURL(/page=2/);

  await page.getByRole('complementary').getByRole('link', { name: 'Away', exact: true }).click();
  await expect(page).toHaveURL(/kitType=AWAY/);
  await expect(page).not.toHaveURL(/page=/);
});

test('한_페이지에_보여줄_개수를_고른다', async ({ page }) => {
  await page.goto('/products?page=2');
  await expect(page.getByText('13 - 24 of 28')).toBeVisible();

  await page.getByLabel('Items per page').selectOption('24 Items');
  await expect(page.getByText('1 - 24 of 28')).toBeVisible();
  await expect(page).not.toHaveURL(/page=/);

  await page.getByLabel('Sort by').selectOption('Price: Low to High');
  await expect(page).toHaveURL(/sort=PRICE_ASC/);
  await expect(page.getByLabel('Items per page')).toHaveValue('24');
});

for (const path of ['/products/999999', '/products/abc']) {
  test(`없는_상품은_404다 ${path}`, async ({ page }) => {
    const response = await page.goto(path);

    expect(response?.status()).toBe(404);
    await expect(page.getByRole('heading', { name: 'Page not found' })).toBeVisible();
  });
}

for (const path of ['/', '/products', '/products?menu=MEN', '/products?q=Home+Replica']) {
  test(`모바일에서_가로로_넘치지_않는다 ${path}`, async ({ page }) => {
    await page.setViewportSize({ width: 375, height: 800 });
    await page.goto(path);

    const overflow = () => page.evaluate(() => document.documentElement.scrollWidth - innerWidth);
    expect(await overflow()).toBeLessThanOrEqual(0);

    if (path.startsWith('/products')) {
      await page.locator('summary', { hasText: 'Filters' }).click();
      await expect(page.getByRole('heading', { name: 'Category', exact: true })).toBeVisible();
      expect(await overflow()).toBeLessThanOrEqual(0);
    }
  });
}

test('가로_목록을_마우스로_끌어도_상품이_열리지_않는다', async ({ page }) => {
  await page.goto('/');
  const section = page.locator('section', { has: page.getByRole('heading', { name: '2026-27 Kits' }) });
  const list = section.getByRole('list');
  await expect(list).toHaveCSS('scrollbar-width', 'none');
  await list.scrollIntoViewIfNeeded();
  const box = (await list.boundingBox())!;
  const y = box.y + 80;

  await page.mouse.move(box.x + 700, y);
  await page.mouse.down();
  await page.mouse.move(box.x + 400, y, { steps: 10 });
  await page.mouse.up();

  expect(await list.evaluate((element) => element.scrollLeft)).toBeGreaterThan(200);
  await expect(page).toHaveURL('/');

  await section.getByRole('link', { name: /Third Replica Shirt/ }).click();
  await expect(page.getByRole('heading', { level: 1, name: '2026-27 Third Replica Shirt' })).toBeVisible();
});
