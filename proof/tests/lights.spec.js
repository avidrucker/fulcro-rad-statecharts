// Issue 50: the two lights in a real browser, against the demo's real server. "In the database" is read directly from
// Datomic, through a port that the app does not use. After each step, both lights are compared with what is really so.
const fs = require('fs'); const path = require('path'); const { test, expect } = require('@playwright/test');
const out = path.join(__dirname, '..', 'out'); const pics = path.join(out, 'pictures'); fs.mkdirSync(pics, { recursive: true });
const rows = [];
const db = async (what, data) => (await fetch(`http://127.0.0.1:3001/${what}`, { method: 'POST', body: JSON.stringify(data) })).json();
const el = (page, s) => page.locator(`[data-story="${s}"]`);
const box = (page, f) => (f === 'name' ? el(page, 'name') : el(page, 'password').locator('input'));
const key = { name: 'account/name', password: 'password/hashed-value' };
const type = async (page, f, text) => { const b = box(page, f); await b.click(); await b.press('ControlOrMeta+a'); await b.pressSequentially(text, { delay: 60 }); await b.blur(); await page.waitForTimeout(150); };
// What to do with a save: { wait } holds the request, { lose: 'after' } lets the server store it and then breaks the connection, { lose: 'before' } breaks it first.
async function onSave(page, how) {
  let go; const gate = new Promise((r) => { go = r; });
  await page.unroute('**/api').catch(() => {});
  await page.route('**/api', async (route) => {
    if (!(route.request().postData() || '').includes('save-form')) return route.continue();
    if (how.wait) await gate;
    if (how.lose === 'before') return route.abort();
    const answer = await route.fetch(); if (how.lose === 'after') return route.abort();
    return route.fulfill({ response: answer });
  }); return go;
}
async function look(page, id, step, want) {
  const lit = async (w) => page.locator(`[data-light="${w}"]`).getAttribute('data-lit');
  const r = { front: await lit('front'), back: await lit('back'), user: await el(page, 'user').innerText(), today: await el(page, 'today').innerText() };
  const shown = {}, stored = {}; for (const f of Object.keys(key)) { shown[f] = await box(page, f).inputValue(); stored[f] = await db('stored', key[f]); }
  rows.push([id, step, r.front, r.back, r.user, r.today, shown, stored]);
  await page.evaluate((t) => { const d = document.body.appendChild(Object.assign(document.createElement('div'), { id: 'in-db', textContent: t })); d.style.cssText = 'position:fixed;left:0;right:0;bottom:0;padding:10px;background:#173f5f;color:#fff;font:600 16px monospace;white-space:pre'; }, `In the database: name "${stored.name}"   password "${stored.password}"`);
  await page.screenshot({ path: path.join(pics, `${id}-${step}.png`.replace(/[^a-z0-9.]+/gi, '-')) }); await page.evaluate(() => document.getElementById('in-db').remove());
  const same = JSON.stringify(shown) === JSON.stringify(stored);
  if (r.front === 'green' && r.back === 'green') expect(same, 'two green lights only if the screen and the database are the same').toBe(true);
  expect([r.front, r.back], step).toEqual(want);
}
test.beforeEach(async ({ page }) => {
  await db('reset', { 'account/name': 'Sally', 'password/hashed-value': 'old-pass' });
  await page.goto('/');
  await page.locator('[data-label="Two lights"]').click(); await expect(box(page, 'name')).toHaveValue('Sally'); await page.waitForTimeout(400);
});
const save = async (page) => { await el(page, 'save').click(); await page.waitForTimeout(300); };
const done = async (page) => { await page.waitForTimeout(900); };

test('an ordinary save', async ({ page }) => {
  const go = await onSave(page, { wait: true }); await look(page, 'ordinary', 'opened', ['green', 'green']);
  await type(page, 'name', 'Sally Ann'); await look(page, 'ordinary', 'typed', ['green', 'red']);
  await save(page); await look(page, 'ordinary', 'saving', ['green', 'yellow']);
  go(); await done(page); await look(page, 'ordinary', 'saved', ['green', 'green']);
});
test('the app tidies the name', async ({ page }) => {
  await el(page, 'after').selectOption('tidy'); await type(page, 'name', '  Sally Ann '); await save(page); await done(page);
  await look(page, 'tidy', 'saved', ['green', 'red']);
  await save(page); await done(page); await look(page, 'tidy', 'saved again', ['green', 'green']);
});
for (const [mode, during, after] of [['lose', ['red', 'yellow'], ['red', 'green']], ['hold', ['yellow', 'yellow'], ['green', 'red']]])
  test(`typing during a save, ${mode}`, async ({ page }) => {
    await el(page, 'during-save').selectOption(mode); const go = await onSave(page, { wait: true });
    await type(page, 'name', 'Sally A'); await save(page); await type(page, 'name', 'Sally Ann'); await look(page, `typing-${mode}`, 'during', during);
    go(); await done(page); await look(page, `typing-${mode}`, 'after', after);
  });
test('typing during a save, in a box that writes to the data', async ({ page }) => {
  const go = await onSave(page, { wait: true }); await type(page, 'password', 'one'); await save(page); await type(page, 'password', 'one-two');
  await look(page, 'typing-direct', 'during', ['green', 'yellow']); go(); await done(page); 
  // The server's answer has this field, and replaces what was typed. The lights are right, but the user's text is gone.
  await look(page, 'typing-direct', 'after', ['green', 'green']); expect(await box(page, 'password').inputValue()).toBe('one');
});
for (const lose of ['after', 'before']) test(`no answer, ${lose} the server stored it`, async ({ page }) => {
  await onSave(page, { lose }); await type(page, 'name', 'Sally Ann'); await save(page); await done(page); await look(page, `no-answer-${lose}`, 'no answer', ['green', 'yellow']);
});
// Only measures: does a box keep every letter when the user types fast? See concern C-6.
test('fast typing, measured', async ({ page }) => {
  const text = 'Sally Ann Smith';
  for (const f of ['name', 'password']) for (const delay of [0, 20, 60, 120]) {
    let wrong = 0, seen = ''; for (let i = 0; i < 10; i++) {
      const b = box(page, f); await b.click(); await b.press('ControlOrMeta+a'); await b.pressSequentially(text, { delay }); await page.waitForTimeout(150);
      const v = await b.inputValue(); if (v !== text) { wrong++; seen = v; }
    }
    rows.push(['fast typing', f, `${delay} ms between letters`, `${wrong} of 10 wrong`, seen]);
  }
});
test.afterAll(() => fs.appendFileSync(path.join(out, 'lights.txt'), rows.map((r) => JSON.stringify(r) + '\n').join('')));
