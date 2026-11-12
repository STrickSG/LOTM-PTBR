"""Builds Photon .fx files from python by cloning a template emitter and setting fields.

Units: time in ticks; velocities (startSpeed via shape, velocityOverLifetime) in blocks/second
(startSpeed: shape velocity = 0.05 * dir * startSpeed per tick, i.e. startSpeed is blocks/second too).
Particle size is a half-extent.
"""
import math, uuid, os, copy
import nb
from nb import Tag, COMPOUND, LIST, FLOAT, INT, STRING, BYTE, INT_ARRAY

ROOT = 'D:/Jakob/Programming/NeoForge/LotMCraft/src/main/resources/assets/'
FXDIR = ROOT + 'lotmcraft/fx/'
G = 'ldlib2:resources/global/'
TEX = 'lotmcraft:textures/fx/'

_base_root = nb.load(FXDIR + 'light_authority_prison.fx')[1]
_BASE = _base_root['fxData']['fxObjects'][21]           # billboard "motes"
_MODEL = _base_root['fxData']['fxObjects'][20]          # model "pulse" (sun_halo ring)
_cv = nb.load(FXDIR + 'chaos_vortex.fx')[1]['fxData']['fxObjects'][0]['data']['config']
_TRAILS = _cv['trails']
_VEL = _cv['velocityOverLifetime']
_COL = _cv['colorOverLifetime']
_NOISE = nb.load(FXDIR + 'sefirah_player.fx')[1]['fxData']['fxObjects'][0]['data']['config']['noise']
_ice = nb.load(FXDIR + 'ice_age.fx')[1]['fxData']['fxObjects']
_SIZE = _ice[2]['data']['config']['sizeOverLifetime']
_ROT = _ice[0]['data']['config']['rotationOverLifetime']
_UV = nb.load(FXDIR + 'flame_wall.fx')[1]['fxData']['fxObjects'][0]['data']['config']['uvAnimation']
_PHYS = nb.load(FXDIR + 'torrential_downpour.fx')[1]['fxData']['fxObjects'][1]['data']['config']['physics']

MESH = {
    'ring': 'file(assets/photon_fx/mesh/7d3cc404207f387d.mesh.nbt)',      # sun_halo, unit diameter, flat XZ
    'shell': 'file(assets/photon_fx/mesh/16e4f850bedb167.mesh.nbt)',      # sealing_shell, unit radius
    'beam': 'file(assets/photon_fx/mesh/f1d93b07c4e25a68.mesh.nbt)',      # drought_beam
    'sphere': 'file(assets/photon_fx/mesh/e5b21c7a9d3f6041.mesh.nbt)',
}


def f(v): return Tag(FLOAT, float(v))
def i(v): return Tag(INT, int(v))
def s(v): return Tag(STRING, v)
def b(v): return Tag(BYTE, 1 if v else 0)
def comp(**kw): return Tag(COMPOUND, dict(kw))
def flist(vals): return Tag(LIST, (FLOAT, [f(x) for x in vals]))


def const(v):
    return comp(data=comp(number=f(v)), type=s('constant'))


def rnd(a, c):
    return comp(data=comp(a=f(a), b=f(c)), type=s('random_constant'))


def _segs(pts, lo, hi):
    """Piecewise-linear bezier segments from [(x, value)] keys; y normalised to [lo, hi]."""
    span = (hi - lo) or 1.0
    norm = [(x, (v - lo) / span) for x, v in pts]
    out = []
    for (x0, y0), (x1, y1) in zip(norm, norm[1:]):
        out.append(flist([x0, y0, x0 + (x1 - x0) / 3, y0 + (y1 - y0) / 3,
                          x0 + 2 * (x1 - x0) / 3, y0 + 2 * (y1 - y0) / 3, x1, y1]))
    return Tag(LIST, (LIST, out))


def curve(pts, lo=None, hi=None, axis='value'):
    vals = [v for _, v in pts]
    lo = min(vals + [0]) if lo is None else lo
    hi = max(vals + [1e-3]) if hi is None else hi
    if hi == lo: hi = lo + 1
    return comp(data=comp(lockControlPoint=b(0), curves=_segs(pts, lo, hi), yAxis=s(axis),
                          min=f(-2147483648.0), xAxis=s('lifetime'), max=f(2147483648.0),
                          lower=f(lo), upper=f(hi)), type=s('curve'))


def rcurve(pts0, pts1, axis='value'):
    vals = [v for _, v in pts0 + pts1]
    lo, hi = min(vals + [0]), max(vals + [1e-3])
    return comp(data=comp(curves0=_segs(pts0, lo, hi), curves1=_segs(pts1, lo, hi), lockControlPoint=b(0),
                          yAxis=s(axis), min=f(-2147483648.0), xAxis=s('lifetime'), max=f(2147483648.0),
                          lower=f(lo), upper=f(hi)), type=s('random_curve'))


def argb(r, g, bb, a=1.0):
    v = (int(a * 255) << 24) | (int(r * 255) << 16) | (int(g * 255) << 8) | int(bb * 255)
    return v - (1 << 32) if v >= 1 << 31 else v


def hexc(h, a=1.0):
    h = h.lstrip('#')
    return tuple(int(h[k:k + 2], 16) / 255 for k in (0, 2, 4))


def color(rgb, a=1.0):
    return comp(data=comp(number=i(argb(*rgb, a))), type=s('color'))


def rcolor(c1, c2):
    return comp(data=comp(a=i(argb(*c1)), b=i(argb(*c2))), type=s('random_color'))


def gradient(rgb_keys, a_keys):
    rgb = []
    for t, c in rgb_keys: rgb += [t, *c]
    a = []
    for t, v in a_keys: a += [t, v]
    return comp(data=comp(gradientColor=comp(a=flist(a), rgb=flist(rgb))), type=s('gradient'))


def vec3c(x, y, z): return Tag(LIST, (COMPOUND, [const(x), const(y), const(z)]))


class Emitter:
    def __init__(self, name, tex=G + 'glow.png', mode='Billboard', additive=True, model=None):
        src = _MODEL if mode == 'Model' else _BASE
        self.o = nb.clone(src)
        d = self.o['data']
        d['name'] = s(name)
        d['transform']['id'] = s(str(uuid.uuid4()))
        d['transform']['_childrenId'] = Tag(LIST, (STRING, []))
        self.c = d['config']
        c = self.c
        for k in ('trails', 'colorOverLifetime', 'velocityOverLifetime', 'noise', 'sizeOverLifetime',
                  'rotationOverLifetime', 'uvAnimation', 'physics', 'subEmitters', 'externalForces',
                  'inheritVelocity', 'colorBySpeed', 'sizeBySpeed', 'rotationBySpeed', 'forceOverLifetime',
                  'lifetimeByEmitterSpeed'):
            if k in c.v: c[k]['_enable'] = b(0)
        c['simulationSpace'] = s('World')
        r = c['renderer']
        r['renderMode'] = s(mode)
        r['layer'] = s('Translucent')
        mat = r['materials']['payload'][0]
        mat['material']['data']['texture'] = s(tex)
        mat['depthMask'] = b(0)
        mat['cull'] = b(0 if mode in ('Model', 'Horizontal', 'VerticalBillboard') else 1)
        self.additive(additive)
        if model: r['model']['source']['data']['resourcePath'] = s(MESH.get(model, model))
        self.burst_list = []
        self.set(duration=40, looping=False, lifetime=20, speed=0, size=0.3, rate=0, delay=0)
        self.c['startColor'] = color((1, 1, 1))
        self.shape('dot')
        self.rot(0, 0, 0)
        self.c['maxParticles'] = i(3000)

    # ---- basic ---------------------------------------------------------
    def additive(self, on=True):
        bm = self.c['renderer']['materials']['payload'][0]['blendMode']
        bm['dstColorFactor'] = s('ONE' if on else 'ONE_MINUS_SRC_ALPHA')
        return self

    def order(self, n):
        self.c['renderer']['orderInLayer'] = i(n); return self

    def depth(self, on=True):
        self.c['renderer']['materials']['payload'][0]['depthMask'] = b(on); return self

    def set(self, duration=None, looping=None, lifetime=None, speed=None, size=None, rate=None, delay=None,
            prewarm=None, space=None):
        c = self.c
        if duration is not None: c['duration'] = i(duration)
        if looping is not None: c['looping'] = b(looping)
        if prewarm is not None: c['prewarm'] = b(prewarm)
        if space is not None: c['simulationSpace'] = s(space)
        if delay is not None: c['startDelay'] = const(delay)
        if lifetime is not None: c['startLifetime'] = rnd(*lifetime) if isinstance(lifetime, tuple) else const(lifetime)
        if speed is not None: c['startSpeed'] = rnd(*speed) if isinstance(speed, tuple) else (speed if isinstance(speed, Tag) else const(speed))
        if size is not None: self.size(size)
        if rate is not None:
            c['emission']['emissionRate'] = rate if isinstance(rate, Tag) else const(rate)
        return self

    def size(self, x, y=None, z=None):
        def one(v): return rnd(*v) if isinstance(v, tuple) else (v if isinstance(v, Tag) else const(v))
        if y is None:
            # uniform random needs the same random for all axes: use only x and copy (photon picks per axis);
            y = z = x
        z = x if z is None else z
        self.c['startSize'] = Tag(LIST, (COMPOUND, [one(x), one(y), one(z)]))
        return self

    def rot(self, x, y, z):
        def one(v): return rnd(*v) if isinstance(v, tuple) else const(v)
        self.c['startRotation'] = Tag(LIST, (COMPOUND, [one(x), one(y), one(z)]))
        return self

    def col(self, rgb, a=1.0, rgb2=None):
        self.c['startColor'] = rcolor(rgb, rgb2) if rgb2 else color(rgb, a)
        return self

    def burst(self, count, time=0, cycles=1, interval=1, prob=1.0):
        cnt = rnd(*count) if isinstance(count, tuple) else const(count)
        self.burst_list.append(comp(probability=f(prob), count=cnt, cycles=i(cycles), interval=i(interval), time=i(time)))
        self.c['emission']['bursts']['payload'] = Tag(LIST, (COMPOUND, self.burst_list))
        return self

    def distance_rate(self, r):
        self.c['emission']['distanceRate'] = const(r); return self

    # ---- placement -----------------------------------------------------
    def pos(self, x, y, z):
        self.o['data']['transform']['localPosition'] = flist([x, y, z]); return self

    def quat(self, q):
        self.o['data']['transform']['localRotation'] = flist(q); return self

    def euler(self, rx=0, ry=0, rz=0):
        """Degrees, applied X then Y then Z (intrinsic)."""
        def q_axis(ax, deg):
            h = math.radians(deg) / 2
            v = [0, 0, 0]; v[ax] = math.sin(h)
            return v + [math.cos(h)]
        def mul(a, c):
            ax, ay, az, aw = a; bx, by, bz, bw = c
            return [aw * bx + ax * bw + ay * bz - az * by, aw * by - ax * bz + ay * bw + az * bx,
                    aw * bz + ax * by - ay * bx + az * bw, aw * bw - ax * bx - ay * by - az * bz]
        q = mul(mul(q_axis(1, ry), q_axis(0, rx)), q_axis(2, rz))
        return self.quat(q)

    def shape(self, kind, radius=1.0, thickness=1.0, angle=0.0, arc=360.0, box=None, emit_from='Volume',
              pos=(0, 0, 0), rotation=(0, 0, 0), scale=(1, 1, 1), arc_mode='Random', arc_speed=1.0):
        sh = self.c['shape']
        if kind == 'dot':
            data = comp()
        elif kind == 'box':
            data = comp(emitFrom=s(emit_from))
        else:
            data = comp(radiusThickness=f(thickness), arc=f(arc), radius=f(radius),
                        shapeArc=comp(arcMode=s(arc_mode), arcSpread=f(0), arcSpeed=const(arc_speed)))
            if kind == 'cone': data['angle'] = f(angle)
        sh['shape'] = comp(data=data, type=s(kind))
        sh['position'] = vec3c(*pos)
        sh['rotation'] = vec3c(*rotation)
        sh['scale'] = vec3c(*(box if (kind == 'box' and box) else scale))
        return self

    # ---- modules -------------------------------------------------------
    def velocity(self, linear=(0, 0, 0), radial=0, orbital=(0, 0, 0), speed=1.0, space='Local', offset=(0, 0, 0)):
        v = nb.clone(_VEL)
        def one(x): return x if isinstance(x, Tag) else (rnd(*x) if isinstance(x, tuple) else const(x))
        v['linear'] = Tag(LIST, (COMPOUND, [one(x) for x in linear]))
        v['orbital'] = Tag(LIST, (COMPOUND, [one(x) for x in orbital]))
        v['offset'] = Tag(LIST, (COMPOUND, [one(x) for x in offset]))
        v['radial'] = one(radial)
        v['speedModifier'] = one(speed)
        v['space'] = s(space)
        v['_enable'] = b(1)
        self.c['velocityOverLifetime'] = v
        return self

    def fade(self, rgb_keys, a_keys):
        cl = nb.clone(_COL)
        cl['color'] = gradient(rgb_keys, a_keys)
        cl['_enable'] = b(1)
        self.c['colorOverLifetime'] = cl
        return self

    def fade_simple(self, a_in=0.1, a_out=0.6, peak=1.0):
        return self.fade([(0, (1, 1, 1)), (1, (1, 1, 1))], [(0, 0), (a_in, peak), (a_out, peak), (1, 0)])

    def grow(self, pts, pts_y=None):
        sz = nb.clone(_SIZE)
        cx = curve(pts, 0, max(v for _, v in pts) or 1, 'size')
        cy = curve(pts_y, 0, max(v for _, v in pts_y) or 1, 'size') if pts_y else cx
        sz['size'] = Tag(LIST, (COMPOUND, [cx, cy, nb.clone(cx)]))
        sz['_enable'] = b(1)
        self.c['sizeOverLifetime'] = sz
        return self

    def spin(self, roll=0.0, pitch=0.0, yaw=0.0):
        """Rotation speed (photon angular units, ~degrees/second) constant over life."""
        r = nb.clone(_ROT)
        def one(v): return rnd(*v) if isinstance(v, tuple) else const(v)
        r['roll'] = one(roll); r['pitch'] = one(pitch); r['yaw'] = one(yaw)
        r['_enable'] = b(1)
        self.c['rotationOverLifetime'] = r
        return self

    def noise(self, strength=1.0, freq=0.2):
        n = nb.clone(_NOISE)
        n['position'] = Tag(LIST, (COMPOUND, [const(strength)] * 3))
        n['frequency'] = f(freq)
        n['size'] = const(0); n['rotation'] = const(0)
        n['_enable'] = b(1)
        self.c['noise'] = n
        return self

    def sheet(self, cols, rows, frames=None, cycles=1.0, random_start=False):
        u = nb.clone(_UV)
        total = frames or cols * rows
        u['tiles'] = Tag(INT_ARRAY, [cols, rows])
        u['frameOverTime'] = curve([(0, 0), (1, total * cycles)], 0, total * cycles, 'frame over time')
        u['startFrame'] = rnd(0, total) if random_start else const(0)
        u['cycle'] = f(cycles if cycles else 1)
        u['_enable'] = b(1)
        self.c['uvAnimation'] = u
        return self

    def frame(self, cols, rows, fixed=None, random=True):
        """Static random frame from an atlas."""
        u = nb.clone(_UV)
        n = cols * rows
        u['tiles'] = Tag(INT_ARRAY, [cols, rows])
        u['frameOverTime'] = const(0)
        u['startFrame'] = rnd(0, n - 0.01) if fixed is None else const(fixed)
        u['_enable'] = b(1)
        self.c['uvAnimation'] = u
        return self

    def gravity(self, g, collide=False):
        p = nb.clone(_PHYS)
        p['gravity'] = const(g)
        p['hasCollision'] = b(collide)
        p['removedWhenCollided'] = b(0)
        p['bounceChance'] = const(0.5); p['bounceRate'] = const(0.3)
        p['friction'] = const(1)
        p['_enable'] = b(1)
        self.c['physics'] = p
        return self

    def trail(self, time=8, width=1.0, tex=G + 'circle.png', rgb_keys=None, a_keys=None, inherit=True, additive=True):
        t = nb.clone(_TRAILS)
        cfg = t['config']
        cfg['time'] = i(time)
        cfg['widthOverTrail'] = curve([(0, width), (1, 0)], 0, width, 'width')
        cfg['colorOverTrail'] = gradient(rgb_keys or [(0, (1, 1, 1)), (1, (1, 1, 1))], a_keys or [(0, 0), (1, 1)])
        mat = nb.clone(_BASE['data']['config']['renderer']['materials'])
        mat['payload'][0]['material']['data']['texture'] = s(tex)
        mat['payload'][0]['blendMode']['dstColorFactor'] = s('ONE' if additive else 'ONE_MINUS_SRC_ALPHA')
        mat['payload'][0]['cull'] = b(0)
        cfg['renderer']['materials'] = mat
        t['inheritParticleColor'] = b(inherit)
        t['_enable'] = b(1)
        self.c['trails'] = t
        return self

    def stretch(self, length=2.0, vel=0.0):
        r = self.c['renderer']
        r['renderMode'] = s('StretchedBillboard')
        r['lengthScale'] = f(length); r['velocityScale'] = f(vel)
        return self

    def tag(self):
        return self.o


class FX:
    def __init__(self, name):
        self.name = name
        self.objs = []

    def add(self, *ems):
        for e in ems: self.objs.append(e)
        return ems[0] if len(ems) == 1 else ems

    def save(self):
        root = nb.clone(_base_root)
        root['fxData']['fxObjects'] = Tag(LIST, (COMPOUND, [e.tag() for e in self.objs]))
        nb.save(FXDIR + self.name + '.fx', '', root)
        print('wrote', self.name, len(self.objs), 'emitters')


# ---------- shared presets ----------------------------------------------------
def ease_out(n=6, a=1.0, b_=0.0):
    return [(k / n, b_ + (a - b_) * (1 - (1 - k / n) ** 3)) for k in range(n + 1)]


def pop(peak=1.0, end=0.0, at=0.2):
    return [(0, 0), (at, peak), (1, end)]


def shockring(name, rgb, radius, life=12, tex=G + 'ring_soft.png', y=0.05, delay=0, alpha=1.0, thick=None):
    """Flat expanding ring (Horizontal billboard)."""
    e = Emitter(name, tex, 'Horizontal')
    e.set(duration=life + 2, lifetime=life, size=radius, delay=delay).burst(1).col(rgb)
    e.grow(ease_out(6, 1.0, 0.05))
    e.fade([(0, (1, 1, 1)), (1, (1, 1, 1))], [(0, alpha), (0.5, alpha * 0.7), (1, 0)])
    e.pos(0, y, 0)
    return e


def flash(name, rgb, size, life=6, delay=0, tex=G + 'glow.png'):
    e = Emitter(name, tex)
    e.set(duration=life + 2, lifetime=life, size=size, delay=delay).burst(1).col(rgb)
    e.grow([(0, 0.4), (0.25, 1.0), (1, 1.2)])
    e.fade([(0, (1, 1, 1)), (1, (1, 1, 1))], [(0, 1), (0.3, 0.9), (1, 0)])
    return e


def sparks(name, rgb, count, speed, life=(6, 12), size=(0.04, 0.09), shape='sphere', radius=0.2, length=3.0,
           delay=0, gravity=None, rgb2=None):
    e = Emitter(name, G + 'spark.png')
    e.set(duration=max(life) + 4, lifetime=life, speed=speed, size=size, delay=delay).burst(count)
    e.col(rgb, rgb2=rgb2) if rgb2 else e.col(rgb)
    e.shape(shape, radius=radius, thickness=1.0)
    e.stretch(length, 0.06)
    e.fade([(0, (1, 1, 1)), (1, (1, 1, 1))], [(0, 1), (0.6, 0.8), (1, 0)])
    if gravity: e.gravity(gravity)
    return e


def smoke(name, rgb, count, speed, life=(20, 35), size=(0.4, 0.8), radius=0.5, delay=0, alpha=0.6, rise=0.6,
          additive=False):
    e = Emitter(name, G + 'smoke_spritesheet_4x4.png', additive=additive)
    e.set(duration=max(life) + 4, lifetime=life, speed=speed, size=size, delay=delay).burst(count).col(rgb)
    e.shape('sphere', radius=radius, thickness=1.0)
    e.sheet(4, 4)
    e.rot(0, 0, (0, 360))
    e.spin(roll=(-40, 40))
    e.grow([(0, 0.5), (1, 1.6)])
    e.fade([(0, (1, 1, 1)), (1, (1, 1, 1))], [(0, 0), (0.15, alpha), (1, 0)])
    e.velocity(linear=(0, rise, 0), speed=curve([(0, 1), (1, 0.2)], 0, 1, 'speed'), space='World')
    return e
