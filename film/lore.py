#!/usr/bin/env python3
"""The mourner's lines for the lore saga: python3 lore.py [l01 ...]

Each mixes/l0N.json lists its lines under "say" as [at, text]. This speaks them (first/speak.py), writes audio/vo/<scene>_<n>.mp3
and the caption times, and fills in the mix's "vo". A line that would run into the next one is spoken faster."""
import json, os, sys
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, HERE + '/first'); import speak
os.makedirs(f'{HERE}/audio/vo', exist_ok=True); F = f'{HERE}/audio/vo/lines.json'; L = json.load(open(F))
quiet = '--quiet' in sys.argv  # captions only, no voice
for s in [a for a in sys.argv[1:] if a[0] != '-'] or [f'l0{i}' for i in range(1, 7)]:
    p = f'{HERE}/mixes/{s}.json'
    if not os.path.exists(p): continue
    M = json.load(open(p)); S = M['say']; way = None; M['vo'] = []; M.pop('caps', None)
    for i, (at, text) in enumerate(S):
        want = max(2.2, 1.15*speak.read(text)/speak.SPEAKERS['mourner']['pace']); room = (S[i+1][0] if i+1 < len(S) else M['dur']) - at - .5; d = min(want, room); k = f'{s}_{i}'
        if room < speak.read(text) - .3: print(s, i, f'tight: {room:.1f} s for {want:.1f}', text)
        if quiet: M.setdefault('caps', []).append([at, round(at+d, 2), text]); continue
        seed = next(q for q in range(i+1, i+40) if speak.phrase(text, d, 'mourner', q)[1] != way); way = speak.phrase(text, d, 'mourner', seed)[1]  # never said the way the last one was
        a, L[k] = speak.cue([text], 'mourner', seed, durs={0: d}); speak.write(a, f'{HERE}/audio/vo/{k}.mp3'); M['vo'].append([k, at])
    head = {k: v for k, v in M.items() if k != 'say'}
    open(p, 'w').write('{\n' + ',\n'.join([f'"{k}": {json.dumps(v)}' for k, v in head.items()] + ['"say": [\n' + ',\n'.join(json.dumps(x, ensure_ascii=False) for x in S) + ']']) + '\n}\n'); print(s, 'ok')
json.dump(L, open(F, 'w'), indent=1, ensure_ascii=False)
