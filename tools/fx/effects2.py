"""Second batch: water, black flame, sequence-coloured fire, mythical transformation."""
from effects_base import *

WATER = hexc('3aa8ff'); WATER_LIGHT = hexc('a8e6ff'); FOAM = hexc('eef9ff'); DEEP = hexc('0b3f8a')
FLAME = G + 'flame_spritesheet_8x8_gray_alpha_2.png'

# =====================================================================================
# WATER BOLT  (projectile; local +Y = flight direction)
# =====================================================================================
fx = FX('water_bolt')
e = Emitter('core', G + 'water_blob.png', additive=False)
e.set(duration=20, looping=True, lifetime=6, size=0.55, rate=0.5, space='Local').col(WATER).spin(roll=200)
e.fade(WHITE_KEYS, [(0, 0.9), (1, 0.9)])
fx.add(e)
e = Emitter('core_glow', G + 'glow.png')
e.set(duration=20, looping=True, lifetime=4, size=0.75, rate=1, space='Local').col(WATER_LIGHT)
e.fade(WHITE_KEYS, [(0, 0.5), (1, 0.4)])
fx.add(e)
e = Emitter('spiral', G + 'water_blob.png', additive=False)
e.set(duration=20, looping=True, lifetime=(6, 10), size=(0.08, 0.14), rate=4, space='Local').col(WATER_LIGHT, rgb2=WATER)
e.shape('circle', radius=0.45, thickness=0.1).velocity(orbital=(0, 9, 0), linear=(0, -3, 0), space='Local')
e.trail(time=5, width=0.12, rgb_keys=[(0, DEEP), (1, WATER_LIGHT)], a_keys=[(0, 0), (1, 0.7)])
e.fade(WHITE_KEYS, [(0, 0), (0.2, 1), (1, 0)])
fx.add(e)
e = Emitter('droplets', G + 'water_blob.png', additive=False)
e.set(duration=20, looping=True, lifetime=(10, 18), size=(0.04, 0.08), rate=3, speed=(0.5, 2)).col(WATER_LIGHT, rgb2=WATER)
e.shape('sphere', radius=0.3).gravity(1.2).fade(WHITE_KEYS, [(0, 1), (1, 0)])
fx.add(e)
e = Emitter('mist', G + 'smoke_spritesheet_4x4.png', additive=False)
e.set(duration=20, looping=True, lifetime=(10, 16), size=(0.25, 0.45), rate=1.5).col(FOAM).sheet(4, 4).rot(0, 0, (0, 360))
e.shape('sphere', radius=0.2).grow([(0, 0.5), (1, 1.5)]).fade(WHITE_KEYS, [(0, 0), (0.15, 0.3), (1, 0)])
fx.add(e)
e = Emitter('bubbles', G + 'ring_soft.png')
e.set(duration=20, looping=True, lifetime=(8, 14), size=(0.03, 0.06), rate=2).col(FOAM)
e.shape('sphere', radius=0.35).velocity(linear=(0, 0.5, 0), space='World').noise(0.3, 0.8)
e.fade(WHITE_KEYS, [(0, 0), (0.2, 0.8), (1, 0)])
fx.add(e)
fx.save()

fx = FX('water_bolt_hit')
e = Emitter('crown', G + 'water_blob.png', additive=False)
e.set(duration=30, lifetime=(14, 24), size=(0.06, 0.13), speed=(5, 10)).burst(46).col(WATER_LIGHT, rgb2=WATER)
e.shape('cone', radius=0.4, angle=40).gravity(2.2).stretch(1.6, 0.04).fade(WHITE_KEYS, [(0, 1), (0.8, 0.9), (1, 0)])
fx.add(e)
e = Emitter('spray', G + 'rain_drop.png')
e.set(duration=20, lifetime=(8, 14), size=(0.05, 0.08), speed=(6, 12)).burst(30).col(FOAM)
e.shape('sphere', radius=0.3).stretch(3, 0.06).gravity(1.5).fade(WHITE_KEYS, [(0, 0.9), (1, 0)])
fx.add(e)
fx.add(smoke('foam', FOAM, 12, (1, 3), life=(16, 26), size=(0.4, 0.8), radius=0.4, alpha=0.55, rise=0.2))
fx.add(shockring('ring', WATER_LIGHT, 2.6, life=14, y=0.05))
fx.add(flash('flash', WATER_LIGHT, 1.2, life=6))
fx.save()

# =====================================================================================
# WATER WALL  (73 wide along X, faces +Z; anchor 1.2 above the target, wall spans target y-2..y+17)
# =====================================================================================
WW, WH, WY0 = 36.5, 19.0, -3.2
mid_y = WY0 + WH / 2
fx = FX('water_wall')
for k in range(2):
    e = Emitter(f'sheet_{k}', TEX + 'water_curtain.png', 'VerticalBillboard', additive=False)
    e.set(duration=40, looping=True, lifetime=40, delay=20 * k).burst(46).col(hexc('5fb8f0'))
    e.size((0.9, 1.4), WH / 2, 1).shape('box', box=(WW * 2, 0.01, 0.5), pos=(0, mid_y, 0))
    e.fade(WHITE_KEYS, [(0, 0), (0.5, 0.55), (1, 0)])
    fx.add(e)
e = Emitter('falls', G + 'rain_drop.png')
e.set(duration=20, looping=True, lifetime=(10, 16), size=(0.08, 0.16), rate=40).col(WATER_LIGHT, rgb2=FOAM)
e.shape('box', box=(WW * 2, 0.01, 0.6), pos=(0, WY0 + WH, 0)).velocity(linear=(0, (-28, -20), 0), space='World')
e.stretch(5, 0.08).fade(WHITE_KEYS, [(0, 0), (0.1, 0.7), (1, 0.4)])
fx.add(e)
e = Emitter('crest', G + 'water_blob.png', additive=False)
e.set(duration=20, looping=True, lifetime=(14, 24), size=(0.1, 0.2), rate=16, speed=(3, 6)).col(FOAM, rgb2=WATER_LIGHT)
e.shape('box', box=(WW * 2, 0.01, 0.4), pos=(0, WY0 + WH, 0)).gravity(1.6).spin(roll=(-200, 200))
e.fade(WHITE_KEYS, [(0, 0.9), (1, 0)])
fx.add(e)
e = Emitter('crest_foam', G + 'smoke_spritesheet_4x4.png', additive=False)
e.set(duration=20, looping=True, lifetime=(16, 26), size=(0.8, 1.4), rate=8).col(FOAM).sheet(4, 4).rot(0, 0, (0, 360))
e.shape('box', box=(WW * 2, 0.01, 0.6), pos=(0, WY0 + WH - 0.2, 0)).velocity(linear=(0, 0.6, 0), space='World')
e.fade(WHITE_KEYS, [(0, 0), (0.2, 0.55), (1, 0)])
fx.add(e)
e = Emitter('base_foam', G + 'smoke_spritesheet_4x4.png', additive=False)
e.set(duration=20, looping=True, lifetime=(18, 30), size=(1.0, 1.8), rate=10, speed=(1, 3)).col(FOAM).sheet(4, 4).rot(0, 0, (0, 360))
e.shape('box', box=(WW * 2, 0.01, 1.2), pos=(0, WY0 + 0.3, 0)).velocity(linear=(0, 1.2, 0), space='World')
e.fade(WHITE_KEYS, [(0, 0), (0.15, 0.7), (1, 0)])
fx.add(e)
e = Emitter('base_spray', G + 'rain_drop.png')
e.set(duration=20, looping=True, lifetime=(8, 14), size=(0.05, 0.09), rate=24, speed=(4, 8)).col(FOAM)
e.shape('box', box=(WW * 2, 0.01, 1.0), pos=(0, WY0 + 0.2, 0)).stretch(3, 0.06).gravity(1.8)
e.fade(WHITE_KEYS, [(0, 0.8), (1, 0)])
fx.add(e)
e = Emitter('glints', G + 'star_4pt.png')
e.set(duration=20, looping=True, lifetime=(6, 12), size=(0.06, 0.12), rate=8).col(WHITE)
e.shape('box', box=(WW * 2, WH, 0.6), pos=(0, mid_y, 0)).fade(WHITE_KEYS, [(0, 0), (0.5, 0.9), (1, 0)])
fx.add(e)
e = Emitter('depth', G + 'glow.png', 'VerticalBillboard')
e.set(duration=30, looping=True, lifetime=30, rate=1.4).col(DEEP).size((2.5, 4), (4, 6), 1)
e.shape('box', box=(WW * 2, WH * 0.7, 0.2), pos=(0, mid_y, 0)).fade(WHITE_KEYS, [(0, 0), (0.5, 0.35), (1, 0)])
fx.add(e)
fx.save()

fx = FX('water_wall_rise')
e = Emitter('surge', G + 'water_blob.png', additive=False)
e.set(duration=24, lifetime=(16, 26), size=(0.2, 0.4), speed=(18, 26)).burst(220).col(WATER_LIGHT, rgb2=WATER)
e.shape('box', box=(WW * 2, 0.01, 0.8), pos=(0, WY0, 0)).gravity(1.0).stretch(2, 0.05)
e.fade(WHITE_KEYS, [(0, 1), (0.8, 0.8), (1, 0)])
fx.add(e)
e = smoke('foam', FOAM, 120, (2, 5), life=(20, 34), size=(1.0, 1.8), radius=1, alpha=0.6, rise=1.0)
e.shape('box', box=(WW * 2, 0.01, 1.2), pos=(0, WY0 + 0.3, 0))
fx.add(e)
fx.save()

fx = FX('water_wall_end')
e = Emitter('collapse', G + 'water_blob.png', additive=False)
e.set(duration=20, lifetime=(16, 28), size=(0.15, 0.35), speed=(1, 4)).burst(400).col(WATER_LIGHT, rgb2=WATER)
e.shape('box', box=(WW * 2, WH, 0.6), pos=(0, mid_y, 0)).gravity(2.5).fade(WHITE_KEYS, [(0, 1), (0.8, 0.8), (1, 0)])
fx.add(e)
e = smoke('splash', FOAM, 140, (3, 6), life=(20, 34), size=(1.0, 1.8), radius=1, alpha=0.6, rise=0.6)
e.shape('box', box=(WW * 2, 0.01, 2), pos=(0, WY0 + 0.3, 0))
fx.add(e)
fx.save()

# =====================================================================================
# BLACK FLAME  (dark alpha-blended flames over a violet underglow)
# =====================================================================================
BF_DARK = hexc('0c0612'); BF_SHADE = hexc('231233'); BF_GLOW = hexc('7a2dff'); BF_RIM = hexc('c58bff')


def black_flames(name, count=0, rate=0, life=(14, 22), size=(0.35, 0.6), up=2.5, **kw):
    e = Emitter(name, FLAME, additive=False)
    e.set(lifetime=life, size=size, **kw).col(BF_DARK, rgb2=BF_SHADE).sheet(8, 8)
    if count: e.burst(count)
    if rate: e.set(rate=rate)
    e.shape('sphere', radius=0.3)
    e.velocity(linear=(0, up, 0), space='World')
    e.fade([(0, BF_SHADE), (0.6, BF_DARK), (1, BF_DARK)], [(0, 0), (0.12, 0.95), (0.7, 0.8), (1, 0)])
    return e


def violet_under(name, count=0, rate=0, life=(10, 16), size=(0.45, 0.75), up=2.5, **kw):
    e = Emitter(name, FLAME)
    e.set(lifetime=life, size=size, **kw).col(BF_GLOW, rgb2=BF_RIM).sheet(8, 8)
    if count: e.burst(count)
    if rate: e.set(rate=rate)
    e.shape('sphere', radius=0.3).velocity(linear=(0, up, 0), space='World')
    e.fade(WHITE_KEYS, [(0, 0), (0.15, 0.55), (1, 0)])
    return e


fx = FX('black_flame_burn')      # anchor = target + 1 block; burns ~50 ticks
e = violet_under('under', rate=6, duration=50, up=3.2, size=(0.6, 1.0)); e.shape('cone', radius=0.9, angle=12, pos=(0, -1.6, 0)); fx.add(e)
e = black_flames('pyre', rate=9, duration=50, up=3.0, size=(0.5, 0.9), life=(14, 24)); e.shape('cone', radius=0.8, angle=10, pos=(0, -1.6, 0)); fx.add(e)
e = black_flames('licks', rate=6, duration=46, up=1.5, size=(0.25, 0.4), life=(10, 16)); e.shape('circle', radius=1.3, thickness=0.3, pos=(0, -1.7, 0)); fx.add(e)
e = Emitter('scorch', G + 'ground_cracks.png', 'Horizontal')
e.set(duration=60, lifetime=56, size=2.2).burst(1).col(BF_GLOW).pos(0, -1.72, 0).rot(0, 0, (0, 360))
e.fade(WHITE_KEYS, [(0, 0), (0.1, 0.9), (0.7, 0.6), (1, 0)])
fx.add(e)
e = Emitter('pool', G + 'glow.png', 'Horizontal', additive=False)
e.set(duration=60, lifetime=56, size=1.8).burst(1).col((0, 0, 0)).pos(0, -1.7, 0).fade(WHITE_KEYS, [(0, 0), (0.1, 0.7), (1, 0)])
fx.add(e)
e = Emitter('embers', G + 'spark.png')
e.set(duration=46, lifetime=(14, 26), size=(0.03, 0.06), rate=5, speed=(0.5, 2)).col(BF_RIM, rgb2=BF_GLOW)
e.shape('cone', radius=0.7, angle=25, pos=(0, -1.5, 0)).velocity(linear=(0, 2.5, 0), space='World').noise(0.4, 0.6).stretch(2, 0.05)
e.fade(WHITE_KEYS, [(0, 1), (1, 0)])
fx.add(e)
e = smoke('smoke', hexc('050308'), 0, (0.5, 1.5), life=(26, 40), size=(0.6, 1.0), radius=0.5, alpha=0.6, rise=2.2)
e.set(duration=46, rate=1.5).shape('sphere', radius=0.4, pos=(0, 1.0, 0))
fx.add(e)
fx.add(flash('ignite', BF_GLOW, 2.2, life=10))
fx.save()

fx = FX('black_flame_wave')      # anchor 0.5 above the eyes; damage ring grows 0.6 -> ~9.2 over 80 ticks
GROUND = -2.1
for k in range(1, 19):
    r = 0.6 if k == 1 else k * 0.5
    t = 0 if r <= 0.71 else int(round((r / 2 - 0.6) / 0.1 * 2))     # tick at which the damage radius reaches r
    e = black_flames(f'ring_{k}', count=int(8 + r * 5), life=(12, 20), size=(0.35, 0.6), up=2.0, duration=t + 24, delay=t)
    e.shape('circle', radius=r, thickness=0.08, pos=(0, GROUND, 0)); fx.add(e)
    if k % 2 == 0:
        e = violet_under(f'glow_{k}', count=int(5 + r * 3), life=(10, 14), up=1.5, duration=t + 20, delay=t)
        e.shape('circle', radius=r, thickness=0.1, pos=(0, GROUND, 0)); fx.add(e)
e = Emitter('front', G + 'ring_soft.png', 'Horizontal')
e.set(duration=90, lifetime=80, size=9.4).burst(1).col(BF_GLOW).pos(0, GROUND + 0.05, 0)
e.grow([(0, 0.06), (1, 1.0)]).fade(WHITE_KEYS, [(0, 0.9), (0.8, 0.6), (1, 0)])
fx.add(e)
e = Emitter('shadow', G + 'ring_soft.png', 'Horizontal', additive=False)
e.set(duration=90, lifetime=80, size=9.0).burst(1).col((0, 0, 0)).pos(0, GROUND + 0.04, 0)
e.grow([(0, 0.06), (1, 1.0)]).fade(WHITE_KEYS, [(0, 0.8), (0.8, 0.5), (1, 0)])
fx.add(e)
fx.add(flash('burst', BF_GLOW, 2.5, life=10))
e = smoke('smoke', hexc('050308'), 30, (2, 5), life=(30, 46), size=(0.8, 1.3), radius=1.0, alpha=0.6, rise=1.0)
e.shape('circle', radius=1.0, thickness=1.0, pos=(0, GROUND, 0)); fx.add(e)
fx.save()

fx = FX('black_flame_bolt')       # projectile, +Y = flight
e = violet_under('core_glow', rate=2, duration=20, looping=True, life=(4, 6), size=(0.35, 0.45), up=0, space='Local'); fx.add(e)
e = black_flames('core', rate=3, duration=20, looping=True, life=(4, 7), size=(0.3, 0.4), up=0, space='Local'); fx.add(e)
e = black_flames('wake', rate=5, duration=20, looping=True, life=(8, 14), size=(0.2, 0.35), up=1.0); fx.add(e)
e = Emitter('embers', G + 'spark.png')
e.set(duration=20, looping=True, lifetime=(8, 16), size=(0.025, 0.045), rate=3, speed=(0.5, 1.5)).col(BF_RIM, rgb2=BF_GLOW)
e.shape('sphere', radius=0.3).noise(0.4, 0.8).fade(WHITE_KEYS, [(0, 1), (1, 0)])
fx.add(e)
fx.save()

fx = FX('black_flame_hit')
fx.add(black_flames('burst', count=30, life=(12, 22), size=(0.4, 0.7), up=2.0, duration=24, speed=(2, 5)))
fx.add(violet_under('glow', count=16, life=(10, 16), size=(0.5, 0.8), up=1.5, duration=24, speed=(1, 3)))
fx.add(sparks('sparks', BF_RIM, 24, (4, 9), life=(10, 18), rgb2=BF_GLOW, gravity=0.4))
fx.add(smoke('smoke', hexc('050308'), 10, (1, 2.5), life=(24, 36), size=(0.5, 0.9), alpha=0.6, rise=1.5))
fx.add(shockring('ring', BF_GLOW, 2.4, life=12, y=0))
fx.save()

# =====================================================================================
# SEQUENCE-COLOURED FIRE (matches the fireball textures per PriestFlameVariants)
# =====================================================================================
VARIANTS = {
    'default': ('be2812', 'fc8c1a', 'fff8b4'), 'crimson': ('be2812', 'fc8c1a', 'fff8b4'),
    'whitish_red': ('e0a09f', 'f2c3ba', 'fdf9ed'), 'white': ('a88887', 'd6b5a9', 'faf8e8'),
    'whitish_blue': ('6a8fbe', '97b8e4', 'f5f8f6'), 'azure': ('005574', '0090c3', '88d0ff'),
    'azure_violent': ('7741ca', 'b68fd9', 'f7f5ed'), 'violent': ('550071', '9000be', 'cf73ff'),
    'dark': ('210005', '3e0010', '5d001c'),
}


def flames(name, d, m, h, dark):
    e = Emitter(name, FLAME, additive=not dark)
    e.col(m if not dark else d, rgb2=h if not dark else m).sheet(8, 8)
    if dark:
        e.fade([(0, m), (0.5, d), (1, d)], [(0, 0), (0.12, 0.95), (0.7, 0.8), (1, 0)])
    else:
        e.fade([(0, h), (0.45, m), (1, d)], [(0, 0), (0.1, 1), (0.7, 0.8), (1, 0)])
    return e


def body_flames(name, d, m, h, dark):
    """Alpha-blended flames: they keep their hue instead of stacking up to white like additive ones."""
    e = Emitter(name, FLAME, additive=False)
    e.col(m if not dark else d, rgb2=d if not dark else m).sheet(8, 8)
    lit = tuple(min(1.0, x * 1.15 + 0.05) for x in m)
    if dark:
        e.fade([(0, m), (0.5, d), (1, d)], [(0, 0), (0.12, 0.9), (0.7, 0.75), (1, 0)])
    else:
        e.fade([(0, lit), (0.35, m), (0.8, d), (1, d)], [(0, 0), (0.1, 0.85), (0.65, 0.7), (1, 0)])
    return e


for v, cols in VARIANTS.items():
    d, m, h = (hexc(x) for x in cols)
    dark = v == 'dark'
    glow_c = hexc('8a0020') if dark else m      # dark flames get a blood-red underglow
    hot = glow_c if dark else h
    # ---- raven trail (attached at the body centre)
    fx = FX(f'fire_raven_trail_{v}')
    e = Emitter('core', G + 'glow.png'); e.set(duration=20, looping=True, lifetime=4, size=0.7, rate=1, space='Local').col(glow_c)
    e.fade(WHITE_KEYS, [(0, 0.5), (1, 0.4)]); fx.add(e)
    e = flames('wake', d, m, h, dark); e.set(duration=20, looping=True, lifetime=(8, 14), size=(0.18, 0.32), rate=3)
    e.shape('sphere', radius=0.3).velocity(linear=(0, 0.6, 0), space='World').grow([(0, 1), (1, 0.4)]); fx.add(e)
    e = Emitter('embers', G + 'spark.png'); e.set(duration=20, looping=True, lifetime=(10, 20), size=(0.025, 0.045), rate=2, speed=(0.3, 1.2))
    e.col(hot, rgb2=m).shape('sphere', radius=0.4).noise(0.5, 0.7).gravity(-0.2).fade(WHITE_KEYS, [(0, 1), (1, 0)]); fx.add(e)
    e = Emitter('feathers', TEX + 'flame_tongue.png', additive=not dark)
    e.set(duration=20, looping=True, lifetime=(10, 16), size=(0.08, 0.14), rate=0.5, speed=(0.3, 0.8))
    e.col(h if not dark else d, rgb2=m).shape('sphere', radius=0.35).spin(roll=(-200, 200)).velocity(linear=(0, -0.5, 0), space='World')
    e.fade(WHITE_KEYS, [(0, 0), (0.2, 1), (1, 0)]); fx.add(e)
    fx.save()
    # ---- raven burst
    fx = FX(f'fire_raven_burst_{v}')
    fx.add(flash('flash', hot, 1.8, life=8))
    e = flames('flames', d, m, h, dark); e.set(duration=20, lifetime=(10, 18), size=(0.3, 0.55), speed=(3, 7)).burst(30)
    e.shape('sphere', radius=0.3).velocity(linear=(0, 1.5, 0), space='World', speed=curve([(0, 1), (1, 0.2)], 0, 1, 'speed')); fx.add(e)
    fx.add(sparks('sparks', hot, 30, (5, 12), life=(10, 20), rgb2=m, gravity=0.8))
    fx.add(smoke('smoke', SMOKE, 6, (0.5, 1.5), life=(20, 30), size=(0.4, 0.7), alpha=0.5, rise=1.2))
    fx.add(shockring('ring', glow_c, 2.2, life=10, y=0))
    fx.save()
    # ---- wall of fire: 15 wide along X, y -1..5 around the target, looping; faces +Z
    fx = FX(f'flame_wall_{v}')
    e = body_flames('wall', d, m, h, dark); e.set(duration=20, looping=True, lifetime=(18, 28), size=(0.7, 1.2), rate=34)
    e.shape('box', box=(15, 0.01, 0.6), pos=(0, -0.8, 0)).velocity(linear=(0, (3.5, 5.5), 0), space='World')
    e.grow([(0, 0.7), (0.5, 1.1), (1, 0.6)]); fx.add(e)
    # a thin additive core keeps a little heat at the base without washing the colour out
    e = flames('core', d, m, h, dark); e.set(duration=20, looping=True, lifetime=(9, 14), size=(0.4, 0.62), rate=17)
    if not dark: e.col(m, rgb2=h).fade([(0, h), (0.4, m), (1, d)], [(0, 0), (0.12, 0.7), (1, 0)])
    e.shape('box', box=(15, 0.01, 0.3), pos=(0, -0.9, 0)).velocity(linear=(0, (2, 3), 0), space='World'); fx.add(e)
    e = body_flames('tongues', d, m, h, dark); e.set(duration=20, looping=True, lifetime=(10, 16), size=(0.35, 0.6), rate=10)
    e.shape('box', box=(15, 0.01, 0.4), pos=(0, 2.8, 0)).velocity(linear=(0, (4, 7), 0), space='World'); fx.add(e)
    e = Emitter('heat', G + 'glow.png', 'VerticalBillboard'); e.set(duration=30, looping=True, lifetime=30, rate=0.9).col(glow_c)
    e.size((2.4, 3.2), (2.6, 3.4), 1).shape('box', box=(15, 0.01, 0.1), pos=(0, 1.5, 0)).fade(WHITE_KEYS, [(0, 0), (0.5, 0.23), (1, 0)]); fx.add(e)
    e = Emitter('embers', G + 'spark.png'); e.set(duration=20, looping=True, lifetime=(16, 30), size=(0.03, 0.06), rate=8.5, speed=(1, 3))
    e.col(hot, rgb2=m).shape('box', box=(15, 3, 0.6), pos=(0, 1, 0)).velocity(linear=(0, 2.5, 0), space='World')
    e.noise(0.5, 0.6).stretch(2, 0.05).fade(WHITE_KEYS, [(0, 1), (1, 0)]); fx.add(e)
    e = smoke('smoke', SMOKE, 0, 0, life=(30, 50), size=(1.0, 1.6), radius=1, alpha=0.45, rise=2.5)
    e.set(duration=20, looping=True, rate=3).shape('box', box=(15, 0.01, 0.6), pos=(0, 5, 0)); fx.add(e)
    e = Emitter('scorch', G + 'ground_cracks.png', 'Horizontal'); e.set(duration=40, looping=True, lifetime=40, rate=0.25).col(glow_c)
    e.size(1.6).shape('box', box=(15, 0.01, 0.6), pos=(0, -0.95, 0)).rot(0, 0, (0, 360)).fade(WHITE_KEYS, [(0, 0), (0.5, 0.4), (1, 0)]); fx.add(e)
    fx.save()
    fx = FX(f'flame_wall_end_{v}')
    e = body_flames('dying', d, m, h, dark); e.set(duration=12, lifetime=(10, 20), size=(0.5, 0.9)).burst(70)
    e.shape('box', box=(15, 4, 0.6), pos=(0, 1, 0)).velocity(linear=(0, 3, 0), space='World'); fx.add(e)
    e = smoke('smoke', SMOKE, 50, (1, 3), life=(30, 50), size=(1.0, 1.6), radius=1, alpha=0.55, rise=2.0)
    e.shape('box', box=(15, 3, 0.6), pos=(0, 1.5, 0)); fx.add(e)
    fx.save()

# =====================================================================================
# MYTHICAL CREATURE FORM - transformation, one per pathway colour (origin at the feet, authored for 1.8 tall)
# =====================================================================================
PATHWAYS = {
    'fool': '864ec7', 'error': '0018b8', 'door': '89f5f5', 'visionary': 'e3ffff', 'sun': 'ffad33', 'tyrant': '336dff',
    'white_tower': '8cadff', 'hanged_man': '8a0a0a', 'darkness': '3300b5', 'death': '334f23', 'twilight_giant': '944b16',
    'demoness': 'c014c9', 'red_priest': 'b80000', 'hermit': '832ed9', 'paragon': 'f58e40', 'wheel_of_fortune': 'bad2f5',
    'mother': '6bdb94', 'moon': 'f5384b', 'abyss': 'a3070c', 'chained': 'b18fbf', 'black_emperor': '3d2a9c', 'justiciar': 'fcd99f',
}


def lighten(c, k):
    return tuple(min(1.0, x + (1 - x) * k) for x in c)


def brighten(c):
    m = max(c) or 1
    return tuple(min(1.0, x / m) for x in c)       # full-value version so dark colours still glow


for pw, hx in PATHWAYS.items():
    base = brighten(hexc(hx)); pale = lighten(base, 0.55)
    fx = FX(f'mythical_form_{pw}')
    # a single outward burst: flash, shockwaves, a blast of light, sparks, shards, dust, then a brief afterglow
    fx.add(flash('flash', WHITE, 3.5, life=10))
    fx.add(flash('flash_tint', base, 6.5, life=20))
    e = Emitter('core', G + 'glow.png')
    e.set(duration=24, lifetime=18, size=2.4).burst(1).col(pale).pos(0, 1.1, 0)
    e.grow([(0, 0.4), (0.15, 1.3), (1, 0.6)]).fade(WHITE_KEYS, [(0, 1), (0.4, 0.6), (1, 0)])
    fx.add(e)
    fx.add(shockring('ring', base, 9, life=18, y=0.08))
    fx.add(shockring('ring2', pale, 14, life=26, y=0.1, delay=2, alpha=0.6))
    for k, (y, size, d) in enumerate([(0.6, 8, 0), (1.4, 10, 1), (2.2, 7, 2)]):
        e = Emitter(f'ring_air_{k}', G + 'ring_soft.png', 'Model', model='ring')
        e.set(duration=24, lifetime=13, size=size, delay=d).burst(1).col(pale if k != 1 else base).pos(0, y, 0)
        e.grow(ease_out(6, 1, 0.08)).fade(WHITE_KEYS, [(0, 0.75), (1, 0)])
        fx.add(e)
    e = Emitter('blast', G + 'glow.png')
    e.set(duration=24, lifetime=(10, 18), size=(0.25, 0.5), speed=(8, 16)).burst(40).col(base, rgb2=pale)
    e.shape('sphere', radius=0.5, pos=(0, 1.1, 0)).velocity(linear=(0, 0, 0), speed=curve([(0, 1), (1, 0.1)], 0, 1, 'speed'))
    e.grow([(0, 1), (1, 0.3)]).fade(WHITE_KEYS, [(0, 0.8), (1, 0)])
    fx.add(e)
    e = sparks('sparks', pale, 110, (12, 26), life=(8, 18), size=(0.05, 0.1), rgb2=base)
    e.shape('sphere', radius=0.6, pos=(0, 1.1, 0)); fx.add(e)
    e = Emitter('shards', G + 'star_4pt.png')
    e.set(duration=30, lifetime=(18, 30), size=(0.1, 0.2), speed=(5, 11)).burst(40).col(pale, rgb2=base)
    e.shape('sphere', radius=0.5, pos=(0, 1.1, 0)).spin(roll=(-400, 400)).gravity(0.6).fade(WHITE_KEYS, [(0, 1), (1, 0)])
    fx.add(e)
    e = smoke('dust', hexc('9a9084'), 44, (6, 11), life=(22, 38), size=(0.8, 1.4), radius=1.2, alpha=0.5, rise=0.3)
    e.shape('circle', radius=1.2, thickness=1.0); fx.add(e)
    e = Emitter('afterglow', G + 'glow.png')
    e.set(duration=30, lifetime=(20, 34), size=(0.06, 0.12), rate=6, delay=4).col(base, rgb2=pale)
    e.shape('sphere', radius=2.0, pos=(0, 1.2, 0)).velocity(radial=1.2, space='Local').noise(0.3, 0.5)
    e.fade(WHITE_KEYS, [(0, 0), (0.2, 1), (1, 0)])
    fx.add(e)
    fx.save()
