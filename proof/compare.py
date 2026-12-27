"""Compares the recorded results. Usage: compare.py <version> ... Exits with 1 if the setup can't be trusted: the three
ways disagree, the known-good story looks bad, or the known-unsaved story looks saved."""
import json, os, re, sys
here = os.path.dirname(os.path.abspath(__file__)); WAYS = ['fake', 'real', 'browser']; bad = []
def rows(v, w): return [[None if x == 'nil' else json.loads(x) for x in re.findall(r'"[^"]*"|nil', l)] for l in open(f'{here}/results/{v}-{w}.txt') if l.strip()]
def facts(rs):
    d = {(r[0], r[1]): r[2:] for r in rs}; t = lambda s: d[('tidy', s)]
    return d, [('After a save, the form says there are no unsaved changes', t('saved')[1] == 'no'),
               ('After a save, the user can leave the form', t('leave') == ['allowed']),
               ('After a save, the screen shows what the database has', t('saved')[0] == t('saved')[2]),
               ('After saving again, the screen shows what the database has', t('saved again')[0] == t('saved again')[2]),
               ('After a reload, the user sees the same name as before it', t('reloaded')[0] == t('saved again')[0])]
table = {}
for v in sys.argv[1:]:
    for w in WAYS:
        rs = rows(v, w); d, f = facts(rs); table[v, w] = f
        if len(rs) != 12: bad.append(f'{v} {w}: {len(rs)} rows, expected 12')
        if rs != rows(v, 'browser'): bad.append(f'{v}: {w} and browser disagree: ' + str([(a, b) for a, b in zip(rs, rows(v, "browser")) if a != b]))
        good = [['message', s, 'Sally Ann', 'no', 'Sally Ann'] for s in ('saved', 'saved again', 'reloaded')] + [['message', 'leave', 'allowed']]
        for g in good:
            if g not in rs: bad.append(f'{v} {w}: known to work, but looks broken: {g}')
        for g in [['not saved', 'typed', 'Sara', 'yes', 'Sally'], ['not saved', 'leave', 'refused']]:
            if g not in rs: bad.append(f'{v} {w}: known to be unsaved, but not seen as such: {g}')
print('| The user would expect | ' + ' | '.join(f'{v}: {w}' for v in sys.argv[1:] for w in WAYS) + ' |'); print('|---' * (1 + 3 * len(sys.argv[1:])) + '|')
for i in range(5):
    print('| ' + table[sys.argv[1], 'fake'][i][0] + ' | ' + ' | '.join('yes' if table[v, w][i][1] else '**NO**' for v in sys.argv[1:] for w in WAYS) + ' |')
print('\nSetup checks: ' + ('all passed' if not bad else 'FAILED\n- ' + '\n- '.join(bad))); sys.exit(bool(bad))
