// Issue 13: does typing in a field run the form's own code?
//
// The demo's invoice form says: a line's subtotal is quantity times price, the invoice's total is the sum of the
// subtotals, and picking an item fills in its price. The form does this in its `:derive-fields` and `:on-change`
// triggers. The browser, the web server and the database are real.
//
//   CONTROL - passes if typing works at all.
//   PROVE   - passes only if typing also runs the form's own code.
const { test, expect } = require('@playwright/test');
const { Story, field, input } = require('./story');

const row = (page, customer) => page.locator('[data-rad-type="report-row"]').filter({ hasText: customer });
const total = (page, customer) => row(page, customer).first().locator('[data-rad-column=":invoice/total"]').first();

async function openInvoices(page) {
  await page.locator('[data-rad-type="nav-button"][data-label="Invoices"]').click();
  await expect(row(page, 'Barbara')).toHaveCount(1);
}

async function openInvoice(page, customer) {
  await row(page, customer).first().locator('a[data-rad-type="form-link"]').click();
  await expect(input(page, ':line-item/quantity')).toBeVisible();
  await expect.poll(() => input(page, ':line-item/item').locator('option').count()).toBeGreaterThan(1);
}

async function type(page, key, text) {
  await input(page, key).click();
  await input(page, key).press('ControlOrMeta+a');
  await input(page, key).pressSequentially(text, { delay: 150 });
}

const number = (page, key) => async () => parseFloat(await input(page, key).inputValue());
const save = (page) => page.locator('[data-rad-action="save"]').click();

test('CONTROL: a typed quantity is shown and saved', async ({ page }) => {
  const s = new Story(page, 'CONTROL: a typed quantity is shown and saved');
  await page.goto('/');
  await s.when('open the list of invoices', () => openInvoices(page));
  await s.when("open Sam's invoice", () => openInvoice(page, 'Sam'));
  await s.when('type 3 in the quantity of the first line', () => type(page, ':line-item/quantity', '3'));
  await s.then('quantity 3', () => expect.poll(number(page, ':line-item/quantity')).toBe(3));
  await s.when('press Save', () => save(page));
  await s.when('go back to the list', () => openInvoices(page));
  await s.when("open Sam's invoice again", () => openInvoice(page, 'Sam'));
  await s.then('quantity 3, which came from the server', () => expect.poll(number(page, ':line-item/quantity')).toBe(3));
  s.finish();
});

test('PROVE: a typed quantity changes the subtotal and the total', async ({ page }) => {
  const s = new Story(page, 'PROVE: a typed quantity changes the subtotal and the total');
  await page.goto('/');
  await s.when('open the list of invoices', () => openInvoices(page));
  await s.when("open Barbara's invoice: 10 Building Blocks at 20", () => openInvoice(page, 'Barbara'));
  await s.then('total 200', () => expect.poll(number(page, ':invoice/total')).toBe(200));
  await s.when('type 12 in the quantity', () => type(page, ':line-item/quantity', '12'));
  await s.then('subtotal 240, because 12 times 20 is 240', () => expect.poll(number(page, ':line-item/subtotal')).toBe(240));
  await s.then('total 240', () => expect.poll(number(page, ':invoice/total')).toBe(240));
  s.finish();
});

test('PROVE: the saved total fits the saved quantity', async ({ page }) => {
  const s = new Story(page, 'PROVE: the saved total fits the saved quantity');
  await page.goto('/');
  await s.when('open the list of invoices', () => openInvoices(page));
  await s.then("Sally's invoice for 6 Robots at 89.99 has total $539.94", () => expect(total(page, 'Sally')).toHaveText('$539.94'));
  await s.when('open that invoice', () => openInvoice(page, 'Sally'));
  await s.when('type 7 in the quantity', () => type(page, ':line-item/quantity', '7'));
  await s.when('press Save', () => save(page));
  await s.when('go back to the list', () => openInvoices(page));
  await s.then('total $629.93 in the list, because 7 times 89.99 is 629.93', () => expect(total(page, 'Sally')).toHaveText('$629.93'));
  s.finish();
});

test('PROVE: picking an item fills in its price', async ({ page }) => {
  const s = new Story(page, 'PROVE: picking an item fills in its price');
  await page.goto('/');
  await s.when('open the list of invoices', () => openInvoices(page));
  await s.when("open Barbara's invoice: 10 Building Blocks at 20", () => openInvoice(page, 'Barbara'));
  await s.when('pick the item Hammer, which costs 14.99', async () => {
    const value = await input(page, ':line-item/item').locator('option', { hasText: 'Hammer' }).getAttribute('value');
    await input(page, ':line-item/item').selectOption(value);
  });
  await s.then('Hammer as the item', () => expect(input(page, ':line-item/item').locator('option:checked')).toContainText('Hammer'));
  await s.then('price 14.99', () => expect.poll(number(page, ':line-item/quoted-price')).toBe(14.99));
  await s.then('subtotal 149.9, because 10 times 14.99 is 149.9', () => expect.poll(number(page, ':line-item/subtotal')).toBe(149.9));
  s.finish();
});

test('PROVE: an invalid email shows a message while typing', async ({ page }) => {
  const s = new Story(page, 'PROVE: an invalid email shows a message while typing');
  await page.goto('/');
  await s.when('press New Account', async () => {
    await page.locator('[data-rad-type="nav-button"][data-label="New Account"]').click();
    await expect(input(page, ':account/email')).toBeVisible();
  });
  await s.when('type Zoe as the name', () => type(page, ':account/name', 'Zoe'));
  await s.then('no message yet', () => expect(field(page, ':account/email').locator('[data-rad-type="field-error"]')).toHaveCount(0));
  await s.when('type bob@example.com as the email, which must start with zoe', () => type(page, ':account/email', 'bob@example.com'));
  await s.then('a message at the email', () => expect(field(page, ':account/email').locator('[data-rad-type="field-error"]')).toBeVisible());
  s.finish();
});
