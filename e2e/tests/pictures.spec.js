// The other pictures for issue 34. Stories named STORY say what an app might expect, stories named PICTURE only show
// what happens. Run one version's stories with `--grep`.
const fs = require('fs');
const path = require('path');
const { test, expect } = require('@playwright/test');
const { Story } = require('./story');

const nav = (page, label) => page.locator(`[data-rad-type="nav-button"][data-label="${label}"]`);
const rows = (page) => page.locator('[data-rad-type="report-row"]');
const go = async (page, label) => { await nav(page, label).click(); await page.waitForTimeout(1500); };
const box = (page, k) => page.locator(`[data-rad-type="form-field"][data-rad-field="${k}"] input`).first();
const unsaved = (page) => page.locator('[data-story="dirty"]');
const reload = async (page) => { await page.goto('/'); await expect(nav(page, 'Invoices')).toBeVisible(); };
const dir = path.join(__dirname, '..', 'out', 'pictures');

async function picture(page, name) {
  fs.mkdirSync(dir, { recursive: true });
  await page.evaluate(() => { const c = document.getElementById('story-caption'); if (c) c.style.visibility = 'hidden'; document.activeElement && document.activeElement.blur(); });
  const top = await page.evaluate(() => document.querySelector('[data-rad-type="nav-bar"]').getBoundingClientRect().bottom);
  await page.screenshot({ path: path.join(dir, name + '.png'), clip: { x: 0, y: top, width: 420, height: Math.min(560, 640 - top) } });
  await page.evaluate(() => { const c = document.getElementById('story-caption'); if (c) c.style.visibility = 'visible'; });
}
function story(title, body) {
  test(title, async ({ page }) => { const s = new Story(page, title); await reload(page); await body(s, page); s.finish(); });
}
// A slow connection: every request waits this long. The server and its answers stay the same.
const slow = (page, ms) => page.route('**/api', async (r) => { await new Promise((ok) => setTimeout(ok, ms)); await r.continue(); });

story('STORY PR32: Undo changes only the part where I click it', async (s, page) => {
  const part = (n) => page.locator(`[data-part="${n}"]`);
  const name = (n) => part(n).locator('[data-rad-field=":part/name"] input').first();
  const type = async (n, t) => { await name(n).click(); await name(n).press('ControlOrMeta+a'); await name(n).pressSequentially(t, { delay: 60 }); };
  await s.when('open the forms of parts 1-23 and 12-3', () => go(page, 'Parts'));
  await s.when('type "Bolt B" at part 1-23', () => type('1-23', 'Bolt B'));
  await s.when('type "Gear B" at part 12-3', () => type('12-3', 'Gear B'));
  await s.when('click Undo at part 1-23', async () => { await part('1-23').locator('[data-rad-action="undo"]').click(); await page.waitForTimeout(1200); });
  await picture(page, 'pr32');
  await s.then('no more "Bolt B" at part 1-23', () => expect(name('1-23')).not.toHaveValue('Bolt B'));
  await s.then('still "Gear B" at part 12-3', () => expect(name('12-3')).toHaveValue('Gear B'));
});

story('STORY PR34: an account without an address shows an empty address to fill in', async (s, page) => {
  await s.when("open Sam's account, which has no address", async () => {
    await nav(page, 'Invoices').click(); await rows(page).filter({ hasText: 'Sam' }).first().locator('a').filter({ hasText: 'Sam' }).click();
    await expect(box(page, ':account/name')).toHaveValue('Sam'); await page.waitForTimeout(800);
  });
  await picture(page, 'pr34');
  await s.then('an empty Street box', () => expect(page.locator('[data-rad-field=":account/primary-address"] [data-rad-field=":address/street"] input').first()).toHaveValue(''));
});

story('PICTURE PR37b: after a save, the app fills in a value that the server does not have', async (s, page) => {
  const save = async () => { await page.locator('[data-rad-action="save"]').first().click(); await page.waitForTimeout(1500); };
  await s.when('open the follow-up', () => go(page, 'Follow-up'));
  await s.when('change the name to "Call the shop"', async () => { await box(page, ':task/name').press('ControlOrMeta+a'); await box(page, ':task/name').pressSequentially('Call the shop', { delay: 60 }); });
  await s.when('click Save', save);
  await s.then('the note that the app filled in', () => expect(box(page, ':task/note')).toHaveValue('call again on Monday'));
  await picture(page, 'pr37b-1');
  await s.when('click Save again', save);
  await s.when('reload the page', () => reload(page));
  await s.when('open the follow-up', () => go(page, 'Follow-up'));
  await picture(page, 'pr37b-2');
  await s.then('the note that the app filled in, now from the server', () => expect(box(page, ':task/note')).toHaveValue('call again on Monday'));
});

for (const [n, title, wait] of [['1', 'while it is being saved', 300], ['2', 'after it was saved', 5000]]) {
  story(`${n === '1' ? 'STORY' : 'CONTROL'} ISSUE7-${n}: what I type ${title} is kept`, async (s, page) => {
    const note = page.locator('#note');
    await s.when('open the note', async () => { await go(page, 'Note'); await expect(page.locator('h2')).toHaveText('Call the bank'); });
    await s.when('type "ask for Ann" on a slow connection', async () => { await note.press('ControlOrMeta+a'); await note.pressSequentially('ask for Ann', { delay: 60 }); await slow(page, 4500); });
    await page.locator('[data-story="save"]').click(); await page.waitForTimeout(wait); // no caption here: the story's own pauses would take too long
    await note.press('End'); await note.pressSequentially(' or Bob', { delay: 60 });
    await s.when(`click Save, and type " or Bob" ${title}`, () => page.waitForTimeout(5000));
    await picture(page, `issue7-${n}`);
    await s.then('"ask for Ann or Bob"', () => expect(note).toHaveValue('ask for Ann or Bob'));
    await s.then('"Unsaved changes: yes", because " or Bob" was not saved yet', () => expect(unsaved(page)).toHaveText('yes'));
    await page.unroute('**/api');
    await s.when('click Save again', async () => { await page.locator('[data-story="save"]').click(); await page.waitForTimeout(1500); });
    await s.when('reload the page', () => reload(page));
    await s.when('open the note', () => go(page, 'Note'));
    await picture(page, `issue7-${n}-reloaded`);
    await s.then('"ask for Ann or Bob", now from the server', () => expect(note).toHaveValue('ask for Ann or Bob'));
  });
}

for (const [n, title, delay] of [['1', 'quickly', 120], ['2', 'one letter at a time, waiting for the rows', 1800]]) {
  story(`${n === '1' ? 'STORY' : 'CONTROL'} ISSUE8-${n}: the rows match the filter that I type ${title}`, async (s, page) => {
    const filter = page.locator('#control-starts-with');
    await s.when('open the search', () => go(page, 'Search'));
    await s.then('all 6 invoices', () => expect(rows(page)).toHaveCount(6));
    await s.when(`type "paid" ${title}, on a slow connection`, async () => { await slow(page, 1000); await filter.click(); for (const c of 'paid') { await page.keyboard.press(c); await page.waitForTimeout(delay); } await page.waitForTimeout(6000); });
    await picture(page, `issue8-${n}`);
    await s.then('the filter "paid"', () => expect(filter).toHaveValue('paid'));
    await s.then('only the paid invoices', () => expect(rows(page)).toHaveText(['paid invoice 1', 'paid invoice 2']));
  });
}

story('PICTURE ISSUE11: an incrementally loaded report, opened twice within a minute', async (s, page) => {
  test.setTimeout(200000);
  let loads = 0; page.on('request', (r) => { if (r.url().endsWith('/api') && (r.postData() || '').includes('chunk')) loads += 1; });
  await s.when('open the report', () => go(page, 'Chunks'));
  await picture(page, 'issue11');
  const first = loads, shown = await rows(page).count();
  await s.when('go to the inventory', () => go(page, 'Inventory'));
  await s.when('come back to the report', () => go(page, 'Chunks'));
  fs.mkdirSync(dir, { recursive: true }); fs.writeFileSync(path.join(dir, 'issue11.txt'), `rows ${shown}, loads ${first} then ${loads}\n`);
  console.log(`ISSUE11 rows on screen: ${shown}, loads after the first visit: ${first}, after the second: ${loads}`);
  await s.then('no second load, because the rows are good for a minute', () => expect(loads).toBe(first));
  await s.when('go to the inventory, and wait until the minute is over', async () => { await go(page, 'Inventory'); await page.waitForTimeout(62000); });
  await s.when('come back to the report', () => go(page, 'Chunks'));
  fs.appendFileSync(path.join(dir, 'issue11.txt'), `after a minute: loads ${loads}\n`);
  await s.then('CONTROL: a second load, because the rows are too old', () => expect(loads).toBe(first + 1));
});
