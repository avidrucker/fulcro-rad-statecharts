// Issue 15: the account form creates an empty "Primary Address" when the account has none (`autocreate-on-load?`).
// The same stories run on every version of the code. They say what Tony's spec asks for (rp-07 requirement 2), except
// where a story says that it checks something else.
//
//   STORY-n   - what the spec asks for.
//   CONTROL-n - must hold on every version. If one fails, the test is wrong.
const { test, expect } = require('@playwright/test');
const { Story, field, input } = require('./story');

const nav = (page, label) => page.locator(`[data-rad-type="nav-button"][data-label="${label}"]`);
const rows = (page) => page.locator('[data-rad-type="report-row"]');
const primary = (page) => page.locator('[data-rad-type="subform"][data-rad-field=":account/primary-address"]').first();
const street = (page) => primary(page).locator('[data-rad-field=":address/street"] input').first();
const standard = (page, k) => page.locator(`button[data-story="${k}"]`);
const warning = (page) => page.locator('[data-rad-type="route-denied-modal"]');

async function openAccount(page, name) {
  await nav(page, 'Invoices').click();
  await rows(page).filter({ hasText: name }).first().locator('a').filter({ hasText: name }).click();
  await expect(input(page, ':account/name')).toHaveValue(name);
}
async function typeStreet(page, text) {
  await street(page).click();
  await street(page).press('ControlOrMeta+a');
  await street(page).pressSequentially(text, { delay: 90 });
}
const save = async (page) => { await page.locator('[data-rad-action="save"]').first().click(); await page.waitForTimeout(1500); };
const reload = async (page) => { await page.goto('/'); await expect(nav(page, 'Invoices')).toBeVisible(); };
const inventoryShown = (page) => expect(rows(page).filter({ hasText: 'Screwdriver' })).toHaveCount(1);

function story(title, body) {
  test(title, async ({ page }) => { const s = new Story(page, title); await reload(page); await body(s, page); s.finish(); });
}

story('CONTROL-1: an account that already has an address can be opened and left', async (s, page) => {
  await s.when("open Tony's account, which has an address", () => openAccount(page, 'Tony'));
  await s.then('the street "222 Other"', () => expect(street(page)).toHaveValue('222 Other'));
  await s.when('click Inventory', () => nav(page, 'Inventory').click());
  await s.then('the inventory list', () => inventoryShown(page));
});

story('CONTROL-2: a change to an address that already exists is saved', async (s, page) => {
  await s.when("open Tony's account, which has an address", () => openAccount(page, 'Tony'));
  await s.when('type "9 New Street" as the street', () => typeStreet(page, '9 New Street'));
  await s.when('click Save', () => save(page));
  await s.when('reload the page', () => reload(page));
  await s.when("open Tony's account again", () => openAccount(page, 'Tony'));
  await s.then('the street "9 New Street"', () => expect(street(page)).toHaveValue('9 New Street'));
});

story('STORY-1: an account without an address shows an empty address to fill in', async (s, page) => {
  await s.when("open Sam's account, which has no address", () => openAccount(page, 'Sam'));
  await s.then('an empty Street box', () => expect(street(page)).toHaveValue(''));
});

story('STORY-2: I can leave a form that I only looked at', async (s, page) => {
  await s.when("open Sam's account, which has no address", () => openAccount(page, 'Sam'));
  await s.when('click Inventory, without changing anything', () => nav(page, 'Inventory').click());
  await s.then('the page without a "You have unsaved changes" warning', () => expect(warning(page)).toHaveCount(0));
  await s.then('the inventory list', () => inventoryShown(page));
});

story('STORY-3: a form that I only looked at says that nothing has changed', async (s, page) => {
  await s.when("open Sam's account, which has no address", () => openAccount(page, 'Sam'));
  await s.then('a button "Done", not "Cancel"', () => expect(standard(page, 'done')).toHaveText('Done'));
  await s.then('a Save button that is greyed out', () => expect(standard(page, 'save')).toBeDisabled());
});

story('STORY-4: the address that I type is saved', async (s, page) => {
  await s.when("open Sally's account, which has no address", () => openAccount(page, 'Sally'));
  await s.when('type "5 Oak Avenue" as the street', () => typeStreet(page, '5 Oak Avenue'));
  await s.when('click Save', () => save(page));
  await s.when('reload the page', () => reload(page));
  await s.when("open Sally's account again", () => openAccount(page, 'Sally'));
  await s.then('the street "5 Oak Avenue", from the database', () => expect(street(page)).toHaveValue('5 Oak Avenue'));
});

story('STORY-5: I am warned before I lose an address that I typed', async (s, page) => {
  await s.when("open Barbara's account, which has no address", () => openAccount(page, 'Barbara'));
  await s.when('type "7 Elm Road" as the street', () => typeStreet(page, '7 Elm Road'));
  await s.then('a button "Cancel", not "Done"', () => expect(standard(page, 'done')).toHaveText('Cancel'));
  await s.when('click Inventory, without saving', () => nav(page, 'Inventory').click());
  await s.then('the warning "You have unsaved changes"', () => expect(warning(page)).toContainText('You have unsaved changes'));
});

const dirty = (page) => page.locator('[data-story="dirty"]');
const undo = async (page) => { await standard(page, 'undo').click(); await page.waitForTimeout(800); };

story('STORY-6: Fulcro itself says that a form that I only looked at has not changed', async (s, page) => {
  await s.when("open Sam's account, which has no address", () => openAccount(page, 'Sam'));
  await s.then('"not changed" as the answer of fs/dirty?', () => expect(dirty(page)).toHaveText('not changed'));
});

story('STORY-7: after typing a street and pressing Undo, Fulcro says "not changed" again', async (s, page) => {
  await s.when("open Barbara's account, which has no address", () => openAccount(page, 'Barbara'));
  await s.when('type "7 Elm Road" as the street', () => typeStreet(page, '7 Elm Road'));
  await s.then('"changed" as the answer of fs/dirty?', () => expect(dirty(page)).toHaveText('changed'));
  await s.when('click the standard Undo button', () => undo(page));
  await s.then('an empty Street box', () => expect(street(page)).toHaveValue(''));
  await s.then('"not changed" as the answer of fs/dirty?', () => expect(dirty(page)).toHaveText('not changed'));
});
