#!/usr/bin/env python3
"""Textured pictures of a creature in any pose, without starting the game: the quick look between edits (a film from
scripts/film.sh is still what decides).

  python3 scripts/models/render.py <model>[:<texture>] [clip] [t ...] [--yaw 215] [--pitch 18] [--size 420] [--out f.png]
  python3 scripts/models/render.py <model> <clip> --film out.mp4        the clip playing

With no clip: the resting model from the front left, front right, side and behind. A glowmask texture is drawn unlit
on top. Poses come from animcheck.Rig, so they match GeckoLib.
"""
import argparse
import math
import os
import subprocess

import numpy as np
from PIL import Image

from animcheck import Rig, _r, _t

TEX = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "endoverhaul", "textures", "entity")
GROUND, SKY = (120, 126, 84), (22, 54, 58)
# face: corner of the cube (geo axes 0 or 1) at the texture's top left, then the ends of its u and v edges
FACES = {
    "north": ((0, 1, 0), (1, 1, 0), (0, 0, 0)), "south": ((1, 1, 1), (0, 1, 1), (1, 0, 1)),
    "west": ((0, 1, 1), (0, 1, 0), (0, 0, 1)), "east": ((1, 1, 0), (1, 1, 1), (1, 0, 0)),
    "up": ((0, 1, 1), (1, 1, 1), (0, 1, 0)), "down": ((0, 0, 0), (1, 0, 0), (0, 0, 1)),
}

# A per-face "west" is the box layout's "east" in the game (checked on the Moonfish's tail, pale end outward).
SWAP = {"west": "east", "east": "west"}


def box_uv(uv, size):
    u, v = uv
    x, y, z = (math.floor(s) for s in size)
    return {"west": (u, v + z, z, y), "north": (u + z, v + z, x, y), "east": (u + z + x, v + z, z, y),
            "south": (u + 2 * z + x, v + z, x, y), "up": (u + z, v, x, z), "down": (u + z + x, v, x, z)}


def quads(rig):
    """[(bone, 3 corners in the bone's unposed space, uv rect)] for every textured face."""
    out = []
    for name, b in rig.bones.items():
        for c in b.get("cubes", []):
            o, s, inf = np.array(c["origin"], float), np.array(c["size"], float), c.get("inflate", b.get("inflate", 0)) or 0
            lo, hi = o - inf, o + s + inf
            m = np.eye(4)
            if "rotation" in c:
                p, r = c.get("pivot", (0, 0, 0)), c["rotation"]
                m = _t(-p[0], p[1], p[2]) @ _r("z", r[2]) @ _r("y", -r[1]) @ _r("x", -r[0]) @ _t(p[0], -p[1], -p[2])
            uv = c.get("uv", [0, 0])
            rects = box_uv(uv, s) if isinstance(uv, list) else {SWAP.get(f, f): (*d["uv"], *d["uv_size"]) for f, d in uv.items()}
            mirror = c.get("mirror", b.get("mirror", False)) and isinstance(uv, list)
            if mirror:
                rects["west"], rects["east"] = rects["east"], rects["west"]
                rects = {f: (u + w, v, -w, h) for f, (u, v, w, h) in rects.items()}
            for f, rect in rects.items():
                if f not in FACES or not rect[2] or not rect[3]:
                    continue
                pts = []
                for k in FACES[f]:
                    p = np.where(np.array(k) == 1, hi, lo)
                    pts.append(m @ np.array([-p[0], p[1], p[2], 1.0]))
                out.append((name, np.array(pts), rect))
    return out


class Shot:
    def __init__(self, model, texture=None, geo=None, hide=()):
        self.rig = Rig(model, geo)
        self.quads = [q for q in quads(self.rig) if not any(q[0].startswith(h) for h in hide)]
        path = os.path.join(TEX, (texture or model) + ".png")
        self.tex = np.array(Image.open(path).convert("RGBA"))
        glow = path[:-4] + "_glowmask.png"
        self.glow = np.array(Image.open(glow).convert("RGBA")) if os.path.exists(glow) else None
        with_geo = self.rig
        import json
        from animcheck import GEO_ROOT
        d = json.load(open(os.path.join(GEO_ROOT, (geo or model) + ".geo.json")))["minecraft:geometry"][0]["description"]
        self.scale_uv = self.tex.shape[1] / d["texture_width"], self.tex.shape[0] / d["texture_height"]
        pts = self._points(with_geo.matrices({}, 0))
        self.centre, self.radius = (pts.min(0) + pts.max(0)) / 2, float(np.linalg.norm(pts.max(0) - pts.min(0))) / 2

    def _points(self, mats):
        return np.concatenate([(mats[b] @ p.T).T[:, :3] for b, p, _ in self.quads])

    def draw(self, clip=None, t=0.0, yaw=215, pitch=18, size=420, zoom=1.0, px=None, ground=True):
        """One picture. yaw 180 looks at its face; px: screen pixels per model pixel (default fits the resting model)."""
        tracks = self.rig.clip(clip)[1] if clip else {}
        mats = self.rig.matrices(tracks, t)
        view = _r("x", pitch) @ _r("y", yaw)
        k = px or size * 0.46 / self.radius * zoom
        img = np.empty((size, size, 3), np.uint8)
        img[:] = SKY
        depth = np.full((size, size), -1e9)
        c = view[:3, :3] @ self.centre
        if ground:
            # the floor plane y = 0, where it is in front of nothing: depth per pixel
            sy, sx = np.mgrid[0:size, 0:size]
            X, Y = (sx - size / 2) / k + c[0], (size / 2 - sy) / k + c[1]
            n = view[:3, 1]
            z = -(n[0] * X + n[1] * Y) / n[2]
            w = np.stack([X, Y, z], -1) @ view[:3, :3]
            near = np.hypot(w[..., 0], w[..., 2]) < self.radius * 1.6
            check = ((np.floor(w[..., 0] / 16 + 0.5) + np.floor(w[..., 2] / 16 + 0.5)) % 2 == 0)
            img[near] = np.where(check[near][:, None], GROUND, tuple(int(g * 0.93) for g in GROUND))
            depth[near] = z[near] - 0.02
        light = np.array([-0.35, 0.85, -0.4])
        light /= np.linalg.norm(light)
        for bone, p, (u, v, w, h) in self.quads:
            q = (mats[bone] @ p.T).T[:, :3]
            nrm = np.cross(q[2] - q[0], q[1] - q[0])
            ln = np.linalg.norm(nrm)
            if ln < 1e-9:
                continue
            shade = 0.62 + 0.38 * max(-0.3, float(nrm @ light) / ln)
            s = (view[:3, :3] @ q.T).T - [c[0], c[1], 0]
            s = np.column_stack([size / 2 + s[:, 0] * k, size / 2 - s[:, 1] * k, s[:, 2]])
            e1, e2 = s[1] - s[0], s[2] - s[0]
            det = e1[0] * e2[1] - e1[1] * e2[0]
            if abs(det) < 1e-6:
                continue
            four = np.array([s[0], s[1], s[2], s[1] + e2])
            x0, y0 = np.maximum(0, np.floor(four[:, :2].min(0))).astype(int)
            x1, y1 = np.minimum(size, np.ceil(four[:, :2].max(0)) + 1).astype(int)
            if x0 >= x1 or y0 >= y1:
                continue
            gy, gx = np.mgrid[y0:y1, x0:x1]
            dx, dy = gx + 0.5 - s[0, 0], gy + 0.5 - s[0, 1]
            a, b = (dx * e2[1] - dy * e2[0]) / det, (dy * e1[0] - dx * e1[1]) / det
            z = s[0, 2] + a * e1[2] + b * e2[2]
            ok = (a >= 0) & (a < 1) & (b >= 0) & (b < 1) & (z > depth[y0:y1, x0:x1])
            if not ok.any():
                continue
            tu = np.clip(((u + a[ok] * w) * self.scale_uv[0]).astype(int), 0, self.tex.shape[1] - 1)
            tv = np.clip(((v + b[ok] * h) * self.scale_uv[1]).astype(int), 0, self.tex.shape[0] - 1)
            col = self.tex[tv, tu]
            keep = col[:, 3] > 25
            iy, ix = gy[ok][keep], gx[ok][keep]
            al = col[keep, 3:4] / 255.0
            rgb = np.minimum(255, col[keep, :3] * shade)
            if self.glow is not None:
                g = self.glow[tv, tu][keep]
                ga = g[:, 3:4] / 255.0
                rgb = rgb * (1 - ga) + col[keep, :3] * ga  # GeckoLib lights the skin's own colour; the mask only says how much
            img[iy, ix] = img[iy, ix] * (1 - al) + rgb * al
            solid = al[:, 0] > 0.9
            depth[iy[solid], ix[solid]] = z[ok][keep][solid]
        return Image.fromarray(img)


def film(shot, clip, out, fps=24, size=480, loops=None, **kw):
    """The clip playing at size x size, for at least 3 s."""
    length = shot.rig.clip(clip)[0]
    loops = loops or max(1, math.ceil(3 / length))
    p = subprocess.Popen(["ffmpeg", "-loglevel", "error", "-y", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", "%dx%d" % (size, size),
                          "-r", str(fps), "-i", "-", "-c:v", "libx264", "-crf", "18", "-pix_fmt", "yuv420p", out], stdin=subprocess.PIPE)
    for i in range(int(length * loops * fps)):
        p.stdin.write(shot.draw(clip, (i / fps) % length, size=size, **kw).tobytes())
    p.stdin.close()
    p.wait()


def sheet(tiles, cols):
    w, h = tiles[0].size
    im = Image.new("RGB", (w * min(cols, len(tiles)), h * math.ceil(len(tiles) / cols)))
    for i, t in enumerate(tiles):
        im.paste(t, (i % cols * w, i // cols * h))
    return im


def main():
    a = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    a.add_argument("model")
    a.add_argument("clip", nargs="?")
    a.add_argument("times", nargs="*", type=float)
    a.add_argument("--yaw", type=float, default=215)
    a.add_argument("--pitch", type=float, default=18)
    a.add_argument("--size", type=int, default=420)
    a.add_argument("--zoom", type=float, default=1.0)
    a.add_argument("--cols", type=int, default=4)
    a.add_argument("--hide", default="", help="bones to leave out, by prefix, comma separated (role_, var_ ...)")
    a.add_argument("--out", default="/tmp/render.png")
    a.add_argument("--film")
    o = a.parse_args()
    model, _, tex = o.model.partition(":")
    shot = Shot(model, tex or None, hide=tuple(h for h in o.hide.split(",") if h))
    kw = dict(pitch=o.pitch, size=o.size, zoom=o.zoom)
    if o.film:
        film(shot, o.clip, o.film, yaw=o.yaw, **kw)
        return
    if o.clip:
        n = 8
        times = o.times or [shot.rig.clip(o.clip)[0] * i / n for i in range(n)]
        tiles = [shot.draw(o.clip, t, yaw=o.yaw, **kw) for t in times]
    else:
        tiles = [shot.draw(yaw=y, **kw) for y in (215, 145, 90, 325)]
    sheet(tiles, o.cols).save(o.out)


if __name__ == "__main__":
    main()
