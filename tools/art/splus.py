# The golden S+ for the popup at 300 dungeon score. Technique from photos of gold-finish letter badges: light from the upper left, a bright edge, a dark lower edge, one glossy band. Own drawing.
from PIL import Image
import sys
S = ["..######..", ".########.", "####..####", "###....##.", "####......", ".######...", "..#######.", "...#######", "......####", ".##....###", "####..####", ".########.", "..######.."]
P = ["..##..", "..##..", "######", "######", "..##..", "..##.."]
W, H = 22, 17
on = set()
for y, r in enumerate(S):
    for x, c in enumerate(r):
        if c == "#": on.add((x + 1, y + 2))
for y, r in enumerate(P):
    for x, c in enumerate(r):
        if c == "#": on.add((x + 14, y + 4))
ramp = [(255, 248, 205), (255, 226, 138), (246, 196, 84), (226, 160, 52), (190, 118, 34), (146, 82, 26)]
im = Image.new("RGBA", (W, H))
for (x, y) in on:
    top = 2 if x < 13 else 4; high = 13 if x < 13 else 6
    k = 1.2 + 2.3 * (y - top) / (high - 1)
    if (x, y - 1) not in on: k -= 1.5
    elif (x - 1, y) not in on: k -= .7
    if (x, y + 1) not in on: k += 1.5
    elif (x + 1, y) not in on: k += .7
    if (x + y) in (9, 10) and x < 13 or (x + y) in (22,) : k -= .9          # the glossy band
    im.putpixel((x, y), ramp[max(0, min(5, round(k)))] + (255,))
edge = {(x + a, y + b) for (x, y) in on for a in (-1, 0, 1) for b in (-1, 0, 1) if abs(a) + abs(b) == 1} - on
for (x, y) in edge:
    if 0 <= x < W and 0 <= y < H: im.putpixel((x, y), ((74, 38, 20) if (x, y - 1) not in on else (48, 22, 16)) + (255,))
im.save("gui/src/main/resources/assets/skyblock-progression-gui/textures/gui/splus.png")
if len(sys.argv) > 1:
    parts = Image.open("gui/src/main/resources/assets/skyblock-progression-gui/textures/gui/levelup.png").convert("RGBA")
    out = Image.new("RGBA", (36 * 14, 40), (70, 78, 74, 255))
    for n in range(14):
        m = parts.crop((n % 2 * 248, n // 2 * 36, n % 2 * 248 + 36, n // 2 * 36 + 36)); out.alpha_composite(m, (n * 36, 2)); out.alpha_composite(im, (n * 36 + 18 - 11, 2 + 18 - 9))
    out.resize((out.width * 4, out.height * 4), 0).crop((0, 0, 2016, 160)).save(sys.argv[1])
