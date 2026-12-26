"""The trailer of the whole mod: shots out of the other films, put in a new order (reel.py cuts it). One source film is filmed at a time, named by LOOK:

    LOOK=pl_sky python3 film/ingame/stage.py draft trailer        # the trailer's shots out of films/pl_sky.py
    python film/ingame/station.py trailer:pl_sky trailer:pl_grove pack=voxels-high        # on the desktop
    python3 film/ingame/reel.py OUT.mp4 [draft=1]                 # the whole of it

trailer_own's shot death kills the dragon, and the storm over its land breaks up for good: film what has that sky, and trailer_fights, before it, the sky's own films after it, and any shot of the fight again only in a new copy of the world.

The opening is the End of the plain game (trailer_old), and the plain game draws the Lattice too (trailer_stars): film both with pack=none.

PLAN is the order: (source film, shot, seconds, {changes}). A source of None is a black card. {changes}: what cutting.py knows (keep, skip, fade, card, voice, sound ...), exposure (the shot's light, brighter or darker: Rethinking Voxels burns out pale ground), extra (commands before it), or anything of the shot itself (light, eye ...)."""
import copy, importlib, os
from studio import Film

PLAN = []
ARMED = dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield')  # as in the trailer's other fights
CREDITS = r'\N'.join(('{\\fs44}End Dimension Overhaul  ·  NeoForge 1.21.1{\\fs34}', '', 'Filmed in the game. Player: Fresh Animations Player Extension by FreshLX,', 'Just Expressions by saphire.vt (CC BY-NC-SA 4.0), Better Combat by ZsoltMolnarrr', 'Vanilla creatures: Fresh Animations by FreshLX. Items: MB-3D by mbanders. Clouds: Better Clouds by Qendolin',
                          'Light: Rethinking Voxels by gri573, edited, on Complementary by EminGT'))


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
    ('pl_wastes', 'land', 5, dict(keep=3.2)), ('trailer_own', 'grove', 4, dict(keep=3.4)), ('trailer_walk', 'kelp', 4.5, dict(exposure=0.8, keep=3.6)),
    ('pl_duskcap', 'bounce', 4.2), ('trailer_dive', 'fen', 4.5, dict(exposure=0.95, keep=3.2)), ('pl_obsidian', 'wave', 5, dict(exposure=0.8, keep=2.8)),
    ('pl_inverted', 'step', 3.3), ('pl_inverted', 'caught', 4.5), ('pl_inverted', 'walk', 3.5, dict(keep=3)))
# 3. who lives there
act('life',
    ('deepfolk', 'ferry', 6, dict(exposure=0.8, skip=.6, keep=4.2)), ('eco_tears', 'join', 4, dict(exposure=0.7, keep=3.2)), ('eco_grove', 'calf', 4, dict(exposure=0.8, keep=3)), ('hard_crabs', 'trade', 12, dict(skip=1, keep=5.4)),
    ('ho_riding', 'charge', 3, dict(skip=.6, keep=1.9, extra=TEARS)), ('ho_riding', 'vault', 3.5, dict(keep=3.3, extra=TEARS)), ('ho_riding', 'leap', 4.6, dict(extra=TEARS)), ('ho_riding', 'lith', 4, dict(keep=3, extra=TEARS)))
act('brew',
    ('meetings', 'picks', 6.5, dict(skip=1, keep=3.6)), ('trailer_brew', 'hand', 6, dict(exposure=0.8, skip=.3, keep=4.7)), ('trailer_brew', 'offer', 5, dict(exposure=0.8, skip=.7, keep=2.8)), ('trailer_brew', 'gulp', 5, dict(exposure=0.8, keep=4.6)),
    ('trailer_brew', 'swell', 8, dict(exposure=0.8, skip=.2, keep=7.4)), ('trailer_brew', 'bend', 9, dict(exposure=0.8, skip=1.7, keep=6.6)))
# 4. those who were there before
act('first',
    ('pl_margin', 'cairn', 4, dict(fade=(.8, 0), keep=3.2)), ('pl_well', 'well', 4.5, dict(exposure=0.8, keep=3.6)),
    ('trailer_own', 'talk', 9, dict(exposure=0.95, voice=[(.4, 'gatherer', 'They come for the egg.', SAID(1)), (3.3, 'wellkeeper', 'They go home.', SAID(2)), (5.9, 'mourner', 'They always go home.', SAID(3))])),
    ('trailer_own', 'still', 6.4, dict(exposure=0.9, voice=[(.3, 'gatherer', 'This one is still here.', SAID(4)), (3.2, 'wellkeeper', 'Then show it the well.', SAID(5))])),
    ('pl_well', 'sink', 4.5, dict(exposure=0.75, skip=.9, keep=3.4, fade=(0, .5))))
# 5. what was built there; and the wings that lie in a ship by it. Nobody flies before this
act('city',
    ('trailer_dive', 'city', 4, dict(fade=(.5, 0), card=[(.5, 3.4, 'Somebody built all this.', 'L')], keep=3.6)), ('trailer_city', 'roof', 6.5, dict(exposure=0.95, skip=.6, keep=5.2)), ('trailer_dive', 'across', 4.5, dict(keep=3.1)),
    ('trailer_walk', 'wings', 4.5, dict(card=[(2.3, 4.3, 'Take the wings.', 'L')])))
# 6. on them, over the edge and under it all
act('deep',
    (None, 'below', .585), ('trailer_dive', 'edge', 6, dict(skip=.3, keep=4.5, wind=(0, 1.0))),
    ('pl_caves', 'choir', 3.5, dict(exposure=2.2, look=[(0, 0, 2.2, 0)], keep=2.8)), ('pl_caves', 'lantern', 3, dict(keep=2.7)), ('pl_deep', 'spout', 3.5, dict(keep=3)), ('pl_deep', 'waters', 3.5, dict(keep=3)),
    ('pl_deep', 'hushed', 4.5, dict(keep=2.8)), ('pl_deep', 'breath', 4))
# 7. the dungeons, and what they do to visitors
act('halls',
    ('dg_strayed_halls', 'far', 4, dict(fade=(.5, 0), keep=3)),
    ('dg_wayfarer', 'touch', 4, dict(keep=3)), ('trailer_fights', 'crawler', 5, dict(skip=.6, keep=4)), ('dg_hive_spire', 'wave', 6, dict(keep=3.8)),
    ('trailer_fights', 'lash', 5, dict(skip=.7, keep=3.6)), ('trailer_fights', 'ring', 5, dict(skip=.6, keep=3.8)), ('dg_elder_aerie', 'dive', 5.5, dict(keep=4.4)))
# 8. what one makes of it all, and what comes home
act('gear',
    ('enhancements', 'drift-give', 4.2, dict(keep=3.2, card=[(.4, 3, 'What lives here changes what you carry.', 'L')])), ('enhancements', 'table', 5.2, dict(keep=4.6)), ('enhancements', 'row', 6, dict(keep=3)),
    ('enhancements', 'upfall-sword', 4.4, dict(keep=3.4)), ('enhancements', 'chained-crossbow', 4.2, dict(keep=3.2)), ('enhancements', 'rebound-shield', 4.2, dict(keep=3.2)),
    ('trailer_fights', 'fire', 4, dict(exposure=0.85, keep=3.4)), ('trailer_fights', 'load', 3.5, dict(exposure=0.85, skip=.3, keep=2.4, card=[(.2, 2.3, 'Anything will do.', 'L')])), ('trailer_fights', 'loose', 4, dict(exposure=0.85, skip=.3, keep=2.8)))
act('uses',
    ('ho_uses', 'point', 5, dict(keep=3.4, card=[(.4, 3.2, 'Some of it comes home with you.', 'L')])), ('ho_uses', 'moths', 5, dict(keep=2.8)), ('ho_uses', 'hive', 5, dict(keep=2.8)), ('ho_uses', 'chime', 5, dict(skip=1, keep=3.4)))
act('keeper',
    ('dg_keeper', 'wake', 4.5), ('dg_keeper', 'sweep', 5, dict(skip=1.6, keep=3)), ('dg_keeper', 'slam', 5.2, dict(skip=1.8, keep=3)), ('dg_keeper', 'fall', 5.5, dict(skip=.3, keep=4.4, fade=(0, .7))))
# 9. the dragon, and what it costs
act('dragon',
    ('pl_eyrie', 'eyrie', 4.5, dict(exposure=1.6, fade=(.6, 0))), ('pl_eyrie', 'nest', 4, dict(exposure=1.25, keep=3)), ('pl_eyrie', 'warn', 4.5, dict(exposure=1.15, keep=3.4)), ('trailer_own', 'dive', 6.5, dict(exposure=1.0)), ('pl_eyrie', 'beam', 4, dict(skip=.4, keep=3.2)), ('trailer_fights', 'sweep', 5, dict(exposure=1.0, keep=4.6)), ('trailer_own', 'death', 8, dict(skip=2, keep=5.6)),
    ('pl_duskcap', 'dim', 4.6, dict(fade=(0, .9), card=[(.4, 3.6, 'Kill it, and the land dies.', 'L')])))
# 10. and then: up, and from there all the way down
act('sky',
    (None, 'opens', 3, dict(card=[(.5, 2.8, 'But the skies open.', 'C')])),
    ('trailer_dive', 'charge', 3, dict(exposure=0.85, skip=1.5, keep=1.4, extra=TEARS)), ('trailer_dive', 'launch', 4, dict(wind=(0, 1.1), exposure=0.85, extra=TEARS)),
    ('eco_sky', 'glide', 5, dict(keep=3.8)), ('pl_sky', 'shoal', 3.5, dict(keep=3)), ('pl_sky', 'halo', 3), ('pl_sky', 'eggs', 4, dict(keep=3.2)), ('pl_nests', 'fight', 4.5, dict(keep=4)), ('hard_veil', 'stoop', 3.6), ('hard_veil', 'pair', 6, dict(keep=4.4)), ('ho_riding', 'soar', 5.5, dict(keep=4.8)),
    ('trailer_dive', 'fall', 15.5, dict(wind=(0, 1.2), count=DEPTH, card=[(.5, 3.2, 'One sky.', 'L'), (8, 10.6, 'One land.', 'L'), (12.3, 15.2, 'And all that lies below.', 'L')])))
# 11. every star over home
act('stars',
    ('pl_weather', 'star', 4.6, dict(extra=BARE, keep=4)), ('trailer_night', 'raise', 4, dict(gamma=1.4, card=[(.5, 3.7, 'Every star in your sky is a place.', 'L')])), ('trailer_stars', 'scope', 5, dict(gamma=1.5, glass=1, keep=4.6)),
    ('trailer_stars', 'lattice', 6, dict(gamma=1.35, keep=4.6)), ('trailer_stars', 'eye', 6.4, dict(gamma=1.35, keep=4.8)),
    ('ho_home', 'home', 4, dict(exposure=0.85, fade=(0, 1.2), card=[(.6, 3.4, 'Stay a while.', 'L')])))
# 12. everything at once, on the beat: the picture falls apart into who wears what, where it all is and who lives there, and comes together again before the dragon
BAR = 1.332  # of the_chain_breaks; its last blow falls on the last picture
CALL = lambda t, path, g=.5: (t, f'endoverhaul:sounds/entity/{path}.ogg', g)
SUITS = ('anchored', 'pinned', 'upfall', 'chained', 'drift', 'hushed', 'rebound')
LANDS = (('trailer_hype', 'grove', 'Chorus Grove', 'grazer', 'breath_grazer/call1'), ('trailer_hype', 'kelp', 'Void Kelp Forest', 'drifter', 'void_drifter/ambient1'), ('pl_duskcap', 'forest', 'Duskcap Forest', 'crawler', 'chorus_crawler/ambient1'),
         ('pl_shelf', 'door', 'Crystal Shelf', 'mole', 'storm_shardmole/shock1'), ('pl_deep', 'shoals', 'The deep void', 'crab', 'knucklebone/clack1'), ('pl_sky', 'roost', 'High Roost', 'moon', 'moonfish/ambient1'))
WINGED = (('trailer_hype', 'veil', 'Veilwing', 'sky_dragon/growl1', 0), ('pl_nests', 'watch', 'Ragwing', 'wild_dragon/growl1', 1.2, dict(high=.42, centre=(.53, .52))), ('trailer_hype', 'wyrm', 'Wyrm', 'wyrm/rear1', 0), ('trailer_hype', 'elder', 'Elder Wyrm', 'elder_wyrm/ambient1', 0))
panel = lambda film, shot, i, of, when, top=0, low=1, **more: dict(source=film, shot=shot, box=(i / of, top, (i + 1) / of, low), when=when * BAR, way=1 if i % 2 else -1, **more)
# the three that are called, each in its own part of the End, between the dragonkind and the one at the end
BOSSES = (
    ('trailer_bosses', 'crab', 6.4, dict(exposure=0.85, skip=1.7, keep=3 * BAR, card=[(.6, 3.4, 'The Great Crab', 'L')])), ('trailer_bosses', 'claw', 3.4, dict(exposure=0.85, skip=.3, keep=2 * BAR)),
    ('the_gathered', 'arrive', 6.4, dict(skip=1.9, keep=3 * BAR, wear=dict(traveler=ARMED), card=[(1.1, 3.6, 'The Gathered', 'L')])), ('the_gathered', 'grasp', 2.8, dict(keep=2 * BAR, wear=dict(traveler=ARMED))),
    ('true_wyrm', 'arrive', 8, dict(exposure=0.8, skip=2, keep=3 * BAR, wear=dict(traveler=ARMED), card=[(.9, 3.5, 'The True Wyrm', 'L')])), ('true_wyrm', 'ride', 7, dict(exposure=0.8, skip=2.9, keep=3 * BAR, wear=dict(rider=ARMED), walk=dict(traveler=[(0, 0, 400, 0)], rider=[(0, 0, 0, 0)]))))
act('hype',
    ('split', 'armors', 5 * BAR, dict(split=[panel('trailer_hype', 'suit-' + e, i, 7, i / 2, skip=1.85 if e == 'upfall' else .5, name=e.capitalize()) for i, e in enumerate(SUITS)])),
    ('split', 'lands', 6 * BAR, dict(split=[panel(f, n, i, 6, i / 2, name=name, long=8.2, alone=n in ('forest', 'roost'), until=(3 + i / 4) * BAR, centre=(.6 if n == 'grove' else .5, .5)) for i, (f, n, name, _, _) in enumerate(LANDS)] + [panel('trailer_hype', it, i, 6, 3 + i / 4, .5, high=.85) | dict(way=1) for i, (*_, it, _) in enumerate(LANDS)],
                                     sound=[CALL((3 + i / 4) * BAR, c) for i, (*_, c) in enumerate(LANDS)])),
    ('split', 'dragons', 3 * BAR, dict(split=[panel(f, n, i % 2, 2, i / 2, i // 2 / 2, (i // 2 + 1) / 2, name=name, skip=skip, **(more[0] if more else {})) for i, (f, n, name, _, skip, *more) in enumerate(WINGED)], sound=[CALL(i / 2 * BAR, c, .4) for i, (_, _, _, c, *_) in enumerate(WINGED)])),
    *BOSSES,
    ('trailer_hype', 'sovereign', 3.4, dict(keep=2 * BAR, sound=[CALL(.1, 'cluster_dragon/growl1', .5)])), ('trailer_hype', 'march', 3.4, dict(skip=.3, keep=2 * BAR)), ('trailer_hype', 'stand', 3.4, dict(skip=.4, keep=2 * BAR)), ('trailer_hype', 'roar', 4, dict(keep=2 * BAR, sound=[CALL(.6, 'cluster_dragon/roar1', .5)])))
act('end', (None, 'end', 10.5, dict(card=[(1.2, 5.4, 'This is the true End.', 'C'), (6, 10.3, CREDITS, 'E')])))

# which piece plays from the start of which act: (piece, from its second, loudness, seconds of coming in, seconds early)
MUSIC = dict(home=('alone_no_one_here', 3, 1.5, 0, 0), land=('inverted_upfall', 5, 1.1, .6, .3), life=('grove_grown_thick', 26, 1.05, 2, 1), brew=('duskcap_under_the_caps', 20, 1.05, 2, .5), first=('margin_they_remember', 6, .9, 2, 1), city=('domain_wingbeat', 20, 1, 2, .5), deep=('deep_no_floor', 7, 1, 1.5, .5),
             halls=('fight_stormfall', 30, .75, 2, 0), gear=('shelf_refraction', 20, 1, 1.5, .5), uses=('kelp_between_the_leaves', 10, 1, 1.5, .5), keeper=('fight_the_keeper', 56, .75, 1.5, 0), dragon=('fight_the_chain_breaks', 55, .8, 1.5, 0), sky=('sky_unchained', 60, 1.15, 2.5, 0), stars=('sky_loose_stars', 8, 1.15, 3, 1.5), hype=('fight_the_chain_breaks', 110.2 - 16 * BAR, 1.8, .05, 0), end=('sky_loose_stars', 60, 1, 3, 0))


def score(begins, length, acts=None):
    """The music, laid under the acts: each piece goes out while the next comes in."""
    starts = []
    for p in PLAN:
        n = p['name']
        if p['act'] not in [a for a, _ in starts] and n in begins: starts.append((p['act'], begins[n]))
    out = []
    for i, (a, t) in enumerate(starts):
        piece, skip, gain, a_in, early = MUSIC[a]; t = max(0, t - early); till = starts[i + 1][1] + 1.2 if i + 1 < len(starts) else length
        out.append((piece, t, skip, till - t, gain, a_in, (1.1 if a == 'hype' else 2.2) if i + 1 < len(starts) else 5))  # the showcase's last blow is let ring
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
    F = copy.deepcopy(importlib.import_module(source).F); F.name = 'trailer-' + source; mine = {q['shot']: q | dict(panel=1) for p in PLAN for q in p['more'].get('split', []) if q['source'] == source} | {p['shot']: p for p in PLAN if p['film'] == source}; F.list = [s for s in F.list if s['name'] in mine]
    for s in F.list:
        p = mine[s['name']]; s.update(title=None, text=None); s['more'].pop('keep', None)
        if p.get('panel'):  # its own length, or a longer one with the camera as much slower
            for k in ('eye', 'look') if p.get('long') else ():
                if not isinstance(s['more'][k][0], (int, float)): s['more'][k] = [(key[0] * p['long'] / s['dur'], *key[1:]) for key in s['more'][k]]
            if p.get('alone'): s['walk'] = {'traveler': [(0, 0, 400, 0)]}  # nobody in it
            s['dur'] = p.get('long', s['dur']); continue
        s['dur'] = p['dur']
        for k, v in p['more'].items():
            if k == 'exposure': s['light'] = dict(s['light'], exposure=v); continue
            if k == 'extra': s['does'] = [*((-1.15, c) for c in v), *s['does']]; continue
            if k in s: s[k] = v
            else: s['more'][k] = v
    if len(F.list) < len(mine): raise ValueError(f'{source} has no ' + ', '.join(set(mine) - {s['name'] for s in F.list}))
    return F


if os.environ.get('LOOK') and os.environ['LOOK'] in {q for p in PLAN for q in (p['film'], *(o['source'] for o in p['more'].get('split', [])))}: F = part(os.environ['LOOK'])
else: F = Film('trailer', at=[4000, 60, 3634])
