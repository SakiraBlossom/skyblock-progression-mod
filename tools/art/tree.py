"""The coins of the tree: the website's own rings for every theme on one sheet, and the round plates and glows behind them."""
import sys, math
from PIL import Image
site, out = sys.argv[1], sys.argv[2]
order = 'wood blossom gold crystal storybook meadow ocean frost amethyst honey ember night dragon superior'.split()
W = Image.new('RGBA', (512, 1024))
for r, t in enumerate(order):
    x = 0
    for n in ('core0', 'core1', 'big0', 'big1', 'node0', 'node1'):
        i = Image.open(f'{site}/skin/{t}/{n}.png').convert('RGBA'); i = i.resize((i.width // 2, i.height // 2), 0)
        W.paste(i, (x, r * 72)); x += i.width
def disc(d, r, soft=0):
    i = Image.new('RGBA', (d, d)); p = i.load()
    for y in range(d):
        for x in range(d):
            q = math.hypot(x - d / 2 + .5, y - d / 2 + .5)
            if soft:
                k = max(0, 1 - q / (d / 2)); a = int(5 * k * k + .5) / 5; p[x, y] = (255, 255, 255, int(255 * a))
            elif q <= r: p[x, y] = (255, 255, 255, 255)
    return i
x = 288                                                                            # plates (white, tinted in the mod) and soft glows
for d, r in ((72, 32.5), (44, 19), (24, 9.5)): W.paste(disc(d, r), (x, 0)); x += d
x = 288
for d in (120, 80): W.paste(disc(d, 0, 1), (x, 80)); x += d
W.paste(disc(48, 0, 1), (288, 208))
W.save(out + '/tree.png', optimize=True)
Image.open(site + '/skin/sky.png').convert('RGB').save(out + '/sky.png', optimize=True)
