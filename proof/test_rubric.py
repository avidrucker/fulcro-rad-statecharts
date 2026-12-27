"""Checks the rubric itself. Each wrong input must give a different answer than the real one. Run: python3 proof/test_rubric.py"""
import copy, unittest
import rubric as r
D = {'id': 'D', 'story': 'tidy', 'question': '', 'claude': 'app', 'avi': None}
def decided(who): return {**D, 'avi': who}
class T(unittest.TestCase):
    def test_owner(self):
        self.assertEqual(['user', 'app', 'server'], [r.owner('tidy', n) for n in ('  Sally Ann ', 'Sally Ann', 'Sally')])
        self.assertEqual('user', r.owner('message', 'Sally Ann'))  # the same text, but here the user wrote it
    def test_a_name_that_nobody_wrote_is_rejected(self):
        for n in ('sally ann', ' Sally Ann', '', None):
            with self.assertRaises(r.CantJudge): r.owner('tidy', n)
    def test_a_name_that_two_wrote_is_rejected(self):
        r.WROTE['twins'] = {'user': 'Bo', 'app': 'Bo'}
        with self.assertRaises(r.CantJudge): r.owner('twins', 'Bo')
    def test_agreement(self):
        self.assertIn('✅', r.agreement('a', 'no', 'a')); self.assertIn('⚠️', r.agreement('a', 'yes', 'b')); self.assertIn('❌', r.agreement('a', 'no', 'b'))
    def test_open_until_avi_decides(self):
        for v in ('tony', 'pr37'): self.assertEqual('waiting', r.judge(D, r.facts(v))[0])
    def test_the_decision_changes_the_result(self):
        self.assertEqual(['met', 'not met'], [r.judge(decided('app'), r.facts(v))[0] for v in ('tony', 'pr37')])
        self.assertEqual(['not met', 'met'], [r.judge(decided('user'), r.facts(v))[0] for v in ('tony', 'pr37')])
    def test_silent_difference(self):
        d = {'id': 'D', 'rule': 'no silent difference', 'question': '', 'claude': 'no', 'avi': None}
        self.assertEqual([('waiting', True), ('waiting', False)], [r.judge(d, r.facts(v)) for v in ('tony', 'pr37')])
        self.assertEqual(['met', 'not met'], [r.judge({**d, 'avi': 'no'}, r.facts(v))[0] for v in ('tony', 'pr37')])
        self.assertEqual(['met', 'met'], [r.judge({**d, 'avi': 'yes'}, r.facts(v))[0] for v in ('tony', 'pr37')])
        with self.assertRaises(r.CantJudge): r.judge(d, [])
    def test_interim_is_not_final(self):
        d = {'id': 'D', 'rule': 'no silent difference', 'question': '', 'claude': 'yes', 'avi': None, 'interim': 'no'}
        self.assertEqual([('interim', True), ('interim', False)], [r.judge(d, r.facts(v)) for v in ('tony', 'pr37')])
        self.assertEqual('not met', r.judge({**d, 'interim': 'yes', 'avi': 'no'}, r.facts('pr37'))[0])  # a final decision wins
    def test_not_ours_is_not_a_pass(self):
        self.assertEqual('not ours', r.judge({**D, 'not_ours': 'why'}, r.facts('tony'))[0])
    def test_nothing_to_judge_is_not_a_pass(self):
        with self.assertRaises(r.CantJudge): r.judge(D, [])
    def test_ways_that_differ_are_rejected(self):
        real = r.read; r.read = lambda v, w: real('tony' if w == 'browser' else v, w)
        try:
            with self.assertRaises(r.CantJudge): r.facts('pr37')
        finally: r.read = real
unittest.main()
