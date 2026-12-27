"""Checks a case against all axes, gives it a score, and prints its sheet. Usage: case.py <case.json>

➖ does not apply, 🚧 applies but can't be checked yet: both need a reason. ❗ strict: if it fails, the case fails. 💡 nice to have.
Each answer has a confidence from 1 to 5. `tree.py` turns answer and confidence into the next step.
An axis without `green` in axes.json only describes the case, and is not scored.
Exit code: 0 clear, 1 fail, 2 the sheet itself is wrong, 3 needs a human, 4 stop: it is not clear what is being asked."""
import json, os, re, sys, zipfile
from pathlib import Path
import facts, facts_reports, tree
here = Path(__file__).resolve().parent; CONFIG = json.loads((here / 'axes.json').read_text()); SKIP = {'➖': 'does not apply', '🚧': "applies, can't be checked yet"}

def is_clear(case, limits=CONFIG['thresholds']):
    """Is it clear what is being asked? If not, nothing else on the sheet matters yet."""
    p = case.get('axes', {}).get('problem', {})
    return p.get('a') == ['🎯'] and p.get('confidence', 0) >= limits['sure_strict'] and all(case.get('problem', {}).get(k, '').strip() for k in ('steps', 'happens', 'expected'))

def in_layer(layer, file):
    """The text of a file in one of the libraries: this repo, or the exact version that deps.edn names, from ~/.m2."""
    where = CONFIG['layers'][layer].get('files')
    if where == 'repo': return (here.parent / file).read_text()
    version = re.search(re.escape(where) + r'\s+\{:mvn/version "([^"]+)"', (here.parent / 'deps.edn').read_text()).group(1); name = where.split('/')[1]
    with zipfile.ZipFile(Path.home() / '.m2/repository' / where.replace('.', '/') / version / f'{name}-{version}.jar') as z: return z.read(file).decode()

def check_concern(g):
    """What is wrong with the evidence for "Whose concern is it?"."""
    layer, bad = g['a'][0], []
    if layer in SKIP: return bad
    parts, proof = g.get('parts', {}), g.get('evidence', [])
    if not {'🧩', layer} <= {k for k, v in parts.items() if v.strip()}: bad.append('needs to say what the app decides, and what the chosen layer decides')
    if set(parts) - set(CONFIG['layers']): bad.append('names a layer that does not exist')
    if layer != '🧩' and not any(e['in'] == layer and not e.get('absent') for e in proof): bad.append('has no evidence from the chosen layer')
    for e in proof:
        try: found = e['text'] in in_layer(e['in'], e['file'])
        except (OSError, KeyError): bad.append(f"has evidence in a file that can't be read: {e['file']}"); continue
        if found == bool(e.get('absent')): bad.append(f"says that \"{e['text']}\" is {'not ' if e.get('absent') else ''}in {e['file']}, and that is wrong")
    return bad

def questions(x, g, strict, limits=CONFIG['thresholds']):
    """The answers to the questions of the decision tree, for one item. Nobody types them: they follow from the axis,
    the answer and its confidence. For an axis that Avi decides, the wanted behavior is defined once he has decided."""
    a, yes = g['a'][0], lambda b: 'yes' if b else 'no'
    defined = bool(g.get('avi')) if x.get('avi') else a not in x.get('undefined', []) and a != '🚧' and x['wanted']['final']
    return {'asked': 'yes', 'applies': yes(a != '➖'), 'code': yes(x['code']), 'today': yes(g['confidence'] >= limits['sure_strict' if strict else 'sure']),
            'defined': yes(defined), 'good': yes(g['avi'] == g['a'] if x.get('avi') and g.get('avi') else a in x['green']), 'strict': yes(strict)}

def check(case, computed, config=CONFIG):
    rows, errors = [], []
    for x in (x for x in config['axes'] if x.get('kind') in (None, case.get('kind', 'form'))):
        g = case['axes'].get(x['id']); err = lambda m: errors.append(f"{x['q']} {m}")
        if x.get('computed'):
            if g: err('is worked out by the script, and must not be typed')
            g = {'a': computed[x['id']], 'why': 'From the recorded runs', 'confidence': 5}
            skip = case.get('not_about', {}).get(x['id'])  # leaves out what a case is not about, but never a bad result
            if skip is not None:
                if not skip.strip(): err('is left out without a reason')
                if g['a'][0] in x['red']: err(f"is left out, but the runs say {g['a'][0]}")
                g = {'a': ['➖'], 'why': skip}
        if not g or not g.get('a'): err('is not answered'); continue
        names = {**x['a'], **SKIP}
        if len(g['a']) != 1 or g['a'][0] not in names: err(f"has an unknown answer: {g['a']}"); continue
        if not g.get('why', '').strip(): err('has no reason')
        if x['id'] == 'concern': [err(b) for b in check_concern(g)]
        n = g.get('confidence')
        if g['a'][0] in SKIP: n = g['confidence'] = 0
        elif type(n) is not int or not 1 <= n <= 5: err(f'needs a confidence from 1 to 5, not {n}'); continue
        if 0 < n < 5 and not g.get('doubt', '').strip(): err('is not a 5, so it needs to say what the doubt is')
        q = g.get('quote')
        if q or g['a'][0] in x.get('quote_for', []):
            if not q or not q['text'].strip() or q['text'] not in (here.parent / q['file']).read_text(): err('has a quote that is not in the spec')
        if g['a'] == ['🎯'] and not all(case.get('problem', {}).get(k, '').strip() for k in ('steps', 'happens', 'expected')): err('says yes, but steps, what happens or what was expected is missing')
        s = case.get('strict', {}).get(x['id']); strict, why = (s['strict'], s.get('why', '')) if s else (x.get('strict', False), x.get('strict_why', ''))
        if (s or strict) and not why.strip(): err('has no reason for being strict or not')
        if 'green' in x:
            step = tree.walk(questions(x, g, strict))[0]
            w = x['wanted'].get('quote')
            if w and w['text'] not in (here.parent / w['file']).read_text(): err('has a wanted behavior whose quote is not in the file')
        else: step = None
        note = '' if not x.get('avi') else '👍 Avi agrees' if g.get('avi') == g['a'] else f"👎 Avi says {g['avi'][0]}" if g.get('avi') else '📌 Avi: for now' if g.get('interim') == g['a'] else '⏳ Avi has not decided'
        rows.append({'q': x['q'], 'a': f"{g['a'][0]} {names[g['a'][0]]}", 'why': g.get('why', ''), 'strict': strict, 'strict_why': why, 'light': tree.STEPS[step][1] if step else 'info', 'step': step, 'ask': x.get('wanted', {}).get('ask', 'Avi'), 'by': x.get('wanted', {}).get('by', ''), 'note': note, 'sure': n, 'doubt': g.get('doubt', '')})
    for k in case['axes'].keys() - {x['id'] for x in config['axes']}: errors.append(f'{k} is not an axis')
    return rows, errors

def score(rows, distrust, limits=CONFIG['thresholds']):
    """Returns the result, the percentage, and the reasons."""
    n = {l: [r for r in rows if r['light'] == l] for l in ('green', 'red', 'open')}; g, r, o = (len(n[l]) for l in ('green', 'red', 'open'))
    pct = round(100 * g / (g + r + o)) if g + r + o else 0
    why = [f"The test setup can't be trusted: {b}" for b in distrust[:3]] + [f"❗ {x['q']} {x['a']}. {x['strict_why']}" for x in n['red'] if x['strict']]
    if why: return 'fail', pct, why
    if g + r and 100 * g / (g + r) < limits['fail']: return 'fail', pct, [f"Fewer than {limits['fail']}% of the settled items are green"]
    if pct < limits['clear'] or any(x['strict'] for x in n['open']): return 'human', pct, []
    return 'clear', pct, []

def next_steps(rows, distrust):
    """What to do, most important first: strict items before the others, then in the order of tree.STEPS."""
    todo = ["🧰 Repair the test setup first. Until then, nothing here counts"] if distrust else []
    for r in sorted((r for r in rows if r['step'] not in (None, 'DONE', 'SKIP')), key=lambda r: (not r['strict'], list(tree.STEPS).index(r['step']))):
        why = {'ASK': f"Whom: {r['ask']}. So far: {r['by']}.", 'TEST': f"We are {r['sure']}/5 sure. {r['doubt']}."}.get(r['step'], f"Wanted: {r['by']}.")
        todo.append(f"{'❗' if r['strict'] else '💡'} **{r['q']}** Now: {r['a']}. {tree.STEPS[r['step']][0]}. {why}")
    return todo
TITLE = {'clear': '🟢 CLEAR', 'human': '🟡 NEEDS A HUMAN', 'fail': '🔴 FAIL'}

def facts_of(case): return facts_reports.computed(case['version'], case.get('stories')) if case.get('kind') == 'report' else facts.computed(case['version'])

def main(path):
    case = json.load(open(path))
    if not is_clear(case):
        p = case.get('problem', {}); print(f"# {case['case']}\n\n## 🛑 STOP: it is not clear what is being asked\n\nAsk first. Build and test nothing yet.\n")
        for k, q in (('steps', 'The user does'), ('happens', 'What happens'), ('expected', 'What was expected')): print(f"- **{q}:** {p.get(k, '').strip() or '❓ missing'}")
        doubt = case.get('axes', {}).get('problem', {}).get('doubt')
        if doubt: print(f'- **Doubt:** {doubt}')
        return 4
    c = facts_of(case); rows, errors = check(case, c); p = case.get('problem', {})
    if errors: print('The sheet is wrong:\n- ' + '\n- '.join(errors)); return 2
    result, pct, why = score(rows, c['bad']); count = lambda l: sum(r['light'] == l for r in rows)
    print(f"# {case['case']}\n\n## {TITLE[result]}: {pct}% green\n\n{count('green')} green, {count('red')} red, {count('open')} open.\n")
    for w in why: print(f'- {w}')
    print('\n**Next steps, most important first:**\n'); [print(f'{i}. {t}') for i, t in enumerate(next_steps(rows, c['bad']), 1)]
    print(f"\n**Question:** {case['question']}\n\n- **The user does:** {p['steps']}\n- **What happens:** {p['happens']}\n- **What was expected:** {p['expected']}\n")
    g = case['axes'].get('concern', {}); layers = CONFIG['layers']
    if g.get('parts'):
        print('**Who decides what**\n\n| | Layer | Decides here | Where to look | Whom to ask |\n|---|---|---|---|---|')
        for k, v in layers.items(): print(f"| {'👉 ' if k in g['a'] else ''}{k} | {v['name']} | {g['parts'].get(k, 'nothing in this case')} | {v['look']} | {v['ask']} |")
        print()
    L = {'green': '🟢', 'red': '🔴', 'open': '🟡', 'skip': '➖', 'info': ''}
    print('| | | Axis | Answer | Confidence | Why | Next step | Avi |\n|---|---|---|---|---|---|---|---|')
    for r in rows: print(f"| {L[r['light']]} | {'' if r['light'] == 'info' else '❗' if r['strict'] else '💡'} | {r['q']} | {r['a']} | {str(r['sure']) + '/5' if r['sure'] else ''} | {r['why']}{'. **Doubt:** ' + r['doubt'] if r['doubt'] else ''} | {tree.STEPS[r['step']][0] if r['step'] else ''} | {r['note']} |")
    print('\n❗ strict: if it fails, the case fails. 💡 nice to have. Lines without a light only describe the case.')
    return {'clear': 0, 'fail': 1, 'human': 3}[result]
if __name__ == '__main__': sys.exit(main(sys.argv[1]))
