// Two pictures for each question to Tony. Every story says what an app might expect. Tony hasn't confirmed any of them.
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

story('PR33: the app says keep the cached rows, and they are kept', async (s, page) => {
  let before;
  await s.when('open the report', () => go(page, 'Cached report'));
  await s.then('one row', () => expect(rows(page)).toHaveCount(1));
  before = await rows(page).first().innerText();
  await picture(page, 'pr33-1');
  await s.when('go to the inventory', () => go(page, 'Inventory'));
  await s.when('come back to the report', () => go(page, 'Cached report'));
  await picture(page, 'pr33-2');
  await s.then(`the same time as before: ${before}`, () => expect(rows(page).first()).toHaveText(before));
});

story('PR35: every page belongs to the bills that I asked for', async (s, page) => {
  await s.when('open the open bills', () => go(page, 'Open bills'));
  await s.then('open bills 1 and 2', () => expect(rows(page)).toHaveText(['open bill 1', 'open bill 2']));
  await s.when('click Next', async () => { await page.locator('[data-rad-type="pagination-next"]').click(); await page.waitForTimeout(1200); });
  await s.then('open bills 3 and 4', () => expect(rows(page)).toHaveText(['open bill 3', 'open bill 4']));
  await s.when('go to the paid bills', () => go(page, 'Paid bills'));
  await s.then('paid bills 1 and 2', () => expect(rows(page)).toHaveText(['paid bill 1', 'paid bill 2']));
  await picture(page, 'pr35-1');
  await s.when('click Next', async () => { await page.locator('[data-rad-type="pagination-next"]').click(); await page.waitForTimeout(1200); });
  await picture(page, 'pr35-2');
  await s.then('paid bills 3 and 4', () => expect(rows(page)).toHaveText(['paid bill 3', 'paid bill 4']));
});

story('PR36: the filter that I typed in a container is still there when I come back', async (s, page) => {
  const status = page.locator('#control-status');
  await s.when('open the container', () => go(page, 'Bills container'));
  await s.then('the filter "all"', () => expect(status).toHaveValue('all'));
  await s.when('type "paid" as the status', async () => { await status.click(); await status.press('ControlOrMeta+a'); await status.pressSequentially('paid', { delay: 200 }); await page.waitForTimeout(1500); });
  await s.then('the filter "paid" and 4 bills', async () => { await expect(status).toHaveValue('paid'); await expect(rows(page)).toHaveCount(4); });
  await picture(page, 'pr36-1');
  await s.when('go to the inventory', () => go(page, 'Inventory'));
  await s.when('come back to the container', () => go(page, 'Bills container'));
  await picture(page, 'pr36-2');
  await s.then('the filter "paid"', () => expect(status).toHaveValue('paid'));
});

story('PR37: I can leave a form after I saved it, also if the form empties a box after the save', async (s, page) => {
  await s.when('open the task', () => go(page, 'Task'));
  await s.when('type "ask for Ann" as the note', () => box(page, ':task/note').pressSequentially('ask for Ann', { delay: 80 }));
  await picture(page, 'pr37-1');
  await s.when('click Save', async () => { await page.locator('[data-rad-action="save"]').first().click(); await page.waitForTimeout(1500); });
  await s.then('an empty note, because the form empties it after a save', () => expect(box(page, ':task/note')).toHaveValue(''));
  await s.when('click Inventory', () => go(page, 'Inventory'));
  await picture(page, 'pr37-2');
  await s.then('no "You have unsaved changes"', () => expect(page.locator('[data-rad-type="route-denied-modal"]')).toHaveCount(0));
});
