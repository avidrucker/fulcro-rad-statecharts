"""Checks facts.py and case.py themselves. Needs the results of `tony` and `pr37`. Run: python3 proof/test_team_axes.py"""
import copy, json, unittest
import case as c, facts as f
ROWS = {w: f.read('tony', w) for w in f.WAYS}; CASE = json.loads((c.here / 'cases/issue-6-tony.json').read_text()); TONY = f.computed('tony')
S = f.STORIES
def spoiled(way, change):
    r = copy.deepcopy(ROWS); change(r[way]); return f.distrust(r)
def look(story, screen, unsaved, stored, field='password'): return f.words([[story, 'x', field, screen, unsaved, stored]])[story, 'x']['word']
def errors(change):
    k = copy.deepcopy(CASE); change(k); return c.check(k, TONY)[1]
def row(light, strict=False, q='Q'): return {'q': q, 'a': 'A', 'strict': strict, 'strict_why': 'W', 'light': light, 'note': '', 'sure': 5, 'doubt': ''}
class Facts(unittest.TestCase):
    def test_owner(self):
        self.assertEqual(['user', 'app', 'server', None, None], [f.owner(S['tidy'], 'name', v) for v in ('  Sally Ann ', 'Sally Ann', 'Sally', 'Sal', None)])
    def test_two_owners_is_nobody(self): self.assertIsNone(f.owner({'runs': [[{'type': 'name', 'text': 'Bo'}]], 'app_writes': {'name': 'Bo'}}, 'name', 'Bo'))
    def test_the_real_setup_is_trusted(self): self.assertEqual([], f.distrust(ROWS))
    def test_spoiled_setups_are_not(self):
        first = lambda s, step: next(i for i, r in enumerate(ROWS['fake']) if r[:2] == [s, step])
        for name, way, change in [('a missing row', 'fake', lambda r: r.pop()), ('one other value', 'real', lambda r: r[first('tidy', 'saved')].__setitem__(4, 'no')),
                                  ('fake server lost the name', 'fake', lambda r: r[first('message', 'saved')].__setitem__(5, None))]:
            with self.subTest(name): self.assertTrue(spoiled(way, change))
    def test_the_same_mistake_in_all_ways_is_still_seen(self):
        for s, step, i, v in [('message', 'saved', 4, 'yes'), ('not saved', 'typed', 4, 'no'), ('message', 'leave', 2, 'refused'), ('not saved', 'leave', 2, 'allowed')]:
            r = copy.deepcopy(ROWS)
            for w in r: next(x for x in r[w] if x[:2] == [s, step])[i] = v
            with self.subTest((s, step)): self.assertTrue(any('known to be' in b for b in f.distrust(r)))
    def test_the_same_missing_row_in_all_ways_is_still_seen(self):
        self.assertTrue(f.distrust({w: r[:-1] for w, r in ROWS.items()}))
    def test_the_forms_word(self):
        self.assertEqual(['✅', '🔔', '❌', '⚠️'], [look('password', a, u, b) for a, u, b in [('new-pass', 'no', 'new-pass'), ('new-pass', 'yes', 'new-pass'), ('', 'no', 'new-pass'), ('', 'yes', 'new-pass')]])
    def test_on_purpose_only_if_the_app_said_so_and_wrote_it(self):
        self.assertEqual(['🙈', '🔔', '❌'], [look('password, said', a, u, b) for a, u, b in [('', 'no', 'new-pass'), ('', 'yes', 'new-pass'), ('new-pass', 'no', 'old-pass')]])
        self.assertEqual('❌', look('both, said', 'Sally Ann', 'no', '  Sally Ann ', 'name'))
class Sheet(unittest.TestCase):
    def test_the_real_cases_have_no_errors(self):
        for p in (c.here / 'cases').glob('*.json'): self.assertEqual([], c.check(json.loads(p.read_text()), TONY)[1], p.name)
    def test_spoiled_sheets_are_rejected(self):
        for text, ch in {'is not answered': lambda k: k['axes'].pop('job'), 'unknown answer': lambda k: k['axes']['job'].update(a=['🐙']), 'has no reason': lambda k: k['axes']['job'].update(a=['➖'], why=' '),
                         'not in the spec': lambda k: k['axes']['spec']['quote'].update(text='nonsense'), 'is missing': lambda k: k['problem'].update(expected=''), 'not an axis': lambda k: k['axes'].update(colour={}),
                         'must not be typed': lambda k: k['axes'].update(agree={'a': ['✅'], 'why': 'trust me'}), 'being strict': lambda k: k.update(strict={'agree': {'strict': False}})}.items():
            with self.subTest(text): e = errors(ch); self.assertEqual(1, len(e), e); self.assertIn(text, e[0])
    def test_a_quote_is_needed(self): self.assertEqual(1, len(errors(lambda k: k['axes']['spec'].pop('quote'))))
    def test_avis_answer(self):
        x = {'id': 'job', 'avi': True, 'green': ['📚'], 'red': ['🧩']}
        self.assertEqual(['open', 'open', 'green', 'red', 'skip', 'open'], [c.light(x, {'confidence': 5, **g}) for g in [{'a': ['📚']}, {'a': ['📚'], 'interim': ['📚']}, {'a': ['📚'], 'avi': ['📚']}, {'a': ['📚'], 'avi': ['🧩']}, {'a': ['➖']}, {'a': ['🚧']}]])
    def test_confidence_must_be_1_to_5(self):
        for n in (0, 6, None, '5', 4.5, True):
            with self.subTest(n): self.assertEqual(1, len(errors(lambda k: k['axes']['solution'].update(confidence=n))))
    def test_a_doubt_must_be_named(self): self.assertEqual(1, len(errors(lambda k: k['axes']['spec'].pop('doubt'))))
    def test_an_unsure_answer_is_open_whatever_it_says(self):
        x = {'id': 'spec', 'green': ['📜'], 'red': ['🙅']}
        for a, sure in (('📜', 'green'), ('🙅', 'red')): self.assertEqual(['open', 'open', sure, sure, sure], [c.light(x, {'a': [a], 'confidence': n}, 3) for n in (1, 2, 3, 4, 5)])
    def test_avis_decision_counts_whatever_the_confidence(self):
        self.assertEqual('green', c.light({'id': 'job', 'avi': True, 'green': ['📚'], 'red': []}, {'a': ['📚'], 'avi': ['📚'], 'confidence': 1}, 3))
class Score(unittest.TestCase):
    def of(self, g, r, o, strict=None, bad=[]): return c.score([row('green')] * g + [row('red')] * r + [row('open')] * o + ([row(strict, True)] if strict else []), bad, {'clear': 80, 'fail': 50, 'sure': 3})[:2]
    def test_results(self):
        for want, args in [(('clear', 100), (5, 0, 0)), (('clear', 80), (4, 1, 0)), (('human', 75), (3, 1, 0)), (('human', 50), (1, 1, 0)), (('fail', 33), (1, 2, 0)), (('human', 50), (2, 0, 2)), (('human', 0), (0, 0, 3))]:
            with self.subTest(args): self.assertEqual(want, self.of(*args))
    def test_one_strict_red_fails_at_any_percentage(self):
        self.assertEqual(('fail', 95), self.of(19, 0, 0, 'red')); self.assertEqual(('clear', 95), self.of(19, 1, 0))
    def test_an_open_strict_item_is_never_clear(self): self.assertEqual(('human', 95), self.of(19, 0, 0, 'open'))
    def test_an_untrusted_setup_fails(self): self.assertEqual(('fail', 100), self.of(9, 0, 0, None, ['x']))
    def test_what_does_not_apply_is_not_counted(self): self.assertEqual(('clear', 100), c.score([row('green'), row('skip'), row('info')], [], {'clear': 80, 'fail': 50, 'sure': 3})[:2])
if __name__ == '__main__': unittest.main()
