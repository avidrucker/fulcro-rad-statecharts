"""Checks scenarios.py itself. Run: python3 proof/test_scenarios.py"""
import unittest, scenarios as s
SID = 'spec docs/ai/specs/session-id-convention.md:54 "a deterministic, collision-free conversion"'
FACTS = {'tests': {'9': {'GIVEN-a--b--WHEN-c': {'without': {'pass': 1, 'fail': 1}, 'with': {'pass': 2, 'fail': 0}}, 'empty': {'without': {'pass': 0, 'fail': 0}, 'with': {'pass': 0, 'fail': 0}}}},
         'stories': {('list', 'back'): {'tony': '✅ ↩️ "all"', 'pr9': '✅ "paid"'}, ('old', 'back'): {'tony': '🕰️ x', 'pr9': '❌ x'}}}
def one(text='Then it MUST work', author='Claude', by='Avi', status='settled', rests=SID, against=None, check='test "GIVEN a, b, WHEN c"', trace=True):
    t = f'  Scenario: x\n    When y\n    {text}\n'
    if trace: t += f'      # Author: {author} | Directed by: {by} | Status: {status} | Rests on: {rests}' + (f' | Against: {against}' if against else '') + '\n'
    if check: t += f'      # Checked by: {check}\n'
    return t
def bad(**k): return s.sheet([('pr-9.feature', one(**k))], FACTS)[1]
def rule(**k): return s.judge(s.parse(one(**k))[-1], '9', FACTS)
class Words(unittest.TestCase):
    def test_a_good_rule(self): self.assertEqual([], bad())
    def test_exactly_one(self):
        for t, n in (('Then it works', 0), ('Then it must work', 0), ('Then it MUST work and SHOULD be fast', 2)): self.assertIn(f'has {n}', bad(text=t)[0])
    def test_every_word_counts_once(self):
        for w in s.WORDS: self.assertEqual([w], s.words(f'Then it {w} work'))
    def test_quoted_words_do_not_count(self): self.assertEqual(['MUST'], s.words('Then it MUST say "you MAY go" or `MUST`'))
    def test_not_outside_a_rule(self):
        for step in ('Given', 'When'): self.assertIn('outside a Then', s.sheet([('pr-9.feature', f'Scenario: x\n{step} it MUST work\n')], FACTS)[1][0])
    def test_and_after_then_is_a_rule(self):
        r = s.parse('Scenario: a\nGiven b\nAnd c\nWhen d\nAnd e\nThen f\nAnd g\nScenario: h\nGiven i\nAnd j')
        self.assertEqual([False] * 4 + [True] * 2 + [False] * 2, [x['is_rule'] for x in r])
    def test_a_new_scenario_ends_the_rules(self): self.assertEqual([True, False], [x['is_rule'] for x in s.parse('Then a\nScenario: b\nAnd c')])
    def test_a_new_when_ends_the_rules(self): self.assertEqual([True, False, False], [x['is_rule'] for x in s.parse('Then a\nWhen b\nAnd c')])
class Trace(unittest.TestCase):
    def test_no_trace_line(self): self.assertTrue(bad(trace=False))
    def test_a_missing_part(self):
        t = one()
        for part in ('Author: Claude | ', 'Directed by: Avi | ', 'Status: settled | ', ' | Rests on: ' + SID): self.assertTrue(s.sheet([('pr-9.feature', t.replace(part, ''))], FACTS)[1], part)
    def test_unknown_is_allowed_and_comes_first(self):
        for k, name in (('author', 'author'), ('by', 'directed by'), ('rests', 'source')):
            a = {k: '???', 'status': 'proposal'}; self.assertEqual([], bad(**a)); self.assertEqual(f'{name}: ???', s.look_first(rule(**a)))
        self.assertIsNone(s.look_first(rule()))
    def test_unknown_check(self): self.assertEqual([], bad(check='???')); self.assertEqual('not checked', s.look_first(rule(check='???')))
class Status(unittest.TestCase):
    def test_settled_needs_a_spec_or_rad(self):
        for r in ('issue 18', '???'): self.assertIn('settled', bad(rests=r)[0])
        self.assertEqual([], bad(rests='issue 18', status='proposal'))
    def test_settled_has_nothing_against_it(self): self.assertIn('otherwise', bad(against='issue 18')[0])
    def test_disputed_needs_the_other_side(self): self.assertTrue(bad(status='disputed')); self.assertEqual([], bad(status='disputed', against='issue 18')); self.assertIn('otherwise', s.look_first(rule(status='disputed', against='issue 18')))
    def test_a_decision_has_somebody(self): self.assertTrue(bad(status='for now', by='???')); self.assertEqual([], bad(status='for now'))
    def test_other_status(self): self.assertIn('unknown status', bad(status='sure')[0])
class Source(unittest.TestCase):
    P = 'spec docs/ai/specs/session-id-convention.md'
    def test_what_cannot_be_followed(self):
        for r in ('Tony said so', 'spec docs/nothing.md:1', self.P, self.P + ':0', self.P + ':99999', self.P + ':54 "not there"', self.P + ':53 "collision-free conversion"', 'rad com/fulcrologic/rad/form.cljc', 'rad com/nothing.cljc "x"', 'rad com/fulcrologic/rad/form.cljc "not there at all"', 'issue 99999', 'issue 41#8124026354', 'issue 40#1'):
            self.assertTrue(s.source(r)[0], r)
    def test_what_can(self):
        for r in (self.P + ':54', SID, 'rad com/fulcrologic/rad/form.cljc "(auto-create-to-one)"', 'issue 40', 'issue 40#8124026354', '???'): self.assertEqual([], s.source(r)[0], r)
    def test_links(self): self.assertIn('/blob/9ec570f/docs/ai/specs/session-id-convention.md#L54', s.source(SID)[1]); self.assertIn('issues/40#issuecomment-8124026354', s.source('issue 40#8124026354')[1])
    def test_a_long_quote(self):
        long = next((i, l) for i, l in enumerate(s.spec_lines('docs/ai/specs/session-id-convention.md'), 1) if len(l.split()) > 16 and '"' not in l and l == l.strip())
        w = long[1].split(' '); self.assertTrue(s.source(f'{self.P}:{long[0]} "{" ".join(w[:16])}"')[0]); self.assertEqual([], s.source(f'{self.P}:{long[0]} "{" ".join(w[:15])}"')[0])
    def test_the_other_side_is_followed_too(self): self.assertTrue(bad(status='disputed', against='issue 99999'))
class Check(unittest.TestCase):
    def test_result(self): self.assertEqual((False, True), (rule()['before'], rule()['after']))
    def test_story(self):
        self.assertEqual(([], False, True), s.outcome('story "list", step "back"', '9', FACTS)); self.assertEqual(([], False, False), s.outcome('story "old", step "back"', '9', FACTS))
    def test_a_test_without_assertions_is_not_met(self): self.assertEqual(([], False, False), s.outcome('test "empty"', '9', FACTS))
    def test_not_met_comes_first(self): self.assertIn('does not meet', s.look_first(rule(check='story "old", step "back"')))
    def test_what_does_not_exist(self):
        for c in (None, 'test "other"', 'story "list", step "x"', 'by eye'): self.assertTrue(bad(check=c), c)
        self.assertTrue(s.outcome('story "list", step "back"', '8', FACTS)[0]); self.assertTrue(s.outcome('test "GIVEN a, b, WHEN c"', '8', FACTS)[0])
class Real(unittest.TestCase):
    def test_every_real_rule(self):
        import glob, os
        files = [(os.path.basename(p), open(p).read()) for p in sorted(glob.glob(os.path.join(s.HERE, 'scenarios', '*.feature')))]
        text, wrong = s.sheet(files, s.load()); self.assertEqual([], wrong); self.assertEqual(7, len(files))
        self.assertEqual(open(os.path.join(s.HERE, 'results', 'scenarios.md')).read(), text, 'run scenarios.py again')
if __name__ == '__main__': unittest.main()
