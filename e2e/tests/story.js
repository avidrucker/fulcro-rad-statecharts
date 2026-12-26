// A story is a list of steps in plain words. Each step shows its words as a caption in the video, and adds a row
// to a table of what the user sees. The table comes from the run, not from the author.
const fs = require('fs');
const path = require('path');
const { expect, test } = require('@playwright/test');

const field = (page, key) => page.locator(`[data-rad-type="form-field"][data-rad-field="${key}"]`).first();
const input = (page, key) => field(page, key).locator('input, select');

// What the table shows after each step. Add what your stories are about.
async function look(page) {
  return page.evaluate(() => {
    const seen = {};
    const q = (s) => document.querySelector(s);
    const title = q('[data-rad-type="form-title"], h1'); if (title) seen.page = title.innerText;
    const name = q('[data-rad-type="form-field"][data-rad-field=":account/name"] input'); if (name) seen.name = name.value;
    const street = q('[data-rad-type="subform"][data-rad-field=":account/primary-address"] [data-rad-field=":address/street"] input');
    if (street) seen.street = street.value || '(empty)';
    for (const k of ['done', 'save']) {
      const b = q(`button[data-story="${k}"]`);
      if (b) seen[k === 'done' ? 'leave button' : 'save button'] = b.innerText + (b.disabled ? ' (greyed out)' : '');
    }
    const d = q('[data-story="dirty"]'); if (d) seen['fs/dirty?'] = d.innerText;
    const w = q('[data-rad-type="route-denied-modal"] p'); if (w) seen.warning = w.innerText;
    return seen;
  });
}

class Story {
  constructor(page, title) { this.page = page; this.title = title; this.rows = []; this.n = 0; }

  async caption(text, color) {
    await this.page.evaluate(([t, c]) => {
      let d = document.getElementById('story-caption');
      if (!d) {
        d = document.createElement('div'); d.id = 'story-caption';
        d.style.cssText = 'position:fixed;left:0;right:0;bottom:0;padding:14px 18px;font:600 19px sans-serif;color:#fff;z-index:9999;pointer-events:none';
        document.body.appendChild(d);
      }
      d.style.background = c; d.textContent = t;
    }, [text, color]);
  }

  // Something the user does. If it can't be done, for example because there is no such box, the story stops there.
  async when(text, action) {
    if (this.stopped) return;
    this.n += 1; const n = this.n;
    await test.step(`${n}. ${text}`, async () => {
      await this.caption(`${n}. ${text}`, '#1f4e8c');
      await this.page.waitForTimeout(700);
      let ok = true;
      try { await action(); } catch (e) { ok = false; this.stopped = true; }
      if (!ok) await this.caption(`CAN'T: ${text}`, '#a32020');
      await this.page.waitForTimeout(ok ? 1000 : 1600);
      this.rows.push({ n, kind: 'do', text, ok, seen: await look(this.page) });
    });
  }

  // Something the user should see. A failure is recorded, and the story goes on.
  async then(text, check) {
    if (this.stopped) return;
    this.n += 1; const n = this.n;
    let ok = true, why = '';
    try { await test.step(`${n}. ${text}`, check); } catch (e) {
      ok = false; why = String(e.message).replace(/\u001b\[[0-9;]*m/g, '').split('\n').filter((l) => /Expected|Received/.test(l)).join(' ').trim();
      test.info().annotations.push({ type: 'failed', description: `${n}. ${text} ${why}` });
    }
    await this.caption(`${ok ? 'YES' : 'NO'}: ${text}`, ok ? '#1b6e3c' : '#a32020');
    await this.page.waitForTimeout(1600);
    this.rows.push({ n, kind: 'see', text, ok, why, seen: await look(this.page) });
  }

  finish() {
    const dir = path.join(__dirname, '..', 'out', 'stories'); fs.mkdirSync(dir, { recursive: true });
    const show = (s) => Object.entries(s).map(([k, v]) => `${k} \`${v}\``).join(', ') || '-';
    const md = [`### ${this.title}`, '', '| # | Step | Result | On the screen |', '|---|---|---|---|',
      ...this.rows.map((r) => `| ${r.n} | ${r.kind === 'do' ? 'The user: ' : 'The user should see: '}${r.text} | ${r.kind === 'do' ? (r.ok ? '' : "**CAN'T**") : r.ok ? 'yes' : '**NO** ' + r.why} | ${show(r.seen)} |`), ''].join('\n');
    fs.writeFileSync(path.join(dir, this.title.replace(/[^a-z0-9]+/gi, '-').toLowerCase() + '.md'), md);
    console.log(md);
    const failed = this.rows.filter((r) => r.ok === false);
    fs.writeFileSync(path.join(dir, this.title.split(/[ :]/)[0].toLowerCase() + '.json'),
      JSON.stringify({ title: this.title, ok: failed.length === 0, stopped: !!this.stopped, failed: failed.map((r) => r.text), rows: this.rows }));
    expect(failed.map((r) => `${r.n}. ${r.text}`), 'steps that did not hold').toEqual([]);
  }
}

module.exports = { Story, field, input };
