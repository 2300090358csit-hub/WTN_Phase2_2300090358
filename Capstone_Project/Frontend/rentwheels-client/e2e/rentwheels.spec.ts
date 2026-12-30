import { test, expect } from '@playwright/test';

test.describe('RentWheels smoke & auth flows', () => {
  test('home page renders hero search form and brand', async ({ page }) => {
    await page.goto('/');
    await expect(page.getByText('RentWheels').first()).toBeVisible();
    await expect(page.getByRole('button', { name: /Find Available Vehicles/i })).toBeVisible();
  });

  test('login page provides quick demo buttons and validation', async ({ page }) => {
    await page.goto('/login');
    await expect(page.getByText('Sign in to RentWheels')).toBeVisible();
    await page.getByRole('button', { name: 'Customer' }).click();
    await expect(page.locator('input[type="email"]')).toHaveValue('customer@rentwheels.com');
  });

  test('vehicles page renders filter bar', async ({ page }) => {
    await page.goto('/vehicles');
    await expect(page.getByText('Explore Our Fleet')).toBeVisible();
    await expect(page.getByRole('button', { name: 'Reset' })).toBeVisible();
  });
});
