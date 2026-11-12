"""Water surge, blood surge, holy light summoning, light of holiness."""
import math
from effects_base import *

WATER = hexc('3aa8ff'); WATER_LIGHT = hexc('a8e6ff'); FOAM = hexc('eef9ff'); DEEP = hexc('0b3f8a')
BLOOD = hexc('7a0008'); BLOOD_D = hexc('3a0004'); BLOOD_L = hexc('d0101e'); CRIMSON_GLOW = hexc('ff2a3a')
HOLY = hexc('fff1c4'); HOLY_GOLD = hexc('ffcf4a')

# =====================================================================================
# WATER SURGE  (origin: caster's feet; damage radius 5.5 at tick 18)
# Water pours out of the caster in continuous ribbons, floods the ground and surges at the end.
# Built from translucent water textures (ribbon trails, droplet streaks, caustic surface, crown splashes).
# =====================================================================================
SURGE = 17
RIBBON = TEX + 'water_ribbon.png'; STREAK = TEX + 'water_streak.png'
SURFACE = TEX + 'water_surface.png'; SPLASH = TEX + 'water_splash_sheet.png'
WATER_KEYS = [(0, hexc('5fb4f0')), (1, hexc('dff4ff'))]
fx = FX('water_surge')


def pour(name, y, speed, rate, width, angle, delay=0, duration=SURGE + 2, life=(10, 16)):
    """Invisible carriers whose trails draw continuous ribbons of water arcing out and down."""
    e = Emitter(name, STREAK, additive=False)
    e.set(duration=duration, lifetime=life, size=(0.04, 0.06), rate=rate, speed=speed, delay=delay).col(WHITE)
    e.shape('cone', radius=0.3, angle=angle, pos=(0, y, 0)).gravity(2.4)
    e.trail(time=9, width=width, tex=RIBBON, rgb_keys=WATER_KEYS, a_keys=[(0, 0), (0.3, 0.75), (1, 0.95)], inherit=False, additive=False)
    e.fade(WHITE_KEYS, [(0, 0.9), (0.85, 0.9), (1, 0)])
    return e


fx.add(pour('pour_chest', 1.25, (5, 7.5), 9, 0.42, 75))
fx.add(pour('pour_low', 0.8, (3.5, 6), 7, 0.36, 82))
fx.add(pour('pour_high', 1.6, (6, 8.5), 5, 0.3, 60))
# fine droplets flung off the streams
e = Emitter('droplets', STREAK, additive=False)
e.set(duration=SURGE + 2, lifetime=(8, 14), size=(0.05, 0.09), rate=24, speed=(5, 9)).col(hexc('cfeeff'))
e.shape('cone', radius=0.35, angle=80, pos=(0, 1.2, 0)).gravity(2.6).stretch(3.0, 0.06)
e.fade(WHITE_KEYS, [(0, 0.9), (1, 0.4)])
fx.add(e)
# water sheeting down the body
e = Emitter('sheeting', STREAK, 'VerticalBillboard', additive=False)
e.set(duration=SURGE, lifetime=(6, 10), rate=6).col(hexc('bfe6ff')).size((0.12, 0.2), (0.5, 0.8), 1)
e.shape('cylinder', radius=0.42, thickness=0.1, rotation=(90, 0, 0), pos=(0, 1.0, 0)).velocity(linear=(0, -3.5, 0), space='World')
e.fade(WHITE_KEYS, [(0, 0), (0.2, 0.7), (1, 0.3)])
fx.add(e)
# the flood: two shimmering caustic layers spreading over the ground
for j, (spin, alpha, scale) in enumerate([(14, 0.85, 1.0), (-22, 0.45, 0.82)]):
    e = Emitter(f'flood_{j}', SURFACE, 'Horizontal', additive=False)
    e.set(duration=70, lifetime=60, size=6.0 * scale, delay=1 + j).burst(1).col(WHITE).pos(0, 0.04 + j * 0.01, 0).spin(roll=spin)
    e.grow([(0, 0.06), (0.3, 1.0), (1, 1.04)]).fade(WHITE_KEYS, [(0, 0), (0.06, alpha), (0.7, alpha * 0.8), (1, 0)])
    fx.add(e)
e = Emitter('glints', G + 'star_4pt.png')
e.set(duration=60, lifetime=(6, 12), size=(0.05, 0.1), rate=4, delay=4).col(WHITE)
e.shape('circle', radius=5, thickness=1.0, pos=(0, 0.12, 0)).fade(WHITE_KEYS, [(0, 0), (0.5, 0.9), (1, 0)])
fx.add(e)
e = Emitter('ripples', G + 'ring_soft.png', 'Horizontal')
e.set(duration=SURGE + 14, lifetime=(16, 22), size=(1.0, 5.0), rate=0.7).col(hexc('dff4ff')).pos(0, 0.08, 0)
e.shape('circle', radius=2.5, thickness=1.0)
e.grow([(0, 0.15), (1, 1.0)]).fade(WHITE_KEYS, [(0, 0.5), (1, 0)])
fx.add(e)
# where the streams land: crown splashes and foam riding the flood's edge
e = Emitter('splashes', SPLASH, 'VerticalBillboard', additive=False)
e.set(duration=SURGE + 4, lifetime=(10, 14), rate=3, delay=4).col(WHITE).size((0.45, 0.8), (0.45, 0.8), 1).sheet(4, 1)
e.shape('circle', radius=3.0, thickness=0.7, pos=(0, 0.35, 0)).fade(WHITE_KEYS, [(0, 0.9), (0.8, 0.8), (1, 0)])
fx.add(e)
for k in range(1, 7):
    r = 0.9 * k
    d = int(k * 2.6)
    e = smoke(f'edge_{k}', FOAM, int(4 + r * 2.5), (0.3, 1.0), life=(14, 24), size=(0.3, 0.55), radius=0.3, alpha=0.6, rise=0.1, delay=d)
    e.shape('circle', radius=r, thickness=0.06, pos=(0, 0.1, 0))
    fx.add(e)
# the final surge: a burst of water ribbons, spray and splashes around the whole flood
fx.add(pour('surge', 1.0, (8, 12), 0, 0.5, 85, delay=SURGE, duration=SURGE + 2, life=(12, 18)))
fx.objs[-1].burst(40)
e = Emitter('surge_spray', STREAK, additive=False)
e.set(duration=SURGE + 20, lifetime=(10, 16), size=(0.06, 0.1), speed=(9, 14), delay=SURGE).burst(70).col(hexc('dff4ff'))
e.shape('cone', radius=0.5, angle=85, pos=(0, 0.6, 0)).gravity(2.4).stretch(3.5, 0.06).fade(WHITE_KEYS, [(0, 0.95), (1, 0)])
fx.add(e)
e = Emitter('surge_splashes', SPLASH, 'VerticalBillboard', additive=False)
e.set(duration=SURGE + 20, lifetime=(12, 16), delay=SURGE + 3).burst(18).col(WHITE).size((0.8, 1.2), (0.8, 1.2), 1).sheet(4, 1)
e.shape('circle', radius=5.2, thickness=0.1, pos=(0, 0.5, 0)).fade(WHITE_KEYS, [(0, 0.95), (1, 0)])
fx.add(e)
e = Emitter('surge_wave', G + 'ring_soft.png', 'Horizontal')
e.set(duration=SURGE + 20, lifetime=12, size=6.5, delay=SURGE).burst(1).col(hexc('dff4ff')).pos(0, 0.12, 0)
e.grow(ease_out(6, 1, 0.1)).fade(WHITE_KEYS, [(0, 0.8), (1, 0)])
fx.add(e)
fx.save()

# =====================================================================================
# BLOOD SURGE  (origin: caster + 1 block; ground at -1; tide reaches range 25 at tick ~10, damage at 12)
# A towering geyser, two tidal walls of blood racing out, blood pillars bursting across the field,
# the sky darkening red and blood raining back down.
# =====================================================================================
RANGE = 25.0
GND = -0.95
fx = FX('blood_surge')
# --- the geyser: two pulses, far higher than before
for k, (d, spd, n) in enumerate([(0, (22, 34), 40), (6, (16, 26), 30)]):
    e = Emitter(f'geyser_{k}', G + 'water_blob.png', additive=False)
    e.set(duration=d + 10, lifetime=(20, 34), size=(0.3, 0.6), speed=spd, rate=n, delay=d).col(BLOOD, rgb2=BLOOD_L)
    e.shape('cone', radius=1.2, angle=10, pos=(0, GND, 0)).gravity(2.2).stretch(1.6, 0.04)
    e.trail(time=5, width=0.4, rgb_keys=[(0, BLOOD_D), (1, BLOOD_L)], a_keys=[(0, 0), (1, 0.8)])
    e.fade([(0, BLOOD_L), (1, BLOOD_D)], [(0, 1), (0.85, 0.9), (1, 0)])
    fx.add(e)
e = Emitter('crown', G + 'water_blob.png', additive=False)            # crown splash where it falls back
e.set(duration=40, lifetime=(14, 22), size=(0.25, 0.45), speed=(8, 13), delay=14).burst(80).col(BLOOD, rgb2=BLOOD_L)
e.shape('circle', radius=2.5, thickness=0.2, pos=(0, GND + 0.2, 0)).velocity(linear=(0, 6, 0), space='World').gravity(2.4)
e.fade(WHITE_KEYS, [(0, 1), (0.85, 0.85), (1, 0)])
fx.add(e)
e = Emitter('column_glow', G + 'holy_beam_godray.png', 'VerticalBillboard')
e.set(duration=30, lifetime=26).burst(1).col(CRIMSON_GLOW).pos(0, 10, 0).size(3.2, 11, 1)
e.grow([(0, 0.2), (0.12, 1), (1, 0)], [(0, 1), (1, 1)]).fade(WHITE_KEYS, [(0, 0), (0.12, 0.75), (1, 0)])
fx.add(e)
fx.add(flash('flash', CRIMSON_GLOW, 8, life=12))
fx.add(flash('flash_dark', BLOOD_L, 18, life=24))
# --- the sky darkens red over the whole area
e = Emitter('sky', G + 'glow.png', additive=False)
e.set(duration=80, lifetime=70, size=RANGE * 1.4).burst(1).col(hexc('3a0006')).pos(0, 12, 0)
e.fade(WHITE_KEYS, [(0, 0), (0.15, 0.45), (0.7, 0.35), (1, 0)])
fx.add(e)
e = Emitter('dome', G + 'ring_soft.png', 'Model', model='ring')
e.set(duration=40, lifetime=16, size=RANGE * 2.2, delay=1).burst(1).col(CRIMSON_GLOW).pos(0, 2, 0)
e.grow(ease_out(6, 1, 0.05)).fade(WHITE_KEYS, [(0, 0.8), (1, 0)])
fx.add(e)
# --- the ground: a spreading pool and cracks
e = Emitter('stain', G + 'glow.png', 'Horizontal', additive=False)
e.set(duration=100, lifetime=90, size=RANGE * 1.05).burst(1).col(BLOOD_D).pos(0, GND + 0.05, 0)
e.grow([(0, 0.05), (0.12, 1.0), (1, 1.0)]).fade(WHITE_KEYS, [(0, 0), (0.1, 0.75), (0.75, 0.6), (1, 0)])
fx.add(e)
e = Emitter('cracks', G + 'ground_cracks.png', 'Horizontal')
e.set(duration=100, lifetime=80, size=RANGE * 0.7).burst(1).col(CRIMSON_GLOW).pos(0, GND + 0.07, 0).rot(0, 0, (0, 360))
e.grow([(0, 0.1), (0.12, 1.0), (1, 1.0)]).fade(WHITE_KEYS, [(0, 0), (0.1, 0.8), (0.7, 0.5), (1, 0)])
fx.add(e)
# --- two tidal walls of blood racing out (the first one matches the damage)
for wave, (lag, height, alpha) in enumerate([(0, 3.2, 0.85), (5, 2.0, 0.6)]):
    for k in range(1, 11):
        r = k * RANGE / 10
        d = k + lag
        e = Emitter(f'wall_{wave}_{k}', TEX + 'water_curtain.png', 'VerticalBillboard', additive=False)
        e.set(duration=d + 20, lifetime=(8, 12), delay=d).burst(int(8 + r * 2.2)).col(hexc('9a0010'), rgb2=BLOOD)
        e.size((0.8, 1.3), height, 1).shape('circle', radius=r, thickness=0.05, pos=(0, GND + height, 0))
        e.grow([(0, 0.3), (0.3, 1.0), (1, 0.7)], [(0, 0.2), (0.3, 1.0), (1, 0.4)])
        e.fade(WHITE_KEYS, [(0, 0), (0.2, alpha), (1, 0)])
        fx.add(e)
        e = Emitter(f'spray_{wave}_{k}', G + 'water_blob.png', additive=False)
        e.set(duration=d + 24, lifetime=(12, 22), size=(0.22, 0.42), speed=(5, 10), delay=d).burst(int(10 + r * 4 * alpha)).col(BLOOD, rgb2=BLOOD_L)
        e.shape('circle', radius=r, thickness=0.06, pos=(0, GND + 0.2, 0)).velocity(linear=(0, 7 * alpha, 0), space='World').gravity(2.4)
        e.fade([(0, BLOOD_L), (1, BLOOD_D)], [(0, 1), (0.85, 0.85), (1, 0)])
        fx.add(e)
    e = Emitter(f'front_{wave}', G + 'ring_soft.png', 'Horizontal')
    e.set(duration=30 + lag, lifetime=12, size=RANGE, delay=lag).burst(1).col(CRIMSON_GLOW).pos(0, GND + 0.12, 0)
    e.grow([(0, 0.04), (0.85, 1.0), (1, 1.05)]).fade(WHITE_KEYS, [(0, alpha), (0.8, alpha * 0.8), (1, 0)])
    fx.add(e)
for k in (2, 5, 8):
    r = k * RANGE / 10
    e = smoke(f'mist_{k}', hexc('4a0008'), int(10 + r), (0.5, 1.5), life=(30, 46), size=(1.4, 2.2), radius=0.5, alpha=0.5, rise=0.8, delay=k)
    e.shape('circle', radius=r, thickness=0.1, pos=(0, GND + 0.4, 0))
    fx.add(e)
# --- blood pillars bursting up across the field after the tide passes
for i in range(9):
    a = math.tau * i / 9 + 0.3
    r = RANGE * (0.35 + 0.5 * ((i * 0.618) % 1))
    d = int(r / RANGE * 10) + 3
    e = Emitter(f'pillar_{i}', G + 'water_blob.png', additive=False)
    e.set(duration=d + 30, lifetime=(14, 24), size=(0.25, 0.45), speed=(12, 20), delay=d).burst(36).col(BLOOD, rgb2=BLOOD_L)
    e.shape('cone', radius=0.5, angle=8, pos=(math.cos(a) * r, GND, math.sin(a) * r)).gravity(2.4).stretch(1.5, 0.04)
    e.fade([(0, BLOOD_L), (1, BLOOD_D)], [(0, 1), (0.85, 0.9), (1, 0)])
    fx.add(e)
# --- blood raining back down
e = Emitter('rain', G + 'rain_drop.png', additive=False)
e.set(duration=60, lifetime=(10, 16), size=(0.09, 0.15), rate=55, delay=12).col(BLOOD, rgb2=BLOOD_L)
e.shape('circle', radius=RANGE * 0.9, thickness=1.0, pos=(0, 16, 0)).velocity(linear=(0, -24, 0), space='World').stretch(3.5, 0.05)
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
