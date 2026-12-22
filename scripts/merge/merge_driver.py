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
from pathlib import Path

GONE = object()


class Clash(Exception):
    pass


def merge(base, ours, theirs, at):
    if same(ours, theirs) or same(base, theirs):
        return ours
    if same(base, ours):
        return theirs
    if isinstance(ours, dict) and isinstance(theirs, dict):
        return merge_dict(base if isinstance(base, dict) else {}, ours, theirs, at)
    if isinstance(ours, list) and isinstance(theirs, list):
        return merge_list(base if isinstance(base, list) else [], ours, theirs, at)
    raise Clash(at)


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


def merge_dict(base, ours, theirs, at):
    out = {k: merge(base.get(k, GONE), ours.get(k, GONE), theirs.get(k, GONE), f'{at}/{k}') for k in {**ours, **theirs}}
    return {k: out[k] for k in weave(ours, theirs, out)}


def name(x):
    if isinstance(x, dict):
        for k in ('id', 'chapter', 'page', 'name'):
            if k in x:
                return json.dumps([k, x[k]])
    return json.dumps(x)


def merge_list(base, ours, theirs, at):
    named = []
    for side in (base, ours, theirs):
        d = {name(x): x for x in side}
        if len(d) != len(side):
            raise Clash(at)  # entries that can't be told apart
        named.append(d)
    b, o, t = named
    if [k for k in t if k in b] != [k for k in b if k in t]:
        raise Clash(at)  # theirs changed the order
    if any(k not in o and k not in t for k in b) and any(k not in b for k in o) and any(k not in b for k in t):
        raise Clash(at)  # both dropped an entry and wrote another: most likely two edits of one line
    out = merge_dict(b, o, t, at)
    return list(out.values())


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
    (_, b, _, _), (pre, o, post, body), (tpre, t, tpost, _) = map(read_json, (base, ours, theirs))
    if (pre, post) != (tpre, tpost):
        raise Clash('text around the JSON')
    for style in ({'indent': 2}, {'separators': (',', ':')}, {}, {'indent': 4}, {'indent': 1}):
        if json.dumps(o, ensure_ascii=False, **style) == body:
            return pre + json.dumps(merge(b, o, t, ''), ensure_ascii=False, **style) + post
    raise Clash('formatting')


HUNK = re.compile(r'^<{7} [^\n]*\n(.*?)^\|{7} [^\n]*\n(.*?)^={7}\n(.*?)^>{7} [^\n]*\n', re.M | re.S)


def merge_append(base, ours, theirs):
    r = subprocess.run(['git', 'merge-file', '-p', '--diff3', '-L', 'ours', '-L', 'base', '-L', 'theirs', ours, base, theirs],
                       capture_output=True, encoding='utf-8')
    if r.returncode < 0 or r.returncode > 127:
        raise Clash('not text')

    def both(m):
        if m[2].strip():
            raise Clash('both changed the same lines')
        return m[1] + m[3]

    out = HUNK.sub(both, r.stdout)
    if len(HUNK.findall(r.stdout)) != r.returncode:
        raise Clash('conflict markers in the text')
    return out


def main():
    kind, base, ours, theirs, path = sys.argv[1:6]
    if kind == 'theirs':
        shutil.copyfile(theirs, ours)
        return 0
    try:
        out = {'json': merge_json, 'append': merge_append}[kind](base, ours, theirs)
    except (Clash, ValueError, AttributeError) as e:
        print(f'{path}: merge by hand ({e})', file=sys.stderr)
        # Exits with the number of conflicts; 0 when lines alone merge cleanly though the driver saw a clash.
        subprocess.run(['git', 'merge-file', '-L', 'ours', '-L', 'base', '-L', 'theirs', ours, base, theirs])
        return 1
    with open(ours, 'w', encoding='utf-8', newline='') as f:
        f.write(out)
    return 0


if __name__ == '__main__':
    sys.exit(main())
