import { expect, type Page, type Response } from '@playwright/test'

export type LoginRole = 'admin' | 'report_viewer'

export interface ExpectedApiError {
  method: string
  path: string
  status: number
}

export interface IssueMonitor {
  readonly issues: string[]
  expectApiError<T>(expected: ExpectedApiError, action: () => Promise<T>): Promise<T>
  assertClean(): void
}

const credentials: Record<LoginRole, { username: string; password: string }> = {
  admin: { username: 'admin', password: '123456' },
  report_viewer: { username: 'report_viewer', password: '123456' },
}

export async function loginAs(page: Page, role: LoginRole): Promise<void> {
  const account = credentials[role]
  await page.goto('/login')
  await page.getByPlaceholder('请输入用户名').fill(account.username)
  await page.getByPlaceholder('请输入密码').fill(account.password)
  await page.getByRole('button', { name: '登录' }).click()
  await expect(page).toHaveURL(/dashboard/)
}

export function uniqueName(prefix: string): string {
  return `${prefix}-${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 8)}`
}

export function monitorUnexpectedIssues(page: Page): IssueMonitor {
  const issues: string[] = []
  const networkConsoleAllowances = new Map<string, number>()
  let expectedWindow: (ExpectedApiError & { matches: number }) | null = null

  const responseKey = (url: string, status: number) => `${new URL(url, page.url()).pathname}:${status}`

  page.on('pageerror', (error) => issues.push(`pageerror: ${error.message}`))
  page.on('console', (message) => {
    if (message.type() !== 'error') return
    const text = message.text()
    const statusMatch = text.match(/\b([45]\d{2})\b/)
    const locationUrl = message.location().url
    if (text.includes('Failed to load resource') && statusMatch && locationUrl) {
      const key = responseKey(locationUrl, Number(statusMatch[1]))
      const remaining = networkConsoleAllowances.get(key) ?? 0
      if (remaining > 0) {
        if (remaining === 1) networkConsoleAllowances.delete(key)
        else networkConsoleAllowances.set(key, remaining - 1)
        return
      }
    }
    issues.push(`console: ${text}`)
  })
  page.on('response', (response: Response) => {
    if (!response.url().includes('/api/') || response.status() < 400) return
    const key = responseKey(response.url(), response.status())
    networkConsoleAllowances.set(key, (networkConsoleAllowances.get(key) ?? 0) + 1)
    const method = response.request().method()
    if (expectedWindow
      && response.status() === expectedWindow.status
      && method === expectedWindow.method.toUpperCase()
      && new URL(response.url()).pathname === expectedWindow.path) {
      expectedWindow.matches += 1
      return
    }
    issues.push(`api: ${response.status()} ${method} ${new URL(response.url()).pathname}`)
  })

  return {
    issues,
    async expectApiError<T>(expected, action) {
      if (expectedWindow) throw new Error('Expected API error windows cannot overlap')
      expectedWindow = { ...expected, method: expected.method.toUpperCase(), matches: 0 }
      try {
        const result = await action()
        await page.waitForTimeout(100)
        expect(expectedWindow.matches).toBe(1)
        return result
      } finally {
        expectedWindow = null
      }
    },
    assertClean() {
      expect(issues).toEqual([])
    },
  }
}
