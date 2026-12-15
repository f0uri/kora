#!/usr/bin/env python3
"""Draws the Kora launcher icon set: one gradient mark, generated at every size.

Family rules taken from his other apps: white ground, one bold gradient glyph,
a couple of small accents, generous margins, nothing photographic.
"""
import math, os
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "app", "src", "main", "res")
ART = os.path.join(ROOT, "artwork")

WHITE = (255, 255, 255, 255)
C_TOP = (58, 232, 138)      # #3AE88A
C_BOTTOM = (14, 166, 122)   # #0EA67A

SS = 4  # supersampling factor


def gradient(size, top, bottom):
    """Diagonal gradient, top-left to bottom-right."""
    img = Image.new("RGB", (size, size))
    px = img.load()
    for y in range(size):
        for x in range(size):
            t = (x / (size - 1) * 0.45 + y / (size - 1) * 0.55)
            px[x, y] = (
                round(top[0] + (bottom[0] - top[0]) * t),
                round(top[1] + (bottom[1] - top[1]) * t),
                round(top[2] + (bottom[2] - top[2]) * t),
            )
    return img


def rounded_triangle(size, w, h, radius):
    """A right-pointing play triangle with rounded corners, as an L mask."""
    m = Image.new("L", (size, size), 0)
    d = ImageDraw.Draw(m)
    cx, cy = size / 2, size / 2
    # optical centre: a play triangle reads centred when pushed right a little
    cx += w * 0.06
    pts = [
        (cx - w / 2, cy - h / 2),
        (cx + w / 2, cy),
        (cx - w / 2, cy + h / 2),
    ]
    d.polygon(pts, fill=255)
    if radius > 0:
        for (px_, py_) in pts:
            r = radius * 0.55
            d.ellipse([px_ - r, py_ - r, px_ + r, py_ + r], fill=255)
    return m


def disc_mask(size, diameter):
    m = Image.new("L", (size, size), 0)
    d = ImageDraw.Draw(m)
    c = size / 2
    r = diameter / 2
    d.ellipse([c - r, c - r, c + r, c + r], fill=255)
    return m


def mark(size, disc_ratio=0.66, accents=True, monochrome=False, bg=None, round_bg=False):
    """The mark at `size` px. bg=None gives transparency (adaptive foreground)."""
    S = size * SS
    if bg is None:
        canvas = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    else:
        canvas = Image.new("RGBA", (S, S), (0, 0, 0, 0))
        layer = Image.new("RGBA", (S, S), bg)
        if round_bg:
            mask = Image.new("L", (S, S), 0)
            ImageDraw.Draw(mask).ellipse([0, 0, S - 1, S - 1], fill=255)
            canvas.paste(layer, (0, 0), mask)
        else:
            canvas.paste(layer, (0, 0))

    d_px = S * disc_ratio
    mask = disc_mask(S, d_px)

    if monochrome:
        body = Image.new("RGBA", (S, S), (255, 255, 255, 255))
    else:
        grad = gradient(S, C_TOP, C_BOTTOM).convert("RGBA")
        body = grad

    canvas.paste(body, (0, 0), mask)

    # the play cut: white on the colour mark, transparent on the monochrome one
    tri = rounded_triangle(S, d_px * 0.36, d_px * 0.42, 0.0)
    if monochrome:
        canvas.paste(Image.new("RGBA", (S, S), (0, 0, 0, 0)), (0, 0), tri)
    else:
        canvas.paste(Image.new("RGBA", (S, S), WHITE), (0, 0), tri)

    if accents and not monochrome:
        c = S / 2
        r = d_px / 2
        dot = Image.new("RGBA", (S, S), (0, 0, 0, 0))
        dd = ImageDraw.Draw(dot)
        # two small satellites, upper right, echoing the sparkles on his other icons
        for (ang, dist, rr) in ((-45, 1.19, 0.045),):
            a = math.radians(ang)
            x = c + math.cos(a) * r * dist
            y = c + math.sin(a) * r * dist
            rad = d_px * rr
            dd.ellipse([x - rad, y - rad, x + rad, y + rad], fill=C_TOP + (255,))
        canvas = Image.alpha_composite(canvas, dot)

    return canvas.resize((size, size), Image.LANCZOS)


def save(img, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path, "PNG")
    print("wrote", os.path.relpath(path, ROOT), img.size)


def main():
    # 1024 store artwork: white ground, the mark at rest
    save(mark(1024, disc_ratio=0.64, bg=WHITE), os.path.join(ART, "kora-icon-1024.png"))

    # adaptive layers (108dp canvas, mark inside the 66dp safe zone)
    save(mark(432, disc_ratio=0.42), os.path.join(RES, "drawable", "ic_launcher_foreground.png"))
    save(mark(432, disc_ratio=0.42, monochrome=True), os.path.join(RES, "drawable", "ic_launcher_monochrome.png"))

    # legacy launcher bitmaps
    for name, px in (("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)):
        save(mark(px, disc_ratio=0.70, bg=WHITE), os.path.join(RES, f"mipmap-{name}", "ic_launcher.png"))
        save(mark(px, disc_ratio=0.62, bg=WHITE, round_bg=True), os.path.join(RES, f"mipmap-{name}", "ic_launcher_round.png"))

    # a preview sheet for the report: the mark on the app's own dark ground, and at launcher size
    sheet = Image.new("RGBA", (1024, 512), (10, 12, 15, 255))
    big = mark(384, disc_ratio=0.72, bg=None)
    sheet.paste(big, (64, 64), big)
    for i, px in enumerate((96, 72, 48)):
        small = mark(px, disc_ratio=0.70, bg=WHITE)
        sheet.paste(small, (560 + i * 150, 176), small)
    save(sheet, os.path.join(ART, "kora-icon-preview.png"))


if __name__ == "__main__":
    main()
