"""Reads the recorded rows of one version and works out the facts: is the setup trustworthy, who wrote each value, and is
what the form says true? No opinions. Usage: facts.py <version> ...  (exit code 1 if a setup can't be trusted)"""
import json, os, sys
from pathlib import Path
here = os.path.dirname(os.path.abspath(__file__)); WAYS = ('fake', 'real', 'browser')
SPEC = json.load(open(f'{here}/stories.json')); STORIES = {s['id']: s for s in SPEC['stories']}
OWNER = {'server': '🗄️', 'user': '⌨️', 'app': '🧹'}

def read(version, way): return [json.loads(l) for l in Path(here, 'results', f'{version}-{way}.txt').read_text().splitlines()]
def typed(story): return {s['type']: s['text'] for run in story['runs'] for s in run if 'type' in s}

def owner(story, field, value):
    """Who wrote this value. If nobody did, or two who are not the same, it can't be told."""
    wrote = {'server': SPEC['start'][field], 'user': typed(story).get(field), 'app': story.get('app_writes', {}).get(field)}
    who = [o for o, v in wrote.items() if v is not None and v == value]
    return who[0] if len(who) == 1 else None

def expected_rows():
    n = 0
    for s in STORIES.values():
        for run in s['runs']: n += sum(len(SPEC['fields']) for x in run if 'look' in x) + sum(x.get('do') == 'leave' for x in run)
    return n

def distrust(rows_by_way):
    """The reasons not to trust the setup."""
    bad = []; base = rows_by_way['browser']
    for w, rows in rows_by_way.items():
        if len(rows) != expected_rows(): bad.append(f'{w}: {len(rows)} rows, expected {expected_rows()}')
        if rows != base: bad.append(f'{w} and browser record different things')
        for r in rows:
            s = STORIES[r[0]]
            if r[1] == 'leave': ok = r[2] == {'works': 'allowed', 'unsaved': 'refused'}.get(s.get('known'), r[2])
            else:
                _, step, f, screen, unsaved, stored = r; want = typed(s).get(f, SPEC['start'][f])
                ok = {'works': screen == stored == want and unsaved == 'no',
                      'unsaved': screen == want and stored == SPEC['start'][f] and unsaved == 'yes'}.get(s.get('known'), True)
                if not owner(s, f, screen) or not owner(s, f, stored): bad.append(f'{w}: nobody, or more than one, wrote a value in {r}')
            if not ok: bad.append(f"{w}: known to be '{s['known']}', but not seen that way: {r}")
    return bad

def words(rows):
    """For each look: does the form's word 'unsaved changes' fit what is stored?"""
    looks = {}
    for r in rows:
        if r[1] == 'leave': continue
        s = STORIES[r[0]]; l = looks.setdefault((r[0], r[1]), {'differ': [], 'purpose': [], 'unsaved': r[4] == 'yes', 'who': {}})
        l['who'][r[2]] = (owner(s, r[2], r[3]), owner(s, r[2], r[5]))
        if r[3] != r[5]: l['purpose' if r[2] in s.get('on_purpose', []) and owner(s, r[2], r[3]) == 'app' else 'differ'].append(r[2])
    for l in looks.values():
        l['word'] = ('⚠️' if l['unsaved'] else '❌') if l['differ'] else '🔔' if l['unsaved'] else '🙈' if l['purpose'] else '✅'
    return looks
MEANING = {'✅': 'all is stored, and the form says so', '⚠️': 'something is not stored, and the form says so', '❌': 'something is not stored, and nothing says so',
           '🙈': 'differs on purpose: the app said so', '🔔': 'false warning: all is stored'}

def computed(version):
    rows = {w: read(version, w) for w in WAYS}; bad = distrust(rows); ls = words(rows['browser'])
    seen = {l['word'] for l in ls.values()}
    return {'bad': bad, 'looks': ls, 'agree': ['❌'] if '❌' in seen else ['⚠️'] if '⚠️' in seen else ['✅'], 'warn': ['🔔'] if '🔔' in seen else ['🔕'],
            'leave': {r[0]: r[2] for r in rows['browser'] if r[1] == 'leave'}}

def main(versions):
    c = {v: computed(v) for v in versions}
    print('| Story | Step | ' + ' | '.join(versions) + ' |\n' + '|---' * (2 + len(versions)) + '|')
    for k in c[versions[0]]['looks']:
        cell = lambda l: l['word'] + ' ' + ', '.join(f"{f}: {OWNER.get(a, '❓')}/{OWNER.get(b, '❓')}" for f, (a, b) in l['who'].items() if a != b)
        print(f'| {k[0]} | {k[1]} | ' + ' | '.join(cell(c[v]['looks'][k]) for v in versions) + ' |')
    for s in c[versions[0]]['leave']: print(f'| {s} | leave after it | ' + ' | '.join(c[v]['leave'][s] for v in versions) + ' |')
    print('\n' + ', '.join(f'{e} {m}' for e, m in MEANING.items()) + '. For a value that differs: who wrote it on the screen / in the database (🗄️ was there before, ⌨️ user, 🧹 app).')
    for v in versions: print(f"\nSetup for {v}: " + ('trusted' if not c[v]['bad'] else 'NOT trusted\n- ' + '\n- '.join(c[v]['bad'])))
    return any(c[v]['bad'] for v in versions)
if __name__ == '__main__': sys.exit(main(sys.argv[1:]))
