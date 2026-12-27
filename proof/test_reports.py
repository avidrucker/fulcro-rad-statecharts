"""Checks facts_reports.py itself. Needs the results of `tony`. Run: python3 proof/test_reports.py"""
import copy, json, unittest
import facts_reports as f
ROWS = {w: f.read('tony', w) for w in f.WAYS}; DB = f.SPEC['start']; PLUS = sorted(DB + [['a0', 'open 0', 'open']])
def row(story, look, shown, names, pages='1 of 1', db=DB): return [story, look, shown, names, pages, db]
OPEN = ['open 1', 'open 2', 'open 3', 'open 4']
class Rows(unittest.TestCase):
    def test_right_rows(self):
        self.assertEqual('✅', f.fit(row('list', 'back', 'open', OPEN), []))
        self.assertEqual('✅', f.fit(row('pages, other filter', 'x', 'paid', ['paid 5'], '3 of 3'), []))
    def test_rows_of_another_filter(self):
        self.assertEqual('❌', f.fit(row('list', 'back', 'paid', OPEN), [])); self.assertEqual('❌', f.fit(row('pages, other filter', 'x', 'paid', ['open 3', 'open 4'], '2 of 3'), []))
    def test_rows_of_another_page(self): self.assertEqual('❌', f.fit(row('pages, other filter', 'x', 'paid', ['paid 1', 'paid 2'], '2 of 3'), []))
    def test_a_wrong_page_count(self): self.assertEqual('❌', f.fit(row('pages, other filter', 'x', 'paid', ['paid 3', 'paid 4'], '2 of 2'), []))
    def test_a_missing_row_or_another_order(self):
        for names in (OPEN[1:], OPEN[::-1], [], OPEN + ['open 4']): self.assertEqual('❌', f.fit(row('list', 'back', 'open', names), []))
    def test_outdated_rows(self): self.assertEqual('🕰️', f.fit(row('list', 'back', 'open', OPEN, db=PLUS), [])); self.assertEqual('✅', f.fit(row('list', 'back', 'open', ['open 0'] + OPEN, db=PLUS), []))
class Filter(unittest.TestCase):
    def test_what_the_user_expects(self):
        w = lambda s, l: f.wanted_filter(f.STORIES[s], l)
        self.assertEqual(['all', 'paid', 'paid'], [w('dashboard', l) for l in ('opened', 'filtered', 'back')])
        self.assertEqual('open', w('dashboard, new link', 'back')); self.assertEqual(['open', 'paid'], [w('pages, other filter', l) for l in ('opened', 'back')])
    def test_coming_back(self): self.assertEqual([False, False, True], [f.came_back(f.STORIES['dashboard'], l) for l in ('opened', 'filtered', 'back')])
class Setup(unittest.TestCase):
    def test_the_real_setup_is_trusted(self): self.assertEqual([], f.distrust(ROWS))
    def spoil(self, change, ways=f.WAYS):
        r = copy.deepcopy(ROWS)
        for w in ways: change({(x[0], x[1]): x for x in r[w]}, r[w])
        return f.distrust(r)
    def test_spoiled_setups_are_not(self):
        cases = {'one way differs': (lambda d, r: d['dashboard', 'back'].__setitem__(2, 'paid'), ['fake']), 'a look is missing': (lambda d, r: r.pop(), f.WAYS),
                 'the ticket was never added': (lambda d, r: d['list, new ticket', 'back'].__setitem__(5, DB), f.WAYS),
                 'the database is another one': (lambda d, r: d['dashboard', 'back'].__setitem__(5, DB[:-1]), f.WAYS),
                 'a good report looks wrong': (lambda d, r: d['list', 'back'].__setitem__(3, ['paid 1']), f.WAYS), 'a good filter looks lost': (lambda d, r: d['list', 'back'].__setitem__(slice(2, 4), ['all', [t[1] for t in DB]]), f.WAYS),
                 'an outdated report looks right': (lambda d, r: d['left open', 'added'].__setitem__(3, [t[1] for t in PLUS]), f.WAYS)}
        for name, (change, ways) in cases.items():
            with self.subTest(name): self.assertTrue(self.spoil(change, ways))
class Tony(unittest.TestCase):
    """What the runs show on Tony's code. A fix must change its own line, and no other."""
    def test_answers(self):
        a = lambda *s: tuple(f.computed('tony', list(s))[k][0] for k in ('rows', 'filter', 'kept'))
        self.assertEqual(('➖', '✅', '🔄'), a('kept list')); self.assertEqual(('❌', '✅', '➖'), a('pages, other filter')); self.assertEqual(('🕰️', '✅', '➖'), a('pages, new ticket'))
        self.assertEqual(('✅', '↩️', '➖'), a('dashboard')); self.assertEqual(('✅', '✅', '➖'), a('list', 'list, new ticket'))
if __name__ == '__main__': unittest.main()
