// Issue 16: two forms, or two lists, on one page. Each one runs in its own session, and Tony's spec
// (docs/ai/specs/session-id-convention.md) says that the conversion from a record to a session id is "collision-free".
// The part numbers 1-23 and 12-3 are the same when the hyphen is dropped. The same stories run on every version.
//
//   STORY-n   - what follows from the spec.
//   CONTROL-n - must hold on every version. If one fails, the test is wrong.
const { test, expect } = require('@playwright/test');
const { Story } = require('./story');

const nav = (page, label) => page.locator(`[data-rad-type="nav-button"][data-label="${label}"]`);
const part = (page, n) => page.locator(`[data-part="${n}"]`);
const name = (page, n) => part(page, n).locator('[data-rad-field=":part/name"] input').first();
const press = async (page, n, action) => { await part(page, n).locator(`[data-rad-action="${action}"]`).click(); await page.waitForTimeout(1500); };
const reload = async (page) => { await page.goto('/'); await expect(nav(page, 'Invoices')).toBeVisible(); };
const listRows = (page, which) => page.locator(`[data-list="${which}"] [data-rad-type="report-row"]`);

async function open(page, a, b) {
  await nav(page, `Parts ${a} and ${b}`).click();
  for (const n of [a, b]) await expect(name(page, n)).not.toHaveValue('');
  await page.waitForTimeout(800);
}
async function rename(page, n, text) {
  await name(page, n).click();
  await name(page, n).press('ControlOrMeta+a');
  await name(page, n).pressSequentially(text, { delay: 90 });
}
function story(title, body) {
  test(title, async ({ page }) => { const s = new Story(page, title); await reload(page); await body(s, page); s.finish(); });
}

story('CONTROL-1: parts 1-23 and 4-56: Save stores the part that I saved', async (s, page) => {
  await s.when('open the forms of parts 1-23 and 4-56', () => open(page, '1-23', '4-56'));
  await s.when('type "Bolt A" as the name of part 1-23', () => rename(page, '1-23', 'Bolt A'));
  await s.when('type "Hinge A" as the name of part 4-56', () => rename(page, '4-56', 'Hinge A'));
  await s.when('click Save at part 1-23', () => press(page, '1-23', 'save'));
  await s.when('reload the page', () => reload(page));
  await s.when('open both forms again', () => open(page, '1-23', '4-56'));
  await s.then('the name "Bolt A" at part 1-23', () => expect(name(page, '1-23')).toHaveValue('Bolt A'));
  await s.then('the old name "Hinge" at part 4-56, which I did not save', () => expect(name(page, '4-56')).toHaveValue('Hinge'));
});

story('CONTROL-2: the lists "Items" and "Invoices" both show their rows', async (s, page) => {
  await s.when('open the page with the lists "Items" and "Invoices"', async () => { await nav(page, 'Items and Invoices').click(); await page.waitForTimeout(1500); });
  await s.then('7 items in the first list', () => expect(listRows(page, 'first')).toHaveCount(7));
  await s.then('5 invoices in the second list', () => expect(listRows(page, 'second')).toHaveCount(5));
});

story('STORY-1: Undo changes only the part where I click it', async (s, page) => {
  await s.when('open the forms of parts 1-23 and 12-3', () => open(page, '1-23', '12-3'));
  await s.when('type "Bolt B" as the name of part 1-23', () => rename(page, '1-23', 'Bolt B'));
  await s.when('type "Gear B" as the name of part 12-3', () => rename(page, '12-3', 'Gear B'));
  await s.when('click Undo at part 1-23', () => press(page, '1-23', 'undo'));
  await s.then('no more "Bolt B" at part 1-23', () => expect(name(page, '1-23')).not.toHaveValue('Bolt B'));
  await s.then('still "Gear B" at part 12-3', () => expect(name(page, '12-3')).toHaveValue('Gear B'));
});

// Each story has its own names, because the stories share a database.
for (const [n, bolt, gear, check] of [
  ['2: Save stores the part where I click it', 'Bolt C', 'Gear C', async (s, page) =>
    s.then('the name "Bolt C" at part 1-23, from the database', () => expect(name(page, '1-23')).toHaveValue('Bolt C'))],
  ['3: Save leaves the other part alone', 'Bolt D', 'Gear D', async (s, page) =>
    s.then('no "Gear D" at part 12-3, because I never saved it', () => expect(name(page, '12-3')).not.toHaveValue('Gear D'))],
]) {
  story(`STORY-${n}`, async (s, page) => {
    await s.when('open the forms of parts 1-23 and 12-3', () => open(page, '1-23', '12-3'));
    await s.when(`type "${bolt}" as the name of part 1-23`, () => rename(page, '1-23', bolt));
    await s.when(`type "${gear}" as the name of part 12-3`, () => rename(page, '12-3', gear));
    await s.when('click Save at part 1-23', () => press(page, '1-23', 'save'));
    await s.when('reload the page', () => reload(page));
    await s.when('open both forms again', () => open(page, '1-23', '12-3'));
    await check(s, page);
  });
}

story('STORY-4: two lists with similar names, "Re-orders" and "Reorders", both show their rows', async (s, page) => {
  await s.when('open the page with the lists "Re-orders" and "Reorders"', async () => { await nav(page, 'Re-orders and Reorders').click(); await page.waitForTimeout(1500); });
  await s.then('7 items in the list "Re-orders"', () => expect(listRows(page, 'first')).toHaveCount(7));
  await s.then('5 invoices in the list "Reorders"', () => expect(listRows(page, 'second')).toHaveCount(5));
});
