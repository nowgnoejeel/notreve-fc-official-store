import { randomUUID } from 'node:crypto';

import { expect, test, type Locator, type Page } from '@playwright/test';

import { loginAsAdmin } from '../support';

test.beforeEach(({ page }) => loginAsAdmin(page));

function uniqueName(prefix: string): string {
  return `${prefix} ${randomUUID().slice(0, 8)}`;
}

/** 선수 이름에는 대문자만 쓸 수 있다. */
function uniquePlayerName(): string {
  const letters = randomUUID().slice(0, 8).replace(/\d/g, (digit) => 'GHIJKLMNOP'[Number(digit)]);
  return `TEST ${letters.toUpperCase()}`;
}

function notice(page: Page, message: string): Locator {
  return page.getByRole('status').filter({ hasText: message });
}

/** 카테고리의 묶음 */
function groupOf(page: Page, group: string): Locator {
  return page.getByRole('region', { name: group, exact: true });
}

function rowOf(page: Page, name: string): Locator {
  return page.getByRole('main').getByRole('row').filter({ has: page.getByRole('button', { name: `Edit ${name}`, exact: true }) });
}

async function openMenu(page: Page, menu: string): Promise<void> {
  await page.getByRole('navigation', { name: 'Admin' }).getByRole('link', { name: menu }).click();
  await expect(page.getByRole('heading', { level: 1, name: menu })).toBeVisible();
}

async function openDialog(page: Page, button: string, title = button): Promise<Locator> {
  await page.getByRole('button', { name: button, exact: true }).click();
  return page.getByRole('dialog', { name: title, exact: true });
}

async function save(dialog: Locator): Promise<void> {
  await dialog.getByRole('button', { name: 'Save', exact: true }).click();
}

/** 확인 창에서 지우고, 목록에서 사라질 때까지 기다린다. */
async function remove(page: Page, name: string): Promise<void> {
  const dialog = await openDialog(page, `Delete ${name}`, `Delete ${name}?`);
  await expect(dialog).toContainText('This cannot be undone.');
  await dialog.getByRole('button', { name: 'Delete' }).click();
  await expect(dialog).toHaveCount(0);
  await expect(rowOf(page, name)).toHaveCount(0);
}

/** 테스트가 도중에 실패해도 만든 것이 남지 않게 한다. */
async function removeIfLeft(page: Page, path: string, name: string): Promise<void> {
  await page.goto(path);
  await expect(page.getByRole('main').getByRole('row').first()).toBeVisible();
  if ((await rowOf(page, name).count()) > 0) {
    await remove(page, name);
  }
}

test('카테고리를_추가하고_옮기고_지운다', async ({ page }) => {
  const name = uniqueName('E2E Category');
  const renamed = `${name} B`;
  await openMenu(page, 'Categories');
  const accessories = groupOf(page, 'Accessories').getByRole('row');
  await expect(accessories.first()).toBeVisible();
  const before = await accessories.count();

  const adding = await openDialog(page, 'Add Category');
  await adding.getByLabel('Group').selectOption('Accessories');
  await adding.getByLabel('Name').fill(name);
  await expect(adding).toContainText('The product type cannot be changed later.');
  // 나중에 바꿀 수 없으므로 미리 골라 두지 않는다.
  await save(adding);
  await expect(adding.getByLabel('Product type')).toHaveAccessibleDescription('Please choose a product type.');
  await adding.getByLabel('Product type').selectOption('General');
  await save(adding);
  await expect(notice(page, `${name} added.`)).toBeVisible();
  try {
    await expect(accessories).toHaveCount(before + 1);
    await expect(accessories.last()).toContainText(name);
    await expect(accessories.last()).toContainText('General');
    await expect(page.getByRole('button', { name: `Move ${name} down` })).toBeDisabled();
    await expect(accessories.first().getByRole('button', { name: /^Move .+ up$/ })).toBeDisabled();

    await page.getByRole('button', { name: `Move ${name} up` }).click();
    await expect(notice(page, 'Order saved.')).toBeVisible();
    await expect(accessories.nth(before - 1)).toContainText(name);
    await page.reload();
    await expect(accessories.nth(before - 1)).toContainText(name);

    const editing = await openDialog(page, `Edit ${name}`, 'Edit Category');
    await expect(editing.getByLabel('Name')).toHaveValue(name);
    await expect(editing.getByLabel('Product type')).toHaveCount(0);
    await editing.getByLabel('Name').fill(renamed);
    await editing.getByLabel('Group').selectOption('Retro');
    await save(editing);
    await expect(groupOf(page, 'Retro').getByRole('row').last()).toContainText(renamed);
    await expect(accessories).toHaveCount(before);

    await remove(page, renamed);
  } finally {
    await removeIfLeft(page, '/admin/categories', name);
    await removeIfLeft(page, '/admin/categories', renamed);
  }
});

test('지울_수_없으면_이유를_알려준다', async ({ page }) => {
  for (const [path, region, name, reason] of [
    // 다른 묶음에도 같은 이름의 카테고리가 있다.
    ['/admin/categories', 'Kits', 'Shirts', 'Categories with products cannot be deleted.'],
    ['/admin/badges', null, 'Reimerp League Player', 'Badges linked to products cannot be deleted.'],
  ] as const) {
    await page.goto(path);
    const list = region ? groupOf(page, region) : page.getByRole('main');
    const button = list.getByRole('button', { name: `Delete ${name}`, exact: true });
    const dialog = page.getByRole('dialog', { name: `Delete ${name}?` });
    await button.click();
    await dialog.getByRole('button', { name: 'Delete' }).click();
    await expect(dialog.getByRole('alert')).toHaveText(reason);
    await dialog.getByRole('button', { name: 'Back' }).click();
    await expect(dialog).toHaveCount(0);

    // 목록에 남아 있고, 다시 열면 앞선 오류가 없다.
    await button.click();
    await expect(dialog).toBeVisible();
    await expect(dialog.getByRole('alert')).toHaveCount(0);
  }
});

test('배지를_관리한다', async ({ page }) => {
  const name = uniqueName('E2E Badge');
  await openMenu(page, 'Badges');
  const adding = await openDialog(page, 'Add Badge');
  await adding.getByLabel('Name').fill(name);
  await adding.getByLabel('Price').fill('£3');
  await save(adding);
  await expect(adding.getByLabel('Price')).toHaveAccessibleDescription('Please enter an amount such as 19.99.');
  await adding.getByLabel('Price').fill('3.5');
  await save(adding);
  await expect(notice(page, `${name} added.`)).toBeVisible();
  try {
    await expect(rowOf(page, name)).toContainText('£3.50');
    const editing = await openDialog(page, `Edit ${name}`, 'Edit Badge');
    await expect(editing.getByLabel('Price')).toHaveValue('3.50');
    await editing.getByLabel('Price').fill('4');
    await save(editing);
    await expect(rowOf(page, name)).toContainText('£4.00');
    await expect(notice(page, 'Changes saved.')).toBeVisible();
    await remove(page, name);
  } finally {
    await removeIfLeft(page, '/admin/badges', name);
  }
});

test('선수를_관리한다', async ({ page }) => {
  const name = uniquePlayerName();
  await openMenu(page, 'Players');
  const numbers = page.getByRole('main').getByRole('row').getByRole('cell').first();
  await expect(numbers).toBeVisible();
  const taken = (await numbers.innerText()).trim();
  const used = await page.getByTestId('player-number').allInnerTexts();
  const free = Array.from({ length: 99 }, (_, index) => String(99 - index)).filter((number) => !used.includes(number));

  const adding = await openDialog(page, 'Add Player');
  await adding.getByLabel('Name').fill(name);
  await adding.getByLabel('Number').fill(taken);
  await save(adding);
  await expect(adding.getByRole('alert')).toHaveText('This number is already taken.');
  await expect(adding.getByLabel('Name')).toHaveValue(name);
  await adding.getByLabel('Number').fill(free[0]);
  await save(adding);
  await expect(notice(page, `${name} added.`)).toBeVisible();
  try {
    await expect(rowOf(page, name)).toContainText(free[0]);
    const editing = await openDialog(page, `Edit ${name}`, 'Edit Player');
    await editing.getByLabel('Number').fill(free[1]);
    await save(editing);
    await expect(rowOf(page, name)).toContainText(free[1]);
    await remove(page, name);
  } finally {
    await removeIfLeft(page, '/admin/players', name);
  }
});

test('이름이_겹치면_알려준다', async ({ page }) => {
  await page.goto('/admin/categories');
  const dialog = await openDialog(page, 'Add Category');
  await dialog.getByLabel('Group').selectOption('Kits');
  await dialog.getByLabel('Name').fill('Shirts');
  await dialog.getByLabel('Product type').selectOption('Kit shirt');
  await save(dialog);
  await expect(dialog.getByRole('alert')).toHaveText('This group already has a category with this name.');
  await expect(dialog.getByLabel('Name')).toHaveValue('Shirts');
  await expect(dialog.getByLabel('Product type').locator('option:checked')).toHaveText('Kit shirt');
});

test('설정_화면이_모바일에서_가로로_넘치지_않는다', async ({ page }) => {
  await page.setViewportSize({ width: 375, height: 800 });
  const overflow = () => page.evaluate(() => document.documentElement.scrollWidth - innerWidth);
  for (const [path, button] of [
    ['/admin/categories', 'Add Category'],
    ['/admin/badges', 'Add Badge'],
    ['/admin/players', 'Add Player'],
  ]) {
    await page.goto(path);
    await expect(page.getByRole('main').getByRole('row').first()).toBeVisible();
    expect(await overflow()).toBeLessThanOrEqual(0);
    const dialog = await openDialog(page, button);
    expect(await dialog.evaluate((element) => element.scrollWidth - element.clientWidth)).toBeLessThanOrEqual(0);
  }
});
