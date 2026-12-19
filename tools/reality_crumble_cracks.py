#generates the 4 glass crack stages for the reality crumble overlay
#usage: python tools/reality_crumble_cracks.py
import math
import os
import random

from PIL import Image, ImageDraw, ImageFilter

W, H = 960, 540
SEED = 7
OUT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "echoes", "textures", "gui", "reality_crumble")

#radius each crack stage reaches from the impact
STAGE_RADIUS = [0, 70, 200, 420, 10000]

#ray point radii, rings sit on some of them
RADII = [0, 26, 58, 98, 148, 208, 282, 372, 478, 600, 740]
RING_INDICES = [1, 2, 3, 4, 5, 6, 7, 8]

rng = random.Random(SEED)

#(stage, points, width)
lines = []
#(stage, polygon, rgba)
fills = []


def stage_for(r):
    for s in range(1, 5):
        if r <= STAGE_RADIUS[s]:
            return s
    return 4


def jagged(x, y, angle, length, steps, jitter):
    pts = [(x, y)]
    for _ in range(steps):
        a = angle + rng.uniform(-jitter, jitter)
        x += math.cos(a) * length / steps
        y += math.sin(a) * length / steps
        pts.append((x, y))
    return pts


def impact(cx, cy, ray_count, radii, rings, base_stage, scale):
    #rays
    rays = []
    reach = []
    offset = rng.uniform(0, math.tau)
    for i in range(ray_count):
        angle = offset + i * math.tau / ray_count + rng.uniform(-0.18, 0.18)
        pts = []
        for k, r in enumerate(radii):
            r *= scale
            a = angle + rng.uniform(-0.12, 0.12) * (1 if k else 0)
            pts.append((cx + math.cos(a) * r, cy + math.sin(a) * r))
        rays.append(pts)

        #some rays crack further than others each stage
        reach.append(rng.uniform(0.65, 1.35))

    def st(r):
        return min(4, max(base_stage, stage_for(r * scale) + base_stage - 1))

    for ray, pts in enumerate(rays):
        for k in range(len(pts) - 1):
            r = radii[k + 1] * reach[ray]
            width = 3 if r < 120 else 2 if r < 330 else 1
            lines.append((st(r), [pts[k], pts[k + 1]], width))

            #branches
            if k > 1 and rng.random() < 0.35:
                (x0, y0), (x1, y1) = pts[k], pts[k + 1]
                t = rng.random()
                bx = x0 + (x1 - x0) * t
                by = y0 + (y1 - y0) * t
                base = math.atan2(y1 - y0, x1 - x0)
                side = rng.choice([-1, 1])
                branch = jagged(bx, by, base + side * rng.uniform(0.4, 0.9), rng.uniform(25, 70) * scale, rng.randint(2, 4), 0.35)
                lines.append((min(4, st(r) + 1), branch, 1))

    #rings between neighbouring rays
    for j in rings:
        r = radii[j]
        for i in range(ray_count):
            if rng.random() < 0.22:
                continue
            a = rays[i][j]
            b = rays[(i + 1) % ray_count][j]
            mid = ((a[0] + b[0]) / 2 + rng.uniform(-4, 4) * scale, (a[1] + b[1]) / 2 + rng.uniform(-4, 4) * scale)
            ring_stage = min(4, st(r) + (1 if r > 90 else 0))
            lines.append((ring_stage, [a, mid, b], 2 if r < 150 else 1))

    #cells between rays and rings, faint facets or missing shards
    for i in range(ray_count):
        nxt = (i + 1) % ray_count
        for n in range(len(rings) - 1):
            j0 = rings[n]
            j1 = rings[n + 1]
            poly = rays[i][j0:j1 + 1] + list(reversed(rays[nxt][j0:j1 + 1]))
            cell_stage = min(4, st(radii[j1]) + 1)
            roll = rng.random()

            #missing shard, the void shows through
            if cell_stage >= 3 and roll < (0.18 if radii[j1] < 220 else 0.07):
                fills.append((max(cell_stage, 3 if radii[j1] < 160 else 4), poly, (3, 14, 18, 235)))
            #glass facet catching light
            elif roll < 0.55:
                fills.append((cell_stage, poly, (220, 240, 255, rng.randint(8, 26))))


def render(stage):
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))

    #facets and shards
    fill_layer = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    fd = ImageDraw.Draw(fill_layer)
    for s, poly, rgba in fills:
        if s <= stage:
            fd.polygon(poly, fill=rgba)
    img = Image.alpha_composite(img, fill_layer)

    visible = [o for o in lines if o[0] <= stage]

    #glow
    glow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    for _, pts, width in visible:
        gd.line(pts, fill=(150, 220, 255, 110), width=width + 4, joint="curve")
    glow = glow.filter(ImageFilter.GaussianBlur(3))
    img = Image.alpha_composite(img, glow)

    #bright core
    core = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    cd = ImageDraw.Draw(core)
    for _, pts, width in visible:
        cd.line(pts, fill=(240, 252, 255, 235), width=width, joint="curve")
    img = Image.alpha_composite(img, core)

    return img


def main():
    #main impact a bit off center
    impact(W * 0.47, H * 0.52, 15, RADII, RING_INDICES, 1, 1)

    #smaller impacts that show up later
    impact(W * 0.16, H * 0.24, 8, RADII[:7], [1, 2, 3, 4, 5], 3, 0.55)
    impact(W * 0.83, H * 0.74, 9, RADII[:7], [1, 2, 3, 4, 5], 4, 0.6)
    impact(W * 0.78, H * 0.18, 7, RADII[:6], [1, 2, 3, 4], 4, 0.45)

    os.makedirs(OUT, exist_ok=True)
    for stage in range(1, 5):
        render(stage).save(os.path.join(OUT, "cracks_" + str(stage) + ".png"))


main()
