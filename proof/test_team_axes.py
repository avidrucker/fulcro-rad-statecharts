"""Checks facts.py and case.py themselves. Needs the results of `tony` and `pr37`. Run: python3 proof/test_team_axes.py"""
import contextlib, copy, io, json, tempfile, unittest
import case as c, facts as f, tree as t
ROWS = {w: f.read('tony', w) for w in f.WAYS}; CASE = json.loads((c.here / 'cases/issue-6-tony.json').read_text()); TONY = f.computed('tony')
S = f.STORIES
def spoiled(way, change):
    r = copy.deepcopy(ROWS); change(r[way]); return f.distrust(r)
def look(story, screen, unsaved, stored, field='password'): return f.words([[story, 'x', field, screen, unsaved, stored]])[story, 'x']['word']
def errors(change):
    k = copy.deepcopy(CASE); change(k); return c.check(k, TONY)[1]
def row(light, strict=False, q='Q'): return {'q': q, 'a': 'A', 'strict': strict, 'strict_why': 'W', 'light': light, 'note': '', 'sure': 5, 'doubt': '', 'step': None}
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
        for p in (c.here / 'cases').glob('*.json'): k = json.loads(p.read_text()); self.assertEqual([], c.check(k, c.facts_of(k))[1], p.name)
    def test_a_bad_result_cannot_be_left_out(self):
        k = json.loads((c.here / 'cases/issue-5-tony.json').read_text()); k['not_about'] = {'filter': 'I would rather not say'}
        e = c.check(k, c.facts_of(k))[1]; self.assertEqual(1, len(e), e); self.assertIn('is left out, but', e[0])
        k = json.loads((c.here / 'cases/issue-5-pr36.json').read_text()); k['not_about'] = {'filter': ' '}; self.assertIn('without a reason', c.check(k, c.facts_of(k))[1][0])
    def test_spoiled_sheets_are_rejected(self):
        for text, ch in {'is not answered': lambda k: k['axes'].pop('settles'), 'unknown answer': lambda k: k['axes']['settles'].update(a=['🐙']), 'has no reason': lambda k: k['axes']['settles'].update(a=['➖'], why=' '),
                         'not in the spec': lambda k: k['axes']['spec']['quote'].update(text='nonsense'), 'is missing': lambda k: k['problem'].update(expected=''), 'not an axis': lambda k: k['axes'].update(colour={}),
                         'must not be typed': lambda k: k['axes'].update(agree={'a': ['✅'], 'why': 'trust me'}), 'being strict': lambda k: k.update(strict={'agree': {'strict': False}})}.items():
            with self.subTest(text): e = errors(ch); self.assertEqual(1, len(e), e); self.assertIn(text, e[0])
    def test_a_quote_is_needed(self): self.assertEqual(1, len(errors(lambda k: k['axes']['spec'].pop('quote'))))
    def test_concern_needs_true_evidence(self):
        g = lambda k: k['axes']['concern']
        for text, ch in {'needs to say what the app decides': lambda k: g(k)['parts'].pop('🧩'), 'and what the chosen layer': lambda k: g(k)['parts'].update({'📐': ' '}), 'a layer that does not exist': lambda k: g(k)['parts'].update({'🐙': 'x'}),
                         'no evidence from the chosen layer': lambda k: g(k)['evidence'].pop(0), "is in com/fulcrologic/rad/form.cljc, and that is wrong": lambda k: g(k)['evidence'][0].update(text='no such code'),
                         'is not in com/fulcrologic/rad/form.cljc': lambda k: g(k)['evidence'].append({'in': '📐', 'file': 'com/fulcrologic/rad/form.cljc', 'text': 'defstatemachine', 'absent': True}), "can't be read": lambda k: g(k)['evidence'].append({'in': '⚙️', 'file': 'nope.cljc', 'text': 'x'})}.items():
            with self.subTest(text): e = errors(ch); self.assertEqual(1, len(e), e); self.assertIn(text, e[0])
    def test_the_concern_of_another_library_is_not_fixed_here(self):
        x = next(x for x in c.CONFIG['axes'] if x['id'] == 'concern')
        self.assertEqual(['DONE', 'DONE', 'WEIGH', 'WEIGH', 'WEIGH'], [t.walk(c.questions(x, {'a': [a], 'confidence': 5}, False))[0] for a in ('📊', '📐', '🧩', '⚛️', '⚙️')])
    def test_every_layer_can_be_answered_and_says_where_to_look(self):
        x = next(x for x in c.CONFIG['axes'] if x['id'] == 'concern'); self.assertEqual(set(c.CONFIG['layers']), set(x['a']), set(x['green']) | set(x['red']))
        for l in c.CONFIG['layers'].values(): self.assertTrue(l['look'] and l['ask'])
    def test_confidence_must_be_1_to_5(self):
        for n in (0, 6, None, '5', 4.5, True):
            with self.subTest(n): self.assertEqual(1, len(errors(lambda k: k['axes']['solution'].update(confidence=n))))
    def test_a_doubt_must_be_named(self): self.assertEqual(1, len(errors(lambda k: k['axes']['spec'].pop('doubt'))))
class Tree(unittest.TestCase):
    def test_every_path_ends_in_one_step_and_nothing_is_unused(self):
        steps, asked = set(), set()
        def go(at):
            if at in t.STEPS: steps.add(at); return
            asked.add(at); [go(to) for to in t.TREE[at][1].values()]
        go('asked'); self.assertEqual((set(t.STEPS), set(t.TREE)), (steps, asked))
    def step(self, a='yes', n=5, strict=True, code=True, final=True, avi_axis=False, **g):
        x = {'green': ['yes'], 'red': ['no'], 'undefined': ['silent'], 'code': code, 'wanted': {'final': final}, 'avi': avi_axis}
        return t.walk(c.questions(x, {'a': [a], 'confidence': n, **g}, strict, {'sure': 3, 'sure_strict': 4}))[0]
    def test_unknown_code_is_tested_whatever_the_answer_or_the_definition(self):
        for strict, limit in ((True, 4), (False, 3)):
            for n in range(6):
                for a in ('yes', 'no'):
                    for final in (True, False):
                        want = 'TEST' if n < limit else 'ASK' if not final else 'DONE' if a == 'yes' else 'FIX' if strict else 'WEIGH'
                        with self.subTest((strict, n, a, final)): self.assertEqual(want, self.step(a, n, strict, final=final))
    def test_undefined_is_asked_and_never_fails_or_passes(self):
        self.assertEqual(['ASK'] * 4, [self.step('no', final=False), self.step('yes', final=False), self.step('silent'), self.step('no', 1, code=False, final=False)])
    def test_marks(self): self.assertEqual(['SKIP', 'TEST', 'ASK'], [self.step('➖', 0), self.step('🚧', 0), self.step('🚧', 0, code=False)])
    def test_what_avi_decides(self):
        o = lambda **g: self.step(n=1, code=False, final=False, avi_axis=True, **g)
        self.assertEqual(['ASK', 'ASK', 'DONE', 'FIX', 'WEIGH'], [o(), o(interim=['yes']), o(avi=['yes']), o(avi=['no']), o(avi=['no'], strict=False)])
    def test_the_drawing_in_the_readme_is_up_to_date(self): self.assertIn(t.mermaid(), (c.here / 'README.md').read_text())
    def test_order_of_the_next_steps(self):
        r = lambda s, strict: {'q': s + str(strict), 'a': 'A', 'strict': strict, 'step': s, 'sure': 3, 'doubt': '', 'ask': '', 'by': ''}
        got = c.next_steps([r('DONE', True), r('ASK', False), r('ASK', True), r('WEIGH', False), r('TEST', False), r('FIX', True)], ['bad'])
        self.assertIn('Repair', got[0]); self.assertEqual(['FIXTrue', 'ASKTrue', 'TESTFalse', 'ASKFalse', 'WEIGHFalse'], [g.split('**')[1] for g in got[1:]])
class Stop(unittest.TestCase):
    def test_the_real_cases_are_clear(self):
        for p in (c.here / 'cases').glob('*.json'): self.assertTrue(c.is_clear(json.loads(p.read_text())), p.name)
    def test_unclear_cases_stop_before_any_run_is_read(self):
        spoil = {'no steps': lambda k: k['problem'].update(steps=' '), 'no expectation': lambda k: k['problem'].pop('expected'), 'nothing written': lambda k: k.pop('problem'),
                 'says vague': lambda k: k['axes']['problem'].update(a=['🌫️']), 'not sure': lambda k: k['axes']['problem'].update(confidence=3), 'not answered': lambda k: k['axes'].pop('problem')}
        for name, ch in spoil.items():
            k = copy.deepcopy(CASE); k['version'] = 'no such run'; ch(k)
            with self.subTest(name), tempfile.NamedTemporaryFile('w', suffix='.json') as f, contextlib.redirect_stdout(io.StringIO()) as out:
                json.dump(k, f); f.flush(); self.assertEqual(4, c.main(f.name)); self.assertIn('STOP', out.getvalue()); self.assertNotIn('green', out.getvalue())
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
