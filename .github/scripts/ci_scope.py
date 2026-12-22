#!/usr/bin/env python3
"""What a pushed change can affect, for the jobs of build.yml. Writes build=true|false and gametest=true|false.

Compares the pushed commit with main (a push to main: with the commit before it) through GitHub's API. Called by
another workflow with a ref (TEST_REF), it compares the commit that was checked out with main.
Any doubt (no answer, no files, a cut-off list, a path not listed here) means everything runs.
"""
import json
import os
import re
import subprocess
import sys
import urllib.request

# Outside what build.yml checks out (src, gradle and the files at the top), so the build can't read it.
UNREAD = re.compile(r'(book|docs|research|bestiary|history|packs|scripts)/|[^/]+\.md$')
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
        base, head = 'main', subprocess.check_output(['git', 'rev-parse', 'HEAD'], text=True).strip()
    elif env['GITHUB_EVENT_NAME'] == 'push':
        base, head = env['BEFORE'] if env['GITHUB_REF'] == 'refs/heads/main' else 'main', env['GITHUB_SHA']
    else:
        return []
    if not base.strip('0'):
        return []
    url = f"{env['GITHUB_API_URL']}/repos/{env['GITHUB_REPOSITORY']}/compare/{base}...{head}"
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
