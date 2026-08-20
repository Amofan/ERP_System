import { defineConfig } from '@playwright/test'

export default defineConfig({
  testDir: './e2e',
  testMatch: 'real-adapter.spec.ts',
  timeout: 90_000,
  fullyParallel: false,
  workers: 1,
  reporter: 'list',
  outputDir: 'test-results/real-adapter',
  snapshotPathTemplate: '{testDir}/baselines/reference/{arg}{ext}',
  use: {
    baseURL: 'http://127.0.0.1:5174',
    browserName: 'chromium',
    channel: 'chrome',
    locale: 'zh-CN',
    timezoneId: 'Asia/Shanghai',
    colorScheme: 'light',
    reducedMotion: 'reduce',
    screenshot: 'only-on-failure',
    trace: 'retain-on-failure',
  },
  webServer: [
    {
      command: 'mvn spring-boot:test-run -Dspring-boot.run.profiles=test -Dspring-boot.run.arguments=--server.port=18080',
      cwd: '../erp-server',
      url: 'http://127.0.0.1:18080/actuator/health',
      reuseExistingServer: false,
      timeout: 120_000,
    },
    {
      command: 'npm run dev -- --mode real-e2e --port 5174',
      url: 'http://127.0.0.1:5174/login',
      reuseExistingServer: false,
      timeout: 60_000,
    },
  ],
})
