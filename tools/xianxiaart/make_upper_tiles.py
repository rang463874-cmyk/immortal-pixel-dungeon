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


def shrink(path, n=16, accent=0.5, crop=None):
    """accent share 1 = only the accent pick (sharp, strong seams), 0 = a plain box average (soft)"""
    a = np.array(Image.open(path).convert('RGB'))
    a = unsparkle(a)
    if crop:
        a = np.array(Image.fromarray(a).crop(crop).resize((1024, 1024), Image.NEAREST))
    soft = np.array(Image.fromarray(a).resize((n, n), Image.BOX)).astype(float)
    h, w, _ = a.shape
    base = np.median(a.reshape(-1, 3), axis=0)
    out = np.zeros((n, n, 3), np.uint8)
    for y in range(n):
        for x in range(n):
            blk = a[y * h // n:(y + 1) * h // n, x * w // n:(x + 1) * w // n].reshape(-1, 3).astype(float)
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
    sheet.save(OUT)
    print('wrote', OUT)


if __name__ == '__main__':
    main()
