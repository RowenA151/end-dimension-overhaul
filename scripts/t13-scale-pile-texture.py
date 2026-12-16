"""Scale Pile texture (T13): overlapping dragon scales, near-black violet with a magenta sheen."""
import sys, random
from PIL import Image
random.seed(13)
W = 16
im = Image.new("RGBA", (W, W), (24, 14, 32, 255))
px = im.load()
dark, mid, sheen, rim = (30, 18, 40), (58, 30, 74), (150, 70, 160), (12, 6, 16)
for row in range(0, W + 4, 4):
    off = 2 if (row // 4) % 2 else 0
    for col in range(-4, W + 4, 4):
        cx, cy = col + off, row
        for y in range(cy - 1, cy + 4):
            for x in range(cx - 2, cx + 3):
                if not (0 <= x < W and 0 <= y < W):
                    continue
                dx, dy = x - cx, y - cy
                if dx * dx / 4.5 + (dy - 1) * (dy - 1) / 5.0 > 1.0:
                    continue
                c = mid if dy < 2 else dark
                if dy == -1 or abs(dx) == 2:
                    c = rim
                if dy == 0 and dx in (-1, 0) and random.random() < 0.7:
                    c = sheen
                px[x % W, y % W] = c + (255,)
im.save(sys.argv[1])
