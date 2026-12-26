"""Makes one table from the results of all versions: a row per story, a column per version.
Usage: table.py <dir with one directory of results per version> <version>..."""
import json, pathlib, sys
root, arms = pathlib.Path(sys.argv[1]), sys.argv[2:]
res = {a: {p.stem: json.loads(p.read_text()) for p in (root / a).glob('*.json')} for a in arms}
names = sorted({n for r in res.values() for n in r})
print('| Story | ' + ' | '.join(arms) + ' |\n|---' + '|---' * len(arms) + '|')
for n in names:
    title = next(r[n]['title'] for r in res.values() if n in r)
    cells = [('did not run' if n not in res[a] else 'yes' if res[a][n]['ok'] else ("**CAN'T**: " if res[a][n]['stopped'] else '**NO**: should have seen ') + '; '.join(res[a][n]['failed'])) for a in arms]
    print(f'| {title} | ' + ' | '.join(cells) + ' |')
