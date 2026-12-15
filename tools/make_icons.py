#!/usr/bin/env python3
"""The chosen launcher icon: the goal frame with the ball at its mouth (direction A).

Generates the 1024 artwork, the adaptive foreground and monochrome layers, and every legacy
density, all from the same drawing so the mark is identical at every size.
"""
import os
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "app", "src", "main", "res")
ART = os.path.join(ROOT, "artwork")
SS = 4

WHITE = (255, 255, 255, 255)
DARK = (11, 12, 14, 255)
GREEN = (16, 122, 74, 255)
LIME = (43, 224, 122, 255)


def rounded_mask(size, ratio):
    m = Image.new("L", (size, size), 0)
    ImageDraw.Draw(m).rounded_rectangle([0, 0, size - 1, size - 1], radius=size * ratio, fill=255)
    return m


def goal(size, scale=1.0, ground=None, rounded_ground=False, frame=GREEN, ball=LIME, monochrome=False):
    """Draws the mark. scale shrinks the whole drawing around the centre (adaptive safe zone)."""
    S = size * SS
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    if ground is not None:
        layer = Image.new("RGBA", (S, S), ground)
        if rounded_ground:
            img.paste(layer, (0, 0), rounded_mask(S, 0.22))
        else:
            img.paste(layer, (0, 0))

    if monochrome:
        frame = WHITE
        ball = WHITE

    d = ImageDraw.Draw(img)
    w = S * 0.055 * scale
    cx = S / 2
    cy = S / 2
    half_w = S * 0.24 * scale
    top = cy - S * 0.21 * scale
    bottom = cy + S * 0.21 * scale
    left, right = cx - half_w, cx + half_w

    d.rounded_rectangle([left, top, right, top + w], radius=w / 2, fill=frame)
    d.rounded_rectangle([left, top, left + w, bottom], radius=w / 2, fill=frame)
    d.rounded_rectangle([right - w, top, right, bottom], radius=w / 2, fill=frame)
    for i in (1, 2, 3):
        x = left + (right - left) * i / 4
        d.rounded_rectangle(
            [x - w * 0.16, top + w * 1.7, x + w * 0.16, bottom - w * 0.6],
            radius=w * 0.16,
            fill=(frame[0], frame[1], frame[2], 110),
        )
    r = S * 0.075 * scale
    bx, by = cx + S * 0.10 * scale, cy + S * 0.295 * scale
    d.ellipse([bx - r, by - r, bx + r, by + r], fill=ball)
    return img.resize((size, size), Image.LANCZOS)


def save(img, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path, "PNG")
    print("wrote", os.path.relpath(path, ROOT))


def main():
    # store artwork
    save(goal(1024, scale=1.0, ground=WHITE), os.path.join(ART, "kora-icon-1024.png"))

    # adaptive layers: the mark inside the 66/108 safe zone
    save(goal(432, scale=0.62), os.path.join(RES, "drawable", "ic_launcher_foreground.png"))
    save(goal(432, scale=0.62, monochrome=True), os.path.join(RES, "drawable", "ic_launcher_monochrome.png"))

    # legacy bitmaps
    for name, px in (("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)):
        save(goal(px, scale=1.0, ground=WHITE), os.path.join(RES, f"mipmap-{name}", "ic_launcher.png"))
        save(goal(px, scale=0.92, ground=WHITE, rounded_ground=True), os.path.join(RES, f"mipmap-{name}", "ic_launcher_round.png"))

    # preview sheet for the report
    sheet = Image.new("RGBA", (1024, 512), DARK)
    big = goal(384, scale=1.0, ground=WHITE, rounded_ground=True)
    sheet.paste(big, (56, 64), big)
    for i, px in enumerate((96, 72, 48)):
        small = goal(px, scale=1.0, ground=WHITE, rounded_ground=True)
        sheet.paste(small, (520 + i * 150, 232), small)
    save(sheet, os.path.join(ART, "kora-icon-preview.png"))


if __name__ == "__main__":
    main()
