"""Cuts the trailer (films/trailer.py) out of the takes of all its films:

    python3 film/ingame/reel.py OUT.mp4 [draft=1] [act=dragon,sky] [height=720] [crf=18] [list=1] [anyway=1]

draft=1 joins the drafts; act= only these acts, for a look at one; list=1 only tells when each shot begins. It stops at a shot in which a player walks on air (stage.on_air) or anybody goes backwards (stage.backwards); anyway=1 cuts it all the same. The order, the words, the voices and the music are in films/trailer.py."""
import os, sys

HERE = os.path.dirname(os.path.abspath(__file__)); sys.path[:0] = [HERE, f'{HERE}/films']
import cutting
import stage
import trailer
from studio import FILM


def main(out, **k):
    kind = 'draft' if k.get('draft') else 'take'; acts = k['act'].split(',') if k.get('act') else None
    F = trailer.whole(acts); at, lost, gone, used, air, parts = 0.0, [], set(), set(), [], {}
    for s in F.list:
        m = s['more']
        for q in m.get('split') or ([] if m.get('black') else [m]):  # a split shot is made of several takes
            take = f'{FILM}/takes/trailer-{q["source"]}-{kind}'; q['dir'] = f'{take}/{q["shot"]}'; since = m.get('skip', 0) if q is m else q.get('skip', 0); long = m.get('keep', s['dur']) if q is m else s['dur'] - q.get('when', 0)
            if not os.path.isdir(q['dir']): lost.append(s['name'] if q is m else f"{s['name']} ({q['source']}.{q['shot']})"); gone.add(s['name']); continue
            if q['source'] not in parts: parts[q['source']] = trailer.part(q['source'])
            P = parts[q['source']]; shot = next(o for o in P.list if o['name'] == q['shot']); q['dur'] = shot['dur'] if q is not m else q.get('dur')
            if q is not m and since + long > shot['dur'] + .05: print(f"{s['name']}: {q['source']}.{q['shot']} stands still for its last {since + long - shot['dur']:.1f} s")
            air += [f"{q['shot']}: {who} {what} {a:.1f} to {b:.1f} s" for what, all in (('walks on air', stage.on_air(P, q['dir'], shot)), ('goes backwards', stage.backwards(P, q['dir'], shot))) for who, a, b in all if b > since and a < since + long]
            if os.path.exists(f'{take}/pack.txt'): used.add(open(f'{take}/pack.txt').read())
        if s['name'] in gone and not k.get('list'): continue
        s['begins'] = at; at += m.get('keep', s['dur']) * m.get('slow', 1)
        if k.get('list'): print(f"{s['begins']:7.2f}  {at - s['begins']:5.2f}  {s['name']}")
    print(f'{at:.1f} s, {len(F.list) - (0 if k.get("list") else len(gone))} shots' + (', not filmed: ' + ' '.join(lost) if lost else ''))
    if air: print('WRONG:\n  ' + '\n  '.join(air))
    if k.get('list'): return
    if air and not k.get('anyway'): sys.exit('film those again')
    if lost and not k.get('draft'): sys.exit('film those first')
    F.list = [s for s in F.list if s['name'] not in gone]
    F.more['score'] = trailer.score({s['name']: s['begins'] for s in F.list}, at, acts)
    cutting.cut(F, '', out, crf=int(k.get('crf', 18)), height=k.get('height'), wide=1)


if __name__ == '__main__':
    args = sys.argv[1:]
    main(*[a for a in args if '=' not in a] or [''], **dict(a.split('=', 1) for a in args if '=' in a))
