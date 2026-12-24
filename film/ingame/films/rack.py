"""Test clip for gear: an item turning by itself, lying flat, a row of armor, one stand up close, and the same framing with other gear."""
from studio import Film
F = Film('rack', at=[3352, 62, 2028], music='grove_grown_thick', light='low')
F.player('traveler')
item, stand = F.item, F.stand
METAL = ('leather', 'chainmail', 'iron', 'golden', 'diamond', 'netherite')
suit = lambda m, trim='': {k: f'minecraft:{m}_{w}{trim}' for k, w in dict(head='helmet', chest='chestplate', legs='leggings', feet='boots').items()}
TRIM = '[trim={pattern:"minecraft:silence",material:"minecraft:amethyst"}]'
F.shot('turn', 3, ['sword'], 'full', start=0, up=6, fov=30, light=dict(key=[70, 30]), cast=[item('sword', 'minecraft:netherite_sword[enchantment_glint_override=true]', [0, 0], turn=90, rise=1.3)], air=['sword'])
F.shot('flat', 2.5, ['axe'], 'full', start=20, up=50, fov=30, orbit=30, light=dict(key=[80, 25]), cast=[item('axe', 'minecraft:diamond_axe', [0, 0], rise=.06, flat=True)])
F.shot('row', 4, [f's{i}' for i in range(9)], 'full', start=0, up=8, orbit=14, fill=.6, light=dict(key=[60, 22]),
       cast=[stand(f's{i}', [(i - 4) * 1.3, 0], **suit(METAL[i % 6])) for i in range(9)])
F.shot('chest', 3, ['one'], 'medium', start=25, up=4, orbit=30, light=dict(key=[65, 26]), cast=[stand('one', [0, 0], **suit('diamond'))])
F.again('chest', 'trimmed', cast=[stand('one', [0, 0], **suit('diamond', TRIM))])
F.shot('deep', 3, ['traveler'], 'full', start=40, push=.12, light=dict(key=[130, 40], sun=[.32, .62, .85], sky=[.035, .07, .12], ground=[.02, .05, .06], rim=[.2, .5, .7], fill=.12, horizon=[.012, .06, .08], zenith=[.004, .008, .02], exposure=1.5),
       walk=dict(traveler=[(0, 0, -1), (3, 0, 1.4)]), wear=dict(traveler=dict(suit('netherite'), mainhand='minecraft:torch')))
