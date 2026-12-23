#!/usr/bin/env python3
"""What a pushed change can affect, for the jobs of build.yml. Writes build=true|false and gametest=true|false.

Compares the pushed commit with main through GitHub's API. Called by another workflow with a ref (TEST_REF), it
compares the commit that was checked out with main. A push to main runs everything: GitHub drops a waiting run when a
newer push comes, so the newer run has to test the dropped one's changes too.
Any doubt (no answer, no files, a cut-off list, a path not listed here) means everything runs.
"""
import json
import os
import re
import subprocess
import sys
import urllib.request

# Nothing the compiler or the tests read. packs/ goes into the jar as it is; build.yml checks it on every push by itself.
UNREAD = re.compile(r'(book|docs|research|bestiary|history|packs|scripts|film)/|[^/]+\.md$')
# Drawn by the client only. The game tests do ask whether some of these files exist, so only edits count, not new,
# moved or deleted files; the unit tests read them and still run.
LOOKS = re.compile(r'src/main/resources/assets/endoverhaul/(animations|geo|models|textures)/')
API_LIMIT = 300


def scope(files):
    """(build, gametest) for GitHub's list of changed files."""
    if not files or len(files) >= API_LIMIT:
        return True, True
    build = gametest = False
    for f in files:
        names = [f['filename'], f.get('previous_filename') or f['filename']]
        if all(UNREAD.match(n) for n in names):
            continue
        build = True
        if not (LOOKS.match(f['filename']) and f['status'] == 'modified'):
            gametest = True
    return build, gametest


def changed():
    env = os.environ
    if env.get('TEST_REF'):
        head = subprocess.check_output(['git', 'rev-parse', 'HEAD'], text=True).strip()
    elif env['GITHUB_EVENT_NAME'] == 'push' and env['GITHUB_REF'] != 'refs/heads/main':
        head = env['GITHUB_SHA']
    else:
        return []
    url = f"{env['GITHUB_API_URL']}/repos/{env['GITHUB_REPOSITORY']}/compare/main...{head}"
    req = urllib.request.Request(url, headers={'Authorization': f"Bearer {env['GITHUB_TOKEN']}", 'Accept': 'application/vnd.github+json'})
    with urllib.request.urlopen(req, timeout=20) as r:
        return json.load(r)['files']


def main():
    try:
        files = changed()
    except Exception as e:  # noqa: BLE001 (whatever went wrong, run everything)
        print(f'could not list the changed files ({e}): running everything')
        files = []
    build, gametest = scope(files)
    lines = f'build={str(build).lower()}\ngametest={str(gametest).lower()}\n'
    print(f'{len(files)} changed files\n{lines}', end='')
    with open(os.environ['GITHUB_OUTPUT'], 'a', encoding='utf-8') as out:
        out.write(lines)


if __name__ == '__main__':
    sys.exit(main())
