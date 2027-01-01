import { expect, test } from '@playwright/test';

import { openProduct } from './support';

test('메뉴로_들어가_필터와_정렬로_상품을_찾는다', async ({ page }) => {
  const filters = page.getByRole('complementary');
  const selected = filters.locator('[aria-current]');

  await page.goto('/');
  await page.getByRole('navigation', { name: 'Menu' }).getByRole('link', { name: 'Kits' }).click();
  await expect(page).toHaveURL('/products?group=KITS');
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Kits');
  await expect(selected).toHaveText(['Kits', 'All', 'All', 'All']);

  await filters.getByRole('link', { name: 'Kits Shirts', exact: true }).click();
  await expect(page).toHaveURL('/products?category=1');
  await filters.getByRole('link', { name: 'Kits Socks', exact: true }).click();
  await expect(page).toHaveURL('/products?category=3');
  const title = page.getByRole('heading', { level: 1 });
  await expect(title).toHaveText('Kits Socks');
  // 하위 카테고리는 상위 카테고리 아래에 작게 보여준다.
  const group = (await title.getByText('Kits').boundingBox())!;
  const category = (await title.getByText('Socks').boundingBox())!;
  expect(category.y).toBeGreaterThanOrEqual(group.y + group.height);
  expect(category.height).toBeLessThan(group.height);
  await expect(selected.first()).toHaveText('Kits Socks');

  await page.getByLabel('Sort by').selectOption('Price: Low to High');
  await expect(page).toHaveURL(/sort=PRICE_ASC/);

  const prices = page.getByRole('main').getByTestId('selling-price');
  await expect(prices.first()).toHaveText('£15.00');
  await filters.getByRole('link', { name: 'Kits', exact: true }).click();
  await expect(page).toHaveURL('/products?group=KITS&sort=PRICE_ASC');
  await expect(prices).toHaveCount(12);
  const values = (await prices.allTextContents()).map((text) => Number(text.replace(/[£,]/g, '')));
  expect(new Set(values).size).toBeGreaterThan(1);
  expect(values).toEqual([...values].sort((a, b) => a - b));
});

test('메뉴를_누르면_그_조건의_필터가_선택된다', async ({ page }) => {
  const menu = page.getByRole('navigation', { name: 'Menu' });
  const filters = page.getByRole('complementary');
  const heading = (name: string) => filters.getByRole('heading', { name, exact: true });
  const selected = filters.locator('[aria-current]');
  const title = page.getByRole('heading', { level: 1 });

  await page.goto('/');
  await menu.getByRole('link', { name: 'Women', exact: true }).click();
  await expect(page).toHaveURL('/products?audience=WOMEN');
  await expect(title).toHaveText('All Products');
  await expect(heading('Gender')).toBeVisible();
  await expect(selected).toHaveText(['All', 'Women', 'All', 'All']);
  await filters.getByRole('link', { name: 'Men', exact: true }).click();
  await expect(page).toHaveURL('/products?audience=MEN');
  await filters.getByRole('link', { name: 'Kits', exact: true }).click();
  await expect(page).toHaveURL('/products?audience=MEN&group=KITS');
  await expect(title).toHaveText('Kits');

  await menu.getByRole('link', { name: 'Accessories' }).click();
  await expect(page).toHaveURL('/products?group=ACCESSORIES');
  await expect(filters.getByRole('link', { name: 'Headwear' })).toBeVisible();
  // 준비 중인 상품만 있는 카테고리다.
  await expect(filters.getByRole('link', { name: 'Mugs & Glassware' })).toHaveCount(0);
  await expect(heading('Gender')).toHaveCount(0);
  await expect(heading('Clearance')).toHaveCount(0);
  await expect(heading('Kit Type')).toHaveCount(0);
  await filters.getByRole('link', { name: 'Training', exact: true }).click();
  await expect(page).toHaveURL('/products?group=TRAINING');

  await menu.getByRole('link', { name: 'Clearance' }).click();
  await expect(page).toHaveURL('/products?clearance=true');
  await expect(title).toHaveText('All Products');
  await expect(filters.getByRole('link', { name: 'Clearance Only' })).toHaveAttribute('aria-current', 'true');
  await expect(page.getByText('1 - 1 of 1')).toBeVisible();
});

test('필터를_골라도_카테고리_목록은_그대로다', async ({ page }) => {
  const filters = page.getByRole('complementary');
  const categories = filters.locator('section').first().getByRole('link');

  await page.goto('/products');
  const all = await categories.allTextContents();
  await filters.getByRole('link', { name: 'Women', exact: true }).click();
  await expect(page).toHaveURL('/products?audience=WOMEN');
  await expect(categories).toHaveText(all);

  // 여성용 액세서리는 없다.
  await filters.getByRole('link', { name: 'Accessories', exact: true }).click();
  await expect(page.getByText('No products found.')).toBeVisible();
  await page.getByRole('link', { name: 'Clear Filters' }).click();
  await expect(page).toHaveURL('/products?group=ACCESSORIES');
  await expect(page.getByRole('link', { name: /Classic Scarf/ })).toBeVisible();

  await page.goto('/products?q=nothing-like-this');
  await expect(page.getByText('No products found.')).toBeVisible();
  await expect(page.getByRole('link', { name: 'Clear Filters' })).toHaveCount(0);
});

test('모바일의_필터_버튼에_고른_값을_보여준다', async ({ page }) => {
  await page.setViewportSize({ width: 375, height: 800 });
  const button = page.locator('summary', { hasText: 'Filters' });

  await page.goto('/products?group=KITS');
  await expect(page.getByRole('heading', { level: 1, name: 'Kits' })).toBeVisible();
  await expect(button).toHaveText('Filters');

  await page.goto('/products?audience=MEN&clearance=true&kitType=HOME&size=XXL');
  await expect(button).toHaveText('Filters: Men, Clearance, Home, 2XL');

  // 보여줄 필터가 없으면 펼칠 것도 없다.
  await page.goto('/products?q=nothing-like-this');
  await expect(page.getByText('No products found.')).toBeVisible();
  await expect(button).toHaveCount(0);
});

test('상품의_이동_경로로_목록에_돌아간다', async ({ page }) => {
  const breadcrumb = page.getByRole('navigation', { name: 'Breadcrumb' });

  await openProduct(page, '2026-27 Home Replica Shirt');
  await expect(breadcrumb.getByRole('listitem')).toHaveText([
    'Home',
    'Products',
    'Kits',
    'Shirts',
    '2026-27 Home Replica Shirt',
  ]);
  await breadcrumb.getByRole('link', { name: 'Shirts' }).click();
  await expect(page).toHaveURL('/products?category=1');
  await expect(breadcrumb.getByRole('listitem')).toHaveText(['Home', 'Products', 'Kits', 'Shirts']);

  await breadcrumb.getByRole('link', { name: 'Kits' }).click();
  await expect(page).toHaveURL('/products?group=KITS');
  await expect(breadcrumb.getByRole('listitem')).toHaveText(['Home', 'Products', 'Kits']);

  await breadcrumb.getByRole('link', { name: 'Products' }).click();
  await expect(page).toHaveURL('/products');
  await expect(breadcrumb.getByRole('listitem')).toHaveText(['Home', 'Products']);

  // 대상은 카테고리가 아니므로 넣지 않는다.
  await page.goto('/products?audience=MEN');
  await expect(breadcrumb.getByRole('listitem')).toHaveText(['Home', 'Products']);

  await openProduct(page, 'Crest Hoodie');
  await breadcrumb.getByRole('link', { name: 'Clothing' }).click();
  await expect(page).toHaveURL('/products?group=CLOTHING');
  await expect(page.getByRole('complementary').getByRole('link', { name: 'Clothing', exact: true })).toHaveAttribute(
    'aria-current',
    'true',
  );
});

test('검색한_상품의_상세를_본다', async ({ page }) => {
  await page.goto('/');
  await page.getByRole('searchbox', { name: 'Search products' }).fill('scarf');
  await page.getByRole('button', { name: 'Search' }).click();
  await expect(page.getByRole('navigation', { name: 'Breadcrumb' })).toContainText('Results for “scarf”');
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
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('All Products');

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

for (const path of ['/products/999999', '/products/abc', '/no-such-page']) {
  test(`없는_상품은_404다 ${path}`, async ({ page }) => {
    const response = await page.goto(path);

    expect(response?.status()).toBe(404);
    await expect(page.getByRole('heading', { name: 'Page not found' })).toBeVisible();
    await expect(page.getByRole('searchbox', { name: 'Search products' })).toBeVisible();
    await expect(page.getByRole('contentinfo')).toBeVisible();
  });
}

for (const path of ['/', '/products', '/products?group=KITS', '/products?q=Home+Replica']) {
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
