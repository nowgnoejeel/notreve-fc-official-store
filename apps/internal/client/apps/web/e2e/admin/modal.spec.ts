import { expect, test } from '@playwright/test';

import { loginAsAdmin } from '../support';

// 화면 없이 실행하면 스크롤 막대를 숨기므로, Windows처럼 자리를 차지하게 한다.
test.use({ launchOptions: { ignoreDefaultArgs: ['--hide-scrollbars'] } });

test('스크롤_막대를_눌러도_창이_닫히지_않는다', async ({ page }) => {
  await page.setViewportSize({ width: 1200, height: 500 });
  await page.route('**/api/admin/stocks/*/changes?*', (route) => {
    const items = Array.from({ length: 24 }, (_, index) => ({
      id: index + 1,
      type: 'RECEIPT',
      reason: 'Delivery received',
      quantity: 1,
      onHandAfter: 24 - index,
      reservedAfter: 0,
      createdAt: '2027-01-01T09:00:00Z',
    }));
    return route.fulfill({ json: { items, page: 0, pageSize: 24, totalCount: 24 } });
  });
  await loginAsAdmin(page);
  await page.goto('/admin/stock');
  await page.getByRole('button', { name: /^History / }).first().click();
  const dialog = page.getByRole('dialog', { name: 'Stock History' });
  await expect(dialog.getByRole('row')).toHaveCount(25);
  // 열리는 움직임이 끝난 뒤의 위치를 쓴다.
  await dialog.evaluate((element) => Promise.all(element.getAnimations().map(({ finished }) => finished)));
  const box = (await dialog.boundingBox())!;

  await page.mouse.click(box.x + box.width - 6, box.y + box.height / 2);
  await page.waitForTimeout(300);
  await expect(dialog).toBeVisible();

  // 바깥을 누르면 닫힌다.
  await page.mouse.click(box.x - 20, box.y + box.height / 2);
  await expect(dialog).toHaveCount(0);
});
