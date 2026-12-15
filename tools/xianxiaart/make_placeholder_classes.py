"""0.35: placeholder art for the Buddhist (불수) and ghost (귀수) cultivators until the owner draws them:
the orthodox / demonic hero sheets and illustrations recoloured (saffron robes / pale ghost teal), and avatars.png
widened to hold frames 10 and 11. Re-running overwrites them; skip a class once its own pictures exist."""
import colorsys, os
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), '..', '..', 'core', 'src', 'main', 'assets')
A = lambda *p: os.path.join(ROOT, *p)


def recolour(im, hue, sat_mul, val_mul, min_sat=0.15):
    im = im.convert('RGBA')
    px = im.load()
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            if s >= min_sat:  # coloured cloth: take the new hue, skin/hair stay
                h = hue
                s = min(1, s * sat_mul)
            v = min(1, v * val_mul)
            r, g, b = colorsys.hsv_to_rgb(h, s, v)
            px[x, y] = (int(r * 255), int(g * 255), int(b * 255), a)
    return im


CLASSES = {  # name: (source, hue, saturation x, value x)
    'buddhist': ('orthodox', 0.09, 1.2, 1.05),
    'ghost': ('demonic', 0.45, 0.45, 0.9),
}

for name, (src, hue, sm, vm) in CLASSES.items():
    if not os.path.exists(A('sprites', name + '.png')) or os.environ.get('FORCE'):
        recolour(Image.open(A('sprites', src + '.png')), hue, sm, vm).save(A('sprites', name + '.png'))
    if not os.path.exists(A('splashes', name + '.jpg')) or os.environ.get('FORCE'):
        recolour(Image.open(A('splashes', src + '.jpg')), hue, sm, vm, 0.25).convert('RGB').save(A('splashes', name + '.jpg'), quality=90)

av = Image.open(A('sprites', 'avatars.png')).convert('RGBA')
if av.width < 12 * 24:
    wide = Image.new('RGBA', (12 * 24, av.height))
    wide.paste(av, (0, 0))
    wide.paste(recolour(av.crop((6 * 24, 0, 7 * 24, av.height)), 0.09, 1.2, 1.05), (10 * 24, 0))
    wide.paste(recolour(av.crop((7 * 24, 0, 8 * 24, av.height)), 0.45, 0.45, 0.9), (11 * 24, 0))
    wide.save(A('sprites', 'avatars.png'))
print('done')
