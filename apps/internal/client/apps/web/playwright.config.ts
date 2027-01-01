import { defineConfig, devices } from '@playwright/test';

/** 스토어와 가짜 결제 서버는 미리 켜 두어야 한다. 화면은 꺼져 있을 때만 켠다. */
export default defineConfig({
  testDir: './e2e',
  forbidOnly: !!process.env.CI,
  retries: 0,
  reporter: process.env.CI ? [['list'], ['html', { open: 'never' }]] : 'list',
  use: {
    baseURL: 'http://localhost:3000',
    locale: 'en-GB',
    trace: 'retain-on-failure',
  },
  projects: [
    { name: 'store', testIgnore: 'admin/**', use: { ...devices['Desktop Chrome'] } },
    // 관리자가 상품과 재고를 바꾸면 상품 수를 확인하는 고객 테스트가 실패하므로 나중에 실행한다.
    { name: 'admin', testMatch: 'admin/**', dependencies: ['store'], use: { ...devices['Desktop Chrome'] } },
  ],
  webServer: {
    command: 'npm run start',
    url: 'http://localhost:3000',
    reuseExistingServer: true,
  },
});
