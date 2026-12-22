"""The merge train against a real git remote, with GitHub's API played by a small stand-in."""
import json
import os
import subprocess
import tempfile
import unittest
from unittest import mock

import train


def sh(*a, cwd=None):
    return subprocess.run(a, cwd=cwd, check=True, capture_output=True, text=True).stdout.strip()


class GitHub:
    """Just the calls train.py makes. Merging a PR squashes its branch into main, as GitHub does."""

    def __init__(self, remote):
        self.remote, self.prs, self.comments, self.dispatched, self.jobs = remote, {}, {}, 0, []

    def open(self, n, branch, **kw):
        self.prs[n] = {'number': n, 'title': branch, 'state': 'open', 'draft': False, 'base': {'ref': 'main'},
                       'labels': [{'name': 'land'}], 'branch': branch, **kw}

    def tip(self, ref):
        return sh('git', 'rev-parse', ref, cwd=self.remote)

    def pr(self, n):
        p = self.prs[n]
        return {**p, 'head': {'sha': self.tip(p['branch']), 'ref': p['branch'], 'repo': {'full_name': train.REPO}}}

    def __call__(self, path, method='GET', check=True, **f):
        part = path.split('?')[0].split('/')
        if part == ['issues']:
            return [{'number': n, 'pull_request': {}} for n, p in sorted(self.prs.items()) if p['state'] == 'open' and p['labels']]
        if part[0] == 'pulls' and len(part) == 2:
            return self.pr(int(part[1]))
        if part[-1] == 'merge':
            p, main = self.pr(int(part[1])), self.tip('main')
            assert p['head']['sha'] == f['sha']
            assert sh('git', 'merge-base', main, f['sha'], cwd=self.remote) == main, 'the branch must hold main'
            c = sh('git', '-c', 'user.name=t', '-c', 'user.email=t@t', 'commit-tree', f['sha'] + '^{tree}', '-p', main,
                   '-m', f['commit_title'], cwd=self.remote)
            sh('git', 'update-ref', 'refs/heads/main', c, cwd=self.remote)
            self.prs[int(part[1])]['state'] = 'closed'
            return {'merged': True, 'sha': c}
        if part[-1] == 'dispatches':
            self.dispatched += 1
        elif part[-1] == 'comments':
            self.comments[int(part[1])] = f['body']
        elif method == 'DELETE':
            self.prs[int(part[1])]['labels'] = []
        elif part[-1] == 'jobs':
            return {'jobs': self.jobs}


class TrainTest(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.addCleanup(os.chdir, os.getcwd())
        self.remote, clone = tmp.name + '/remote.git', tmp.name + '/clone'
        sh('git', 'init', '-q', '--bare', '-b', 'main', self.remote)
        sh('git', 'clone', '-q', self.remote, clone)
        os.chdir(clone)
        for k, v in (('user.name', 't'), ('user.email', 't@t')):
            sh('git', 'config', k, v)
        sh('git', 'checkout', '-q', '-B', 'main')
        self.commit('main', {'a.txt': 'a\n', 'b.txt': 'b\n'})
        self.gh = GitHub(self.remote)
        env = {'GITHUB_OUTPUT': tmp.name + '/out', 'GITHUB_RUN_ID': '1'}
        for p in (mock.patch.object(train, 'api', self.gh), mock.patch.object(train.time, 'sleep'),
                  mock.patch.dict(os.environ, env), mock.patch('builtins.print')):
            p.start()
            self.addCleanup(p.stop)

    def commit(self, branch, files, base=None):
        if base:
            sh('git', 'checkout', '-q', '-B', branch, base)
        for f, text in files.items():
            os.makedirs(os.path.dirname(f) or '.', exist_ok=True)
            with open(f, 'w') as h:
                h.write(text)
        sh('git', 'add', *files)
        sh('git', 'commit', '-q', '-m', branch)
        sh('git', 'push', '-q', '-f', 'origin', f'HEAD:refs/heads/{branch}')
        sh('git', 'fetch', '-q', 'origin')

    def pr(self, n, files, **kw):
        self.commit(f'pr{n}', files, 'origin/main')
        self.gh.open(n, f'pr{n}', **kw)

    def plan(self):
        train.plan()
        with open('plan.json') as f:
            return json.load(f)

    def main_file(self, f):
        return sh('git', 'show', f'main:{f}', cwd=self.remote)

    def test_lands_all_with_the_tested_trees(self):
        self.pr(1, {'a.txt': 'one\n'})
        self.pr(2, {'b.txt': 'two\n'})
        d = self.plan()
        tested = self.gh.tip('land/train^{tree}')
        train.squash(d['prs'], d['main'])
        self.assertEqual(self.gh.tip('main^{tree}'), tested)
        self.assertEqual([p['state'] for p in self.gh.prs.values()], ['closed'] * 2)
        self.assertEqual(sh('git', 'log', '--format=%s', '-2', 'main', cwd=self.remote), 'pr2 (#2)\npr1 (#1)')

    def test_conflict_with_main_is_dropped_with_a_comment(self):
        self.pr(1, {'a.txt': 'one\n'})
        self.commit('main', {'a.txt': 'main\n'}, 'origin/main')
        self.pr(2, {'b.txt': 'two\n'})
        self.assertEqual([p['n'] for p in self.plan()['prs']], [2])
        self.assertIn('`a.txt`', self.gh.comments[1])
        self.assertEqual(self.gh.prs[1]['labels'], [])

    def test_conflict_with_a_pr_ahead_waits(self):
        self.pr(1, {'a.txt': 'one\n'})
        self.pr(2, {'a.txt': 'two\n'})
        self.assertEqual([p['n'] for p in self.plan()['prs']], [1])
        self.assertEqual(self.gh.comments, {})
        self.assertTrue(self.gh.prs[2]['labels'])

    def test_drafts_and_workflow_changes_stay_out(self):
        self.pr(1, {'a.txt': 'one\n'}, draft=True)
        self.pr(2, {'.github/workflows/x.yml': 'on: push\n'})
        self.assertEqual(self.plan()['prs'], [])
        self.assertEqual(set(self.gh.comments), {1, 2})

    def test_nothing_lands_when_main_or_a_pr_moved(self):
        self.pr(1, {'a.txt': 'one\n'})
        d = self.plan()
        self.commit('pr1', {'a.txt': 'newer\n'}, 'origin/pr1')
        train.squash(d['prs'], d['main'])
        d = self.plan()
        self.commit('main', {'b.txt': 'moved\n'}, 'origin/main')
        train.squash(d['prs'], d['main'])
        self.assertEqual(self.gh.prs[1]['state'], 'open')
        self.assertTrue(self.gh.prs[1]['labels'])

    def test_main_moving_while_landing_stops_the_train(self):
        self.pr(1, {'a.txt': 'one\n'})
        self.pr(2, {'b.txt': 'two\n'})
        d = self.plan()
        real = self.gh

        def race(path, method='GET', check=True, **f):
            if path == 'pulls/1/merge':
                r = real(path, method, check, **f)
                self.commit('main', {'c.txt': 'by hand\n'}, 'origin/main')
                sh('git', 'fetch', '-q', 'origin')
                return {**r, 'sha': real.tip('main')}  # as if both had landed at once
            return real(path, method, check, **f)

        with mock.patch.object(train, 'api', race):
            train.squash(d['prs'], d['main'])
        self.assertEqual(self.main_file('c.txt'), 'by hand')
        self.assertEqual(self.gh.prs[2]['state'], 'open')
        self.assertEqual(self.gh.dispatched, 1)

    def test_cancelled_or_missing_tests_drop_the_pr(self):
        self.pr(1, {'1.txt': 'x\n'})
        self.pr(2, {'2.txt': 'x\n'})
        d = self.plan()
        self.gh.jobs = [{'name': 'alone #1 / build', 'conclusion': 'cancelled'}]
        train.verdict(d['prs'], d['main'])
        self.assertEqual(set(self.gh.comments), {1, 2})
        self.assertEqual([p['labels'] for p in self.gh.prs.values()], [[], []])

    def test_failed_train_drops_the_bad_one_and_lands_the_first_good_one(self):
        for n in (1, 2, 3):
            self.pr(n, {f'{n}.txt': 'x\n'})
        d = self.plan()
        self.gh.jobs = [{'name': f'alone #{n} / build', 'conclusion': 'failure' if n == 1 else 'success'} for n in (1, 2, 3)]
        train.verdict(d['prs'], d['main'])
        self.assertEqual(self.main_file('2.txt'), 'x')
        self.assertEqual([self.gh.prs[n]['state'] for n in (1, 2, 3)], ['open', 'closed', 'open'])
        self.assertEqual([bool(self.gh.prs[n]['labels']) for n in (1, 3)], [False, True])


if __name__ == '__main__':
    unittest.main()
