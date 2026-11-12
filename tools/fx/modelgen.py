"""Tiny code-model builder: parts of boxes -> Java LayerDefinition code + painted texture/emissive maps.

Coordinates are Blockbench/Java model pixels (16 = 1 block), model space Y points DOWN (render flips).
"""
import math, random
from PIL import Image, ImageDraw, ImageFilter


class Box:
    def __init__(self, x, y, z, w, h, d, mat, glow=None, inflate=0.0):
        self.x, self.y, self.z, self.w, self.h, self.d = x, y, z, w, h, d
        # UV footprint (whole pixels); geometry keeps the fractional size
        self.uw, self.uh, self.ud = (max(1, int(math.ceil(v - 1e-6))) for v in (w, h, d))
        self.mat, self.glow, self.inflate = mat, glow, inflate
        self.u = self.v = 0


class Part:
    def __init__(self, name, pivot=(0, 0, 0), rot=(0, 0, 0), field=False):
        self.name, self.pivot, self.rot, self.field = name, pivot, rot, field
        self.boxes, self.children = [], []

    def box(self, *a, **k):
        self.boxes.append(Box(*a, **k)); return self

    def child(self, name, pivot=(0, 0, 0), rot=(0, 0, 0), field=False):
        p = Part(name, pivot, rot, field); self.children.append(p); return p

    def walk(self):
        yield self
        for c in self.children: yield from c.walk()


def pack(root, tex_w):
    boxes = [b for p in root.walk() for b in p.boxes]
    boxes.sort(key=lambda b: -(b.ud + b.uh))
    x = y = shelf = 0
    for b in boxes:
        nw, nh = 2 * b.ud + 2 * b.uw, b.ud + b.uh
        if x + nw > tex_w:
            x, y, shelf = 0, y + shelf, 0
        b.u, b.v = x, y
        x += nw; shelf = max(shelf, nh)
    h = y + shelf
    th = 1
    while th < h: th *= 2
    return max(th, 64)


def faces(b):
    u, v, w, h, d = b.u, b.v, b.uw, b.uh, b.ud
    return {
        'down': (u + d, v, w, d), 'up': (u + d + w, v, w, d),
        'west': (u, v + d, d, h), 'north': (u + d, v + d, w, h),
        'east': (u + d + w, v + d, d, h), 'south': (u + 2 * d + w, v + d, w, h),
    }


def f(v):
    s = f'{v:.4f}'.rstrip('0').rstrip('.')
    if s in ('-0', ''): s = '0'
    return s + 'F'


def java_parts(root):
    lines = []
    def emit(p, parent_var):
        var = p.name
        cubes = 'CubeListBuilder.create()'
        for b in p.boxes:
            infl = f', new CubeDeformation({f(b.inflate)})' if b.inflate else ''
            cubes += f'.texOffs({b.u}, {b.v}).addBox({f(b.x)}, {f(b.y)}, {f(b.z)}, {f(b.w)}, {f(b.h)}, {f(b.d)}{infl})'
        px, py, pz = p.pivot; rx, ry, rz = p.rot
        pose = (f'PartPose.offsetAndRotation({f(px)}, {f(py)}, {f(pz)}, {f(rx)}, {f(ry)}, {f(rz)})'
                if any(abs(r) > 1e-6 for r in p.rot) else f'PartPose.offset({f(px)}, {f(py)}, {f(pz)})')
        lines.append(f'\t\tPartDefinition {var} = {parent_var}.addOrReplaceChild("{p.name}", {cubes}, {pose});')
        for c in p.children: emit(c, var)
    for c in root.children: emit(c, 'partdefinition')
    return '\n'.join(lines)


def java_fields(root):
    """Field declarations + constructor lookups for parts flagged field=True (path through parents)."""
    decl, init = [], []
    def rec(p, path):
        for c in p.children:
            cp = path + [c.name]
            if c.field:
                decl.append(f'\tpublic final ModelPart {c.name};')
                expr = 'root' + ''.join(f'.getChild("{n}")' for n in cp)
                init.append(f'\t\tthis.{c.name} = {expr};')
            rec(c, cp)
    rec(root, [])
    return '\n'.join(decl), '\n'.join(init)


# ---------------------------------------------------------------- painting
def noise_img(w, h, seed, scale=1.0):
    rnd = random.Random(seed)
    img = Image.new('L', (w, h))
    px = img.load()
    for yy in range(h):
        for xx in range(w):
            px[xx, yy] = rnd.randint(0, 255)
    return img


def paint(root, tex_w, tex_h, materials, seed=1):
    """materials: name -> fn(face_name, w, h, rnd) -> RGBA Image (w x h); glow fns similar (None allowed)."""
    albedo = Image.new('RGBA', (tex_w, tex_h), (0, 0, 0, 0))
    emissive = Image.new('RGBA', (tex_w, tex_h), (0, 0, 0, 0))
    rnd = random.Random(seed)
    for p in root.walk():
        for b in p.boxes:
            for fname, (u, v, w, h) in faces(b).items():
                if w <= 0 or h <= 0: continue
                img = materials[b.mat](fname, w, h, rnd)
                albedo.paste(img, (u, v))
                if b.glow:
                    g = materials[b.glow](fname, w, h, rnd)
                    emissive.paste(g, (u, v))
    return albedo, emissive


def shade_edges(img, dark=0.65, light=1.15):
    """Bevel: lighten top/left edge, darken bottom/right edge."""
    w, h = img.size
    px = img.load()
    for yy in range(h):
        for xx in range(w):
            r, g, bb, a = px[xx, yy]
            k = 1.0
            if xx == 0 or yy == 0: k = light
            if xx == w - 1 or yy == h - 1: k = dark
            px[xx, yy] = (min(255, int(r * k)), min(255, int(g * k)), min(255, int(bb * k)), a)
    return img


def base_fill(w, h, rnd, c, var=14):
    img = Image.new('RGBA', (w, h))
    px = img.load()
    for yy in range(h):
        for xx in range(w):
            n = rnd.randint(-var, var)
            px[xx, yy] = (max(0, min(255, c[0] + n)), max(0, min(255, c[1] + n)), max(0, min(255, c[2] + n)), 255)
    return img
