"""Checks the scenarios in proof/scenarios and writes results/scenarios.md.
Every rule (a Then, or an And after it) needs one BCP 14 word, an author, who directed it, a status and a source.
An unknown author, director or source is written `???`. It is allowed, and it is listed first in the result.
Run: python3 proof/scenarios.py   Exit code 1: something is wrong."""
import functools, glob, json, os, re, subprocess, sys, zipfile
HERE = os.path.dirname(os.path.abspath(__file__))
FORK = 'avidrucker/fulcro-rad-statecharts'; TONY = '9ec570f'; RAD = '1.6.24'; UNKNOWN = '???'
WORDS = ('MUST NOT', 'SHOULD NOT', 'MUST', 'SHOULD', 'MAY')
STATUS = {'settled': '✅', 'our reading': '👓', 'for now': '📌', 'open question': '❓', 'proposal': '💡', 'disputed': '⚔️'}
LONGEST_QUOTE = 15
TRACE = re.compile(r'# Author: (.+?) \| Directed by: (.+?) \| Status: (.+?) \| Rests on: (.+?)(?: \| Against: (.+))?$')
SOURCE = re.compile(r'(spec|rad) ([\w./-]+?)(?::(\d+))?(?: "(.+)")?$|issue (\d+)(?:#(\d+))?$')

def parse(text):
    """The rules in one feature file: a list of dicts."""
    rules, scenario, then, rule = [], None, False, None
    for n, line in enumerate(text.splitlines(), 1):
        s = line.strip()
        if m := re.match(r'(Scenario|Background):\s*(.*)', s): scenario, then, rule = m[2] or 'Background', False, None
        elif m := re.match(r'(Given|When|Then|And|But)\b\s*(.*)', s):
            if m[1] in ('Given', 'When'): then = False
            if m[1] == 'Then': then = True
            rule = {'line': n, 'scenario': scenario, 'text': s, 'is_rule': then}
            rules.append(rule)
        elif s.startswith('# Checked by: ') and rule: rule['check'] = s[14:]
        elif s.startswith('#') and rule: rule['trace'] = s
    return rules

def words(text):
    """The BCP 14 words outside quotes."""
    return re.findall(r'\b(?:%s)\b' % '|'.join(WORDS), re.sub(r'"[^"]*"|`[^`]*`', '', text))

@functools.lru_cache(None)
def spec_lines(path):
    r = subprocess.run(['git', 'show', f'{TONY}:{path}'], capture_output=True, text=True, cwd=HERE)
    return r.stdout.splitlines() if r.returncode == 0 else None
@functools.lru_cache(None)
def rad_lines(path):
    jar = glob.glob(os.path.expanduser(f'~/.m2/**/fulcro-rad-{RAD}.jar'), recursive=True)
    if not jar: sys.exit(f'fulcro-rad {RAD} is not in ~/.m2')
    try: return zipfile.ZipFile(jar[0]).read(path).decode().splitlines()
    except KeyError: return None
@functools.lru_cache(None)
def issue_there(number, comment=None):
    path = f'issues/comments/{comment}' if comment else f'issues/{number}'
    r = subprocess.run(['gh', 'api', f'repos/{FORK}/{path}', '--jq', '.issue_url // .url'], capture_output=True, text=True)
    return r.returncode == 0 and r.stdout.strip().endswith(f'/issues/{number}')

def source(ref):
    """(problems, link) of one reference."""
    if ref == UNKNOWN: return [], UNKNOWN
    m = SOURCE.match(ref)
    if not m: return [f'cannot follow the reference: {ref}'], ref
    kind, path, line, quote, issue, comment = m.groups()
    if issue:
        url = f'https://github.com/{FORK}/issues/{issue}' + (f'#issuecomment-{comment}' if comment else '')
        return [] if issue_there(issue, comment) else [f'does not exist: {ref}'], f'[issue {issue}]({url})'
    lines = (spec_lines if kind == 'spec' else rad_lines)(path); bad = []; name = path.split('/')[-1]
    if lines is None: return [f'no such file: {path}'], ref
    if kind == 'spec' and not line: bad.append(f'a spec needs a line number: {path}')
    if kind == 'rad' and not quote: bad.append(f'a place in the original RAD needs a quote: {path}')
    if line and not 0 < int(line) <= len(lines): return bad + [f'{path} has no line {line}'], ref
    if quote:
        if len(quote.split()) > LONGEST_QUOTE: bad.append(f'quote longer than {LONGEST_QUOTE} words')
        found = [i for i, l in enumerate(lines, 1) if quote in l and (not line or i == int(line))]
        if not found: bad.append(f'the quote is not there: {ref}')
        else: line = found[0]
    repo = f'fulcrologic/fulcro-rad-statecharts/blob/{TONY}/{path}' if kind == 'spec' else f'fulcrologic/fulcro-rad/blob/fulcro-rad-{RAD}/src/main/{path}'
    who = "Tony's spec" if kind == 'spec' else 'original RAD'
    link = f'[{name}, line {line}](https://github.com/{repo}#L{line})' if kind == 'spec' else f'{name}, line {line}'
    return bad, f'{who}: {link}' + (f' "{quote}"' if quote else '')

def test_name(title): return re.sub(r"[^\w?!*+<>=.$&%-]", '-', title)
def load():
    here = lambda *p: os.path.join(HERE, *p)
    table = {}
    for f in ('facts.md', 'facts-reports.md'):
        head = None
        for l in open(here('results', f)):
            c = [x.strip() for x in l.strip().strip('|').split('|')]
            if l.startswith('| Story'): head = c
            elif l.startswith('| ') and head: table[c[0], c[1]] = dict(zip(head[2:], c[2:]))
    return {'tests': json.load(open(here('results', 'pr-tests.json'))), 'stories': table}

def outcome(check, pr, facts):
    """(problems, met without the PR, met with the PR)"""
    if check is None: return ['nothing says how it is checked'], None, None
    if check == UNKNOWN: return [], None, None
    if check == 'issue 9': return [], False, True   # build and Chrome run, written down in issue 9
    if m := re.match(r'test "(.+)"$', check):
        t = facts['tests'].get(pr, {}).get(test_name(m[1]))
        if not t: return [f'no such test for PR {pr}: {m[1]}'], None, None
        ok = lambda r: r['fail'] == 0 and r['pass'] > 0
        return [], ok(t['without']), ok(t['with'])
    if m := re.match(r'story "(.+)", step "(.+)"$', check):
        row = facts['stories'].get((m[1], m[2]))
        if not row or f'pr{pr}' not in row: return [f'no result of PR {pr} for: {check}'], None, None
        ok = lambda cell: not re.search('❌|🕰️|↩️', cell)
        return [], ok(row['tony']), ok(row[f'pr{pr}'])
    return [f'cannot follow the check: {check}'], None, None

def judge(rule, pr, facts):
    """The rule with its problems, links and outcome. None for a step that is no rule."""
    w = words(rule['text'])
    if not rule['is_rule']:
        return {**rule, 'bad': ['a BCP 14 word outside a Then']} if w else None
    bad = []
    if len(w) != 1: bad.append(f'needs exactly one BCP 14 word, has {len(w)}')
    m = TRACE.match(rule.get('trace', ''))
    if not m: return {**rule, 'bad': bad + ['needs: # Author | Directed by | Status | Rests on']}
    author, director, status, rests, against = m.groups()
    if status not in STATUS: bad.append(f'unknown status: {status}')
    b, link = source(rests); bad += b; alink = None
    if against: b, alink = source(against); bad += b
    if status == 'settled' and not rests.startswith(('spec', 'rad')): bad.append('settled, but it rests on no spec and not on the original RAD')
    if status == 'settled' and against: bad.append('settled, but a source says otherwise')
    if status == 'disputed' and not against: bad.append('disputed, but no source says otherwise')
    if status == 'for now' and director == UNKNOWN: bad.append('"for now" is a decision, so somebody made it')
    b, before, after = outcome(rule.get('check'), pr, facts); bad += b
    return {**rule, 'bad': bad, 'author': author, 'director': director, 'status': status, 'rests': link, 'against': alink, 'before': before, 'after': after}

def look_first(r):
    """Why this rule deserves a look first, or None."""
    why = [f'{k}: {UNKNOWN}' for k, v in (('author', r['author']), ('directed by', r['director']), ('source', r['rests'])) if v == UNKNOWN]
    if r['against']: why.append('a source says otherwise')
    if r['after'] is False: why.append('the PR does not meet it')
    if r['after'] is None: why.append('not checked')
    return ', '.join(why) or None

def sheet(files, facts):
    out, wrong, rules = [], [], []
    for name, text in files:
        pr = re.search(r'\d+', name)[0]
        for r in filter(None, (judge(r, pr, facts) for r in parse(text))):
            wrong += [f'{name}:{r["line"]}: {b}' for b in r['bad']]
            if not r['bad']: rules.append({**r, 'pr': pr})
    yes = lambda b: {True: 'yes', False: '**no**', None: UNKNOWN}[b]
    cell = lambda s: s.replace('|', '\\|')
    first = [r for r in rules if look_first(r)]
    out += ['# The rules of PRs 31 to 37, and where each one comes from', '',
            'Made by `scenarios.py` from the files in `proof/scenarios`. Do not edit.', '',
            f'{len(rules)} rules. ' + ', '.join(f'{STATUS[s]} {s}: {sum(r["status"] == s for r in rules)}' for s in STATUS) + '.', '',
            f'## Look here first ({len(first)})', '', '| PR | Rule | Why |', '|---|---|---|']
    out += [f'| {r["pr"]} | {cell(r["text"])} | {look_first(r)} |' for r in first]
    out += ['', '## All rules', '', "| PR | Rule | Status | Author | Directed by | Rests on | Met by Tony's code | Met with the PR |", '|---|---|---|---|---|---|---|---|']
    out += [f'| {r["pr"]} | {cell(r["text"])} | {STATUS[r["status"]]} {r["status"]} | {r["author"]} | {r["director"]} | {cell(r["rests"])}' + (f'. **Against:** {cell(r["against"])}' if r['against'] else '') + f' | {yes(r["before"])} | {yes(r["after"])} |' for r in rules]
    return '\n'.join(out) + '\n', wrong

if __name__ == '__main__':
    files = [(os.path.basename(p), open(p).read()) for p in sorted(glob.glob(os.path.join(HERE, 'scenarios', '*.feature')))]
    text, wrong = sheet(files, load())
    missing = [n for n in range(31, 38) if not any(f'pr-{n}.' in f for f, _ in files)]
    wrong += [f'no scenarios for PR {n}' for n in missing]
    if wrong: print('\n'.join(wrong)); sys.exit(1)
    open(os.path.join(HERE, 'results', 'scenarios.md'), 'w').write(text); print(text)
