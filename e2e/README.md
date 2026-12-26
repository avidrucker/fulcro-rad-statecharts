# Browser stories

A story is a test in plain words. It opens the demo in a real browser, with the demo's web server and database, and does
what a user would do. The same stories run on every version of the code that you list.

A run gives:

- one table with a row per story and a column per version: does the story hold there?
- a table per story, written by the test: each step, whether it held, and what was on the screen;
- a video per story, and one video with several versions above each other.

## Make stories for another ticket

1. Make a branch from this one: `git checkout -b experiment/issue-N-<topic> experiment/issue-15-autocreate-stories`.
2. In `.github/workflows/test.yml`, set `TICKET` to `issue-N`. Under `matrix`, list the versions: a name and a commit.
   In the `video` job, set `arms` to the same names, and choose which versions go into the video.
3. Replace `e2e/tests/autocreate.spec.js` with the stories. In `story.js`, change `look` to what the table should show.
4. If the demo can't show the case, put changed demo files under `e2e/demo`. They are copied over `src/demo` in every
   version. Say in the file what was added.
5. Push. The results are saved on `results/issue-N-<version>`, and the table and the video on `results/issue-N-video`.

## Write a story

    test('PROVE: a typed quantity changes the total', async ({ page }) => {
      const s = new Story(page, 'PROVE: a typed quantity changes the total');
      await page.goto('/');
      await s.when('type 12 in the quantity', () => ...);   // what the user does
      await s.then('total 240', () => expect(...));         // what the user should see
      s.finish();                                           // fails if any "then" did not hold
    });

- `STORY` stories say what the spec asks for. Quote the spec in the file, and say so when a story isn't in the spec.
- `CONTROL` stories must hold on every version. If one doesn't, the test is wrong. Don't draw any conclusion from the
  other stories until it does.

A version where a story doesn't hold gives a red job. That is expected for the versions without the fix.

## Run it on your own computer

You need Java 21, the Clojure CLI, pnpm, Node and ffmpeg. From the root of the repo:

    pnpm install --frozen-lockfile
    pnpm exec shadow-cljs compile main
    clojure -M:dev:demo -e "(require 'development) (development/go) @(promise)"    # leave this running

In a second terminal, from `e2e/`:

    npm install && npx playwright install chromium
    npx playwright test --headed

For another version, stop the server, check out that commit, copy this branch's `e2e` into it, run
`cp -r e2e/demo/. src/demo/` from the root, and do the same again. The stories change the demo's data, so restart the
server before each run.
