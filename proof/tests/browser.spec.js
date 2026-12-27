// The story in a real browser, against the demo's real web server. The name in the database is read directly from
// Datomic, through a port that the app does not use. Records the same rows as without_browser.clj.
const fs = require('fs'); const path = require('path');
const { test, expect } = require('@playwright/test');
const out = path.join(__dirname, '..', 'out'); const rows = [];
const db = async (what) => JSON.parse(await (await fetch(`http://127.0.0.1:3001/${what}`)).text());
const nav = (page, label) => page.locator(`[data-rad-type="nav-button"][data-label="${label}"]`);
const box = (page) => page.locator('[data-rad-type="form-field"][data-rad-field=":account/name"] input');
const idle = async (page) => { await page.waitForLoadState('networkidle'); await page.waitForTimeout(700); };
const open = async (page, form) => { await page.goto('/'); await nav(page, form).click(); await expect(box(page)).toBeVisible(); await idle(page); };
const type = async (page, text) => { await box(page).click(); await box(page).press('ControlOrMeta+a'); await box(page).pressSequentially(text, { delay: 30 }); await box(page).blur(); await idle(page); };
const save = async (page) => { await page.locator('[data-rad-action="save"]').click(); await idle(page); };

async function look(page, arm, step) {
  const r = [arm, step, await box(page).inputValue(), await page.locator('[data-story="unsaved"]').innerText(), await db('name')];
  rows.push(r);
  // For the picture only: the name in the database, below the page.
  await page.evaluate((n) => { let d = document.getElementById('in-db') || document.body.appendChild(Object.assign(document.createElement('div'), { id: 'in-db' }));
    d.style.cssText = 'position:fixed;left:0;right:0;bottom:0;padding:12px;background:#173f5f;color:#fff;font:600 17px monospace;white-space:pre'; d.textContent = `In the database: "${n}"`; }, r[4]);
  fs.mkdirSync(path.join(out, 'pictures'), { recursive: true });
  await page.screenshot({ path: path.join(out, 'pictures', `${arm}-${step}.png`.replace(/ /g, '-')) });
  await page.evaluate(() => document.getElementById('in-db').remove());
}
async function leave(page, arm) {
  await nav(page, 'Inventory').click(); await idle(page);
  const refused = await page.locator('[data-rad-type="route-denied-modal"]').isVisible();
  const left = await page.locator('[data-rad-type="report"]').first().isVisible();
  expect(refused, 'either refused or left').toBe(!left);
  rows.push([arm, 'leave', refused ? 'refused' : 'allowed']);
  await page.screenshot({ path: path.join(out, 'pictures', `${arm}-leave.png`.replace(/ /g, '-')) });
}
for (const [arm, form, typed] of [['message', 'Customer (message only)', 'Sally Ann'], ['tidy', 'Customer', '  Sally Ann ']]) {
  test(`${arm}: save, save again, reload`, async ({ page }) => {
    await db('reset'); await open(page, form); await look(page, arm, 'opened');
    await type(page, typed); await save(page); await look(page, arm, 'saved');
    await save(page); await look(page, arm, 'saved again');
    await open(page, form); await look(page, arm, 'reloaded');
  });
  test(`${arm}: save, then leave`, async ({ page }) => { await db('reset'); await open(page, form); await type(page, typed); await save(page); await leave(page, arm); });
}
test('not saved: type, then leave', async ({ page }) => {
  await db('reset'); await open(page, 'Customer'); await type(page, 'Sara'); await look(page, 'not saved', 'typed'); await leave(page, 'not saved');
});
test.afterAll(() => { fs.mkdirSync(out, { recursive: true }); fs.writeFileSync(path.join(out, 'browser.txt'), rows.map((r) => '[' + r.map((x) => JSON.stringify(x)).join(' ') + ']\n').join('')); });
