#!/usr/bin/env python3
"""Xianxia 0.34: attack effects for ordinary monsters (Claude's pictures, drawn here). White pictures with a soft
grey glow, tinted in game by xianxia/MobFx (blood red, fire, ice, ...):
  effects/xianxia_mob_claw.png  - three curved claw streaks
  effects/xianxia_mob_bite.png  - upper and lower rows of fangs (closed by scaling in game)
  effects/xianxia_mob_smash.png - a star-shaped shock burst
Drawn at 8x and shrunk with a premultiplied box filter. Re-run: python3 tools/xianxiaart/make_mob_fx.py"""
import math
import os

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "core", "src", "main", "assets", "effects")
S = 8


def finish(big, size):
    glow = big.filter(ImageFilter.GaussianBlur(S * 1.2))
    g = np.array(glow).astype(float)
    g[:, :, :3] = 255
    g[:, :, 3] *= 0.75
    base = Image.fromarray(g.astype(np.uint8), "RGBA")
    base.alpha_composite(big)
    a = np.array(base).astype(float)
    a[:, :, :3] *= a[:, :, 3:] / 255
    d = np.array(Image.fromarray(a.astype(np.uint8), "RGBA").resize(size, Image.BOX)).astype(float)
    al = d[:, :, 3]
    rgb = np.where(al[..., None] > 0, d[:, :, :3] * 255 / np.maximum(al[..., None], 1), 0)
    al = np.where(al < 25, 0, al)
    return Image.fromarray(np.dstack([np.clip(rgb, 0, 255), al]).astype(np.uint8), "RGBA")


def streak(d, pts, w0):
    n = len(pts)
    for i in range(n - 1):
        t = i / (n - 1)
        w = max(1, int(w0 * math.sin(math.pi * (0.15 + 0.85 * t)) + 0.5))
        d.line((pts[i], pts[i + 1]), fill=(255, 255, 255, 255), width=w)


def claw():
    W, H = 24 * S, 24 * S
    im = Image.new("RGBA", (W, H)); d = ImageDraw.Draw(im)
    for k in (-1, 0, 1):
        pts = []
        for i in range(21):
            t = i / 20
            x = (4 + 16 * t) * S + k * 4.5 * S * 0.7
            y = (19 - 15 * t) * S + k * 4.5 * S * 0.7 + math.sin(t * math.pi) * 2.5 * S
            pts.append((x, y))
        streak(d, pts, 2.4 * S)
    return finish(im, (24, 24))


def bite():
    W, H = 22 * S, 22 * S
    im = Image.new("RGBA", (W, H)); d = ImageDraw.Draw(im)
    white = (255, 255, 255, 255)
    for top in (True, False):
        cy = 8 * S if top else 14 * S
        rx, ry = 9 * S, 3.5 * S
        pts = []
        for i in range(25):
            a = math.pi + i / 24 * math.pi if top else i / 24 * math.pi   # upper half for the top jaw, lower half below
            pts.append((11 * S + rx * math.cos(a), cy + ry * math.sin(a)))
        d.line(pts, fill=white, width=int(1.2 * S), joint="curve")
        for k in range(1, 6):
            a = math.pi + k / 6 * math.pi if top else k / 6 * math.pi
            x, y = 11 * S + rx * math.cos(a), cy + ry * math.sin(a)
            ln = (3.4 if k in (1, 5) else 4.6) * S
            tip = y + ln if top else y - ln
            d.polygon([(x - 1.5 * S, y), (x + 1.5 * S, y), (x, tip)], fill=white)
    return finish(im, (22, 22))


def smash():
    W = 26 * S
    im = Image.new("RGBA", (W, W)); d = ImageDraw.Draw(im)
    c = W / 2
    pts = []
    for i in range(16):
        r = (11.5 if i % 2 == 0 else 5) * S * (0.85 + 0.15 * ((i * 7) % 3))
        a = i / 16 * 2 * math.pi
        pts.append((c + r * math.cos(a), c + r * math.sin(a)))
    d.polygon(pts, outline=(255, 255, 255, 255), width=int(1.3 * S))
    d.ellipse((c - 3.5 * S, c - 3.5 * S, c + 3.5 * S, c + 3.5 * S), fill=(255, 255, 255, 255))
    return finish(im, (26, 26))


def main():
    for name, f in (("claw", claw), ("bite", bite), ("smash", smash)):
        f().save(os.path.join(OUT, "xianxia_mob_%s.png" % name))
    prev = Image.new("RGBA", (3 * 30, 30), (40, 30, 30, 255))
    for i, name in enumerate(("claw", "bite", "smash")):
        p = Image.open(os.path.join(OUT, "xianxia_mob_%s.png" % name))
        tint = Image.new("RGBA", p.size, (255, 90, 80, 255)); tint.putalpha(p.getchannel("A"))
        prev.alpha_composite(tint, (i * 30 + 2, 2))
    prev.resize((prev.width * 6, prev.height * 6), Image.NEAREST).save(os.path.join(os.path.dirname(os.path.abspath(__file__)), "fx_art", "mob_fx_preview.png"))


if __name__ == "__main__":
    main()
