#!/usr/bin/env python3
"""0.36.2: hero sheets for the Buddhist / ghost cultivators and the yao races from the owner's pictures, simplified
(owner: "only roughly share the colours"): the 1024px picture is cut out on its grey background and shrunk by area
majority straight to a vanilla-sized figure (FIGURE px tall), then make_hero_sprites builds the 21-frame x 7-tier sheet.

Input:  tools/xianxiaart/hero_art/<name>/{front,attack}.png  (grey background, Gemini sparkle bottom right)
Output: core/src/main/assets/sprites/<name>.png, hero_art/<name>/preview.png,
        avatars.png frames 10/11 for buddhist/ghost (the yao races share the yao frame)
Usage:  python3 tools/xianxiaart/make_race_sprites.py [name ...]
"""
import os
import sys

import numpy as np
from PIL import Image, ImageFilter

import make_hero_sprites as mh

NAMES = ["buddhist", "ghost", "yao_fox", "yao_insect", "yao_carp_0", "yao_carp_1", "yao_carp_2", "yao_carp_3",
         "yao_azure", "yao_tiger", "yao_phoenix", "yao_tortoise"]
AVATAR = {"buddhist": 10, "ghost": 11}
FIGURE = 15          # front pose height in sheet px (vanilla heroes are 15 high)
WORK = 160           # the picture is first box-shrunk to this size before the cut
ISLAND = 0.12        # detached bits (insects, fireballs, the skull) smaller than this share of the body go

# tier recolour: which pixels are the clothes (see make_hero_sprites.CLOTHES)
CLOTHES = {
    "buddhist": dict(hue=(0.06, 0.15), smin=0.35, vmin=0.3, below=0.45),
    "ghost": dict(hue=(0.40, 0.56), smin=0.12, vmin=0.12, vmax=0.55, below=0.4),
    "yao_fox": dict(hue=(0.94, 0.03), smin=0.45, vmin=0.3, below=0.45),
    "yao_insect": dict(hue=(0.2, 0.48), smin=0.2, vmin=0.1, vmax=0.6, below=0.4),
    "yao_carp_0": dict(hue=(0.94, 0.04), smin=0.45, vmin=0.3, below=0.45),
    "yao_carp_1": dict(hue=(0.94, 0.04), smin=0.45, vmin=0.3, below=0.45),
    "yao_carp_2": dict(hue=(0.94, 0.04), smin=0.45, vmin=0.3, below=0.45),
    "yao_carp_3": dict(hue=(0.0, 1.0), smin=-1.0, smax=0.15, vmin=0.7, below=0.45),
    "yao_azure": dict(hue=(0.33, 0.52), smin=0.15, vmin=0.2, below=0.45),
    "yao_tiger": dict(hue=(0.0, 1.0), smin=-1.0, smax=0.12, vmin=0.5, below=0.4),
    "yao_phoenix": dict(hue=(0.95, 0.05), smin=0.5, vmin=0.3, below=0.45),
    "yao_tortoise": dict(hue=(0.58, 0.7), smin=0.2, vmin=0.12, below=0.5),
}
WHITE = {"yao_carp_3", "yao_tiger"}       # light clothes: the tiers darken them
DARK = {"ghost", "yao_tortoise"}                           # dark clothes: the tiers brighten them
TIER6 = {"buddhist": (40, 0.75, 1.15), "ghost": (270, 0.45, 1.5), "yao_fox": (280, 0.55, 1.0),
         "yao_insect": (95, 0.65, 1.2), "yao_carp_0": (200, 0.6, 1.0), "yao_carp_1": (200, 0.6, 1.0),
         "yao_carp_2": (200, 0.6, 1.0), "yao_carp_3": (48, 0.45, 0.95), "yao_azure": (185, 0.6, 1.0),
         "yao_tiger": (45, 0.35, 0.95), "yao_phoenix": (45, 0.8, 1.15), "yao_tortoise": (170, 0.5, 1.4)}


GLOBAL = {"buddhist"}     # the grey inside the halo ring goes too


def cutout(path, everywhere=False):
    """RGBA at WORK px with the grey background, the floor shadow and the sparkle cleared, cropped."""
    im = Image.open(path).convert("RGB")
    w, h = im.size
    bgc = tuple(int(v) for v in np.median(np.array(im)[:20].reshape(-1, 3), 0))
    im.paste(bgc, (int(w * 0.82), int(h * 0.82), w, h))          # the sparkle
    im = im.filter(ImageFilter.MedianFilter(5)).resize((WORK, WORK), Image.BOX)
    a = np.array(im).astype(int)
    bg = np.array(bgc)
    s = a.max(2) - a.min(2)
    v = a.max(2)
    bgish = (np.abs(a - bg).sum(2) < 54) | ((s < 14) & (v < bg.max() + 10) & (v > 60))   # grey + the darker shadow
    rows, cols = bgish.shape
    seen = np.zeros_like(bgish)
    stack = [(r, c) for r in range(rows) for c in (0, cols - 1)] + [(r, c) for c in range(cols) for r in (0, rows - 1)]
    while stack:
        r, c = stack.pop()
        if r < 0 or c < 0 or r >= rows or c >= cols or seen[r, c] or not bgish[r, c]:
            continue
        seen[r, c] = True
        stack += [(r + 1, c), (r - 1, c), (r, c + 1), (r, c - 1)]
    keep = ~seen
    if everywhere:
        keep &= ~bgish
    # islands
    lab = np.zeros((rows, cols), int)
    sizes = {}
    n = 0
    for r in range(rows):
        for c in range(cols):
            if keep[r, c] and not lab[r, c]:
                n += 1
                st, cnt = [(r, c)], 0
                while st:
                    y, x = st.pop()
                    if y < 0 or x < 0 or y >= rows or x >= cols or not keep[y, x] or lab[y, x]:
                        continue
                    lab[y, x] = n
                    cnt += 1
                    st += [(y + 1, x), (y - 1, x), (y, x + 1), (y, x - 1)]
                sizes[n] = cnt
    big = max(sizes.values())
    for k, sz in sizes.items():
        if sz < big * ISLAND:
            keep[lab == k] = False
    out = np.zeros((rows, cols, 4), np.uint8)
    out[..., :3] = a
    out[..., 3] = keep * 255
    ys, xs = np.where(keep)
    return out[ys.min():ys.max() + 1, xs.min():xs.max() + 1]


def darkline(art):
    """The pictures' dark brown/black outlines read as black after the shrink."""
    out = art.copy()
    v = art[..., :3].max(2)
    out[(art[..., 3] > 0) & (v < 48), :3] = 0
    return out


def build(name):
    d = os.path.join(mh.ART, name)
    g = name in GLOBAL
    front, attack = cutout(os.path.join(d, "front.png"), g), cutout(os.path.join(d, "attack.png"), g)
    scale = FIGURE / front.shape[0]
    poses = {"front": mh.shrink(darkline(front), scale), "attack": mh.shrink(darkline(attack), scale)}
    mh.CLOTHES[name] = CLOTHES[name]
    if name in WHITE:
        mh.TIER_CLOTHES[name] = mh.TIER_CLOTHES["orthodox"]
    elif name in DARK:
        mh.TIER_CLOTHES[name] = mh.TIER_CLOTHES["demonic"]
    mh.TIER6[name] = TIER6[name]
    mh.SIN_HUE[name] = TIER6[name][0]
    mh.ATTACK_MIRROR[name] = False                      # every attack picture faces right
    frames, front_n, fw, fh = mh.build_frames(poses, name)
    sheet = mh.build_sheet(name, frames, fw, fh)
    sheet.save(os.path.join(mh.ASSETS, "sprites", name + ".png"))
    prev = Image.new("RGBA", sheet.size, (90, 90, 90, 255))
    prev.alpha_composite(sheet)
    prev.resize((sheet.width * 4, sheet.height * 4), Image.NEAREST).save(os.path.join(d, "preview.png"))
    print("built", name, "frame", fw, "x", fh)
    return front_n


def main():
    names = sys.argv[1:] or NAMES
    mh.cut_background_ = lambda v, *a, **k: v           # the poses come in already cut
    avatars_path = os.path.join(mh.ASSETS, "sprites", "avatars.png")
    avatars = Image.open(avatars_path).convert("RGBA")
    for name in names:
        front_n = build(name)
        if name in AVATAR:
            x = 24 * AVATAR[name]
            avatars.paste(Image.new("RGBA", (24, 32), (0, 0, 0, 0)), (x, 0))
            avatars.paste(mh.avatar(front_n), (x, 0))
    avatars.save(avatars_path)


if __name__ == "__main__":
    main()
