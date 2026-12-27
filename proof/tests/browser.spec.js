// The stories in stories.json, in a real browser, against the demo's real web server. What is stored is read directly
// from Datomic, through a port that the app does not use. Records the same rows as without_browser.clj.
const fs = require('fs'); const path = require('path');
const { test, expect } = require('@playwright/test');
const { fields, start, stories } = require('../stories.json');
const out = path.join(__dirname, '..', 'out'); const rows = [];
const db = async (what, data) => (await fetch(`http://127.0.0.1:3001/${what}`, { method: 'POST', body: JSON.stringify(data) })).json();
const nav = (page, label) => page.locator(`[data-rad-type="nav-button"][data-label="${label}"]`);
const box = (page, f) => page.locator(`[data-rad-type="form-field"][data-rad-field=":${fields[f]}"] input`);
const idle = async (page) => { await page.waitForLoadState('networkidle'); await page.waitForTimeout(500); };
const file = (name) => { const d = path.join(out, 'pictures'); fs.mkdirSync(d, { recursive: true }); return path.join(d, name.replace(/[^a-z0-9.]+/gi, '-')); };

async function open(page, afterSave) {
  await page.goto('/'); await page.locator('[data-story="after-save"]').selectOption(afterSave);
  await nav(page, 'Customer').click(); await expect(box(page, 'name')).toBeVisible(); await idle(page);
}
async function look(page, id, step) {
  const unsaved = await page.locator('[data-story="unsaved"]').innerText(); const stored = {};
  for (const f of Object.keys(fields)) { stored[f] = await db('stored', fields[f]); rows.push([id, step, f, await box(page, f).inputValue(), unsaved, stored[f]]); }
  // For the picture only: what is stored, below the page.
  await page.evaluate((t) => { const d = document.body.appendChild(Object.assign(document.createElement('div'), { id: 'in-db', textContent: t }));
    d.style.cssText = 'position:fixed;left:0;right:0;bottom:0;padding:12px;background:#173f5f;color:#fff;font:600 17px monospace;white-space:pre'; },
  'In the database: ' + Object.entries(stored).map(([f, v]) => `${f} "${v}"`).join('   '));
  await page.screenshot({ path: file(`${id}-${step}.png`) });
  await page.evaluate(() => document.getElementById('in-db').remove());
}
const act = {
  save: async (page) => { await page.locator('[data-rad-action="save"]').click(); await idle(page); },
  reload: async (page, story) => open(page, story.after_save),
  leave: async (page, story) => {
    await nav(page, 'Inventory').click(); await idle(page);
    const refused = await page.locator('[data-rad-type="route-denied-modal"]').isVisible();
    expect(refused, 'either refused or left').toBe(!(await page.locator('[data-rad-type="report"]').first().isVisible()));
    rows.push([story.id, 'leave', refused ? 'refused' : 'allowed']); await page.screenshot({ path: file(`${story.id}-leave.png`) });
  },
};
for (const story of stories) story.runs.forEach((steps, n) => test(`${story.id}, run ${n + 1}`, async ({ page }) => {
  await db('reset', Object.fromEntries(Object.entries(start).map(([f, v]) => [fields[f], v])));
  await open(page, story.after_save);
  for (const s of steps) {
    if (s.type) { const b = box(page, s.type); await b.click(); await b.press('ControlOrMeta+a'); await b.pressSequentially(s.text, { delay: 25 }); await b.blur(); await idle(page); }
    else await act[s.do](page, story);
    if (s.look) await look(page, story.id, s.look);
  }
}));
test.afterAll(() => { fs.mkdirSync(out, { recursive: true }); fs.writeFileSync(path.join(out, 'browser.txt'), rows.map((r) => JSON.stringify(r) + '\n').join('')); });
