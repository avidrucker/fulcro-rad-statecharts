// A story is a list of steps in plain words. Each step shows its words as a caption in the video, and adds a row
// to a table of what the user sees. The table comes from the run, not from the author.
const fs = require('fs');
const path = require('path');
const { expect, test } = require('@playwright/test');

const field = (page, key) => page.locator(`[data-rad-type="form-field"][data-rad-field="${key}"]`).first();
const input = (page, key) => field(page, key).locator('input, select');

async function look(page) {
  return page.evaluate(() => {
    const seen = {};
    const get = (k) => document.querySelector(`[data-rad-type="form-field"][data-rad-field="${k}"]`);
    const names = {
      ':line-item/item': 'item', ':line-item/quantity': 'quantity', ':line-item/quoted-price': 'price',
      ':line-item/subtotal': 'subtotal', ':invoice/total': 'total', ':account/name': 'name', ':account/email': 'email',
    };
    for (const [k, name] of Object.entries(names)) {
      const el = get(k); if (!el) continue;
      const i = el.querySelector('input, select');
      if (!i && name === 'item') continue;
      seen[name] = i ? (i.tagName === 'SELECT' ? (i.selectedOptions[0] || {}).text || '' : i.value) : el.innerText;
      const err = el.querySelector('[data-rad-type="field-error"]');
      if (err) seen[name + ' message'] = err.innerText;
    }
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

  // Something the user does.
  async when(text, action) {
    this.n += 1; const n = this.n;
    await test.step(`${n}. ${text}`, async () => {
      await this.caption(`${n}. ${text}`, '#1f4e8c');
      await this.page.waitForTimeout(700);
      await action();
      await this.page.waitForTimeout(1000);
      this.rows.push({ n, kind: 'do', text, seen: await look(this.page) });
    });
  }

  // Something the user should see. A failure is recorded, and the story goes on.
  async then(text, check) {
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
      ...this.rows.map((r) => `| ${r.n} | ${r.kind === 'do' ? 'The user: ' : 'The user should see: '}${r.text} | ${r.kind === 'do' ? '' : r.ok ? 'yes' : '**NO** ' + r.why} | ${show(r.seen)} |`), ''].join('\n');
    fs.writeFileSync(path.join(dir, this.title.replace(/[^a-z0-9]+/gi, '-').toLowerCase() + '.md'), md);
    console.log(md);
    const failed = this.rows.filter((r) => r.ok === false);
    expect(failed.map((r) => `${r.n}. ${r.text}`), 'steps that did not hold').toEqual([]);
  }
}

module.exports = { Story, field, input };
