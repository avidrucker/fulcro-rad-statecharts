"""Checks one case against all axes and prints its sheet. Usage: case.py <case.json>
➖ does not apply here, 🚧 applies but can't be checked yet: both need a reason. An axis that nobody answered is ❓.
Exit code: 0 complete, 1 the sheet is wrong or has a ❓, 3 complete, but Avi has something to decide."""
import json, os, sys
from pathlib import Path
here = os.path.dirname(os.path.abspath(__file__)); ROOT = os.path.dirname(here)
AXES = json.load(open(f'{here}/axes.json')); SKIP = {'➖': 'does not apply', '🚧': "applies, can't be checked yet"}

def check(case, axes=AXES):
    """Returns the rows, the errors, and the axes that wait for Avi."""
    rows, errors, waiting = [], [], []
    for x in axes:
        g = case['axes'].get(x['id']); err = lambda m: errors.append(f"{x['q']} {m}")
        if not g or not g.get('a'): rows.append((x['q'], '❓ not answered', '', '')); err('is not answered'); continue
        a, names = g['a'], {**x['a'], **SKIP}
        if any(e not in names for e in a): err(f'has an unknown answer: {a}')
        if len(a) > 1 and any(e in SKIP for e in a): err('mixes an answer with ➖ or 🚧')
        if not g.get('why', '').strip(): err('has no reason')
        q = g.get('quote')  # needed for a yes; checked whenever there is one
        if q or x.get('quote_for') in a:
            if not q or not q['text'].strip() or q['text'] not in Path(ROOT, q['file']).read_text(): err('has a quote that is not in the spec')
        if x['id'] == 'problem' and '🎯' in a and not all(case.get('problem', {}).get(k, '').strip() for k in ('steps', 'happens', 'expected')): err('says yes, but steps, what happens or what was expected is missing')
        decided = '' if not x['avi'] or a[0] in SKIP else '👍 Avi agrees' if g.get('avi') == a else '📌 for now' if g.get('avi') is None and g.get('interim') == a else '⏳ open' if g.get('avi') is None else '👎 Avi says ' + ' '.join(g['avi'])
        if decided[:1] in ('⏳', '📌'): waiting.append(x['q'])
        if decided.startswith('👎'): err('differs from what Avi decided')
        rows.append((x['q'], '<br>'.join(f'{e} {names.get(e, "?")}' for e in a), g.get('why', ''), decided))
    for k in case['axes'].keys() - {x['id'] for x in axes}: errors.append(f'{k} is not an axis')
    return rows, errors, waiting

def main(path):
    case = json.load(open(path)); rows, errors, waiting = check(case)
    print(f"# {case['case']}\n\n**Question:** {case['question']}\n"); p = case.get('problem', {})
    print(f"- **The user does:** {p.get('steps', '❓')}\n- **What happens:** {p.get('happens', '❓')}\n- **What was expected:** {p.get('expected', '❓')}\n")
    print('| Axis | Answer | Why | Avi |\n|---|---|---|---|'); [print('| ' + ' | '.join(r) + ' |') for r in rows]
    skipped = sum(r[1][0] in '➖🚧' for r in rows)
    print(f"\n{len(rows)} axes: {len(rows) - skipped - sum(r[1][0] == '❓' for r in rows)} answered, {skipped} marked ➖ or 🚧, {len(waiting)} not finally decided by Avi, of which {sum(r[3].startswith('📌') for r in rows)} decided for now 📌.")
    if errors: print('\n**Wrong:**\n- ' + '\n- '.join(errors))
    return 1 if errors else 3 if waiting else 0
if __name__ == '__main__': sys.exit(main(sys.argv[1]))
