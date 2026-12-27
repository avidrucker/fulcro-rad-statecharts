// The stories in reports.json, in a real browser, against the demo's real web server. The tickets in the database are
// read directly from Datomic, through a port that the app does not use. Records the same rows as reports_without_browser.clj.
const fs = require('fs'); const path = require('path');
const { test, expect } = require('@playwright/test');
const { start, stories } = require('../reports.json');
const out = path.join(__dirname, '..', 'out'); const rows = [];
const db = async (what, data) => (await fetch(`http://127.0.0.1:3001/${what}`, { method: 'POST', body: data ? JSON.stringify(data) : '' })).json();
const nav = (page, label) => page.locator(`[data-rad-type="nav-button"][data-label="${label}"]`);
const idle = async (page) => { await page.waitForLoadState('networkidle'); await page.waitForTimeout(600); };
const filter = (page) => page.locator('#control-status');
const title = (page) => page.locator('[data-rad-type="report-title"]');
const info = (page) => page.locator('[data-rad-type="pagination-info"]');
const act = {
  open: async (page, s, story) => {
    await page.locator('[data-story="screen"]').selectOption(story.screen); await page.locator('[data-story="link"]').fill(s.link || '');
    await nav(page, 'Open').click(); await expect(title(page)).toHaveText(/^Tickets/);
  },
  filter: async (page, s) => { await filter(page).click(); await filter(page).press('ControlOrMeta+a'); await filter(page).pressSequentially(s.text, { delay: 300 }); },
  next: async (page) => page.locator('[data-rad-type="pagination-next"]').click(),
  leave: async (page) => { await nav(page, 'Inventory').click(); await expect(title(page)).toHaveText('Inventory Report'); },
  add: async (page, s) => { await db('add-tickets', [s.ticket]); },
};
for (const story of stories) test(story.id, async ({ page }) => {
  await db('reset-tickets', start); await page.goto('/'); await expect(nav(page, 'Open')).toBeVisible();
  for (const s of story.steps) {
    await act[s.do](page, s, story); await idle(page);
    if (!s.look) continue;
    const pages = (await info(page).count()) ? (await info(page).innerText()).replace('Page ', '') : '1 of 1';
    rows.push([story.id, s.look, await filter(page).inputValue(), await page.locator('[data-rad-type="report-row"]').allInnerTexts(), pages, await db('tickets')]);
    const d = path.join(out, 'pictures'); fs.mkdirSync(d, { recursive: true });
    await page.screenshot({ path: path.join(d, `${story.id}-${s.look}.png`.replace(/[^a-z0-9.]+/gi, '-')) });
  }
});
test.afterAll(() => { fs.mkdirSync(out, { recursive: true }); fs.writeFileSync(path.join(out, 'reports.txt'), rows.map((r) => JSON.stringify(r) + '\n').join('')); });
