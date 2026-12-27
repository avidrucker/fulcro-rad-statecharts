"""Like facts.py, for the stories in reports.json: do the rows on the screen fit the filter, the page and the database?
What the right rows are is worked out here, from the database as it was read, and not by the code under test.
Usage: facts_reports.py <version> ...  (exit code 1 if a setup can't be trusted)"""
import json, os, sys
from pathlib import Path
here = os.path.dirname(os.path.abspath(__file__)); WAYS = ('fake', 'real', 'browser')
SPEC = json.load(open(f'{here}/reports.json')); STORIES = {s['id']: s for s in SPEC['stories']}
MEANING = {'✅': 'the right rows', '🕰️': 'rows from before, the database has changed', '❌': 'rows of another filter or page',
           '↩️': 'the filter of the user is gone'}

def read(version, way): return [json.loads(l) for l in Path(here, 'results', f'{version}-reports-{way}.txt').read_text().splitlines()]

def right(tickets, shown, page, paged):
    """The names that belong on the screen, and "page of pages"."""
    names = [n for i, n, s in sorted(tickets) if shown in ('', None, 'all', s)]
    if not paged: return names, '1 of 1'
    size = SPEC['page_size']; return names[(page - 1) * size:page * size], f'{page} of {max(1, -(-len(names) // size))}'

def fit(row, earlier):
    """`earlier` holds the rows recorded before it in the same story."""
    story, _, shown, names, pages, tickets = row; paged = STORIES[story]['screen'] == 'paged list'; page = int(pages.split()[0])
    if (names, pages) == right(tickets, shown, page, paged): return '✅'
    before = [SPEC['start']] + [e[5] for e in earlier]
    return '🕰️' if any(names == right(t, shown, page, paged)[0] for t in before if t != tickets) else '❌'

def wanted_filter(story, look):
    """What the user would expect in the filter: the link if there is one, else what they typed last, else the default."""
    typed = None
    for s in story['steps']:
        if s['do'] == 'filter': typed = s['text']
        if s['do'] == 'open': now = s.get('link') or typed or SPEC['default_filter']
        if s['do'] == 'filter': now = typed
        if s.get('look') == look: return now

def came_back(story, look):
    left = False
    for s in story['steps']:
        left = left or s['do'] == 'leave'
        if s.get('look') == look: return left

def judge(rows):
    """For each look: the word for the rows, and whether the filter is the one that the user expects."""
    out = {}
    for n, r in enumerate(rows):
        out[r[0], r[1]] = {'rows': fit(r, [e for e in rows[:n] if e[0] == r[0]]), 'filter': r[2] == wanted_filter(STORIES[r[0]], r[1]), 'shown': r[2], 'names': r[3], 'pages': r[4]}
    return out

def distrust(rows_by_way):
    bad = []; base = rows_by_way['browser']; want = [(s['id'], x['look']) for s in STORIES.values() for x in s['steps'] if 'look' in x]
    for w, rows in rows_by_way.items():
        if [(r[0], r[1]) for r in rows] != want: bad.append(f'{w}: not every look was recorded'); continue
        if rows != base: bad.append(f'{w} and browser record different things')
        db = {}
        for s in STORIES.values():  # the database must hold what the story put there
            now = [list(t) for t in SPEC['start']]
            for x in s['steps']:
                if x['do'] == 'add': now.append(x['ticket'])
                if 'look' in x: db[s['id'], x['look']] = sorted(now)
        for r in rows:
            if sorted(r[5]) != db[r[0], r[1]]: bad.append(f'{w}: the database does not hold what the story put there: {r[:2]}')
        for (s, look), j in judge(rows).items():
            k = STORIES[s].get('known')
            if k == 'right' and (j['rows'] != '✅' or not j['filter']): bad.append(f'{w}: known to be right, but not seen that way: {s}, {look}')
            if k == 'outdated' and j['rows'] != '🕰️': bad.append(f'{w}: known to be outdated, but not seen that way: {s}, {look}')
    return bad

def computed(version, stories=None):
    """`stories` are the ones that a case is about. The known ones only check the setup."""
    rows = {w: read(version, w) for w in WAYS}; bad = distrust(rows); j = judge(rows['browser'])
    mine = {k: v for k, v in j.items() if (k[0] in stories if stories else not STORIES[k[0]].get('known'))}
    plain = [v['rows'] for k, v in mine.items() if not STORIES[k[0]].get('keep')]
    kept = [v['names'] == j[k[0], next(l for s, l in j if s == k[0])]['names'] for k, v in mine.items() if STORIES[k[0]].get('keep') and came_back(STORIES[k[0]], k[1])]
    back = [v['filter'] for k, v in mine.items() if came_back(STORIES[k[0]], k[1])]
    return {'bad': bad, 'looks': j, 'rows': ['❌' if '❌' in plain else '🕰️' if '🕰️' in plain else '✅' if plain else '➖'],
            'filter': ['➖' if not back else '✅' if all(back) else '↩️'], 'kept': ['➖' if not kept else '✅' if all(kept) else '🔄']}

def main(versions):
    c = {v: computed(v) for v in versions}
    print('| Story | Step | ' + ' | '.join(versions) + ' |\n' + '|---' * (2 + len(versions)) + '|')
    short = lambda n: ', '.join(n) if len(n) < 6 else f'{len(n)} rows'
    for k in c[versions[0]]['looks']:
        print(f'| {k[0]} | {k[1]} | ' + ' | '.join((lambda l: f"{l['rows']}{'' if l['filter'] else ' ↩️'} \"{l['shown']}\", page {l['pages']}: {short(l['names'])}")(c[v]['looks'][k]) for v in versions) + ' |')
    print('\n' + ', '.join(f'{e} {m}' for e, m in MEANING.items()) + '.')
    for v in versions: print(f'\nSetup for {v}: ' + ('trusted' if not c[v]['bad'] else 'NOT trusted\n- ' + '\n- '.join(c[v]['bad'])))
    return any(c[v]['bad'] for v in versions)
if __name__ == '__main__': sys.exit(main(sys.argv[1:]))
