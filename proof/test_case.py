"""Checks case.py: starts from the real case and spoils it in one way at a time. Run: python3 proof/test_case.py"""
import copy, json, unittest
import case as c
GOOD = json.load(open(f'{c.here}/cases/issue-6-with-pr-37.json'))
def errors(change):
    k = copy.deepcopy(GOOD); change(k['axes'], k); return c.check(k)[1]
class T(unittest.TestCase):
    def test_the_real_case_has_no_errors(self): self.assertEqual([], errors(lambda a, k: None))
    def test_each_spoiled_case_is_rejected(self):
        spoil = {'is not answered': lambda a, k: a.pop('where'), 'unknown answer': lambda a, k: a['where'].update(a=['🐙']),
                 'mixes': lambda a, k: a['where'].update(a=['🖥️', '➖']), 'has no reason': lambda a, k: a['where'].update(a=['➖'], why=' '),
                 'not in the spec': lambda a, k: a['spec']['quote'].update(text='marks form pristine, calls'), 'is missing': lambda a, k: k['problem'].update(expected=''),
                 'is not an axis': lambda a, k: a.update(colour={}), 'differs from what Avi': lambda a, k: a['bad'].update(avi=['🟡'])}
        for text, change in spoil.items():
            with self.subTest(text): e = errors(change); self.assertEqual(1, len(e), e); self.assertIn(text, e[0])
    def test_a_missing_quote_is_rejected(self): self.assertEqual(1, len(errors(lambda a, k: a.update(spec={'a': ['📜'], 'why': 'x'}))))
    def test_marks_with_a_reason_are_fine(self):
        for m in '➖🚧':
            k = copy.deepcopy(GOOD); k['axes']['bad'] = {'a': [m], 'why': 'because'}; rows, e, w = c.check(k)
            self.assertEqual([], e); self.assertNotIn('How bad is it when it goes wrong?', w)
    def test_open_until_avi_agrees(self):
        k = copy.deepcopy(GOOD); self.assertEqual(4, len(c.check(k)[2])); k['axes']['bad']['avi'] = ['🔴']; self.assertEqual(3, len(c.check(k)[2]))
    def test_interim_is_not_final(self):
        k = copy.deepcopy(GOOD); k['axes']['bad']['interim'] = ['🔴']; rows, e, w = c.check(k)
        self.assertEqual(('📌 for now', 4, []), (rows[8][3], len(w), e))
    def test_no_emoji_has_two_meanings(self):
        seen = {}
        for x in c.AXES:
            for e, m in {**x['a'], **c.SKIP}.items(): seen.setdefault(e, set()).add(m)
        self.assertEqual({'📜'}, {e for e, m in seen.items() if len(m) > 1})  # 📜 is the spec in both
unittest.main()
