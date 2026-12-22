#!/usr/bin/env python3
"""Git merge drivers for the files every branch touches (see .gitattributes; scripts/merge/setup.sh turns them on).

  merge_driver.py json   BASE OURS THEIRS PATH   JSON objects and lists, merged key by key
  merge_driver.py append BASE OURS THEIRS PATH   text where both sides only added lines at one spot: keeps both
  merge_driver.py theirs BASE OURS THEIRS PATH   a generated file: takes theirs, it is written again on main

Writes the result over OURS and exits 0, or leaves normal conflict markers there and exits 1. Neither driver ever
picks a side when both changed the same thing: that stays a conflict for whoever merges.
"""
import json
import re
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

GONE = object()


class Clash(Exception):
    pass


class Merge:
    """Merges values; where both sides changed the same thing it takes one side and notes the place in clashes."""

    def __init__(self, side):
        self.side = side  # 0 base, 1 ours, 2 theirs
        self.clashes = []

    def clash(self, at, *versions):
        self.clashes.append(at)
        return versions[self.side]

    def merge(self, base, ours, theirs, at):
        if same(ours, theirs) or same(base, theirs):
            return ours
        if same(base, ours):
            return theirs
        if isinstance(ours, dict) and isinstance(theirs, dict):
            return self.dicts(base if isinstance(base, dict) else {}, ours, theirs, at)
        if isinstance(ours, list) and isinstance(theirs, list):
            return self.lists(base if isinstance(base, list) else [], ours, theirs, at)
        return self.clash(at, base, ours, theirs)

    def dicts(self, base, ours, theirs, at):
        out = {k: self.merge(base.get(k, GONE), ours.get(k, GONE), theirs.get(k, GONE), f'{at}/{k}') for k in {**ours, **theirs}}
        return {k: out[k] for k in weave(ours, theirs, out)}

    def lists(self, base, ours, theirs, at):
        named = [{name(x): x for x in side} for side in (base, ours, theirs)]
        b, o, t = named
        twins = [len(d) for d in named] != [len(base), len(ours), len(theirs)]  # entries that can't be told apart
        moved = [k for k in t if k in b] != [k for k in b if k in t]
        # Both dropped an entry and either wrote another: most likely an edit against a deletion, or two edits.
        rewritten = any(k not in o and k not in t for k in b) and any(k not in b for k in [*o, *t])
        if twins or moved or rewritten:
            return self.clash(at, base, ours, theirs)
        return list(self.dicts(b, o, t, at).values())


def same(a, b):
    if a is GONE or b is GONE:
        return a is b
    return json.dumps(a) == json.dumps(b)


def weave(ours, theirs, merged):
    """The merged keys in ours' order, with keys only theirs has put after the one they follow there."""
    order = list(ours)
    known = set(order)
    last = None
    for k in theirs:
        if k not in known:
            order.insert(order.index(last) + 1 if last is not None else 0, k)
            known.add(k)
        last = k
    return [k for k in order if merged[k] is not GONE]


def name(x):
    if isinstance(x, dict):
        for k in ('id', 'chapter', 'page', 'name'):
            if k in x:
                return json.dumps([k, x[k]])
    return json.dumps(x)


def read_json(path):
    """(text before, value, text after) of a file that is JSON, or JSON in a one-statement script."""
    text = Path(path).read_text(encoding='utf-8')
    start = re.search(r'^[^/\n]*?([\[{])', text, re.M).start(1)
    value, end = json.JSONDecoder(object_pairs_hook=no_twins).raw_decode(text[start:])
    return text[:start], value, text[start + end:], text[start:start + end]


def no_twins(pairs):
    d = dict(pairs)
    if len(d) != len(pairs):
        raise Clash('a key that is there twice')
    return d


def merge_json(base, ours, theirs):
    """(result, places both sides changed). Only those places get conflict markers."""
    (_, b, _, _), (pre, o, post, body), (tpre, t, tpost, _) = map(read_json, (base, ours, theirs))
    if (pre, post.strip()) != (tpre, tpost.strip()):
        raise Clash('text around the JSON')
    for style in ({'indent': 2}, {'separators': (',', ':')}, {}, {'indent': 4}, {'indent': 1}):
        if json.dumps(o, ensure_ascii=False, **style) == body:
            break
    else:
        raise Clash('formatting')
    sides = [Merge(i) for i in range(3)]
    texts = [pre + json.dumps(m.merge(b, o, t, ''), ensure_ascii=False, **style) + (post if post.endswith('\n') else post + '\n') for m in sides]
    if not sides[1].clashes:
        return texts[1], []
    with tempfile.TemporaryDirectory() as d:
        paths = [Path(d, n) for n in ('base', 'ours', 'theirs')]
        for p, text in zip(paths, texts):
            p.write_text(text, encoding='utf-8')
        return merge_file(paths[0], paths[1], paths[2])[1], sides[1].clashes


def merge_file(base, ours, theirs, *more):
    """git's own line merge: (number of conflicts, text)."""
    r = subprocess.run(['git', 'merge-file', '-p', *more, '-L', 'ours', '-L', 'base', '-L', 'theirs', ours, base, theirs],
                       capture_output=True, encoding='utf-8')
    if not 0 <= r.returncode <= 127:
        raise Clash('not text')
    return r.returncode, r.stdout


HUNK = re.compile(r'^<{7} [^\n]*\n(.*?)^\|{7} [^\n]*\n(.*?)^={7}\n(.*?)^>{7} [^\n]*\n', re.M | re.S)


def inside(part, whole):
    n = len(part)
    return any(whole[i:i + n] == part for i in range(len(whole) - n + 1))


def merge_append(base, ours, theirs):
    """(result, []): the additions of both sides, ours first."""
    conflicts, text = merge_file(base, ours, theirs, '--diff3')

    def both(m):
        if m[2].strip():
            raise Clash('both changed the same lines')
        ours, theirs = (m[i].splitlines() for i in (1, 3))
        # The same addition reached both sides, one with more to it (a branch merged into another before main).
        if inside(ours, theirs):
            return m[3]
        if inside(theirs, ours):
            return m[1]
        twins = {x.strip() for x in ours} & {x.strip() for x in theirs}
        if any(len(x) > 40 for x in twins):
            raise Clash('both added some of the same lines')
        return m[1] + m[3]

    out = HUNK.sub(both, text)
    if len(HUNK.findall(text)) != conflicts:
        raise Clash('conflict markers in the text')
    return out, []


def main():
    kind, base, ours, theirs, path = sys.argv[1:6]
    if kind == 'theirs':
        shutil.copyfile(theirs, ours)
        return 0
    try:
        out, clashes = {'json': merge_json, 'append': merge_append}[kind](base, ours, theirs)
    except (Clash, ValueError, AttributeError) as e:
        print(f'{path}: merge by hand ({e})', file=sys.stderr)
        subprocess.run(['git', 'merge-file', '-L', 'ours', '-L', 'base', '-L', 'theirs', ours, base, theirs])
        return 1
    with open(ours, 'w', encoding='utf-8', newline='') as f:
        f.write(out)
    if clashes:
        print(f"{path}: both sides changed {', '.join(clashes)}", file=sys.stderr)
        return 1
    return 0


if __name__ == '__main__':
    sys.exit(main())
