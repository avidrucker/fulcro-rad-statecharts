# Browser stories

A story is a test in plain words. It opens the demo in a real browser, with the demo's web server and database, and does
what a user would do. Each story runs twice: on the current code ("now"), and with a fix applied ("with-fix").

A run gives:

- a table per story, written by the test: each step, what should happen, whether it did, and what was on the screen;
- a video per story, with the current step as a caption;
- one video with both versions, one above the other.

## Make stories for another ticket

1. Make a branch from this one: `git checkout -b experiment/issue-N-<topic> experiment/issue-13-typing-in-browser`.
2. In `.github/workflows/test.yml`, set `TICKET` to `issue-N`.
3. Replace `e2e/fix.patch` with the fix as a patch: `git diff <base> <fix branch> -- src/main > e2e/fix.patch`.
4. Replace `e2e/tests/typing.spec.js` with the stories. `story.js` stays as it is, but its `look` function lists the
   fields to show in the table, so add the ones you need.
5. If the demo can't show the case, change `src/demo`, and say so in the story. The change applies to both versions.
6. Push. GitHub runs both versions and saves the results on three branches:
   `results/issue-N-now`, `results/issue-N-with-fix` and `results/issue-N-video`.

## Write a story

    test('PROVE: a typed quantity changes the total', async ({ page }) => {
      const s = new Story(page, 'PROVE: a typed quantity changes the total');
      await page.goto('/');
      await s.when('type 12 in the quantity', () => ...);   // what the user does
      await s.then('total 240', () => expect(...));         // what the user should see
      s.finish();                                           // fails if any "then" did not hold
    });

- `CONTROL` stories pass on both versions. They show that the test itself works.
- `PROVE` stories fail now and pass with the fix.

If a control fails, the test is wrong. Don't draw any conclusion from the other stories until it passes.

A red "now" job is expected. A red "with-fix" job is not.

## Run it on your own computer

You need Java 21, the Clojure CLI, pnpm, Node and ffmpeg. From the root of the repo:

    pnpm install --frozen-lockfile
    pnpm exec shadow-cljs compile main
    clojure -M:dev:demo -e "(require 'development) (development/go) @(promise)"    # leave this running

In a second terminal, from `e2e/`:

    npm install && npx playwright install chromium
    npx playwright test --headed

For the version with the fix, stop the server, run `git apply e2e/fix.patch` from the root, and do the same again. The
stories change the demo's data, so restart the server before each run.
