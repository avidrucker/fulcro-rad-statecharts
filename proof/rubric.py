"""Rubric question 1: whose truth is it? Usage: rubric.py <version> ...

FACT: for each recorded step, whose name is on the screen and whose is in the database. A name belongs to somebody only
if it is exactly the text that they wrote. DECISION: whose it should be, from decisions.json. It counts only once Avi
has decided. Exit code: 0 all decided and met, 1 not met, 2 the data can't be judged, 3 waiting for Avi, or only decided for now."""
import json, os, re, sys
here = os.path.dirname(os.path.abspath(__file__))
OWNER = {'user': '⌨️ user', 'app': '🧹 app', 'server': '🗄️ server'}
# Who wrote which name in each story. `server` is what the database held before the story.
WROTE = {'message': {'server': 'Sally', 'user': 'Sally Ann'},
         'tidy': {'server': 'Sally', 'user': '  Sally Ann ', 'app': 'Sally Ann'},
         'not saved': {'server': 'Sally', 'user': 'Sara'}}

class CantJudge(Exception): pass

def owner(story, name):
    who = [o for o, n in WROTE[story].items() if n == name]
    if len(who) != 1: raise CantJudge(f'{story}: {name!r} was written by {who or "nobody"}')
    return who[0]

def agreement(screen, unsaved, stored):
    if screen == stored: return '✅ same'
    return '⚠️ differ, the form says so' if unsaved == 'yes' else '❌ differ, and nothing says so'

def read(version, way):
    for l in open(f'{here}/results/{version}-{way}.txt'):
        r = [None if x == 'nil' else json.loads(x) for x in re.findall(r'"[^"]*"|nil', l)]
        if len(r) == 5: yield r

def facts(version):
    """The facts, which must be the same three ways."""
    per_way = [[(a, s, owner(a, scr), u, owner(a, db), agreement(scr, u, db)) for a, s, scr, u, db in read(version, w)] for w in ('fake', 'real', 'browser')]
    if not per_way[0] or any(p != per_way[0] for p in per_way): raise CantJudge(f'{version}: the three ways differ')
    return per_way[0]

def judge(decision, fs):
    """D1 kind: the steps of one story, after a save, where the form claims that everything is saved. Rule kind: all steps."""
    if decision.get('not_ours'): return 'not ours', None
    if decision.get('rule') == 'no silent difference':
        if not fs: raise CantJudge(f"{decision['id']}: no step to judge")
        silent = any(f[5].startswith('❌') for f in fs)
        met = lambda want: {'no': not silent, 'yes': True}[want]
        if decision['avi'] is None and decision.get('interim'): return 'interim', met(decision['interim'])
        return ('waiting' if decision['avi'] is None else 'met' if met(decision['avi']) else 'not met'), met(decision['claude'])
    cases = [f for f in fs if f[0] == decision['story'] and f[1] != 'opened' and f[3] == 'no']
    if not cases: raise CantJudge(f"{decision['id']}: no step to judge")
    met = lambda want: all(f[4] == want for f in cases)
    if decision['avi'] is None: return 'waiting', met(decision['claude'])
    return ('met' if met(decision['avi']) else 'not met'), met(decision['claude'])

def main(versions):
    decisions = json.load(open(f'{here}/decisions.json')); code = 0
    print('## Fact: whose name is it?\n\n| Story | Step | ' + ' | '.join(f'{v}: screen | {v}: database | {v}: do they agree?' for v in versions) + ' |')
    print('|---' * (2 + 3 * len(versions)) + '|')
    all_facts = {v: facts(v) for v in versions}
    for i, f in enumerate(all_facts[versions[0]]):
        print(f'| {f[0]} | {f[1]} | ' + ' | '.join(f'{OWNER[g[i][2]]} | {OWNER[g[i][4]]} | {g[i][5]}' for g in all_facts.values()) + ' |')
    print('\n## Decision: whose name should it be?\n\n| | Question | Claude (opinion) | Avi (decides) | ' + ' | '.join(versions) + ' |\n' + '|---' * (4 + len(versions)) + '|')
    for d in decisions:
        res = [judge(d, all_facts[v]) for v in versions]
        text = {'interim': lambda c: '📌 interim: ' + ('met' if c else 'not met'), 'not ours': lambda c: '➖', 'waiting': lambda c: '⏳ open. By Claude\'s opinion: ' + ('met' if c else 'not met'), 'met': lambda c: '👍 met', 'not met': lambda c: '👎 not met'}
        print(f"| {d['id']} | {d['question']} | {OWNER.get(d['claude'], d['claude'])} | {'➖ not ours to decide: ' + d['not_ours'] if d.get('not_ours') else OWNER.get(d['avi'], d['avi']) if d['avi'] else '📌 ' + d['interim'] + ', for now' if d.get('interim') else '⏳ not decided'} | " + ' | '.join(text[r](c) for r, c in res) + ' |')
        code = max(code, 3 if any(r in ('waiting', 'interim') for r, _ in res) else 1 if any(r == 'not met' for r, _ in res) else 0)
    return code

if __name__ == '__main__':
    try: sys.exit(main(sys.argv[1:]))
    except CantJudge as e: print("CAN'T JUDGE:", e); sys.exit(2)
