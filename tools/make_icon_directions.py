#!/usr/bin/env python3
"""Three genuinely different icon directions for Kora, each at 1024 plus a small-size preview."""
import os
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ART = os.path.join(ROOT, "artwork")
os.makedirs(ART, exist_ok=True)
SS = 4

WHITE = (255, 255, 255, 255)
DARK = (11, 12, 14, 255)
NAVY = (9, 17, 30, 255)
GREEN = (16, 122, 74, 255)      # deep pitch green
LIME = (43, 224, 122, 255)      # accent
EMERALD = (15, 163, 107, 255)


def canvas(size, bg):
    return Image.new("RGBA", (size, size), bg)


def rounded(size, radius_ratio):
    m = Image.new("L", (size, size), 0)
    ImageDraw.Draw(m).rounded_rectangle([0, 0, size - 1, size - 1], radius=size * radius_ratio, fill=255)
    return m


# ---------------------------------------------------------------- direction A: the goal
def goal(size, ground=WHITE, frame=GREEN, ball=LIME, rounded_ground=False):
    S = size * SS
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    if rounded_ground:
        base = Image.new("RGBA", (S, S), ground)
        img.paste(base, (0, 0), rounded(S, 0.22))
    else:
        img.paste(Image.new("RGBA", (S, S), ground), (0, 0))
    d = ImageDraw.Draw(img)
    w = S * 0.055                      # stroke weight
    left, right = S * 0.26, S * 0.74
    top, bottom = S * 0.30, S * 0.72
    # crossbar + two posts, open at the bottom
    d.rounded_rectangle([left, top, right, top + w], radius=w / 2, fill=frame)
    d.rounded_rectangle([left, top, left + w, bottom], radius=w / 2, fill=frame)
    d.rounded_rectangle([right - w, top, right, bottom], radius=w / 2, fill=frame)
    # the net: three quiet verticals
    for i in (1, 2, 3):
        x = left + (right - left) * i / 4
        d.rounded_rectangle([x - w * 0.16, top + w * 1.6, x + w * 0.16, bottom - w * 0.6], radius=w * 0.16, fill=(frame[0], frame[1], frame[2], 110))
    # the ball, low and to the right of centre
    r = S * 0.075
    cx, cy = S * 0.60, S * 0.795
    d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=ball)
    return img.resize((size, size), Image.LANCZOS)


# ---------------------------------------------------------------- direction B: ninety
def ninety(size, ground=NAVY, ink=LIME, dot=(255, 66, 87, 255), rounded_ground=False):
    """The length of a match, set as a bold numeral. No ball, no clip-art."""
    from PIL import ImageFont
    S = size * SS
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    if rounded_ground:
        base = Image.new("RGBA", (S, S), ground)
        img.paste(base, (0, 0), rounded(S, 0.22))
    else:
        img.paste(Image.new("RGBA", (S, S), ground), (0, 0))
    d = ImageDraw.Draw(img)
    font = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSansCondensed-Bold.ttf", int(S * 0.46))
    text = "90"
    box = d.textbbox((0, 0), text, font=font)
    w, h = box[2] - box[0], box[3] - box[1]
    x = (S - w) / 2 - box[0]
    y = (S - h) / 2 - box[1]
    d.text((x, y), text, font=font, fill=ink)
    # the live dot, the one accent
    r = S * 0.045
    cx, cy = S * 0.755, S * 0.315
    d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=dot)
    return img.resize((size, size), Image.LANCZOS)


# ---------------------------------------------------------------- direction C: the centre circle
def centre(size, ground=WHITE, ring=EMERALD, dot=DARK, rounded_ground=False):
    S = size * SS
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    if rounded_ground:
        base = Image.new("RGBA", (S, S), ground)
        img.paste(base, (0, 0), rounded(S, 0.22))
    else:
        img.paste(Image.new("RGBA", (S, S), ground), (0, 0))
    d = ImageDraw.Draw(img)
    w = S * 0.075
    r = S * 0.27
    c = S / 2
    d.ellipse([c - r, c - r, c + r, c + r], outline=ring, width=int(w))
    # the halfway line, cut to the circle
    d.rounded_rectangle([S * 0.13, c - w / 2, S * 0.87, c + w / 2], radius=w / 2, fill=ring)
    # centre spot
    rd = S * 0.058
    d.ellipse([c - rd, c - rd, c + rd, c + rd], fill=dot)
    return img.resize((size, size), Image.LANCZOS)


def preview(mark_fn, path, ground_for_small=WHITE):
    sheet = Image.new("RGBA", (1024, 512), DARK)
    big = mark_fn(384, rounded_ground=True)
    sheet.paste(big, (56, 64), big)
    for i, px in enumerate((96, 72, 48)):
        small = mark_fn(px, rounded_ground=True)
        sheet.paste(small, (520 + i * 150, 232), small)
    sheet.save(path, "PNG")
    print("wrote", os.path.relpath(path, ROOT))


def main():
    goal(1024).save(os.path.join(ART, "icon-a-goal-1024.png"))
    ninety(1024).save(os.path.join(ART, "icon-b-ninety-1024.png"))
    centre(1024).save(os.path.join(ART, "icon-c-centre-1024.png"))
    preview(goal, os.path.join(ART, "icon-a-goal-preview.png"))
    preview(ninety, os.path.join(ART, "icon-b-ninety-preview.png"))
    preview(centre, os.path.join(ART, "icon-c-centre-preview.png"))
    print("done")


if __name__ == "__main__":
    main()
