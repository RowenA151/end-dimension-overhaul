#!/usr/bin/env python3
"""Writes docs/FULL-PLAN.md: the header in it (all above the first "## "), then every docs/NN-*.md, one heading level down
and with links between them turned into links inside the file.

The "Full plan" workflow runs this on main. Never commit docs/FULL-PLAN.md on a branch: edit the docs/NN-*.md files.
Usage: scripts/full-plan.py [--check]   (--check writes nothing and fails if the file is out of date)
"""
import re
import sys
from pathlib import Path

DOCS = Path(__file__).resolve().parent.parent / 'docs'
PLAN = DOCS / 'FULL-PLAN.md'


def anchor(title):
    """GitHub's anchor for a heading."""
    return '#' + re.sub(r'[^\w\- ]', '', title.strip().lower()).replace(' ', '-')


def link(m):
    """A link to another docs/NN-*.md becomes a link inside this file."""
    target = DOCS / m[1]
    if not target.exists():
        return m[0]
    return f"]({m[2] or anchor(target.read_text(encoding='utf-8').split(chr(10), 1)[0].lstrip('# '))})"


def section(text):
    out, fence = [], False
    for line in text.strip().split('\n'):
        if line.startswith('```'):
            fence = not fence
        if not fence:
            if line.startswith('_Part of '):
                continue
            if re.match(r'#{1,5} ', line):
                line = '#' + line
        out.append(line)
    text = re.sub(r'\]\((\d\d-[\w-]+\.md)(#[^)]*)?\)', link, '\n'.join(out))
    return re.sub(r'\n{3,}', '\n\n', text).strip()


def build():
    old = PLAN.read_text(encoding='utf-8')
    header = old[:old.index('\n## ')].strip()
    parts = [section(p.read_text(encoding='utf-8')) for p in sorted(DOCS.glob('[0-9][0-9]-*.md'))]
    return '\n\n'.join([header] + parts) + '\n'


def main():
    new = build()
    if '--check' in sys.argv[1:]:
        if new != PLAN.read_text(encoding='utf-8'):
            sys.exit('docs/FULL-PLAN.md is out of date')
        return
    PLAN.write_text(new, encoding='utf-8')


if __name__ == '__main__':
    main()
