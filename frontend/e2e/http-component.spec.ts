import { test, expect } from '@playwright/test';

test('components can be created and saved when randomUUID is unavailable', async ({ page }) => {
  await page.addInitScript(() => {
    Object.defineProperty(Crypto.prototype, 'randomUUID', { value: undefined, configurable: true });
  });
  const errors: string[] = [];
  page.on('pageerror', error => errors.push(error.message));
  await page.goto('/');
  await page.getByRole('button', { name: 'Configuration', exact: true }).click();
  const names = ['HTTP_COMPAT_A', 'HTTP_COMPAT_B'];
  for (const name of names) {
    await page.getByRole('button', { name: '+ Add component', exact: true }).click();
    const editor = page.getByRole('dialog', { name: 'Component editor', exact: true });
    await expect(editor).toBeVisible();
    await editor.getByLabel('Exact object name *', { exact: true }).fill(name);
    await editor.getByRole('button', { name: 'Apply component', exact: true }).click();
    await expect(editor).not.toBeVisible();
  }
  const saved = page.waitForResponse(response =>
    response.url().endsWith('/api/configuration') && response.request().method() === 'PUT');
  await page.getByRole('button', { name: 'Save configuration', exact: true }).click();
  expect((await saved).ok()).toBe(true);
  await page.reload();
  await page.getByRole('button', { name: 'Configuration', exact: true }).click();
  const configuration = await (await page.request.get('/api/configuration')).json();
  const components = configuration.data.components.filter((c: { name: string }) => names.includes(c.name));
  expect(components).toHaveLength(2);
  expect(new Set(components.map((c: { id: string }) => c.id)).size).toBe(2);
  for (const component of components) {
    expect(component.id).toMatch(/^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/);
    await expect(page.getByText(component.name, { exact: true })).toBeVisible();
  }
  expect(errors).toEqual([]);
});
