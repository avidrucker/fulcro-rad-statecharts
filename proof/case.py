"""Checks a case against all axes, gives it a score, and prints its sheet. Usage: case.py <case.json>

➖ does not apply, 🚧 applies but can't be checked yet: both need a reason. ❗ strict: if it fails, the case fails. 💡 nice to have.
An axis without `green` in axes.json only describes the case, and is not scored.
Exit code: 0 clear, 1 fail, 2 the sheet itself is wrong, 3 needs a human."""
import json, os, sys
from pathlib import Path
import facts
here = Path(__file__).resolve().parent; CONFIG = json.loads((here / 'axes.json').read_text()); SKIP = {'➖': 'does not apply', '🚧': "applies, can't be checked yet"}

def light(x, g):
    """green, red, open, skip (does not apply) or info (not scored)."""
    a = g['a'][0]
    if a == '➖': return 'skip'
    if a == '🚧': return 'open' if 'green' in x else 'info'
    if 'green' not in x: return 'info'
    if x.get('avi') and g.get('avi') != g['a']: return 'red' if g.get('avi') else 'open'
    return 'green' if a in x['green'] else 'red' if a in x['red'] else 'open'

def check(case, computed, config=CONFIG):
    rows, errors = [], []
    for x in config['axes']:
        g = case['axes'].get(x['id']); err = lambda m: errors.append(f"{x['q']} {m}")
        if x.get('computed'):
            if g: err('is worked out by the script, and must not be typed')
            g = {'a': computed[x['id']], 'why': 'From the recorded runs'}
        if not g or not g.get('a'): err('is not answered'); continue
        names = {**x['a'], **SKIP}
        if len(g['a']) != 1 or g['a'][0] not in names: err(f"has an unknown answer: {g['a']}"); continue
        if not g.get('why', '').strip(): err('has no reason')
        q = g.get('quote')
        if q or g['a'][0] in x.get('quote_for', []):
            if not q or not q['text'].strip() or q['text'] not in (here.parent / q['file']).read_text(): err('has a quote that is not in the spec')
        if g['a'] == ['🎯'] and not all(case.get('problem', {}).get(k, '').strip() for k in ('steps', 'happens', 'expected')): err('says yes, but steps, what happens or what was expected is missing')
        s = case.get('strict', {}).get(x['id']); strict, why = (s['strict'], s.get('why', '')) if s else (x.get('strict', False), x.get('strict_why', ''))
        if (s or strict) and not why.strip(): err('has no reason for being strict or not')
        note = '' if not x.get('avi') else '👍 Avi agrees' if g.get('avi') == g['a'] else f"👎 Avi says {g['avi'][0]}" if g.get('avi') else '📌 Avi: for now' if g.get('interim') == g['a'] else '⏳ Avi has not decided'
        rows.append({'q': x['q'], 'a': f"{g['a'][0]} {names[g['a'][0]]}", 'why': g.get('why', ''), 'strict': strict, 'strict_why': why, 'light': light(x, g), 'note': note})
    for k in case['axes'].keys() - {x['id'] for x in config['axes']}: errors.append(f'{k} is not an axis')
    return rows, errors

def score(rows, distrust, limits=CONFIG['thresholds']):
    """Returns the result, the percentage, and the reasons."""
    n = {l: [r for r in rows if r['light'] == l] for l in ('green', 'red', 'open')}; g, r, o = (len(n[l]) for l in ('green', 'red', 'open'))
    pct = round(100 * g / (g + r + o)) if g + r + o else 0
    why = [f"The test setup can't be trusted: {b}" for b in distrust[:3]] + [f"❗ {x['q']} {x['a']}. {x['strict_why']}" for x in n['red'] if x['strict']]
    if why: return 'fail', pct, why
    if g + r and 100 * g / (g + r) < limits['fail']: return 'fail', pct, [f"Fewer than {limits['fail']}% of the settled items are green"]
    todo = [f"Decide or find out: {x['q']} ({x['a']}{', ' + x['note'] if x['note'] else ''})" for x in n['open']]
    if pct < limits['clear'] or any(x['strict'] for x in n['open']): return 'human', pct, todo + [f"💡 Red, not strict: {x['q']} {x['a']}" for x in n['red']]
    return 'clear', pct, todo
TITLE = {'clear': '🟢 CLEAR', 'human': '🟡 NEEDS A HUMAN', 'fail': '🔴 FAIL'}

def main(path):
    case = json.load(open(path)); c = facts.computed(case['version']); rows, errors = check(case, c); p = case.get('problem', {})
    if errors: print('The sheet is wrong:\n- ' + '\n- '.join(errors)); return 2
    result, pct, why = score(rows, c['bad']); count = lambda l: sum(r['light'] == l for r in rows)
    print(f"# {case['case']}\n\n## {TITLE[result]}: {pct}% green\n\n{count('green')} green, {count('red')} red, {count('open')} open.\n")
    for w in why: print(f'- {w}')
    print(f"\n**Question:** {case['question']}\n\n- **The user does:** {p['steps']}\n- **What happens:** {p['happens']}\n- **What was expected:** {p['expected']}\n")
    L = {'green': '🟢', 'red': '🔴', 'open': '🟡', 'skip': '➖', 'info': ''}
    print('| | | Axis | Answer | Why | Avi |\n|---|---|---|---|---|---|')
    for r in rows: print(f"| {L[r['light']]} | {'' if r['light'] == 'info' else '❗' if r['strict'] else '💡'} | {r['q']} | {r['a']} | {r['why']} | {r['note']} |")
    print('\n❗ strict: if it fails, the case fails. 💡 nice to have. Lines without a light only describe the case.')
    return {'clear': 0, 'fail': 1, 'human': 3}[result]
if __name__ == '__main__': sys.exit(main(sys.argv[1]))
