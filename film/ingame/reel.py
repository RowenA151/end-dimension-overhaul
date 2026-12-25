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
    F = trailer.whole(acts); at, lost, used, air, parts = 0.0, [], set(), [], {}
    for s in F.list:
        m = s['more']
        if not m.get('black'):
            take = f'{FILM}/takes/trailer-{m["source"]}-{kind}'; m['dir'] = f'{take}/{m["shot"]}'
            if not os.path.isdir(m['dir']):
                lost.append(s['name'])
                if not k.get('list'): continue
            else:
                if m['source'] not in parts: parts[m['source']] = trailer.part(m['source'])
                P = parts[m['source']]
                air += [f"{s['name']}: {who} {what} {a:.1f} to {b:.1f} s" for what, all in (('walks on air', stage.on_air(P, m['dir'], next(q for q in P.list if q['name'] == m['shot']))), ('goes backwards', stage.backwards(P, m['dir'], next(q for q in P.list if q['name'] == m['shot'])))) for who, a, b in all if b > m.get('skip', 0) and a < m.get('skip', 0) + m.get('keep', s['dur'])]
                if os.path.exists(f'{take}/pack.txt'): used.add(open(f'{take}/pack.txt').read())
        s['begins'] = at; at += m.get('keep', s['dur']) * m.get('slow', 1)
        if k.get('list'): print(f"{s['begins']:7.2f}  {at - s['begins']:5.2f}  {s['name']}")
    print(f'{at:.1f} s, {len(F.list) - (0 if k.get("list") else len(lost))} shots' + (', not filmed: ' + ' '.join(lost) if lost else ''))
    if air: print('WRONG:\n  ' + '\n  '.join(air))
    if k.get('list'): return
    if air and not k.get('anyway'): sys.exit('film those again')
    if lost and not k.get('draft'): sys.exit('film those first')
    F.list = [s for s in F.list if s['name'] not in lost]
    F.more['score'] = trailer.score({s['name']: s['begins'] for s in F.list}, at, acts)
    cutting.cut(F, '', out, crf=int(k.get('crf', 18)), height=k.get('height'), wide=1)


if __name__ == '__main__':
    args = sys.argv[1:]
    main(*[a for a in args if '=' not in a] or [''], **dict(a.split('=', 1) for a in args if '=' in a))
