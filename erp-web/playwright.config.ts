import { defineConfig } from '@playwright/test'

const port = Number(process.env.E2E_PORT ?? 5175)
const baseURL = `http://127.0.0.1:${port}`

export default defineConfig({
  testDir: './e2e',
  testMatch: ['erp.spec.ts', 'catalog.spec.ts', 'bom.spec.ts', 'visual-matrix.spec.ts'],
  timeout: 30_000,
  fullyParallel: false,
  workers: 1,
  reporter: 'list',
  snapshotPathTemplate: '{testDir}/baselines/reference/{arg}{ext}',
  use: {
    baseURL,
    browserName: 'chromium',
    channel: 'chrome',
    locale: 'zh-CN',
    timezoneId: 'Asia/Shanghai',
    colorScheme: 'light',
    reducedMotion: 'reduce',
    screenshot: 'only-on-failure',
    trace: 'retain-on-failure',
  },
  webServer: {
    command: `npm run dev -- --port ${port}`,
    url: `${baseURL}/login`,
    reuseExistingServer: false,
    timeout: 60_000,
  },
})
