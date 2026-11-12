"""Water surge, blood surge, holy light summoning, light of holiness."""
from effects_base import *

WATER = hexc('3aa8ff'); WATER_LIGHT = hexc('a8e6ff'); FOAM = hexc('eef9ff'); DEEP = hexc('0b3f8a')
BLOOD = hexc('7a0008'); BLOOD_D = hexc('3a0004'); BLOOD_L = hexc('d0101e'); CRIMSON_GLOW = hexc('ff2a3a')
HOLY = hexc('fff1c4'); HOLY_GOLD = hexc('ffcf4a')

# =====================================================================================
# WATER SURGE  (origin: caster's feet; crash at tick 18, damage radius 5.5)
# =====================================================================================
CRASH = 17
fx = FX('water_surge')
# water drawn up from the ground, spiralling around the caster
e = Emitter('spiral', G + 'water_blob.png', additive=False)
e.set(duration=CRASH, lifetime=(12, 18), size=(0.14, 0.26), rate=14).col(WATER_LIGHT, rgb2=WATER)
e.shape('circle', radius=1.6, thickness=0.2, pos=(0, 0.1, 0)).velocity(linear=(0, (2.5, 4), 0), orbital=(0, 7, 0), radial=-0.4, space='Local')
e.trail(time=5, width=0.18, rgb_keys=[(0, DEEP), (1, WATER_LIGHT)], a_keys=[(0, 0), (1, 0.7)])
e.fade(WHITE_KEYS, [(0, 0), (0.15, 1), (1, 0.8)])
fx.add(e)
e = Emitter('column', TEX + 'water_curtain.png', 'VerticalBillboard', additive=False)
e.set(duration=CRASH, lifetime=(10, 14), rate=1.2).col(hexc('6fc4f5')).pos(0, 1.6, 0).size((0.6, 0.9), 1.8, 1)
e.shape('circle', radius=1.2, thickness=0.2).velocity(orbital=(0, 6, 0), space='Local')
e.fade(WHITE_KEYS, [(0, 0), (0.3, 0.5), (1, 0)])
fx.add(e)
e = Emitter('rim', G + 'ring_soft.png', 'Horizontal')
e.set(duration=CRASH, lifetime=CRASH, size=2.0).burst(1).col(WATER_LIGHT).pos(0, 0.05, 0).spin(roll=300)
e.grow([(0, 0.3), (1, 1.0)]).fade(WHITE_KEYS, [(0, 0), (0.5, 0.6), (1, 0.9)])
fx.add(e)
# the crash: a ring wave of water racing outwards
for k in range(1, 7):
    r = 0.9 * k
    d = CRASH + k
    e = Emitter(f'wave_{k}', G + 'water_blob.png', additive=False)
    e.set(duration=d + 20, lifetime=(12, 20), size=(0.15, 0.3), speed=(3, 6), delay=d).burst(int(14 + r * 9)).col(WATER_LIGHT, rgb2=WATER)
    e.shape('circle', radius=r, thickness=0.1, pos=(0, 0.2, 0)).velocity(linear=(0, 4, 0), space='World').gravity(2.0)
    e.fade(WHITE_KEYS, [(0, 1), (0.8, 0.8), (1, 0)])
    fx.add(e)
    e = smoke(f'foam_{k}', FOAM, int(4 + r * 3), (1, 2.5), life=(14, 24), size=(0.45, 0.8), radius=0.3, alpha=0.55, rise=0.4, delay=d)
    e.shape('circle', radius=r, thickness=0.1, pos=(0, 0.2, 0))
    fx.add(e)
e = Emitter('crest', G + 'ring_soft.png', 'Horizontal')
e.set(duration=CRASH + 20, lifetime=12, size=6, delay=CRASH).burst(1).col(WATER_LIGHT).pos(0, 0.1, 0)
e.grow(ease_out(6, 1, 0.1)).fade(WHITE_KEYS, [(0, 1), (1, 0)])
fx.add(e)
e = Emitter('spray', G + 'rain_drop.png')
e.set(duration=CRASH + 20, lifetime=(10, 16), size=(0.06, 0.1), speed=(8, 14), delay=CRASH).burst(60).col(FOAM)
e.shape('cone', radius=1.2, angle=70, pos=(0, 0.3, 0)).stretch(3, 0.06).gravity(1.8).fade(WHITE_KEYS, [(0, 0.9), (1, 0)])
fx.add(e)
fx.add(flash('flash', WATER_LIGHT, 2.5, life=8, delay=CRASH))
fx.save()

# =====================================================================================
# BLOOD SURGE  (origin: caster + 1 block; ground at -1; tide reaches range 25 at tick ~10)
# =====================================================================================
RANGE = 25.0
GND = -0.95
fx = FX('blood_surge')
e = Emitter('geyser', G + 'water_blob.png', additive=False)
e.set(duration=14, lifetime=(16, 28), size=(0.2, 0.45), speed=(14, 24), rate=26).col(BLOOD, rgb2=BLOOD_L)
e.shape('cone', radius=0.8, angle=12, pos=(0, GND, 0)).gravity(2.4).stretch(1.4, 0.04)
e.fade([(0, BLOOD_L), (1, BLOOD_D)], [(0, 1), (0.85, 0.9), (1, 0)])
fx.add(e)
e = Emitter('column_glow', G + 'holy_beam_godray.png', 'VerticalBillboard')
e.set(duration=20, lifetime=16).burst(1).col(CRIMSON_GLOW).pos(0, 6, 0).size(2.0, 7, 1)
e.grow([(0, 0.2), (0.15, 1), (1, 0)], [(0, 1), (1, 1)]).fade(WHITE_KEYS, [(0, 0), (0.15, 0.6), (1, 0)])
fx.add(e)
fx.add(flash('flash', CRIMSON_GLOW, 4, life=10))
e = Emitter('stain', G + 'glow.png', 'Horizontal', additive=False)
e.set(duration=80, lifetime=70, size=RANGE).burst(1).col(BLOOD_D).pos(0, GND + 0.05, 0)
e.grow([(0, 0.05), (0.15, 1.0), (1, 1.0)]).fade(WHITE_KEYS, [(0, 0), (0.12, 0.65), (0.7, 0.5), (1, 0)])
fx.add(e)
e = Emitter('tide_front', G + 'ring_soft.png', 'Horizontal')
e.set(duration=30, lifetime=12, size=RANGE).burst(1).col(CRIMSON_GLOW).pos(0, GND + 0.1, 0)
e.grow([(0, 0.04), (0.85, 1.0), (1, 1.05)]).fade(WHITE_KEYS, [(0, 1), (0.8, 0.8), (1, 0)])
fx.add(e)
for k in range(1, 11):
    r = k * RANGE / 10
    e = Emitter(f'tide_{k}', G + 'water_blob.png', additive=False)
    e.set(duration=k + 24, lifetime=(12, 22), size=(0.2, 0.4), speed=(4, 8), delay=k).burst(int(10 + r * 4)).col(BLOOD, rgb2=BLOOD_L)
    e.shape('circle', radius=r, thickness=0.06, pos=(0, GND + 0.2, 0)).velocity(linear=(0, 5, 0), space='World').gravity(2.2)
    e.fade([(0, BLOOD_L), (1, BLOOD_D)], [(0, 1), (0.85, 0.85), (1, 0)])
    fx.add(e)
    if k % 2 == 0:
        e = smoke(f'mist_{k}', hexc('4a0008'), int(6 + r), (0.5, 1.5), life=(26, 40), size=(1.0, 1.6), radius=0.5, alpha=0.45, rise=0.6, delay=k)
        e.shape('circle', radius=r, thickness=0.1, pos=(0, GND + 0.3, 0))
        fx.add(e)
e = Emitter('rain', G + 'rain_drop.png', additive=False)
e.set(duration=40, lifetime=(10, 16), size=(0.07, 0.12), rate=30, delay=10).col(BLOOD, rgb2=BLOOD_L)
e.shape('circle', radius=RANGE * 0.8, thickness=1.0, pos=(0, 14, 0)).velocity(linear=(0, -22, 0), space='World').stretch(3, 0.05)
e.fade(WHITE_KEYS, [(0, 0), (0.15, 0.9), (1, 0.6)])
fx.add(e)
fx.save()


# =====================================================================================
# HOLY LIGHT SUMMONING / LIGHT OF HOLINESS
# origin is 20 blocks ABOVE the target (the light column places light blocks lower down,
# which would cancel a ground-anchored photon effect); the ground is at y = -20
# =====================================================================================
SKY_H = 20.0
G0 = -SKY_H
LAND = 7          # the damage column reaches the ground after ~7 ticks


def holy_column(name, radius, big):
    fx = FX(name)
    # the sky opens
    e = Emitter('sky_sigil', G + 'holy_sigil_outer.png', 'Horizontal')
    e.set(duration=60, lifetime=40, size=radius * 1.3 + 1.5).burst(1).col(HOLY_GOLD).pos(0, 0, 0).spin(roll=80)
    e.grow([(0, 0.1), (0.15, 1), (1, 1.05)]).fade(WHITE_KEYS, [(0, 0), (0.12, 1), (0.7, 0.8), (1, 0)])
    fx.add(e)
    e = Emitter('sky_glow', G + 'glow.png')
    e.set(duration=60, lifetime=36, size=radius * 2 + 3).burst(1).col(HOLY).pos(0, 0.5, 0)
    e.fade(WHITE_KEYS, [(0, 0), (0.15, 0.9), (1, 0)])
    fx.add(e)
    if big:
        e = Emitter('sky_rays', TEX + 'sun_rays.png')
        e.set(duration=60, lifetime=40, size=radius * 2.6).burst(1).col(HOLY_GOLD).pos(0, 1, 0).spin(roll=20)
        e.grow([(0, 0.2), (0.2, 1), (1, 1.1)]).fade(WHITE_KEYS, [(0, 0), (0.15, 0.85), (1, 0)])
        fx.add(e)
    # falling rings of light leading the column
    for k in range(4 if big else 3):
        e = Emitter(f'ring_fall_{k}', G + 'ring_soft.png', 'Horizontal')
        e.set(duration=30, lifetime=LAND, size=radius * (1.0 - 0.15 * k), delay=k).burst(1).col(HOLY).pos(0, -1, 0)
        e.velocity(linear=(0, -(SKY_H - 1) * 20 / LAND, 0), space='World').fade(WHITE_KEYS, [(0, 0.2), (0.5, 0.9), (1, 1)])
        fx.add(e)
    # the column itself
    n_beams = 10 if big else 1
    if big:
        e = Emitter('beams', G + 'holy_beam_godray.png', 'VerticalBillboard')
        e.set(duration=40, lifetime=(26, 36), delay=LAND - 2).burst(n_beams).col(HOLY, rgb2=WHITE)
        e.size((1.2, 2.0), SKY_H / 2, 1).shape('circle', radius=radius * 0.75, thickness=1.0, pos=(0, -SKY_H / 2, 0))
        e.grow([(0, 0.2), (0.12, 1), (1, 0.2)], [(0, 1), (1, 1)]).fade(WHITE_KEYS, [(0, 0), (0.1, 0.7), (1, 0)])
        fx.add(e)
    e = Emitter('pillar', G + 'holy_beam_godray.png', 'VerticalBillboard')
    e.set(duration=40, lifetime=34 if big else 26, delay=LAND - 3).burst(1).col(HOLY).pos(0, -SKY_H / 2, 0).size(radius * 0.9, SKY_H / 2, 1)
    e.grow([(0, 0.1), (0.12, 1), (0.6, 0.85), (1, 0)], [(0, 1), (1, 1)]).fade(WHITE_KEYS, [(0, 0), (0.1, 1), (0.6, 0.7), (1, 0)])
    fx.add(e)
    e = Emitter('core', G + 'holy_beam_godray.png', 'VerticalBillboard')
    e.set(duration=40, lifetime=22, delay=LAND - 2).burst(1).col(WHITE).pos(0, -SKY_H / 2, 0).size(radius * 0.35, SKY_H / 2, 1)
    e.grow([(0, 0.2), (0.15, 1), (1, 0)], [(0, 1), (1, 1)]).fade(WHITE_KEYS, [(0, 0), (0.1, 1), (1, 0)])
    fx.add(e)
    e = Emitter('light_rain', G + 'spark.png')
    e.set(duration=LAND + 14, lifetime=(6, 10), size=(0.05, 0.1), rate=8 if big else 4).col(HOLY_GOLD, rgb2=WHITE)
    e.shape('circle', radius=radius, thickness=1.0, pos=(0, -1, 0)).velocity(linear=(0, -40, 0), space='World').stretch(6, 0.08)
    e.fade(WHITE_KEYS, [(0, 0), (0.2, 1), (1, 0)])
    fx.add(e)
    # impact on the ground
    e = Emitter('ground_sigil', G + 'holy_sigil_outer.png', 'Horizontal')
    e.set(duration=70, lifetime=50 if big else 36, size=radius * 1.25 + 1, delay=LAND - 1).burst(1).col(HOLY_GOLD).pos(0, G0 + 0.06, 0).spin(roll=-50)
    e.grow([(0, 0.3), (0.12, 1.05), (1, 1.0)]).fade(WHITE_KEYS, [(0, 0), (0.08, 1), (0.7, 0.7), (1, 0)])
    fx.add(e)
    e = flash('impact_flash', WHITE, radius * 1.4 + 2, life=10, delay=LAND); e.pos(0, G0 + 1, 0); fx.add(e)
    e = shockring('impact_ring', HOLY_GOLD, radius * 2 + 3, life=16, y=G0 + 0.1, delay=LAND); fx.add(e)
    if big:
        e = shockring('impact_ring2', HOLY, radius * 3.5, life=26, y=G0 + 0.12, delay=LAND + 3, alpha=0.6); fx.add(e)
        e = Emitter('impact_dome', G + 'ring_soft.png', 'Model', model='ring')
        e.set(duration=60, lifetime=16, size=radius * 3, delay=LAND).burst(1).col(HOLY).pos(0, G0 + 2, 0)
        e.grow(ease_out(6, 1, 0.1)).fade(WHITE_KEYS, [(0, 0.8), (1, 0)])
        fx.add(e)
    e = sparks('impact_sparks', HOLY, 90 if big else 36, (8, 18) if big else (5, 11), life=(10, 20), size=(0.05, 0.1), rgb2=HOLY_GOLD, delay=LAND)
    e.shape('circle', radius=radius * 0.6 + 0.3, thickness=1.0, pos=(0, G0 + 0.3, 0)); fx.add(e)
    e = Emitter('feathers', G + 'star_4pt.png')
    e.set(duration=60, lifetime=(30, 46), size=(0.08, 0.16), rate=6 if big else 2, delay=LAND).col(WHITE, rgb2=HOLY)
    e.shape('circle', radius=radius + 1, thickness=1.0, pos=(0, G0 + 4, 0)).velocity(linear=(0, -0.6, 0), space='World')
    e.noise(0.4, 0.4).spin(roll=(-150, 150)).fade(WHITE_KEYS, [(0, 0), (0.15, 1), (1, 0)])
    fx.add(e)
    e = Emitter('motes', G + 'glow.png')
    e.set(duration=60, lifetime=(26, 44), size=(0.05, 0.1), rate=10 if big else 4, delay=LAND).col(HOLY_GOLD, rgb2=HOLY)
    e.shape('circle', radius=radius, thickness=1.0, pos=(0, G0 + 0.2, 0)).velocity(linear=(0, (1.5, 3.5), 0), space='World')
    e.noise(0.3, 0.5).fade(WHITE_KEYS, [(0, 0), (0.2, 1), (1, 0)])
    fx.add(e)
    fx.save()


holy_column('holy_light_summon', 2.5, False)
holy_column('light_of_holiness', 8.0, True)
