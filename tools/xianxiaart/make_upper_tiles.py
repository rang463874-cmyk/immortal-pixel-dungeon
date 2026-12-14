"""0.25.0: the owner's upper realm tile pictures (tools/xianxiaart/tile_art/src/<name>.png, 1024x1024 Gemini pixel art)
-> 16x16 tiles pasted over a copy of the city sheet -> environment/tiles_upper.png (Assets.Environment.TILES_UPPER).

Each 64x64 block of a picture becomes one pixel: thin features (the gold seams, cracks, blades) are kept by taking the
block's 'accent' colour when enough of the block differs from the picture's base colour, else the block's base mean,
mixed with a plain box average (ACCENT).
The Gemini sparkle in the bottom-right corner is painted out first. Missing pictures keep the city tile."""
import os
import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
SRC = os.path.join(HERE, 'tile_art', 'src')
ASSETS = os.path.join(HERE, '..', '..', 'core', 'src', 'main', 'assets', 'environment')
CITY = os.path.join(ASSETS, 'tiles_city.png')
OUT = os.path.join(ASSETS, 'tiles_upper.png')
WATER_OUT = os.path.join(ASSETS, 'water_upper.png')

ACCENT_DIST = 60
ACCENT_SHARE = 0.22
# how much of the sharp accent pick each tile keeps (the rest is a soft box average): the gold seams stay visible
# without turning the floor into a heavy gold grid; the ember cracks need the sharp pick
ACCENT = {'embers': 0.85}
# 0.25.1: the shelf pictures draw a small rack in the middle of a wall: zoomed in (box of the 1024 picture) so the rack
# fills the tile like the vanilla bookshelf
CROP = {'bookshelf': (232, 300, 792, 860), 'bookshelf_2': (232, 300, 792, 860)}


def unsparkle(a):
    # the sparkle sits around (905, 905) of a 1024 picture
    h, w, _ = a.shape
    x0, y0, x1, y1 = int(w * 0.84), int(h * 0.84), int(w * 0.93), int(h * 0.93)
    box = a[y0:y1, x0:x1].astype(float)
    med = np.median(box.reshape(-1, 3), axis=0)
    bright = box.sum(axis=2) > med.sum() + 30
    box[bright] = med
    a[y0:y1, x0:x1] = box.astype(np.uint8)
    return a


def shrink(path, n=16, accent=0.5, crop=None, rows=None):
    """accent share 1 = only the accent pick (sharp, strong seams), 0 = a plain box average (soft);
    rows: the output height when it isn't square (the crop box keeps square output pixels)"""
    a = np.array(Image.open(path).convert('RGB'))
    a = unsparkle(a)
    nh = rows or n
    if crop:
        a = np.array(Image.fromarray(a).crop(crop).resize((1024, 1024 * nh // n), Image.NEAREST))
    soft = np.array(Image.fromarray(a).resize((n, nh), Image.BOX)).astype(float)
    h, w, _ = a.shape
    base = np.median(a.reshape(-1, 3), axis=0)
    out = np.zeros((nh, n, 3), np.uint8)
    for y in range(nh):
        for x in range(n):
            blk = a[y * h // nh:(y + 1) * h // nh, x * w // n:(x + 1) * w // n].reshape(-1, 3).astype(float)
            # ignore the outer quarter so neighbouring features don't bleed in
            d = np.sqrt(((blk - base) ** 2).sum(axis=1))
            acc = d > ACCENT_DIST
            if acc.mean() >= ACCENT_SHARE:
                out[y, x] = blk[acc].mean(axis=0)
            else:
                out[y, x] = blk[~acc].mean(axis=0) if (~acc).any() else blk.mean(axis=0)
    out = out.astype(float) * accent + soft * (1 - accent)
    return Image.fromarray(out.clip(0, 255).astype(np.uint8)).convert('RGBA')


def withered(t):
    """trampled grass: the blades greyed and darkened, like the vanilla furrowed grass"""
    a = np.array(t).astype(float)
    rgb = a[..., :3]
    green = (rgb[..., 1] > rgb[..., 0] + 15) & (rgb[..., 1] > rgb[..., 2])
    grey = rgb.mean(axis=2, keepdims=True)
    mixed = rgb * 0.35 + grey * 0.65
    mixed = mixed * 0.85 + np.array([12, 10, 4])
    rgb[green] = mixed[green]
    a[..., :3] = rgb
    return Image.fromarray(a.clip(0, 255).astype(np.uint8))


def overhang(t, rows=4):
    """the blades that stick up into the tile above: the top rows of green pixels at the bottom of an empty tile"""
    a = np.array(t)
    o = np.zeros_like(a)
    top = a[:rows]
    green = (top[..., 1].astype(int) > top[..., 0].astype(int) + 15) & (top[..., 1] > top[..., 2])
    part = top.copy()
    part[..., 3] = np.where(green, 255, 0)
    o[16 - rows:] = part
    return Image.fromarray(o)


FACE_SHADE = 0.88
# 0.25.2: the door pictures' frame (x 170..850 of 1024) fills the tile; DOOR_TOP rows above the door tile go into the
# cell above it
DOOR_TOP = 3
STAIRS_CONTRAST = 1.8
# 0.25.3: the chasm edge picture without its first brick row, so the floor lip is ~4 px like the vanilla ones
CHASM_EDGE_BOX = (128, 256, 896, 1024)
# 0.27: how dark the sea of clouds is (x of its colour, plus a night blue), and the edge tile's floor lip rows kept bright
CHASM_DARK = 0.16
CHASM_NIGHT = (4, 6, 16)
CHASM_LIP = 4


def dark(t, keep=0):
    a = np.array(t.convert('RGBA')).astype(float)
    for y in range(keep, a.shape[0]):
        k = CHASM_DARK
        if keep and y == keep:
            k = 0.40
        elif keep and y == keep + 1:
            k = 0.25
        a[y, :, :3] = a[y, :, :3] * k + np.array(CHASM_NIGHT)
    return Image.fromarray(a.clip(0, 255).astype(np.uint8))


def fade(t):
    a = np.array(t.convert('RGBA')).astype(float)
    n = a.shape[0]
    for y in range(n):
        k = max(CHASM_DARK, 1 - 1.1 * y / (n - 1))
        a[y, :, :3] = a[y, :, :3] * k + np.array(CHASM_NIGHT) * (1 - k)
    return Image.fromarray(a.clip(0, 255).astype(np.uint8))
# 0.25.4 (owner): tall statues may stand well above their tile (up to a whole tile into the cell above)
STATUE_H, STATUE_SP_H, STELE_H = 28, 23, 25
DOOR_BOX = (170, 1020 - 680 * (16 + DOOR_TOP) // 16, 850, 1020)
GOLD = np.array([241, 211, 120])
JADE_DARK = np.array([196, 216, 206])
JADE_LIGHT = np.array([238, 246, 240])


def rim(tile):
    """0.25.1: a city wall-top tile (black mass with stone rims) recoloured like the owner's wall_top picture: the rim
    pixels touching the black become a gold line, the rest white jade (the city stone's shading kept as jade shading)"""
    a = np.array(tile).astype(int)
    rgb, al = a[..., :3], a[..., 3]
    lum = rgb.mean(axis=2)
    black = (al > 0) & (lum < 30)
    solid = (al > 0) & ~black
    out = a.copy()
    lo, hi = (lum[solid].min(), lum[solid].max()) if solid.any() else (0, 1)
    for y in range(16):
        for x in range(16):
            if not solid[y, x]:
                continue
            near = black[max(0, y - 1):y + 2, max(0, x - 1):x + 2].any()
            if near:
                out[y, x, :3] = GOLD
            else:
                f = (lum[y, x] - lo) / max(1, hi - lo)
                out[y, x, :3] = JADE_DARK + (JADE_LIGHT - JADE_DARK) * f
    return Image.fromarray(out.clip(0, 255).astype(np.uint8))


LACQUER_DARK = np.array([110, 26, 28])
LACQUER_LIGHT = np.array([214, 72, 62])


def recolour(tile, floor=None):
    """0.25.2: a city door-side tile in the palace's colours: stone -> white jade (gold where it meets the black wall
    mass), the dark wooden door -> red lacquer, black and the crystal's teal kept; with floor, the city's blue-grey
    floor pixels are replaced by that floor tile"""
    a = np.array(tile).astype(int)
    fl = np.array(floor).astype(int) if floor is not None else None
    rgb, al = a[..., :3], a[..., 3]
    lum = rgb.mean(axis=2)
    black = (al > 0) & (lum < 25)
    out = a.copy()
    for y in range(16):
        for x in range(16):
            if al[y, x] == 0 or black[y, x]:
                continue
            r, g, b = rgb[y, x]
            if g > r + 30 and b > r + 30 and lum[y, x] > 60:
                continue                                                  # crystal
            if fl is not None and b > r + 6 and lum[y, x] < 110:
                out[y, x] = fl[y, x]                                      # city floor
                continue
            if lum[y, x] < 85:
                f = min(1, max(0, (lum[y, x] - 25) / 60))
                out[y, x, :3] = LACQUER_DARK + (LACQUER_LIGHT - LACQUER_DARK) * f
            elif black[max(0, y - 1):y + 2, max(0, x - 1):x + 2].any():
                out[y, x, :3] = GOLD
            else:
                f = min(1, max(0, (lum[y, x] - 85) / 120))
                out[y, x, :3] = JADE_DARK + (JADE_LIGHT - JADE_DARK) * f
    return Image.fromarray(out.clip(0, 255).astype(np.uint8))


def contrast(t, k):
    """the stairs are white on white: their gold step edges and shadows stretched away from the mean"""
    a = np.array(t).astype(float)
    m = a[..., :3].reshape(-1, 3).mean(axis=0)
    a[..., :3] = m + (a[..., :3] - m) * k
    return Image.fromarray(a.clip(0, 255).astype(np.uint8))


def door(name, top=DOOR_TOP):
    """a doorway picture: the frame's width fills the tile; the top rows rise into the cell above (the door overhang)"""
    t = shrink(os.path.join(SRC, name + '.png'), accent=0.5, crop=DOOR_BOX, rows=16 + top)
    body = t.crop((0, top, 16, 16 + top))
    over = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    over.paste(t.crop((0, 0, 16, top)), (0, 16 - top))
    return body, over


def cutout(name, w, h):
    """0.25.3: a green-screen object picture: green (and the sparkle on it) cut, cropped to the object, shrunk to fit w x h
    (premultiplied box average, alpha threshold), returned as a w-wide RGBA image of its own height"""
    a = np.array(Image.open(os.path.join(SRC, name + '.png')).convert('RGB')).astype(int)
    green = (a[..., 1] - np.maximum(a[..., 0], a[..., 2])) > 60
    ys, xs = np.nonzero(~green)
    y0, y1, x0, x1 = ys.min(), ys.max() + 1, xs.min(), xs.max() + 1
    a, m = a[y0:y1, x0:x1], (~green[y0:y1, x0:x1]).astype(float)
    sc = min(w / (x1 - x0), h / (y1 - y0))
    ow, oh = max(1, round((x1 - x0) * sc)), max(1, round((y1 - y0) * sc))
    pre = Image.fromarray((a * m[..., None]).clip(0, 255).astype(np.uint8)).resize((ow, oh), Image.BOX)
    al = np.array(Image.fromarray((m * 255).astype(np.uint8)).resize((ow, oh), Image.BOX)).astype(float)
    rgb = np.array(pre).astype(float) / np.maximum(al[..., None] / 255, 1e-3)
    out = np.zeros((oh, ow, 4), np.uint8)
    out[..., :3] = rgb.clip(0, 255)
    out[..., 3] = np.where(al > 110, 255, 0)
    return Image.fromarray(out)


def standing(obj, ground, total=None):
    """an object standing on its cell: the bottom 16 rows over `ground` (or transparent) in the cell, the rest (its top)
    at the bottom of a transparent overhang tile for the cell above"""
    oh = obj.height
    canvas = Image.new('RGBA', (16, max(16, oh)), (0, 0, 0, 0))
    canvas.alpha_composite(obj, ((16 - obj.width) // 2, canvas.height - oh - 1 if oh < 16 else canvas.height - oh))
    extra = canvas.height - 16
    cell = ground.copy() if ground is not None else Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    cell.alpha_composite(canvas.crop((0, extra, 16, extra + 16)))
    over = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    if extra:
        over.paste(canvas.crop((0, 0, 16, extra)), (0, 16 - extra))
    return cell, over


def edged(t, right, left):
    """the raised wall's +1 (open right) / +2 (open left) variants: a shaded end column where the wall stops"""
    a = np.array(t).astype(float)
    # the face a little darker than the floor, with a shadow line at its foot, so a wall reads as standing up
    a[..., :3] *= FACE_SHADE
    a[15, :, :3] *= 0.72
    if right:
        a[:, 15, :3] *= 0.78
    if left:
        a[:, 0, :3] *= 0.86
    return Image.fromarray(a.clip(0, 255).astype(np.uint8))


def get(sheet, idx):
    return sheet.crop(((idx % 16) * 16, (idx // 16) * 16, (idx % 16) * 16 + 16, (idx // 16) * 16 + 16))


def put(sheet, tile, idx):
    sheet.paste(tile, ((idx % 16) * 16, (idx // 16) * 16))


def main():
    sheet = Image.open(CITY).convert('RGBA')
    t = {}
    for name in ('floor_a', 'floor_b', 'floor_c', 'floor_sp', 'embers', 'grass', 'high_grass'):
        p = os.path.join(SRC, name + '.png')
        if os.path.exists(p):
            t[name] = shrink(p, accent=ACCENT.get(name, 0.5))
    if 'floor_a' in t:
        put(sheet, t['floor_a'], 0)                                   # FLOOR
    if 'floor_b' in t:
        put(sheet, t['floor_b'], 6)                                   # FLOOR_ALT_1
    if 'floor_c' in t:
        put(sheet, t['floor_c'], 12)                                  # FLOOR_ALT_2
        put(sheet, t['floor_c'], 1)                                   # FLOOR_DECO
        put(sheet, t['floor_c'].transpose(Image.FLIP_LEFT_RIGHT), 7)  # FLOOR_DECO_ALT
    if 'floor_sp' in t:
        put(sheet, t['floor_sp'], 4)                                  # FLOOR_SP
        put(sheet, t['floor_sp'], 10)                                 # FLOOR_SP_ALT
    if 'embers' in t:
        put(sheet, t['embers'], 3)                                    # EMBERS
        put(sheet, t['embers'].transpose(Image.FLIP_LEFT_RIGHT), 9)   # EMBERS_ALT
    if 'grass' in t:
        put(sheet, t['grass'], 2)                                     # GRASS
        put(sheet, t['grass'].transpose(Image.FLIP_LEFT_RIGHT), 8)    # GRASS_ALT
    if 'high_grass' in t:
        hg = t['high_grass']
        hg2 = hg.transpose(Image.FLIP_LEFT_RIGHT)
        fg, fg2 = withered(hg), withered(hg2)
        flat, raised, over = 4 * 16, 7 * 16 + 8, 14 * 16 + 8
        for i, (a, b) in enumerate(((hg, hg2), (fg, fg2))):
            put(sheet, a, flat + 2 + i); put(sheet, b, flat + 5 + i)         # FLAT_HIGH_GRASS(_ALT), FURROWED
            put(sheet, a, raised + 2 + i); put(sheet, b, raised + 5 + i)     # RAISED_*
            put(sheet, overhang(a), over + 2 + i); put(sheet, overhang(b), over + 5 + i)  # *_OVERHANG
    # 0.25.1: walls
    for name in ('wall_face', 'wall_face_deco', 'wall_face_deco2', 'bookshelf', 'bookshelf_2'):
        p = os.path.join(SRC, name + '.png')
        if os.path.exists(p):
            t[name] = shrink(p, accent=ACCENT.get(name, 0.5), crop=CROP.get(name))
    if 'wall_face' in t:
        wf, wf2 = t['wall_face'], t['wall_face'].transpose(Image.FLIP_LEFT_RIGHT)
        deco = t.get('wall_face_deco', wf)
        deco2 = t.get('wall_face_deco2', deco)
        shelf = t.get('bookshelf', wf)
        shelf2 = t.get('bookshelf_2', shelf)
        raised = 5 * 16
        # RAISED_WALL, _DECO, _DOOR, _BOOKSHELF and their ALT row (+16), each with the 4 open-side variants
        for base, tile in ((0, wf), (4, deco), (8, wf), (12, shelf), (16, wf2), (20, deco2), (24, wf2), (28, shelf2)):
            for v in range(4):
                put(sheet, edged(tile, v & 1, v & 2), raised + base + v)
        flat = 3 * 16                                                 # FLAT_WALL(_DECO, BOOKSHELF) and ALTs
        for off, tile in ((0, wf), (1, deco), (2, shelf), (4, wf2), (5, deco2), (6, shelf2)):
            put(sheet, edged(tile, False, False), flat + off)
    if os.path.exists(os.path.join(SRC, 'wall_top.png')):
        # WALLS_INTERNAL (48) and WALL_OVERHANG/_DECO/_WOODEN (12): the wall tops
        for idx in list(range(9 * 16, 12 * 16)) + list(range(12 * 16, 12 * 16 + 12)):
            put(sheet, rim(get(sheet, idx)), idx)
    # 0.25.2: doors, barricade, stairs
    if os.path.exists(os.path.join(SRC, 'door_closed.png')):
        closed, closed_o = door('door_closed')
        put(sheet, closed, 7 * 16 + 0); put(sheet, closed, 3 * 16 + 8)          # RAISED_DOOR, FLAT_DOOR
        put(sheet, closed_o, 14 * 16 + 0)                                       # DOOR_OVERHANG
        for name, raised, flat, over in (('door_open', 1, 9, 1), ('door_locked', 2, 10, None),
                                         ('door_crystal', 3, 11, 2)):
            if os.path.exists(os.path.join(SRC, name + '.png')):
                b, o = door(name)
                put(sheet, b, 7 * 16 + raised); put(sheet, b, 3 * 16 + flat)
                if over is not None:
                    put(sheet, o, 14 * 16 + over)
        floor = t.get('floor_a')
        put(sheet, recolour(get(sheet, 7 * 16 + 4), floor), 7 * 16 + 4)      # RAISED_DOOR_SIDEWAYS
        for idx in list(range(13 * 16, 14 * 16)) + [14 * 16 + 3, 14 * 16 + 4, 14 * 16 + 5]:
            put(sheet, recolour(get(sheet, idx)), idx)                          # sideways door overhangs / DOOR_SIDEWAYS*
    if os.path.exists(os.path.join(SRC, 'barricade.png')):
        b, o = door('barricade')
        put(sheet, b, 7 * 16 + 9); put(sheet, b, 4 * 16 + 1)                    # RAISED_BARRICADE, FLAT_BARRICADE
        put(sheet, o, 14 * 16 + 9)                                              # BARRICADE_OVERHANG
    for name, idxs in (('stairs_up', (16, 22)), ('stairs_down', (17,)), ('stairs_down_sealed', (23,))):
        p = os.path.join(SRC, name + '.png')
        if os.path.exists(p):
            st = contrast(shrink(p, accent=0.85), STAIRS_CONTRAST)
            for i in idxs:
                put(sheet, st, i)                                               # ENTRANCE(_SP), EXIT, sealed exit (23)
    # 0.25.3: water, chasm, objects
    floor = t.get('floor_a')
    if os.path.exists(os.path.join(SRC, 'water.png')):
        w = np.array(Image.open(os.path.join(SRC, 'water.png')).convert('RGB'))
        Image.fromarray(unsparkle(w)).resize((32, 32), Image.BOX).save(WATER_OUT)
        if floor is not None:
            # WATER stitching (16): the city's floor lips over the water, drawn with the jade floor (city shading kept)
            fa = np.array(floor).astype(float)
            for i in range(16):
                c = np.array(get(sheet, 2 * 16 + i)).astype(float)
                op = c[..., 3] > 0
                if not op.any():
                    continue
                lum = c[..., :3].mean(axis=2)
                k = (lum / max(1, np.median(lum[op]))).clip(0.6, 1.1)
                c[..., :3] = np.where(op[..., None], fa[..., :3] * k[..., None], 0)
                put(sheet, Image.fromarray(c.clip(0, 255).astype(np.uint8)), 2 * 16 + i)
    if os.path.exists(os.path.join(SRC, 'chasm.png')):
        ch = shrink(os.path.join(SRC, 'chasm.png'), accent=0.3)
        city_water_edge = np.array(get(sheet, 24 + 4))
        # 0.27 (owner): the sea of clouds read too much like floor; it is a night sea now, nearly black like the
        # other regions' chasms, the clouds only faintly visible (CHASM_DARK), the lips and wall faces fade into it
        ch = dark(ch)
        put(sheet, ch, 24)                                                      # CHASM
        edge = shrink(os.path.join(SRC, 'chasm_edge.png'), accent=0.5, crop=CHASM_EDGE_BOX) \
            if os.path.exists(os.path.join(SRC, 'chasm_edge.png')) else ch
        edge = dark(edge, keep=CHASM_LIP)
        put(sheet, edge, 25); put(sheet, edge, 26)                              # CHASM_FLOOR(_SP)
        put(sheet, fade(get(sheet, 80)), 27)                                    # CHASM_WALL: the wall face sinking into the dark
        cw = np.array(ch).copy()
        cw[..., 3] = np.where(city_water_edge[..., 3] == 0, 0, 255)            # CHASM_WATER: the water shows above
        put(sheet, Image.fromarray(cw), 28)
    if floor is not None:
        def obj(name, w, h, cell_idx=None, over_idx=None, flat_idx=None, ground=floor, mirror_to=None):
            if not os.path.exists(os.path.join(SRC, name + '.png')):
                return
            o = cutout(name, w, h)
            for k, (ci, oi, fi) in enumerate(((cell_idx, over_idx, flat_idx),) + ((mirror_to,) if mirror_to else ())):
                oo = o if k == 0 else o.transpose(Image.FLIP_LEFT_RIGHT)
                cell, over = standing(oo, ground)
                if ci is not None: put(sheet, cell, ci)
                if oi is not None: put(sheet, over, oi)
                if fi is not None:
                    flat = ground.copy() if ground is not None else Image.new('RGBA', (16, 16), (0, 0, 0, 0))
                    small = oo if oo.height <= 16 else oo.resize((max(1, oo.width * 16 // oo.height), 16), Image.NEAREST)
                    flat.alpha_composite(small, ((16 - small.width) // 2, 16 - small.height))
                    put(sheet, flat, fi)
        raised, over_row = 8 * 16, 14 * 16 + 8
        obj('statue', 16, STATUE_H, raised + 0, over_row + 8, 4 * 16 + 8)            # STATUE, overhang, flat
        obj('statue_beast', 16, STATUE_SP_H, raised + 1, over_row + 9, 4 * 16 + 9)      # STATUE_SP
        obj('sign', 16, STELE_H, raised + 2, over_row + 10, 4 * 16 + 10,             # REGION_DECO (+ALT mirrored): the stele
            mirror_to=(raised + 3, over_row + 11, 4 * 16 + 11))
        obj('alchemy_pot', 16, 19, 7 * 16 + 8, over_row + 0, 4 * 16 + 0)       # ALCHEMY_POT
        obj('pedestal', 16, 13, 20)                                             # PEDESTAL
        obj('well_empty', 16, 16, 19)                                           # EMPTY_WELL
        if os.path.exists(os.path.join(SRC, 'well.png')):
            o = np.array(cutout('well', 16, 16))
            rgb = o[..., :3].astype(int)
            water = (rgb[..., 2] - rgb[..., 0] > 30) & (o[..., 3] > 0)          # the spring shows the water layer
            o[..., 3] = np.where(water, 0, o[..., 3])
            cell = floor.copy()
            cell.alpha_composite(Image.fromarray(o), ((16 - o.shape[1]) // 2, 16 - o.shape[0]))
            c = np.array(cell); c[..., 3] = np.where(np.pad(water, ((16 - o.shape[0], 0), ((16 - o.shape[1]) // 2,
                16 - o.shape[1] - (16 - o.shape[1]) // 2))), 0, c[..., 3])
            put(sheet, Image.fromarray(c), 18)                                  # WELL
    sheet.save(OUT)
    print('wrote', OUT)


if __name__ == '__main__':
    main()
