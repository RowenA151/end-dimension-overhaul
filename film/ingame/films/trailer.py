"""The trailer of the whole mod: shots out of the other films, put in a new order (reel.py cuts it). One source film is filmed at a time, named by LOOK:

    LOOK=pl_sky python3 film/ingame/stage.py draft trailer        # the trailer's shots out of films/pl_sky.py
    python film/ingame/station.py trailer:pl_sky trailer:pl_grove pack=voxels-high        # on the desktop
    python3 film/ingame/reel.py OUT.mp4 [draft=1]                 # the whole of it

trailer_own's shot death kills the dragon, and the storm over its land breaks up for good: film what has that sky before it, the sky's own films after it, and any shot of the fight again only in a new copy of the world.

The opening is the End of the plain game (trailer_old), and the plain game draws the Lattice too (trailer_stars): film both with pack=none.

PLAN is the order: (source film, shot, seconds, {changes}). A source of None is a black card. {changes}: what cutting.py knows (keep, skip, fade, card, voice, sound ...), exposure (the shot's light, brighter or darker: Rethinking Voxels burns out pale ground), extra (commands before it), or anything of the shot itself (light, eye ...)."""
import copy, importlib, os
from studio import Film

PLAN = []
CREDITS = r'\N'.join(('{\\fs44}End Dimension Overhaul  ·  NeoForge 1.21.1{\\fs34}', '', 'Filmed in the game. Player: Fresh Animations Player Extension by FreshLX,', 'Just Expressions by saphire.vt (CC BY-NC-SA 4.0), Better Combat by ZsoltMolnarrr', 'Vanilla creatures: Fresh Animations by FreshLX. Items: MB-3D by mbanders',
                          'Flight: Aileron by Team Lodestar. Light: Rethinking Voxels by gri573, edited, on Complementary by EminGT'))


def act(name, *shots):
    for s in shots: PLAN.append(dict(name=f'{s[0]}.{s[1]}', act=name, film=s[0], shot=s[1], dur=s[2], more=s[3] if len(s) > 3 else {}))


SAID = lambda n: f'film/audio/trailer/first{n}.mp3'
BOOM = lambda t, g=.8: (t, 'endoverhaul:sounds/entity/cluster_dragon/slam1.ogg', g)

# the tree of the house in ho_home, which an older piece of land already has, stands before the falling stars
BARE = ['execute in minecraft:the_end run fill -5898 58 -1052 -5876 72 -1028 air replace minecraft:%s' % b for b in ('oak_log', 'oak_leaves')]

# Dimensional Tears are no longer part of the land (2026-12-25): those that still stand in the film world near a shot go before it
TEARS = ['execute in minecraft:the_end run fill %d %d %d %d %d %d minecraft:air' % (x, y, z, x, y + 2, z) for x, y, z in ((4062, 61, 3943), (4072, -55, -1227), (4047, -20, -1381))]
DEPTH = [(0, 420), (1, 413), (2, 399), (3, 369), (4, 326), (5, 277), (6, 240), (7, 205), (8, 175), (9, 151), (10, 116), (11, 72), (12, 29), (13, -11), (14, -30), (15, -35), (15.5, -35)]  # as the flight's own log tells it

# 1. what everybody came for, in the End as the game has it by itself, and whether that was all
act('home',
    (None, 'came', 3.4, dict(card=[(.6, 3.2, 'Everyone came to the End for one thing.', 'C')])),
    ('trailer_old', 'land', 5, dict(fade=(.6, 0), keep=4.4)),
    ('trailer_old', 'fight', 4.5, dict(keep=3.8, card=[(.5, 3.3, 'Kill the dragon.', 'L')])), ('trailer_old', 'death', 5, dict(keep=4)),
    ('trailer_old', 'egg', 4, dict(keep=3.2, card=[(.5, 2.9, 'Take the egg.', 'L')])), ('trailer_old', 'home', 3, dict(card=[(.4, 2.6, 'Go home.', 'L')])),
    ('trailer_old', 'empty', 4, dict(fade=(0, .8))),
    (None, 'really', 4, dict(card=[(.6, 3.7, 'But was that really the End?', 'C')])))
# 2. the land
act('land',
    ('pl_shelf', 'land', 5, dict(fade=(1, 0), hush=.5, card=[(.8, 4.8, '{\\fs92}THE TRUE{\\fs270}\\NEND', 'T')])),
    ('pl_wastes', 'land', 5, dict(keep=3.2)), ('trailer_own', 'grove', 4, dict(keep=3.4)), ('trailer_dive', 'crownfly', 5.5, dict(wind=(0, 0.9), exposure=0.85, skip=.3, keep=4)), ('trailer_dive', 'kelpfly', 5.5, dict(wind=(0, 0.9), exposure=0.8, skip=.4, keep=3.5)),
    ('pl_duskcap', 'bounce', 4.2), ('trailer_dive', 'ribbonfly', 5.5, dict(wind=(0, 0.9), exposure=0.9, skip=.4, keep=4.4)), ('trailer_dive', 'fen', 4.5, dict(exposure=0.95, keep=3.2)), ('pl_obsidian', 'wave', 5, dict(exposure=0.8, keep=2.8)),
    ('pl_inverted', 'step', 3.3), ('pl_inverted', 'caught', 4.5), ('pl_inverted', 'walk', 3.5, dict(keep=3)), ('pl_inverted', 'wings', 5, dict(keep=4)))
# 3. who lives there
act('life',
    ('deepfolk', 'ferry', 6, dict(exposure=0.8, skip=.6, keep=4.2)), ('eco_tears', 'join', 4, dict(exposure=0.7, keep=3.2)), ('eco_grove', 'calf', 4, dict(exposure=0.8, keep=3)), ('hard_crabs', 'trade', 12, dict(skip=1, keep=5.4)),
    ('ho_riding', 'charge', 3, dict(skip=.6, keep=1.9, extra=TEARS)), ('ho_riding', 'vault', 3.5, dict(keep=3.3, extra=TEARS)), ('ho_riding', 'leap', 4.6, dict(extra=TEARS)), ('ho_riding', 'lith', 4, dict(keep=3, extra=TEARS)))
act('brew',
    ('meetings', 'picks', 6.5, dict(skip=1, keep=3.6)), ('trailer_brew', 'hand', 6, dict(exposure=0.8, skip=.4, keep=5)), ('trailer_brew', 'gulp', 5, dict(exposure=0.8, keep=4.6)),
    ('trailer_brew', 'swell', 8, dict(exposure=0.8, skip=.2, keep=7.4)), ('trailer_brew', 'pour', 7, dict(exposure=0.8, keep=4.6)))
# 4. those who were there before
act('first',
    ('pl_margin', 'cairn', 4, dict(fade=(.8, 0), keep=3.2)), ('pl_well', 'well', 4.5, dict(exposure=0.8, keep=3.6)),
    ('trailer_own', 'talk', 9, dict(exposure=0.95, voice=[(.4, 'gatherer', 'They come for the egg.', SAID(1)), (3.3, 'wellkeeper', 'They go home.', SAID(2)), (5.9, 'mourner', 'They always go home.', SAID(3))])),
    ('trailer_own', 'still', 6.4, dict(exposure=0.9, voice=[(.3, 'gatherer', 'This one is still here.', SAID(4)), (3.2, 'wellkeeper', 'Then show it the well.', SAID(5))])),
    ('pl_well', 'sink', 4.5, dict(exposure=0.75, skip=.9, keep=3.4, fade=(0, .5))))
# 5. under it all
act('deep',
    (None, 'below', .585), ('trailer_dive', 'edge', 6, dict(skip=.3, keep=4.5, wind=(0, 1.0))),
    ('pl_caves', 'choir', 3.5, dict(exposure=2.2, look=[(0, 0, 2.2, 0)], keep=2.8)), ('pl_caves', 'lantern', 3, dict(keep=2.7)), ('pl_deep', 'spout', 3.5, dict(keep=3)), ('pl_deep', 'waters', 3.5, dict(keep=3)),
    ('trailer_dive', 'bell', 5, dict(wind=(0, 1.0), skip=.6, keep=3.6)), ('pl_deep', 'hushed', 4.5, dict(keep=2.8)), ('pl_deep', 'breath', 4))
# 6. what was built there, and what it does to visitors
act('halls',
    ('dg_strayed_halls', 'far', 4, dict(fade=(.5, 0), card=[(.6, 3.6, 'Somebody built all this.', 'L')])), ('trailer_dive', 'city', 4, dict(keep=2.8)), ('trailer_dive', 'across', 4.5, dict(keep=3.1)),
    ('trailer_city', 'roof', 6.5, dict(exposure=0.95, skip=.6, keep=5.2)), ('trailer_city', 'off', 4.5, dict(wind=(0, 0.9), keep=3.8)),
    ('dg_wayfarer', 'touch', 4, dict(keep=3)), ('dg_wayfarer', 'crawler', 5, dict(skip=1, keep=3)), ('dg_hive_spire', 'wave', 6, dict(keep=3.8)), ('dg_upturned', 'lift', 5, dict(skip=1, keep=3)), ('dg_observatory', 'glare', 5, dict(keep=4)),
    ('dg_chain_forge', 'lash', 5, dict(skip=1, keep=3)), ('hard_chimes', 'ring', 5, dict(keep=2.6)), ('dg_elder_aerie', 'dive', 5.5, dict(keep=4.4)))
# 7. what one makes of it all
act('gear',
    ('enhancements', 'drift-give', 4.2, dict(keep=3.2, card=[(.4, 3, 'What lives here changes what you carry.', 'L')])), ('enhancements', 'table', 5.2, dict(keep=4.6)), ('enhancements', 'row', 6, dict(keep=3)),
    ('enhancements', 'upfall-sword', 4.4, dict(keep=3.4)), ('enhancements', 'chained-crossbow', 4.2, dict(keep=3.2)), ('enhancements', 'rebound-shield', 4.2, dict(keep=3.2)))
act('keeper',
    ('dg_keeper', 'wake', 4.5), ('dg_keeper', 'sweep', 5, dict(skip=1.6, keep=3)), ('dg_keeper', 'slam', 5.2, dict(skip=1.8, keep=3)), ('dg_keeper', 'fall', 5.5, dict(skip=.3, keep=4.4, fade=(0, .7))))
# 8. the dragon, and what it costs
act('dragon',
    ('pl_eyrie', 'eyrie', 4.5, dict(exposure=1.6, fade=(.6, 0))), ('pl_eyrie', 'nest', 4, dict(exposure=1.25, keep=3)), ('pl_eyrie', 'warn', 4.5, dict(exposure=1.15, keep=3.4)), ('trailer_own', 'dive', 6.5, dict(exposure=1.0)), ('pl_eyrie', 'beam', 4, dict(skip=.4, keep=3.2)), ('trailer_own', 'sweep', 6, dict(exposure=1.0, keep=3.4)), ('trailer_own', 'death', 8, dict(skip=2, keep=5.6)),
    ('pl_duskcap', 'dim', 4.6, dict(fade=(0, .9), card=[(.4, 3.6, 'Kill it, and its land dies with it.', 'L')])))
# 9. and then: up, and from there all the way down
act('sky',
    (None, 'opens', 3, dict(card=[(.5, 2.8, 'Then the sky opens.', 'C')])),
    ('trailer_dive', 'launch', 6, dict(wind=(1.4, 1.1), exposure=0.85, skip=.6, keep=4.6, extra=TEARS)),
    ('pl_sky', 'shoal', 3.5, dict(keep=3)), ('eco_sky', 'glide', 5, dict(keep=3.8)), ('pl_sky', 'halo', 3), ('pl_sky', 'eggs', 4, dict(keep=3.2)), ('pl_nests', 'fight', 4.5, dict(keep=4)), ('hard_veil', 'stoop', 3.6), ('hard_veil', 'pair', 6, dict(keep=4.4)), ('ho_riding', 'soar', 5.5, dict(keep=4.8)),
    ('trailer_dive', 'fall', 15.5, dict(wind=(0, 1.2), count=DEPTH, card=[(.5, 3.2, 'One sky.', 'L'), (8, 10.6, 'One land.', 'L'), (12.3, 15.2, 'And all that lies below.', 'L')])))
# 10. every star over home
act('stars',
    ('pl_weather', 'star', 4.6, dict(extra=BARE, keep=4)), ('trailer_night', 'raise', 4, dict(gamma=1.4, card=[(.5, 3.7, 'Every star in your sky is a place.', 'L')])), ('trailer_stars', 'scope', 5, dict(gamma=1.5, glass=1, keep=4.6)),
    ('trailer_stars', 'lattice', 6, dict(gamma=1.35, keep=5.6)), ('trailer_stars', 'eye', 5, dict(gamma=1.35, keep=4.2)),
    ('ho_home', 'home', 4, dict(exposure=0.85, fade=(0, 1.2), card=[(.6, 3.4, 'Stay a while.', 'L')])),
    (None, 'end', 9.5, dict(card=[(.5, 4.6, 'This is the true End.', 'C'), (5.2, 9.3, CREDITS, 'E')])))

# which piece plays from the start of which act: (piece, from its second, loudness, seconds of coming in, seconds early)
MUSIC = dict(home=('alone_no_one_here', 3, 1.5, 0, 0), land=('inverted_upfall', 5, 1.1, .6, .3), life=('grove_grown_thick', 26, 1.05, 2, 1), brew=('duskcap_under_the_caps', 20, 1.05, 2, .5), first=('margin_they_remember', 6, .9, 2, 1), deep=('deep_no_floor', 7, 1, 1.5, .5),
             halls=('fight_stormfall', 30, .75, 2, 0), gear=('shelf_refraction', 20, 1, 1.5, .5), keeper=('fight_the_keeper', 56, .75, 1.5, 0), dragon=('fight_the_chain_breaks', 55, .8, 1.5, 0), sky=('sky_unchained', 60, 1.15, 2.5, 0), stars=('sky_loose_stars', 8, 1.15, 3, 1.5))


def score(begins, length, acts=None):
    """The music, laid under the acts: each piece goes out while the next comes in."""
    starts = []
    for p in PLAN:
        n = p['name']
        if p['act'] not in [a for a, _ in starts] and n in begins: starts.append((p['act'], begins[n]))
    out = []
    for i, (a, t) in enumerate(starts):
        piece, skip, gain, a_in, early = MUSIC[a]; t = max(0, t - early); till = starts[i + 1][1] + 1.2 if i + 1 < len(starts) else length
        out.append((piece, t, skip, till - t, gain, a_in, 2.2 if i + 1 < len(starts) else 5))
    return out


def whole(acts=None):
    """The trailer as one film, for reel.py; its takes are still to be told."""
    F = Film('trailer', at=[0, 0, 0], credits=1)
    for p in PLAN:
        if acts and p['act'] not in acts: continue
        F.shot(p['name'], p['dur'], [], **dict(p['more'], source=p['film'], shot=p['shot'], **({} if p['film'] else {'black': 1})))
    return F


def part(source):
    """The trailer's shots out of one film, as a film of their own."""
    F = copy.deepcopy(importlib.import_module(source).F); F.name = 'trailer-' + source; mine = {p['shot']: p for p in PLAN if p['film'] == source}; F.list = [s for s in F.list if s['name'] in mine]
    for s in F.list:
        p = mine[s['name']]; s.update(title=None, text=None, dur=p['dur'])
        s['more'].pop('keep', None)
        for k, v in p['more'].items():
            if k == 'exposure': s['light'] = dict(s['light'], exposure=v); continue
            if k == 'extra': s['does'] = [*((-1.15, c) for c in v), *s['does']]; continue
            if k in s: s[k] = v
            else: s['more'][k] = v
    if len(F.list) < len(mine): raise ValueError(f'{source} has no ' + ', '.join(set(mine) - {s['name'] for s in F.list}))
    return F


if os.environ.get('LOOK') and os.environ['LOOK'] in {p['film'] for p in PLAN}: F = part(os.environ['LOOK'])
else: F = Film('trailer', at=[4000, 60, 3634])
