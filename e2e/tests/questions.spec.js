// The pictures for issue 12. The stories say what an app might expect. Tony hasn't confirmed them.
const fs = require('fs');
const path = require('path');
const { test, expect } = require('@playwright/test');
const { Story } = require('./story');

const nav = (page, label) => page.locator(`[data-rad-type="nav-button"][data-label="${label}"]`);
const rows = (page) => page.locator('[data-rad-type="report-row"]');
const go = async (page, label) => { await nav(page, label).click(); await page.waitForTimeout(1500); };
const box = (page, k) => page.locator(`[data-rad-type="form-field"][data-rad-field="${k}"] input`).first();
const dir = path.join(__dirname, '..', 'out', 'pictures');

async function picture(page, name) {
  fs.mkdirSync(dir, { recursive: true });
  await page.evaluate(() => { const c = document.getElementById('story-caption'); if (c) c.style.visibility = 'hidden'; document.activeElement && document.activeElement.blur(); });
  const top = await page.evaluate(() => document.querySelector('[data-rad-type="nav-bar"]').getBoundingClientRect().bottom);
  await page.screenshot({ path: path.join(dir, name + '.png'), clip: { x: 0, y: top, width: 420, height: 300 } });
  await page.evaluate(() => { const c = document.getElementById('story-caption'); if (c) c.style.visibility = 'visible'; });
}
function story(title, body) {
  test(title, async ({ page }) => { const s = new Story(page, title); await page.goto('/'); await expect(nav(page, 'Invoices')).toBeVisible(); await body(s, page); s.finish(); });
}

const status = (page) => page.locator('#control-status');
async function type(page, value) {
  await status(page).click(); await status(page).press('ControlOrMeta+a'); await status(page).pressSequentially(value, { delay: 200 }); await page.waitForTimeout(1500);
}
const three = (s) => [1, 2, 3].map((n) => `${s} invoice ${n}`);

async function openAndChoose(s, page) {
  await s.when('open the dashboard through a link to the late invoices', () => go(page, 'Dashboard, link to late'));
  await s.then('the filter "late" and the late invoices', async () => { await expect(status(page)).toHaveValue('late'); await expect(rows(page)).toHaveText(three('late')); });
  await s.when('type "paid" as the status', () => type(page, 'paid'));
  await s.then('the filter "paid" and the paid invoices', async () => { await expect(status(page)).toHaveValue('paid'); await expect(rows(page)).toHaveText(three('paid')); });
}

story('CONTROL: without a link, the filter that I typed is still there when I come back', async (s, page) => {
  await s.when('open the dashboard', () => go(page, 'Dashboard'));
  await s.then('the filter "all"', () => expect(status(page)).toHaveValue('all'));
  await s.when('type "paid" as the status', () => type(page, 'paid'));
  await s.when('go to the inventory', () => go(page, 'Inventory'));
  await s.when('come back to the dashboard', () => go(page, 'Dashboard'));
  await s.then('the filter "paid" and the paid invoices', async () => { await expect(status(page)).toHaveValue('paid'); await expect(rows(page)).toHaveText(three('paid')); });
});

story('BACK: after a link, the filter that I typed is still there when I come back', async (s, page) => {
  await openAndChoose(s, page);
  await picture(page, 'issue12-1');
  await s.when('go to the inventory', () => go(page, 'Inventory'));
  await s.when('come back to the dashboard', () => go(page, 'Dashboard'));
  await picture(page, 'issue12-2');
  await s.then('the filter "paid" and the paid invoices', async () => { await expect(status(page)).toHaveValue('paid'); await expect(rows(page)).toHaveText(three('paid')); });
});

story('LINK: a new link to the dashboard sets the filter', async (s, page) => {
  await openAndChoose(s, page);
  await s.when('go to the inventory', () => go(page, 'Inventory'));
  await s.when('open the dashboard through a link to the new invoices', () => go(page, 'Dashboard, link to new'));
  await picture(page, 'issue12-3');
  await s.then('the filter "new" and the new invoices', async () => { await expect(status(page)).toHaveValue('new'); await expect(rows(page)).toHaveText(three('new')); });
});
