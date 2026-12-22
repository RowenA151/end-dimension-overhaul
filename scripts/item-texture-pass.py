"""Item icons redrawn in the 2026-12-22 texture pass: outlined, lit from the top left, filling their slot like
vanilla's. Run from the repo root: python3 scripts/item-texture-pass.py, then rebuild packs/endoverhaul3d.
"""
import colorsys
import os

from PIL import Image

from texture_kit import ASSETS, CYAN, art, canvas, mix, put, rgb, save

ICONS = {
    # a single pearl shard with a splinter off its foot
    'upfall_shard': (1, [
        '........w.......', '.......wwl......', '.......wlm......', '......wwlmO.....', '......wllmO.....',
        '......wllmdO....', '.....wwllmdO....', '.....wlllmdO....', '..w..wllmmdO....', '.wlO.wllmmdO....',
        '.wlmOwllmddO....', '.OlmOlmmmdO.....', '..OmdOmmddO.....', '...OOOdddO......', '......OOO.......'],
        {'w': 'ffffff', 'l': 'f4f0ff', 'm': 'cfc0ff', 'd': '9c7bff', 'O': '6a4bc4'}),
    # a corner of the First's carved geometry, broken off, its inlay still lit
    'architectural_fragment': (1, [
        '......tttt......', '....ttTTTttt....', '..ttTTccTTtttt..', '.tTTTcTTcTTtt...', '.OtTTTccTTtt....',
        '.lOOtTTTttOO....', '.LllOOttOOrr....', '.LcLllOOrrrrr...', '.LccLllOrrcrrr..', '.LlccllOrrCcrr..',
        '.LllCclOrcCrrO..', '..lllclOrcrrO...', '...OlllOrrOO....', '.....OlOO.......'],
        {'T': 'b3c2c0', 't': '94a5a4', 'L': '7d8f90', 'l': '677879', 'r': '49585c', 'O': '263236', 'c': '2bb0a8', 'C': '9ff5ea'}),
    # three overlapping plates of a shed Vaulter husk, arched over the hollow
    'husk_segment': (2, [
        '.....hhhhhh.....', '...hhlllllmhh...', '..hllmdllmdlmd..', '.hllmdllmdllmdd.', '.hlmdOlmdOlmddO.',
        'hllmdOlmdOllmddO', 'hlmdOOOOOOOOmddO', 'hlmdOkkkkkkkOmdO', 'llmOkk....kkOmdO', 'lmdOk......kOmdO',
        'mdO..........OdO', '.O............O.'],
        {'h': 'd9bfe4', 'l': 'b795c6', 'm': '9674a6', 'd': '755785', 'O': '3f2a4c', 'k': '574064'}),
    'chorus_door': (0, [
        '...hhhhhhhhhf...', '...hppppppppd...', '...hp..pp..pd...', '...hp..pp..pd...', '...hp..pp..pd...',
        '...hpllppllpd...', '...hffffffffd...', '...hplpqplpkd...', '...hplpqplpkd...', '...hplpqplppd...',
        '...hffffffffd...', '...hplpqplppd...', '...hplpqplppd...', '...hplpqplppd...', '...hffffffffd...',
        '...dddddddddd...'],
        {'h': '8f7b93', 'p': 'a08ca4', 'l': 'b8a6bc', 'q': '88748c', 'f': '6a506c', 'd': '4f3a52', 'k': 'e8dfae'}),
    # ground coral: the reef's magenta, grains of its cyan tips
    'coral_dust': (4, [
        '.......C........', '......LmL..c....', '..c..LLmmd......', '....LLmCmmd.....', '...LmLmmLmmd....',
        '..LmCmLmmCmmd...', '.LLmmmmmLmmdmd..', '.dmLCmmLmmmCdO..', '..OddmdmdmddO...', '....OOOOOOO.....'],
        {'L': 'd866ba', 'm': 'b8429c', 'd': '922a7c', 'O': '4a1240', 'c': '2bb8d4', 'C': '8ff3ff'}),
    # a well-stone in a star-gold setting on a cord
    'first_trinket': (0, [
        '.....kkKKkk.....', '...kK......kk...', '..K..........k..', '..K..........k..', '..k..........k..',
        '...k........k...', '....k......k....', '.....kGGGGk.....', '.....GgggGd.....', '....GgPCcggd....',
        '....GgCccbgd....', '....ggccbbgd....', '.....ggbbgd.....', '......gggd......', '.......dd.......'],
        {'k': '3c4660', 'K': '5d6b8a', 'G': 'fbf6d8', 'g': 'd8c68a', 'd': '8a7440', 'P': 'dffffa', 'C': '9ff5ea', 'c': '3fe6d2', 'b': '1c7a80'}),
    # a wet clot scraped from a Brewer
    'brewer_residue': (6, [
        '......OOO.......', '....OOllmOO.....', '...OlwlmmlmO....', '..OlwlmmdmlmO...', '..OllmdmmmmmO.O.',
        '.OmmmmmmlwmmdOmO', '.OmdmlmmllmddmdO', '.OdmmmmdmmddddO.', '..OOddddddOOOO..'],
        {'w': 'eaf6fb', 'l': 'b9d3e2', 'm': '96b4c8', 'd': '7090a6', 'O': '3f5365'}),
    'chorus_saddle': (1, [
        '...........OOO..', '..........OhhpO.', '..OO.....OhppqO.', '.OhpOOOOOhpppqO.', '.OhphhhhhppppqO.',
        '.OWWpppppppqqO..', '..OpWWWWWWWqqO..', '.OppppppppqqqO..', '.OphppppppqqqO..', 'OphpppppOqqqO...',
        'OpppppqqO.OkO...', 'OqqqqqOO...k....', '.OOOOO....wWw...', '..........w.w...'],
        {'h': 'c3a6d4', 'p': '9a78ac', 'q': '6b4c7d', 'O': '36244a', 'W': 'f4f0ff', 'w': 'b7a8c9', 'k': '4b3659'}),
    # amethyst tines on a wrapped grip
    'tuning_fork': (0, [
        '...hh......hh...', '...hld....hld...', '...hld....hld...', '...hld....hld...', '...hmd....hmd...',
        '...hmd....hmd...', '...hmd....hmd...', '...hmmd..hmmd...', '....hmmmmmmd....', '.....dhmmdd.....',
        '......hmd.......', '......gGk.......', '......kgk.......', '......gGk.......', '......kgk.......', '......kkk.......'],
        {'h': 'ead6ff', 'l': 'cfa6ff', 'm': 'a678f0', 'd': '6a3fb0', 'g': '7b5b8c', 'G': 'a987ba', 'k': '3f2a4c'}),
    'driftberries': (0, [
        '.......kv.......', '......kvv.......', '....kkkvkk......', '...kv..kv.kk....', '...k...kv...k...',
        '..OOO..k...OOO..', '.OWlmO.k..OWlmO.', '.OlmmO.kk.OlmmO.', '.OmmdO..k.OmmdO.', '..OOO..OOO.OOO..',
        '......OWlmO.....', '......OlmmO.....', '......OmmdO.....', '.......OOO......'],
        {'k': '3f3f7c', 'v': '6a5fb4', 'O': '3b4a9c', 'W': 'ffffff', 'l': 'dfe8ff', 'm': 'aebeff', 'd': '7a8ae6'}),
    'tendril_pods': (0, [
        '.......kk.......', '.......ks.......', '......ks........', '..gg..ks........', '.gWCg.ks..gg....',
        '.gCcgsks.gWCg...', '..gg..kssgCcg...', '......ks..gg....', '..gg...ks.......', '.gWCgsskss.gg...',
        '.gCcg...ksgWCg..', '..gg....ksgCcg..', '......gg.ks.g...', '.....gWCgks.....', '.....gCcg.k.....', '......gg........'],
        {'k': '0e2a3a', 's': '1a5a62', 'g': '1f8c8c', 'C': '3fe6d2', 'c': '2bb0a8', 'W': 'dffffa'}),
    # the Drifter itself: glass plates down its back, lilac head, lures standing up behind
    'void_drifter_bucket': (0, [
        '...W..W.........', '...t..t.W.......', '....t.t.t.HH....', '...TTTTTTHhhh...', '..eTggTggThkhh..', '..eTggTggThhhhe.',
        '..eeettttttpeee.', '..eLMeectceeDGe.', '..eLLLLMcGDDGe..', '..eLWLLMcGDDMe..', '..eMLWLMMGDDMe..', '..eDLWLMcGDDGe..',
        '...eLLLMMGDGe...', '...eMLLMGGDGe...', '....eMLMGDGe....', '.....eeeeee.....'],
        {'W': 'ffffff', 't': '2bb0a8', 'T': '6ff0e0', 'g': '1f6f78', 'H': 'e6dcf4', 'h': 'b9aad6', 'p': '8a7bb4', 'k': '0b0716',
         'c': '1c7a80', 'e': '353535', 'L': 'd8d8d8', 'M': 'a8a8a8', 'G': '969696', 'D': '727272'}),
    # the fish of the Hanging Waters that fit in a bucket of water: the ray's back and its two lit eyes with a wing over the rim,
    # the Bellfish's clear brow with the gold heart in it, the Reedlance's bill and sail standing straight up
    'tideray_bucket': (0, [
        '................', '.........B......', '...B...BBbB.....', '...bBBBBCbbB....', '..ebbCbbbbbbBe..', '..eeBbbbCbbbbe..',
        '..eewwbbbwwpeee.', '..eLMeMwweeeDGe.', '..eLLLLMMGDDGe..', '..eLWLLMMGDDMe..', '..eMLWLMMGDDMe..', '..eDLWLMMGDDGe..',
        '...eLLLMMGDGe...', '...eMLLMGGDGe...', '....eMLMGDGe....', '.....eeeeee.....'],
        {'B': '5a5b80', 'b': '444564', 'C': '3fe6d2', 'w': '4a86e8', 'p': '2f5fbf', 'W': 'ffffff', 'e': '353535', 'L': 'd8d8d8', 'M': 'a8a8a8',
         'G': '969696', 'D': '727272'}),
    'bellfish_bucket': (0, [
        '................', '.....AAAAA......', '....AWaaaaA.....', '....AagYaaA.....', '..e.AagyaaA.te..', '..eevvvvvvvtTe..',
        '..eewvkvvvkpeee.', '..eLMeMwweeeDGe.', '..eLLLLMMGDDGe..', '..eLWLLMMGDDMe..', '..eMLWLMMGDDMe..', '..eDLWLMMGDDGe..',
        '...eLLLMMGDGe...', '...eMLLMGGDGe...', '....eMLMGDGe....', '.....eeeeee.....'],
        {'A': 'a9dcdc', 'a': 'dff6f4', 'Y': 'fff6cf', 'y': 'f2e2a0', 'g': 'cbb874', 'v': '5c4a92', 't': '7a68b4', 'T': '463776', 'k': '0c1020',
         'w': '4a86e8', 'p': '2f5fbf', 'W': 'ffffff', 'e': '353535', 'L': 'd8d8d8', 'M': 'a8a8a8', 'G': '969696', 'D': '727272'}),
    'reedlance_bucket': (0, [
        '......l.........', '......lb........', '......gb..C.....', '.....lgb.Cf.....', '..e..lkbbCfC.e..', '..ee.lgbbffC.e..',
        '..eewwlgbbwpeee.', '..eLMeMwweeeDGe.', '..eLLLLMMGDDGe..', '..eLWLLMMGDDMe..', '..eMLWLMMGDDMe..', '..eDLWLMMGDDGe..',
        '...eLLLMMGDGe...', '...eMLLMGGDGe...', '....eMLMGDGe....', '.....eeeeee.....'],
        {'l': 'bfe8d8', 'g': '3a8a84', 'b': '1e5359', 'f': '2b6f70', 'C': '3fe6d2', 'k': '0c1020', 'w': '4a86e8', 'p': '2f5fbf', 'W': 'ffffff',
         'e': '353535', 'L': 'd8d8d8', 'M': 'a8a8a8', 'G': '969696', 'D': '727272'}),
    # a Deepwisp's wide bell over the rim, its lit edge and the tops of its threads
    'deepwisp_bucket': (0, [
        '................', '.....lllll......', '...llPPPPPll....', '..lPPwPPPPPPl...', '..PPPPPPPPPPPe..', '..CPCPPCPPCPCe..',
        '..eCwtwCwtwCee..', '..eLMeMwweeeDGe.', '..eLLLLMMGDDGe..', '..eLWLLMMGDDMe..', '..eMLWLMMGDDMe..', '..eDLWLMMGDDGe..',
        '...eLLLMMGDGe...', '...eMLLMGGDGe...', '....eMLMGDGe....', '.....eeeeee.....'],
        {'l': 'b7a4e6', 'P': '7a68b4', 'C': '3fe6d2', 't': '2bb0a8', 'w': '4a86e8', 'W': 'ffffff', 'e': '353535', 'L': 'd8d8d8', 'M': 'a8a8a8',
         'G': '969696', 'D': '727272'}),
    # the Keeper's key: a gate in small, the way through it lit, on a shaft of purpur
    'trial_key': (0, [
        '.....OOOOOO.....', '....OglllgdO....', '...OgldOOdgdO...', '...OlO.CC.OgO...', '...OlOCWcCOgO...', '...OlOCccbOgO...',
        '...OgO.cb.OdO...', '...OdgOOOOgdO...', '....OdgglgdO....', '.....OOhqOO.....', '......OhqO......', '......OhqOOO....',
        '......OhqhqO....', '......OhqOOO....', '......OhqhqqO...', '......OOOOOOO...'],
        {'O': '241531', 'g': 'd3b873', 'l': 'f3ebc0', 'd': '9a8050', 'h': 'c79bcb', 'q': '8c5f93', 'W': 'dffffa', 'C': '9ff5ea', 'c': '3fe6d2', 'b': '1c7a80'}),
    # a coil of pale chorus-husk rope with an ender pearl set in its end
    'tether_lead': (0, [
        '................', '....OOOOOO......', '..OOhlmhlmOO....', '.OhlhOOOOhlmO...', '.OlmO....OlhO...', 'OhlO......OlmO..',
        'OlmO......OhlO..', 'OhlO......OlmO..', '.OlmO....OhlO...', '.OmhlOOOOlmhO...', '..OOmhlmhlmhO...', '....OOOOOOOlmO..',
        '..........OhPPP.', '..........PGTWgP', '...........PgTGP', '............PPP.'],
        {'O': '49345a', 'h': 'e2cfee', 'l': 'bd9ad0', 'm': '9270a8', 'P': '0b3b3c', 'G': '1f7a74', 'g': '14585a', 'T': '35b8a4', 'W': 'c8fff2'}),
    # a plate of purpur, cut as vanilla's templates are, holding an anchored star
    'anchored_upgrade_smithing_template': (0, [
        '....OOOOOOOO....', '..OOhhhhhhhlOO..', '..OhlmmmmmmmdO..', '..OhmkkkkkkmdO..', '..OhkkkCCkkkdO..', '..OhkkCWcCkkdO..',
        '..OlkCWccbCkdO..', '..OlkkCcbCkkdO..', '..OlkkkCCkkkdO..', '..OlkCkCbkCkdO..', '..OlkbCCbCbkdO..', '..OlmkkbbkkmdO..',
        '..OlmmkkkkmmdO..', '..OmdddddddddO..', '...OOmddddmOO...', '.....OOOOOO.....'],
        {'O': '1f0f2e', 'h': 'a679c8', 'l': '8656ab', 'm': '6a3f90', 'd': '4a2a69', 'k': '2f1846', 'C': '3fd6d2', 'W': 'dffffa',
         'c': '7ff0e6', 'b': '1c8fa0'}),
    # a coil of rope wound from chorus fibre, the loose end still carrying the Gate's light
    'rift_tether': (0, [
        '....OOOOOOO.....', '..OOhlmhlmhOO...', '.OhlmOOOOOhlmO..', 'OhlOOhlmhlOOmhO.', 'OlmOhOOOOOhOhlO.',
        'OmhOlO...OlOlmO.', 'OhlOmO...OmOmhO.', 'OlmOOhlmhlOOhlO.', '.OhlmOOOOOhlmO..', '..OOhlCCClhOO...',
        '....OOCWCOO.....', '....OhCCClO.....', '...OhlOOOmhO....', '...OlO...OlCO...', '...OO....OCWO...',
        '..........OO....'],
        {'O': '2b1a38', 'h': 'b487dc', 'l': '8a5fb0', 'm': '5f3f80', 'C': 'c77dff', 'W': 'f3dcff'}),
}

WINGS = ['....OOO..OOO....', '..OOssOOOOssOO..', '.OsstmOOOOmtssO.', '.OstmmsOOsmmtsO.', 'OstmmstOOtsmmtsO',
         'OstmmstOOtsmmtsO', 'OsmmsmtOOtmsmmsO', 'OsmmsmdOOdmsmmsO', 'OsmsmmdOOdmmsmsO', 'OsmsmdO..OdmsmsO',
         'OssmmdO..OdmmssO', '.OsmdO....OdmsO.', '.OsOdO....OdOsO.', '..O.O......O.O..']
TORN = ['....OOO..OOO....', '..OOssOO.OssOO..', '.OsstmO...OtssO.', '.OstmmsO.OmmtsO.', 'OstOOstO..OmmtsO',
        'OsO..OtO.OtsO.sO', 'OsmO.OO.OtmsO.sO', 'OsmmsmO.OdmO.OsO', 'OsmsmO...OO.OmsO', 'OsmO......OmsmsO',
        'OsO........OmssO', '.OsO......O.OsO.', '.OsO.......O.OO.', '..O.............']
WING = {'s': 'a678c4', 't': '7a3a9e', 'm': '5a2378', 'd': '411759', 'O': '240a33'}


def retint(name, hue_from, hue_to, colours):
    """Repaints the pixels in a hue range (0..1) by their brightness; pixels already repainted fall outside it."""
    im = Image.open(os.path.join(ASSETS, name + '.png')).convert('RGBA')
    hits = []
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = im.getpixel((x, y))
            h, s, _ = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            if a and s > 0.25 and hue_from <= h <= hue_to:
                hits.append((x, y, 0.3 * r + 0.59 * g + 0.11 * b))
    if not hits:
        return
    lo, hi = min(v for *_, v in hits), max(v for *_, v in hits)
    for x, y, v in hits:
        t = (v - lo) / max(hi - lo, 1) * (len(colours) - 1)
        i = min(int(t), len(colours) - 2)
        put(im, x, y, mix(colours[i], colours[i + 1], t - i))
    save(im, name)


def severed_tether():
    """The Rift Tether gone dull, cut through, its ends frayed."""
    im = Image.open(os.path.join(ASSETS, 'item/rift_tether.png')).convert('RGBA')
    for y in range(16):
        for x in range(16):
            p = im.getpixel((x, y))
            if p[3]:
                v = 0.3 * p[0] + 0.59 * p[1] + 0.11 * p[2]
                put(im, x, y, mix('26232c', '9a95a2', min(1, max(0, (v - 30) / 120))))
    # the cut goes right across the coil's upper left; the light is out of the knot, and both ends fray
    for x, y in ((2, 1), (3, 1), (1, 2), (2, 2), (3, 2), (4, 2), (1, 3), (2, 3), (3, 3), (4, 3), (5, 3), (4, 4), (0, 3), (3, 4), (5, 4),
                 (0, 4), (12, 13), (12, 14), (11, 14), (11, 15), (10, 15), (10, 14)):
        im.putpixel((x, y), (0, 0, 0, 0))
    for x, y in ((4, 1), (3, 2), (5, 2), (1, 4), (0, 5), (3, 5), (5, 5), (10, 14), (12, 13), (6, 3)):
        put(im, x, y, 'cfc9d6')
    for x, y in ((6, 9), (7, 9), (8, 9), (6, 10), (7, 10), (8, 10), (6, 11), (7, 11), (8, 11)):
        put(im, x, y, '5c5766' if x < 8 else '45414e')
    save(im, 'item/severed_tether')


def broken_rift_gate():
    """A dead core: the gate's own face with its light gone, a split across it and the frame knocked open."""
    im = Image.open(os.path.join(ASSETS, 'block/rift_gate_core_side_3.png')).convert('RGBA')
    for y in range(16):
        for x in range(16):
            p = im.getpixel((x, y))[:3]
            grey = sum(p) / 3
            put(im, x, y, '7d6a92' if p == rgb('b078e6') else mix(p, (grey, grey, grey), 0.45))
    for x, y in ((0, 3), (1, 3), (2, 4), (3, 4), (4, 5), (4, 6), (5, 7), (6, 7), (7, 8), (8, 9), (9, 9), (10, 10), (11, 11),
                 (12, 11), (13, 12), (14, 12), (15, 13), (6, 6), (7, 5), (8, 4), (9, 3), (9, 2), (10, 1), (10, 0)):
        put(im, x, y, '0a0610')
    save(im, 'item/broken_rift_gate')


if __name__ == '__main__':
    for name, (top, rows, key) in ICONS.items():
        assert all(len(r) == 16 for r in rows), name
        save(art(canvas(), rows, key, 0, top), 'item/' + name)
    save(art(canvas(), WINGS, WING, 0, 1), 'item/dragonwing_elytra')
    save(art(canvas(), TORN, WING, 0, 1), 'item/broken_dragonwing_elytra')
    severed_tether()
    broken_rift_gate()
    # Void Tears are abyss cyan in a cauldron, a spout and a pool: so are the bottle and the bucket
    retint('item/void_tears_bottle', 0.7, 0.85, CYAN[:6])
    retint('item/void_tears_bucket', 0.7, 0.85, CYAN[1:5])
    # the icons of the corals match the corals that stand in the world
    for name in ('domain_coral', 'domain_coral_fan'):
        retint('block/' + name, 0.74, 0.8, ['922a7c', 'b8429c', 'd866ba'])
