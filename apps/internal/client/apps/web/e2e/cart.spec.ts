import { expect, test } from '@playwright/test';

import { addToCart, chooseSize, login, openProduct, signUpAndLogin } from './support';

const HOME_SHIRT = '2026-27 Home Replica Shirt';

test('마킹과_배지를_골라_담는다', async ({ page }) => {
  await signUpAndLogin(page);
  await openProduct(page, HOME_SHIRT);
  await chooseSize(page, 'M');
  await page.getByRole('button', { name: 'Customise' }).click();

  const dialog = page.getByRole('dialog', { name: 'Customise' });
  await dialog.getByLabel('Select Player').selectOption('PICKFORD - 1');
  await dialog.getByRole('radio', { name: 'Reimerp League Player', exact: true }).check();
  await expect(dialog.getByRole('img', { name: 'Back of the shirt: PICKFORD 1, Reimerp League Player' })).toBeVisible();
  await expect(dialog.getByTestId('selling-price')).toHaveText('£62.00');
  await expect(dialog.getByText('Customised items cannot be cancelled after payment.')).toBeVisible();
  await dialog.getByRole('button', { name: 'Add to Cart' }).click();

  await expect(dialog).toBeHidden();
  await page.getByRole('status').getByRole('link', { name: 'View Cart' }).click();
  await expect(page).toHaveURL('/cart');
  await expect(page.getByRole('link', { name: 'Cart, 1 item' })).toBeVisible();
  const item = page.getByRole('main').getByRole('listitem');
  await expect(item).toContainText('PICKFORD');
  await expect(item).toContainText('Reimerp League Player');
  await expect(item.getByTestId('selling-price')).toHaveText('£62.00');
  await expect(page.getByTestId('items-amount')).toHaveText('£62.00');
});

test('직접_입력이_잘못되면_알려준다', async ({ page }) => {
  await signUpAndLogin(page);
  await openProduct(page, HOME_SHIRT);
  await chooseSize(page, 'M');
  await page.getByRole('button', { name: 'Customise' }).click();
  const dialog = page.getByRole('dialog', { name: 'Customise' });

  // 선수를 고르지 않은 채 담으면 마킹이 빠진 유니폼이 담기지 않게 알려준다.
  await dialog.getByRole('button', { name: 'Add to Cart' }).click();
  await expect(dialog.getByLabel('Select Player')).toHaveAccessibleDescription(
    'Please choose a player, or enter both a name and a number.',
  );

  await dialog.getByRole('radio', { name: 'Custom', exact: true }).check();
  await expect(dialog.getByRole('alert')).toHaveCount(0);
  await dialog.getByLabel('Name', { exact: true }).fill('노트레브');
  await dialog.getByLabel('Number', { exact: true }).fill('100');
  await dialog.getByRole('button', { name: 'Add to Cart' }).click();
  await expect(dialog.getByLabel('Name', { exact: true })).toHaveAccessibleDescription(/must start with a capital letter/);
  await expect(dialog.getByLabel('Number', { exact: true })).toHaveAccessibleDescription('Number must be 99 or less.');

  await page.keyboard.press('Escape');
  await expect(page.getByRole('link', { name: 'Cart, 0 items' })).toBeVisible();
});

test('직접_입력하는_이름은_12글자를_넘지_않는다', async ({ page }) => {
  await openProduct(page, HOME_SHIRT);
  await chooseSize(page, 'M');
  await page.getByRole('button', { name: 'Customise' }).click();
  const dialog = page.getByRole('dialog', { name: 'Customise' });
  await dialog.getByRole('radio', { name: 'Custom', exact: true }).check();

  await dialog.getByLabel('Name', { exact: true }).pressSequentially('ABCDEFGHIJKLMNO');

  await expect(dialog.getByLabel('Name', { exact: true })).toHaveValue('ABCDEFGHIJKL');
});

test('선수_목록은_6명까지_보이고_스크롤된다', async ({ page }) => {
  await openProduct(page, HOME_SHIRT);
  await chooseSize(page, 'M');
  await page.getByRole('button', { name: 'Customise' }).click();
  const select = page.getByRole('dialog', { name: 'Customise' }).getByLabel('Select Player');
  await select.click();

  const players = select.locator('option:not([hidden])');
  await expect(players.first()).toHaveText('PICKFORD - 1');
  await expect(players.nth(5)).toBeInViewport({ ratio: 0.9 });
  await expect(players.nth(6)).not.toBeInViewport({ ratio: 0.1 });

  await players.last().scrollIntoViewIfNeeded();
  await players.last().click();
  await expect(select.locator('option:checked')).toHaveText('JOHNSON - 22');
});

test('고른_배지의_로고를_미리_보여준다', async ({ page }) => {
  await openProduct(page, HOME_SHIRT);
  await chooseSize(page, 'M');
  await page.getByRole('button', { name: 'Customise' }).click();
  const dialog = page.getByRole('dialog', { name: 'Customise' });
  const logo = dialog.locator('img[src*="/badge-"]');
  await expect(logo).toHaveCount(0);

  await dialog.getByRole('radio', { name: 'Reimerp League Player', exact: true }).check();
  await expect(logo).toHaveAttribute('src', /badge-reimerp-league-player/);
  await expect(logo).toBeVisible();

  await dialog.getByRole('radio', { name: 'RL Player And No Room For Racism', exact: true }).check();
  await expect(logo).toHaveAttribute('src', /badge-no-room-for-racism/);
  expect(await logo.evaluate((image: HTMLImageElement) => image.naturalWidth)).toBeGreaterThan(0);

  await dialog.getByRole('radio', { name: 'No Badge', exact: true }).check();
  await expect(logo).toHaveCount(0);
});

test('맞춤_제작_창을_키보드로_쓴다', async ({ page }) => {
  await openProduct(page, HOME_SHIRT);
  await chooseSize(page, 'M');
  const customise = page.getByRole('button', { name: 'Customise' });
  await customise.focus();
  await page.keyboard.press('Enter');

  const dialog = page.getByRole('dialog', { name: 'Customise' });
  await expect(dialog).toBeVisible();
  expect(await dialog.evaluate((element) => element.contains(document.activeElement))).toBe(true);

  await page.keyboard.press('Escape');
  await expect(dialog).toBeHidden();
  await expect(customise).toBeFocused();
});

test('수량을_바꾸고_삭제한다', async ({ page }) => {
  await signUpAndLogin(page);
  await addToCart(page, { product: HOME_SHIRT, size: 'L' });
  await page.goto('/cart');
  await expect(page.getByTestId('items-amount')).toHaveText('£40.00');

  await page.getByRole('main').getByLabel('Quantity').selectOption('3');
  await expect(page.getByTestId('items-amount')).toHaveText('£120.00');
  await page.reload();
  await expect(page.getByRole('main').getByLabel('Quantity')).toHaveValue('3');

  await page.getByRole('button', { name: `Remove ${HOME_SHIRT}` }).click();
  await expect(page.getByRole('heading', { name: 'Your cart is empty.' })).toBeVisible();
  await expect(page.getByRole('link', { name: 'Cart, 0 items' })).toBeVisible();
});

test('품절된_사이즈는_고를_수_없다', async ({ page }) => {
  await openProduct(page, '2026-27 Away Replica Shirt');

  await expect(page.getByRole('radio', { name: 'S Sold Out', exact: true })).toBeDisabled();
  await expect(page.getByRole('radio', { name: 'M Sold Out', exact: true })).toBeDisabled();
  await expect(page.getByRole('radio', { name: 'L', exact: true })).toBeEnabled();
});

test('사이즈를_고르지_않으면_알려준다', async ({ page }) => {
  await openProduct(page, HOME_SHIRT);
  await page.getByRole('button', { name: 'Add to Cart' }).click();
  await expect(page.getByRole('main').getByRole('alert')).toHaveText('Please choose a size.');

  await page.getByRole('button', { name: 'Customise' }).click();
  await expect(page.getByRole('dialog')).toHaveCount(0);
  await chooseSize(page, 'M');
  await expect(page.getByRole('main').getByRole('alert')).toHaveCount(0);
});

test('마킹할_수_없는_상품에는_맞춤_제작이_없다', async ({ page }) => {
  await openProduct(page, 'Classic Scarf');

  await expect(page.getByRole('radio', { name: 'One Size' })).toBeChecked();
  await expect(page.getByRole('button', { name: 'Add to Cart' })).toBeVisible();
  await expect(page.getByRole('button', { name: 'Customise' })).toHaveCount(0);
});

test('로그인하지_않으면_로그인_화면으로_간다', async ({ page, context }) => {
  const { email } = await signUpAndLogin(page);
  await context.clearCookies();
  await openProduct(page, HOME_SHIRT);
  const productUrl = page.url();

  await chooseSize(page, 'M');
  await page.getByRole('button', { name: 'Add to Cart' }).click();
  await expect(page).toHaveURL(/\/login\?next=%2Fproducts%2F\d+$/);
  await login(page, email);
  await expect(page).toHaveURL(productUrl);
  await expect(page.getByRole('link', { name: 'Cart, 0 items' })).toBeVisible();
});

test('판매하지_않는_항목은_삭제만_할_수_있다', async ({ page }) => {
  await signUpAndLogin(page);
  await addToCart(page, { product: HOME_SHIRT, size: 'L' });
  await page.route('**/api/cart', async (route) => {
    const response = await route.fetch();
    const cart = await response.json();
    for (const item of cart.items) {
      item.onSale = false;
    }
    await route.fulfill({ response, json: { ...cart, itemsAmount: 0 } });
  });
  await page.goto('/cart');

  await expect(page.getByText('This item is no longer available.')).toBeVisible();
  await expect(page.getByRole('main').getByLabel('Quantity')).toHaveCount(0);
  await expect(page.getByRole('button', { name: 'Checkout' })).toBeDisabled();

  await page.getByRole('button', { name: `Remove ${HOME_SHIRT}` }).click();
  await expect(page.getByRole('heading', { name: 'Your cart is empty.' })).toBeVisible();
});

test('구매_화면이_모바일에서_가로로_넘치지_않는다', async ({ page }) => {
  await page.setViewportSize({ width: 375, height: 800 });
  const expectNoOverflow = async () =>
    expect(await page.evaluate(() => document.documentElement.scrollWidth - innerWidth)).toBeLessThanOrEqual(0);
  await signUpAndLogin(page);
  await openProduct(page, HOME_SHIRT);
  await expectNoOverflow();

  await chooseSize(page, 'M');
  await page.getByRole('button', { name: 'Customise' }).click();
  const dialog = page.getByRole('dialog', { name: 'Customise' });
  await dialog.getByLabel('Select Player').selectOption('MAITLAND-NILES - 2');
  await dialog.getByRole('radio', { name: 'RL Player And No Room For Racism' }).check();
  expect(await dialog.evaluate((element) => element.scrollWidth - element.clientWidth)).toBeLessThanOrEqual(0);
  await dialog.getByRole('button', { name: 'Add to Cart' }).click();
  await expect(page.getByRole('status')).toContainText('Added to your cart.');
  await expectNoOverflow();

  await page.goto('/cart');
  await expect(page.getByText('MAITLAND-NILES')).toBeVisible();
  await expectNoOverflow();
});
