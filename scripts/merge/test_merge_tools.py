"""Tests of merge_driver.py and .github/scripts/ci_scope.py: python3 -m unittest discover -s scripts/merge"""
import json
import subprocess
import sys
import tempfile
import unittest
import unittest.mock
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path[:0] = [str(HERE), str(HERE.parent.parent / '.github/scripts')]
import ci_scope  # noqa: E402
import merge_driver  # noqa: E402

DRIVER = HERE / 'merge_driver.py'


def drive(kind, base, ours, theirs):
    """(exit code, result) of the driver on three texts."""
    with tempfile.TemporaryDirectory() as d:
        paths = [Path(d, n) for n in ('base', 'ours', 'theirs')]
        for p, text in zip(paths, (base, ours, theirs)):
            p.write_text(text, encoding='utf-8')
        r = subprocess.run([sys.executable, str(DRIVER), kind, *map(str, paths), 'x'], capture_output=True)
        return r.returncode, paths[1].read_text(encoding='utf-8')


def dump(v):
    return json.dumps(v, indent=2, ensure_ascii=False) + '\n'


class Json(unittest.TestCase):
    def check(self, base, ours, theirs, want):
        code, out = drive('json', dump(base), dump(ours), dump(theirs))
        self.assertEqual((0, dump(want)), (code, out))

    def clash(self, base, ours, theirs):
        code, _ = drive('json', dump(base), dump(ours), dump(theirs))
        self.assertEqual(1, code)

    def test_both_add_keys_at_one_spot(self):
        self.check({'a': 1, 'z': 9}, {'a': 1, 'b': 2, 'z': 9}, {'a': 1, 'c': 3, 'z': 9}, {'a': 1, 'c': 3, 'b': 2, 'z': 9})

    def test_edit_and_delete_of_different_keys(self):
        self.check({'a': 1, 'b': 2, 'c': 3}, {'a': 5, 'b': 2, 'c': 3}, {'a': 1, 'c': 3}, {'a': 5, 'c': 3})

    def test_same_key_edited_twice_is_a_conflict(self):
        self.clash({'a': 1}, {'a': 2}, {'a': 3})

    def test_only_the_clash_gets_markers(self):
        code, out = drive('json', dump({'a': 1, 'b': 1}), dump({'a': 2, 'b': 1, 'c': 1}), dump({'a': 3, 'b': 1, 'd': 1}))
        self.assertEqual(1, code)
        self.assertEqual(1, out.count('<<<<<<<'))
        self.assertIn('  "b": 1,\n  "d": 1,\n  "c": 1\n}\n', out)

    def test_a_missing_last_newline_is_no_conflict(self):
        self.assertEqual((0, dump({'a': 1, 'b': 2})), drive('json', dump({'a': 1}), dump({'a': 1, 'b': 2}).strip(), dump({'a': 1})))

    def test_deleted_here_edited_there_is_a_conflict(self):
        self.clash({'a': 1, 'b': 1}, {'b': 1}, {'a': 3, 'b': 1})

    def test_new_key_with_two_values_is_a_conflict(self):
        self.clash({}, {'a': 2}, {'a': 3})

    def test_pages_merge_by_id(self):
        def page(i, t):
            return {'id': i, 'text': t}
        self.check([page('x', 'old'), page('y', 'old')], [page('x', 'new'), page('y', 'old'), page('p', '1')],
                   [page('x', 'old'), page('y', 'other'), page('q', '2')],
                   [page('x', 'new'), page('y', 'other'), page('q', '2'), page('p', '1')])

    def test_a_dropped_list_entry_stays_dropped(self):
        self.check(['a', 'b', 'c'], ['a', 'b', 'c', 'd'], ['a', 'c'], ['a', 'c', 'd'])

    def test_one_line_edited_twice_in_a_list_is_a_conflict(self):
        self.clash(['a', 'b'], ['a', 'b1'], ['a', 'b2'])

    def test_a_list_line_deleted_here_and_edited_there_is_a_conflict(self):
        self.clash(['a', 'b'], ['a'], ['a', 'b2'])
        self.clash(['a', 'b'], ['a', 'b2'], ['a'])

    def test_a_twin_key_is_not_lost(self):
        code, _ = drive('json', '{\n  "a": 1\n}\n', '{\n  "a": 1,\n  "b": 1,\n  "b": 2\n}\n', '{\n  "a": 1,\n  "c": 1\n}\n')
        self.assertEqual(1, code)

    def test_json_in_a_script(self):
        def js(v):
            return '// Made by [a script]\nwindow.X = ' + json.dumps(v) + ';\n'
        self.assertEqual((0, js({'a': 1, 'c': 3, 'b': 2})), drive('json', js({'a': 1}), js({'a': 1, 'b': 2}), js({'a': 1, 'c': 3})))

    def test_the_real_files_come_through_unchanged(self):
        root = HERE.parent.parent
        for line in (root / '.gitattributes').read_text().splitlines():
            if line.endswith('merge=eo-json') and (root / line.split()[0]).exists():
                text = (root / line.split()[0]).read_text(encoding='utf-8')
                pre, value, post, body = merge_driver.read_json(root / line.split()[0])
                self.assertEqual(text, pre + body + post)
                self.assertTrue(any(json.dumps(value, ensure_ascii=False, **s) == body for s in ({'indent': 2}, {}, {'separators': (',', ':')})), line)


class Append(unittest.TestCase):
    def test_both_add_at_one_spot(self):
        self.assertEqual((0, 'a\nx\ny\nb\n'), drive('append', 'a\nb\n', 'a\nx\nb\n', 'a\ny\nb\n'))

    def test_one_line_edited_twice_is_a_conflict(self):
        code, out = drive('append', 'a\nn = 1\nb\n', 'a\nn = 2\nb\n', 'a\nn = 3\nb\n')
        self.assertEqual(1, code)
        self.assertIn('<<<<<<<', out)

    def test_adding_beside_an_edited_line_is_a_conflict(self):
        self.assertEqual(1, drive('append', 'a\nn = 1\nb\n', 'a\nn = 2\nb\n', 'a\nn = 1\nm = 1\nb\n')[0])

    def test_an_addition_both_have_comes_out_once(self):
        self.assertEqual((0, 'a\nx\ny\nb\n'), drive('append', 'a\nb\n', 'a\nx\nb\n', 'a\nx\ny\nb\n'))
        self.assertEqual((0, 'a\nx\ny\nb\n'), drive('append', 'a\nb\n', 'a\nx\ny\nb\n', 'a\ny\nb\n'))

    def test_two_versions_of_one_addition_are_a_conflict(self):
        long = 'a line long enough that it is no chance twin\n'
        self.assertEqual(1, drive('append', 'a\nb\n', 'a\n' + long + 'x\nb\n', 'a\ny\n' + long + 'b\n')[0])

    def test_edits_apart_merge(self):
        base = ''.join(f'{i}\n' for i in range(20))
        self.assertEqual((0, base.replace('2\n3', '2x\n3', 1).replace('16', '16y')),
                         drive('append', base, base.replace('2\n3', '2x\n3', 1), base.replace('16', '16y')))


class Theirs(unittest.TestCase):
    def test_takes_theirs(self):
        self.assertEqual((0, 'c'), drive('theirs', 'a', 'b', 'c'))


class Scope(unittest.TestCase):
    ANIM = 'src/main/resources/assets/endoverhaul/animations/scutter.animation.json'

    def scope(self, *files):
        return ci_scope.scope([{'filename': f, 'status': 'modified', **more} for f, more in files])

    def test_book_docs_and_tools_skip_all(self):
        self.assertEqual((False, False), self.scope(('book/content.js', {}), ('docs/05-the-dragon.md', {'status': 'added'}), ('CLAUDE.md', {}), ('scripts/film.sh', {})))

    def test_edited_looks_skip_the_game_tests(self):
        self.assertEqual((True, False), self.scope((self.ANIM, {}), ('book/content.js', {})))

    def test_new_and_deleted_looks_run_all(self):
        for s in ('added', 'removed', 'renamed'):
            self.assertEqual((True, True), self.scope((self.ANIM, {'status': s})))

    def test_code_data_and_ci_run_all(self):
        for f in ('src/main/java/A.java', 'src/main/resources/data/endoverhaul/recipe/a.json', 'build.gradle', '.github/workflows/build.yml',
                  'src/main/resources/assets/endoverhaul/lang/en_us.json', 'src/main/resources/README.md', 'new-folder/x'):
            self.assertEqual((True, True), self.scope(('book/content.js', {}), (f, {})), f)

    def test_moved_out_of_the_code_runs_all(self):
        self.assertEqual((True, True), self.scope(('docs/A.java', {'status': 'renamed', 'previous_filename': 'src/main/java/A.java'})))

    def test_main_and_manual_runs_list_nothing_and_so_run_all(self):
        for e in ({'GITHUB_EVENT_NAME': 'push', 'GITHUB_REF': 'refs/heads/main'}, {'GITHUB_EVENT_NAME': 'workflow_dispatch', 'GITHUB_REF': 'refs/heads/x'}):
            with unittest.mock.patch.dict('os.environ', {**e, 'TEST_REF': ''}):
                self.assertEqual([], ci_scope.changed())

    def test_doubt_runs_all(self):
        self.assertEqual((True, True), ci_scope.scope([]))
        self.assertEqual((True, True), self.scope(*[(f'book/{i}', {}) for i in range(300)]))


if __name__ == '__main__':
    unittest.main()
