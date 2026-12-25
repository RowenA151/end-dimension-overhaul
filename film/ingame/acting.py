"""Acting for the film stage: gestures, faces and talking on top of whatever moves an actor (a pack's walk, a blow, one of our creatures' clips). In a shot:

    act=dict(corrie=[(.4, 'point'), (1.5, 'shrug', dict(size=1.3)), (2.2, 'look', 'bett'), (2.6, 'mood', 'worried'), (3.4, 'rest')]),
    says=dict(corrie=[(.2, 'c5_hang'), (2, 'Any words at all.')])      # a line of film/audio/friends/lines.json with its voice, or words that only move the mouth

A time is when the pose is reached; the body starts before that and settles, by itself. Of a pose: quick (seconds to get there, .45), size (1: as
written; 1.5: overblown), side ('L': mirrored). A pose may also be a dict of numbers (below), and `film/ingame/films/act_*.py` show them all at work.
Poses hold until the next one; 'rest' gives the arms back to the animation pack. 'look' turns the head (and eyes) to an actor, a creature or a place; 'look', None ends it.

How much: people act small here, as in talk (Rowen, 2026-12-24: "overblown, overdramatic, and don't really fit"). Moods come at about half, bodies settle without a swing, a head barely moves in
speech; the first poses of POSES (hand, little_shrug, tilt, nod, lean_in, turn_away, map) are the ones for ordinary scenes, one or two a shot, and most of the time nobody does anything
but look at who speaks. Film(..., flair=1) is the full cartoon, for a joke that asks for it.

What a pose is made of (degrees; pixels, 16 a block): arm=[forward, out, in, twist, elbow] (armR, armL: one of them; twist turns the elbow's bend inward), shoulders=[up, out, forward],
torso=[lean forward, turn right, tip left], head=[down, right, tip left], hips=[left, up, forward] (the feet stay: knees bend by themselves), leg=[forward, out, turn, knee],
stretch=[1.1] (taller and thinner; .8: squashed), shake=dict(armR=[(which number, how much, times a second)]). MOODS: eyes, brows and mouth.
Creatures: act=dict(mole=[(1, dict(bones=dict(jaw=[25, 0, 0]))), ...]) turns a bone by its name [pitch, yaw, roll, x, y, z] on top of the clip."""
import json, math, os, random

HERE = os.path.dirname(os.path.abspath(__file__)); VOICES = f'{HERE}/../audio/friends'
FPS = 48

POSES = dict(
    rest=dict(),
    hand=dict(armR=[34, 12, 0, 20, 58], torso=[2, -4, 0]),
    little_shrug=dict(arm=[12, 12, 0, 40, 40], shoulders=[.8, 0, 0], head=[0, 0, 6]),
    tilt=dict(head=[2, 0, 9]), nod=dict(head=[9, 0, 0]), lean_in=dict(torso=[7, 0, 0], head=[-4, 0, 0]), turn_away=dict(torso=[0, 14, 0], head=[6, 16, 0]),
    map=dict(armR=[30, -2, 10, 0, 42], armL=[30, -2, 10, 0, 42], head=[16, 0, 0]),
    point=dict(armR=[88, 6, 4, 0, 3], shouldersR=[.4, 0, 1.2], torso=[4, -14, 0], hips=[0, -.2, .6]),
    point_up=dict(armR=[150, 8, 0, 0, 6], torso=[-6, -6, 0], head=[-8, 0, 0]),
    behind=dict(armR=[-20, 60, 0, 70, 75], torso=[2, 16, 0]),
    shrug=dict(arm=[22, 34, 0, 80, 88], shoulders=[1.5, 0, 0], torso=[-3, 0, 0], head=[2, 0, 11]),
    open=dict(arm=[42, 30, 0, 45, 52], torso=[5, 0, 0]),
    offer=dict(armR=[62, 8, 0, 20, 34], torso=[8, -10, 0], hips=[0, -.3, .5]),
    hips=dict(arm=[-14, 44, 0, 62, 98], torso=[-3, 0, 0], hips=[0, 0, .4]),
    crossed=dict(armR=[50, 0, 12, 78, 100], armL=[44, 0, 8, 80, 104], torso=[-5, 0, 0]),
    facepalm=dict(armR=[84, 6, 26, 8, 116], torso=[12, 0, 0], head=[24, 0, 0], hips=[0, -.4, 0]),
    think=dict(armR=[58, 0, 30, 10, 126], armL=[46, 0, 26, 70, 92], head=[4, 8, 8], torso=[3, 4, 0]),
    wave=dict(armR=[160, 26, 0, 0, 34], torso=[0, -4, -5], shake=dict(armR=[(1, 20, 2.6), (4, 14, 2.6)])),
    beckon=dict(armR=[78, 12, 0, 0, 60], torso=[6, -8, 0], shake=dict(armR=[(4, 34, 2.2)])),
    stop=dict(arm=[92, 10, 0, 0, 14], torso=[-8, 0, 0], hips=[0, -.6, -1.4], head=[-4, 0, 0]),
    cheer=dict(arm=[168, 22, 0, 0, 12], torso=[-12, 0, 0], head=[-14, 0, 0], stretch=[1.07], shake=dict(arm=[(0, 12, 3.4)], hips=[(1, .5, 3.4)])),
    fists=dict(arm=[34, 14, 0, 0, 82], shoulders=[.8, 0, 0], torso=[14, 0, 0], hips=[0, -.8, .4], head=[-10, 0, 0]),
    rant=dict(arm=[70, 26, 0, 20, 60], torso=[14, 0, 0], head=[-8, 0, 0], hips=[0, -.5, .8], shake=dict(armR=[(0, 24, 3.1), (4, 26, 3.1)], armL=[(0, 24, 2.7), (4, 26, 2.7)], torso=[(1, 7, 1.6)])),
    recoil=dict(arm=[64, 40, 0, 0, 96], shoulders=[1.4, 0, 0], torso=[-24, 0, 0], head=[8, 0, 0], hips=[0, -1.6, -3], stretch=[1.05]),
    cower=dict(arm=[112, -4, 22, 0, 118], shoulders=[1.6, 0, 0], torso=[34, 0, 0], head=[6, 0, 0], hips=[0, -4, -1.2], stretch=[.93], shake=dict(torso=[(2, 2.2, 11)], arm=[(1, 2.5, 13)])),
    crouch=dict(torso=[26, 0, 0], arm=[30, 16, 0, 0, 70], hips=[0, -4.5, -1.5], head=[-16, 0, 0]),
    wound_up=dict(torso=[30, 0, 0], arm=[-52, 14, 0, 0, 24], hips=[0, -4.2, -.6], head=[-20, 0, 0], stretch=[.86]),
    slump=dict(torso=[22, 0, 0], arm=[20, 2, 0, 0, 6], shoulders=[-1.2, 0, 1], head=[20, 0, 0], hips=[0, -1, 0]),
    proud=dict(arm=[-14, 48, 0, 62, 98], shoulders=[.4, .4, -.6], torso=[-10, 0, 0], head=[-12, 0, 0], hips=[0, 0, .8], stretch=[1.05]),
    laugh=dict(armR=[52, 0, 34, 46, 92], armL=[20, 14, 0, 0, 40], torso=[-14, 0, 0], head=[-18, 0, 0], shake=dict(torso=[(0, 5, 4.6)], shoulders=[(0, .6, 4.6)], head=[(0, 5, 4.6)])),
    whisper=dict(armR=[96, 18, 30, 30, 118], torso=[20, 0, 0], head=[-6, 0, 10], hips=[0, -1, 1]),
    listen=dict(armR=[112, 34, 0, 20, 128], torso=[8, 0, -12], head=[0, -30, -14]),
    grab_head=dict(arm=[128, 24, 14, 20, 122], torso=[-4, 0, 0], shoulders=[1.2, 0, 0]),
    drink=dict(armR=[80, 0, 24, 10, 100], torso=[-4, 0, 0], head=[-13, 0, 0]),
    peer=dict(armR=[118, 26, 22, 10, 108], torso=[14, 0, 0], head=[-6, 0, 0], hips=[0, -.6, 1]),
)

# eyes [open right, open left, aside, up, pupil], brows [up right, up left, angry right, angry left], mouth [open, width, smile, aside, teeth]
MOODS = dict(
    calm=dict(), happy=dict(eyes=[.85, .85, 0, 0, 1.05], brows=[.35, .35, -6, -6], mouth=[.12, 1.35, 1, 0, 1]), grin=dict(eyes=[.7, .7, 0, 0, 1], brows=[.5, .5, -8, -8], mouth=[.5, 1.6, 1, 0, 1.6]),
    angry=dict(eyes=[.72, .72, 0, 0, .9], brows=[-.45, -.45, 24, 24], mouth=[.05, .9, -.8, 0, 1]), furious=dict(eyes=[1.25, 1.25, 0, 0, .7], brows=[-.4, -.4, 32, 32], mouth=[.55, 1.3, -.7, 0, 1.6]),
    worried=dict(eyes=[1.2, 1.2, 0, 0, .9], brows=[.45, .45, -22, -22], mouth=[.05, .8, -.7, 0, .6]), shocked=dict(eyes=[1.75, 1.75, 0, 0, .62], brows=[1.1, 1.1, -10, -10], mouth=[1.5, .7, 0, 0, .3]),
    sad=dict(eyes=[.7, .7, 0, -.4, 1.1], brows=[.2, .2, -26, -26], mouth=[0, .85, -1.1, 0, .6]), smug=dict(eyes=[.6, .72, .3, 0, 1], brows=[-.1, .7, 6, -8], mouth=[0, 1.1, .8, .35, .6]),
    doubt=dict(eyes=[.6, 1.05, 0, 0, 1], brows=[-.3, .9, 14, -6], mouth=[0, .8, -.4, -.3, .6]), tired=dict(eyes=[.45, .45, 0, -.3, 1], brows=[-.1, -.1, -10, -10], mouth=[0, .9, -.3, 0, .6]),
    shut=dict(eyes=[0, 0, 0, 0, 1], brows=[-.2, -.2, 6, 6]), caught=dict(eyes=[1.35, 1.35, .8, .1, .8], brows=[.8, .8, -14, -14], mouth=[.3, 1.5, .1, 0, 2]),
)
PLAIN = dict(eyes=[1, 1, 0, 0, 1], brows=[0, 0, 0, 0], mouth=[0, 1, 0, 0, .6], stretch=[1])
WIDTH = dict(armR=6, armL=6, shoulderR=3, shoulderL=3, torso=3, head=3, hips=3, legR=5, legL=5, stretch=1, eyes=5, brows=4, mouth=5)
# how fast each part answers: the trunk leads, the hands come last
SPEED = dict(hips=1.15, torso=1.1, stretch=1.3, head=1, armR=.95, armL=.88, shoulderR=1.1, shoulderL=1.05, eyes=2.4, brows=2, mouth=2)
SPRING = dict(stretch=.32, head=.62, torso=.6, hips=.62, armR=.52, armL=.52, eyes=.9, brows=.75, mouth=.9)
SOUNDS = dict(a=(1, 1.1), e=(.7, 1.35), i=(.55, 1.4), o=(.95, .6), u=(.6, .5), w=(.35, .45), y=(.5, 1.2), m=(0, 1), b=(0, 1), p=(0, 1), f=(.15, 1.05), v=(.15, 1.05), l=(.55, 1.05), r=(.45, .75), s=(.25, 1.25), t=(.3, 1.15), d=(.3, 1.1), n=(.3, 1.1),
              h=(.5, 1), g=(.4, 1), k=(.4, 1), c=(.35, 1), j=(.35, .8), z=(.25, 1.2), x=(.3, 1.1), q=(.35, .6))


def lines():
    if not hasattr(lines, 'all'): lines.all = json.load(open(f'{VOICES}/lines.json'))
    return lines.all


def spread(pose, size=1, side='R'):
    """A pose by its written names -> {track: numbers}, with weights; arm=, shoulders= and leg= stand for both sides."""
    out = {}
    flip = lambda k: k[:-1] + ('L' if k[-1] == 'R' else 'R') if side == 'L' and k[-1] in 'RL' else k
    for k, v in pose.items():
        if k in ('shake', 'bones'): continue
        k = k.replace('shoulders', 'shoulder')
        for one in ([k + 'R', k + 'L'] if k in ('arm', 'shoulder', 'leg') else [flip(k)]):
            w = [x * size for x in v]
            if side == 'L' and k in ('torso', 'head'): w = [w[0], -w[1], -w[2]]
            if side == 'L' and k == 'hips': w[0] = -w[0]
            if one.startswith('arm'): w = [min(178, w[0]) if v[0] < 178 else v[0], w[1], w[2], v[3], min(140, w[4]), 1]
            if one.startswith('leg'): w = w + [1]
            if k == 'stretch': w = [1 + (v[0] - 1) * size]
            out[one] = w
    for b, v in pose.get('bones', {}).items(): out['bone:' + b] = [x * size for x in v] + [0] * (6 - len(v))
    return out


def shakes(pose, size=1, side='R'):
    out = {}
    for k, v in pose.get('shake', {}).items():
        k = k.replace('shoulders', 'shoulder')
        for one in ([k + 'R', k + 'L'] if k in ('arm', 'shoulder') else [k[:-1] + ('L' if k[-1] == 'R' else 'R') if side == 'L' and k[-1] in 'RL' else k]): out[one] = [(i, a * size, hz) for i, a, hz in v]
    return out


def speech(says, dur, start):
    """How open and how wide the mouth is, at every step of the shot, and where each voice lies: from the voice's own loudness, or by the syllables of words alone."""
    n = int((dur - start) * FPS) + 1; open_, wide, loud, teeth = [0.0] * n, [None] * n, [0.0] * n, [0.0] * n; voices = []
    for at, what, *rest in says:
        line = lines().get(what); text = line['text'] if line else what
        if line: env, rate = line['mouth'], 24; voices.append((at, what))
        else:
            letters = [c for c in text.lower() if c.isalpha() or c in ' ,.!?'] or ['.']; long_ = rest[0] if rest else max(.4, len(text) / 15); rate = 24; m = max(2, int(long_ * rate))
            env = [(lambda c: 0 if c in ' ,.!?mbp' else 1 if c in 'aeiou' else .35)(letters[min(len(letters) - 1, int(i / m * len(letters)))]) for i in range(m)]
        letters = [c for c in text.lower() if c in SOUNDS] or ['m']
        total = sum(e + .08 for e in env); gone = 0
        for i in range(int(len(env) * FPS / rate)):
            k = i * rate / FPS; j = min(len(env) - 1, int(k)); e = env[j] + (env[min(len(env) - 1, j + 1)] - env[j]) * (k - j)
            gone += (e + .08) * rate / FPS; o, w = SOUNDS[letters[min(len(letters) - 1, int(gone / total * len(letters)))]]
            s = int((at - start + i / FPS) * FPS)
            if 0 <= s < n and e > .06: open_[s] = e * (.25 + .85 * o) if o else e * .1; wide[s] = w; loud[s] = e; teeth[s] = .9 if w > 1.1 else .5
    # a mouth takes a moment from one sound to the next
    soft = lambda v, r: [sum(v[max(0, i - r):i + r + 1]) / len(v[max(0, i - r):i + r + 1]) for i in range(len(v))]
    return soft(open_, 2), soft([1 if w is None else w for w in wide], 3), soft(loud, 6), teeth, voices


def tracks(acts, says, dur, start=-1.0, seed=0, creature=False, flair=0.0, angle=lambda t, who: (0, 0)):
    """{track: rows} for one actor in one shot, FPS rows a second from {start}. {angle}(time, who): (right, down) in degrees from where its body faces to who it looks at."""
    n = int((dur - start) * FPS) + 1; rnd = random.Random(seed); aims = {}; shake = []; flair = 1 if creature else flair; felt = .55 + .45 * flair; talk = .4 + .6 * flair
    moods = [(-9, {})]; looks = [(-9, None)]
    for when, what, *rest in sorted(acts, key=lambda a: a[0]):
        o = rest[0] if rest and isinstance(rest[0], dict) else rest[1] if len(rest) > 1 else {}
        if what == 'mood': moods.append((when, dict(MOODS[rest[0]]) if isinstance(rest[0], str) else rest[0], o if isinstance(rest[0], str) else {})); continue
        if what == 'look': looks.append((when, rest[0] if rest else None)); continue
        pose = what if isinstance(what, dict) else POSES[what]; size, side, quick = o.get('size', 1), o.get('side', 'R'), o.get('quick', .45 - .15 * flair)
        to = spread(pose, size, side)
        for k in set(to) | {k for k in aims if k not in ('eyes', 'brows', 'mouth')}: aims.setdefault(k, []).append((when - quick, quick, to.get(k)))
        shake.append((when - quick * .4, shakes(pose, size, side)))
    for m in moods[1:]:
        for k in ('eyes', 'brows', 'mouth'): aims.setdefault(k, []).append((m[0] - .15, m[2].get('quick', .3 - .12 * flair), m[1].get(k) and [q + (v - q) * (felt if v or q == 0 else 1) for v, q in zip(m[1][k], PLAIN[k])]))
    open_, wide, loud, teeth, voices = speech(says, dur, start)
    out = {}
    for k in set(aims) | ({k for _, s in shake for k in s}) | (set() if creature else {'eyes', 'brows', 'mouth', 'head'}):
        w = WIDTH.get(k, 6); plain = list(PLAIN.get(k, [0] * w)); x, v = list(plain), [0.0] * w; now = list(plain); quick = .3; rows = []; todo = sorted(aims.get(k, []), key=lambda a: a[0]); began = -9; was = list(plain); bends = k.startswith(('arm', 'leg'))
        for i in range(n):
            t = start + i / FPS
            while todo and todo[0][0] <= t:
                began, quick, to = todo.pop(0); was = list(now); now = list(to) if to else (now[:-1] + [0] if bends else list(plain))
                if bends and to and x[-1] < .05: x[:-1] = [a * .35 for a in to[:-1]]  # out of the pack's own pose: only the weight brings it in
            # it first goes a little the other way
            back = .16 * flair if t - began < quick * .4 and k not in ('eyes', 'brows', 'mouth') else 0
            f = min(60, 5.2 / max(.08, quick) * SPEED.get(k, 1)); z = SPRING.get(k, .55); z += (max(z, .9) - z) * (1 - flair)
            for c in range(w):
                aim = now[c] - (now[c] - was[c]) * back if not (bends and c == w - 1) else now[c]; damp = 1 if bends and c == w - 1 else z
                for _ in range(2): v[c] += (f * f * (aim - x[c]) - 2 * damp * f * v[c]) / FPS / 2; x[c] += v[c] / FPS / 2
            rows.append(list(x))
        for j, (a, s) in enumerate(shake):
            b = shake[j + 1][0] if j + 1 < len(shake) else 1e9
            for c, amp, hz in s.get(k, []):
                for i in range(n):
                    t = start + i / FPS
                    if a <= t < b + .2: rows[i][c] += amp * math.sin((t - a) * hz * 2 * math.pi) * min(1, (t - a) / .2, (b + .2 - t) / .2)
        # nobody is ever quite still
        if bends:
            p, q = rnd.uniform(0, 6), rnd.uniform(.35, .55)
            for i, r in enumerate(rows): r[0] += 1.6 * math.sin(i / FPS * q * 6.28 + p) * r[-1]; r[4 if w == 6 else 3] += 2 * math.sin(i / FPS * q * 5 + p + 1) * r[-1]
        out[k] = rows
    if creature: return {k: [[round(c, 3) for c in r] for r in rows] for k, rows in out.items()}, voices
    # looking: the head turns, the eyes are there first
    yaw = pitch = vy = vp = 0.0; blink = start + rnd.uniform(.6, 2.2)
    for i in range(n):
        t = start + i / FPS; who = [l for l in looks if l[0] - .2 <= t][-1][1]; ty, tp = angle(t, who) if who is not None else (0, 0)
        ty, tp = max(-78, min(78, ty)), max(-40, min(45, tp))
        for _ in range(2): vy += (121 * (ty - yaw) - 17 * vy) / FPS / 2; yaw += vy / FPS / 2; vp += (121 * (tp - pitch) - 17 * vp) / FPS / 2; pitch += vp / FPS / 2
        h = out['head'][i]; h[0] += pitch + 5 * talk * loud[i] * math.sin(t * 7.3 + seed); h[1] += yaw + 3 * talk * loud[i] * math.sin(t * 4.1); h[2] += 2.5 * talk * loud[i] * math.sin(t * 5.2 + 1)
        e = out['eyes'][i]; e[2] += max(-1, min(1, (ty - yaw) / 22 + ty / 160)); e[3] -= max(-.8, min(.8, (tp - pitch) / 20 + tp / 90))
        if e[0] > 1.35: blink = max(blink, t + .5)  # eyes torn open stay open
        if t > blink + .13: blink = t + rnd.choice((.25, 1.4, 2.3, 3.1, 4))
        if t >= blink: s = abs((t - blink) / .13 * 2 - 1); e[0] *= s; e[1] *= s
        for c in (0, 1): out['brows'][i][c] += .45 * talk * loud[i]
        m = out['mouth'][i]
        if loud[i] > .01: k = min(1, loud[i] * 5); m[0] = m[0] * (1 - k) + open_[i] * 1.15 * k; m[1] = m[1] * (1 - k * .8) + wide[i] * k * .8; m[4] = max(m[4] * (1 - k), teeth[i] * k)
        m[0] = max(0, m[0])
    return {k: [[round(c, 3) for c in r] for r in rows] for k, rows in out.items()}, voices
