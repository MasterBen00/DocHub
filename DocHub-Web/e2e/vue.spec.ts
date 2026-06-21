import { expect, test } from '@playwright/test'

test('redirects unauthenticated users to the sign-in screen', async ({ page }) => {
  await page.goto('/')
  await expect(page).toHaveURL(/\/login$/)
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Welcome to DocHub')
})

test('shows the magic-link email form', async ({ page }) => {
  await page.goto('/login')
  await expect(page.getByPlaceholder('you@company.com')).toBeVisible()
  await expect(page.getByRole('button', { name: /send magic link/i })).toBeVisible()
})
