"""Black hole (Door seq 1): attached to the BlackHoleEntity, origin at its centre, authored for radius 10."""
from effects_base import *

MESH['quad'] = 'file(assets/photon_fx/mesh/f1a7d15c0aa00001.mesh.nbt)'   # unit quad, XZ plane

HORIZON = 5.5            # event horizon radius (same as the old sphere)
DISK = 36.0              # accretion disk diameter
TILT = 14                # disk tilt in degrees
HOT = hexc('fff1cc'); ORANGE = hexc('ff8a2a'); EMBER = hexc('c2300c')
STARLIGHT = hexc('b9d4ff'); VIOLET = hexc('6a4cff')


def steady(e, life, alpha):
    """Two staggered looping copies whose triangular fades sum to a constant."""
    return [(0, 0), (0.5, alpha), (1, 0)]


fx = FX('black_hole')
# --- event horizon: opaque black sphere that hides everything behind it
for k in range(2):
    e = Emitter(f'horizon_{k}', TEX + 'black.png', 'Model', additive=False, model='shell')
    e.set(duration=40, looping=True, lifetime=40, size=HORIZON, delay=20 * k, space='Local').burst(1).col((0, 0, 0))
    e.depth(True).order(-5)
    fx.add(e)
# --- lensing: darkened halo, photon ring hugging the horizon, soft outer glow
for k in range(2):
    e = Emitter(f'shadow_{k}', G + 'glow.png', additive=False)
    e.set(duration=40, looping=True, lifetime=40, size=HORIZON * 2.4, delay=20 * k, space='Local').burst(1).col((0, 0, 0))
    e.fade(WHITE_KEYS, steady(e, 40, 0.75)).order(-6)
    fx.add(e)
    e = Emitter(f'photon_ring_{k}', G + 'ring_soft.png')
    e.set(duration=30, looping=True, lifetime=30, size=HORIZON * 1.12, delay=15 * k, space='Local').burst(1).col(HOT)
    e.fade(WHITE_KEYS, steady(e, 30, 0.95)).spin(roll=25)
    fx.add(e)
    e = Emitter(f'lens_{k}', G + 'ring_soft.png')
    e.set(duration=30, looping=True, lifetime=30, size=HORIZON * 1.45, delay=15 * k, space='Local').burst(1).col(ORANGE)
    e.fade(WHITE_KEYS, steady(e, 30, 0.35)).spin(roll=-15)
    fx.add(e)
    e = Emitter(f'corona_{k}', G + 'glow.png')
    e.set(duration=40, looping=True, lifetime=40, size=HORIZON * 2.2, delay=20 * k, space='Local').burst(1).col(ORANGE)
    e.fade(WHITE_KEYS, steady(e, 40, 0.3))
    fx.add(e)
# --- accretion disk: two textured disks spinning at different speeds, tilted
for k, (spin, alpha, scale) in enumerate([(70, 0.95, 1.0), (-40, 0.45, 0.78)]):
    for j in range(2):
        e = Emitter(f'disk_{k}_{j}', TEX + 'accretion_disk.png', 'Model', model='quad')
        e.set(duration=40, looping=True, lifetime=40, size=DISK * scale, delay=20 * j, space='Local').burst(1).col(WHITE)
        e.euler(rx=TILT).spin(yaw=spin).rot(0, (0, 360), 0)
        e.fade(WHITE_KEYS, steady(e, 40, alpha))
        fx.add(e)
# --- matter on the disk: bright streaks orbiting fast near the horizon, slower further out, spiralling in
for k, (r, sp, n) in enumerate([(7.0, 7.0, 6), (10.5, 4.5, 6), (14.5, 3.0, 5), (17.5, 2.0, 4)]):
    e = Emitter(f'orbit_{k}', G + 'spark.png')
    e.set(duration=20, looping=True, lifetime=(16, 26), size=(0.12, 0.22), rate=n, space='Local')
    e.col(HOT if k < 2 else ORANGE, rgb2=ORANGE if k < 2 else EMBER)
    e.shape('circle', radius=r, thickness=0.15).euler(rx=TILT)
    e.velocity(orbital=(0, sp, 0), radial=-1.2, space='Local').stretch(6, 0.1)
    e.trail(time=8, width=0.35, rgb_keys=[(0, EMBER), (1, HOT)], a_keys=[(0, 0), (1, 0.8)])
    e.fade(WHITE_KEYS, [(0, 0), (0.2, 1), (0.8, 0.8), (1, 0)])
    fx.add(e)
e = smoke('disk_dust', hexc('6a2a10'), 0, 0, life=(30, 50), size=(1.2, 2.2), radius=12, alpha=0.4, rise=0, additive=True)
e.set(duration=20, looping=True, rate=4, space='Local').shape('circle', radius=13, thickness=0.6).euler(rx=TILT)
e.velocity(orbital=(0, 2.4, 0), radial=-0.8, space='Local')
fx.add(e)
# --- starlight and debris falling in from every direction
e = Emitter('infall', G + 'spark.png')
e.set(duration=20, looping=True, lifetime=(30, 44), size=(0.06, 0.12), rate=10, space='Local').col(STARLIGHT, rgb2=VIOLET)
e.shape('sphere', radius=40, thickness=0.05).velocity(radial=-36, space='Local', speed=curve([(0, 0.4), (1, 1.4)], 0, 1.4, 'speed'))
e.stretch(8, 0.08).fade(WHITE_KEYS, [(0, 0), (0.3, 0.9), (0.9, 0.9), (1, 0)])
fx.add(e)
e = Emitter('star_dust', G + 'star_4pt.png')
e.set(duration=20, looping=True, lifetime=(24, 36), size=(0.08, 0.16), rate=4, space='Local').col(WHITE, rgb2=STARLIGHT)
e.shape('sphere', radius=26, thickness=0.1).velocity(radial=-20, orbital=(0, 1.2, 0), space='Local').spin(roll=(-200, 200))
e.fade(WHITE_KEYS, [(0, 0), (0.2, 1), (1, 0.4)])
fx.add(e)
# --- relativistic jets out of the poles
for side in (1, -1):
    e = Emitter(f'jet_beam_{side}', G + 'holy_beam_godray.png', 'VerticalBillboard')
    e.set(duration=12, looping=True, lifetime=12, rate=0.25, space='Local').col(STARLIGHT).pos(0, side * (HORIZON + 11), 0)
    e.size(1.4, 11, 1).fade(WHITE_KEYS, [(0, 0), (0.5, 0.5), (1, 0)])
    fx.add(e)
    e = Emitter(f'jet_{side}', G + 'glow.png')
    e.set(duration=20, looping=True, lifetime=(10, 16), size=(0.2, 0.4), rate=10, speed=(30, 44), space='Local').col(STARLIGHT, rgb2=VIOLET)
    e.shape('cone', radius=0.6, angle=4, pos=(0, side * HORIZON * 0.9, 0), rotation=(0 if side > 0 else 180, 0, 0))
    e.trail(time=5, width=0.5, rgb_keys=[(0, VIOLET), (1, WHITE)], a_keys=[(0, 0), (1, 0.8)])
    e.fade(WHITE_KEYS, [(0, 0), (0.1, 1), (1, 0)])
    fx.add(e)
fx.save()

fx = FX('black_hole_form')
e = Emitter('rush', G + 'spark.png')
e.set(duration=20, lifetime=(14, 20), size=(0.08, 0.14)).burst(260).col(STARLIGHT, rgb2=WHITE)
e.shape('sphere', radius=30, thickness=0.05).velocity(radial=-90, space='Local').stretch(10, 0.08)
e.fade(WHITE_KEYS, [(0, 0), (0.2, 1), (1, 1)])
fx.add(e)
fx.add(flash('flash', WHITE, 9, life=8, delay=14))
fx.add(flash('flash_tint', ORANGE, 16, life=18, delay=14))
e = Emitter('shock', G + 'ring_soft.png')
e.set(duration=40, lifetime=18, size=34, delay=15).burst(1).col(HOT).grow(ease_out(6, 1, 0.1)).fade(WHITE_KEYS, [(0, 0.9), (1, 0)])
fx.add(e)
e = Emitter('shock_disk', G + 'ring_soft.png', 'Model', model='ring')
e.set(duration=40, lifetime=22, size=60, delay=15).burst(1).col(ORANGE).euler(rx=TILT)
e.grow(ease_out(6, 1, 0.05)).fade(WHITE_KEYS, [(0, 0.8), (1, 0)])
fx.add(e)
fx.save()

fx = FX('black_hole_collapse')
e = Emitter('implode', G + 'glow.png')
e.set(duration=14, lifetime=12, size=HORIZON * 3).burst(1).col(HOT).grow([(0, 1), (0.8, 0.05), (1, 0)])
e.fade(WHITE_KEYS, [(0, 0.6), (0.8, 1), (1, 0)])
fx.add(e)
fx.add(flash('flash', WHITE, 12, life=10, delay=11))
fx.add(flash('flash_tint', STARLIGHT, 20, life=24, delay=11))
e = sparks('scatter', HOT, 220, (25, 50), life=(14, 26), size=(0.1, 0.2), rgb2=ORANGE, delay=11)
e.shape('sphere', radius=1.0); fx.add(e)
e = Emitter('ring', G + 'ring_soft.png', 'Model', model='ring')
e.set(duration=40, lifetime=24, size=80, delay=12).burst(1).col(STARLIGHT).euler(rx=TILT)
e.grow(ease_out(6, 1, 0.05)).fade(WHITE_KEYS, [(0, 0.9), (1, 0)])
fx.add(e)
fx.save()
