#!/usr/bin/env python3
"""Export ISDM gold icons from the canonical branding image.

Reads branding/isdm-gold-icon.png (canonical; falls back to branding/isdm-gold-icon.jpg) and writes:
  - source/isdm-app/src/main/resources/images/isdm-logo-{16,24,32,48,64,128,256,512}.png
    (transparent, macOS-style padding kept; feeds window icons, Linux hicolor,
    Flatpak icons, macOS .icns via iconutil, and jpackage --icon)
  - source/packaging/icons/isdm.ico (Windows launcher/installer icon, same entry
    sizes as MakeIco.java: 16,20,24,32,40,48,64,256)
  - source/isdm-app/src/main/resources/icons/{hdpi,xhdpi,xxhdpi}/{document,compressed,
    music,video,program,other}.png (per-type tiles in category hues, same canvas
    size and mode as the files they replace)

Run from the repository root:  python branding/export_gold_icons.py
Requires Pillow (pip install pillow).
"""

from PIL import Image, ImageDraw, ImageFilter

ROOT = __import__("pathlib").Path(__file__).resolve().parent.parent
GOLD_PNG = ROOT / "branding" / "isdm-gold-icon.png"
GOLD_JPG = ROOT / "branding" / "isdm-gold-icon.jpg"
IMAGES = ROOT / "source/isdm-app/src/main/resources/images"
ICONS = ROOT / "source/isdm-app/src/main/resources/icons"
ICO_OUT = ROOT / "source/packaging/icons/isdm.ico"

LOGO_SIZES = (16, 24, 32, 48, 64, 128, 256, 512)
ICO_SIZES = (16, 20, 24, 32, 40, 48, 64, 256)
DENSITIES = ("hdpi", "xhdpi", "xxhdpi")

# Category hues from the gold spec (light theme).
TYPE_COLORS = {
    "document": "#2E9E62",
    "compressed": "#7B5BD6",
    "music": "#0EA5E9",
    "video": "#E5484D",
    "program": "#F59E0B",
    "other": "#C9A227",
}


def hex_rgb(s):
    s = s.lstrip("#")
    return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4))


def shade(rgb, toward_black):
    return tuple(round(c * (1 - toward_black)) for c in rgb)


def gold_master():
    """Gold artwork on transparency at 1024px, padding preserved."""
    if GOLD_PNG.exists():
        img = Image.open(GOLD_PNG)
        if img.mode != "RGBA":
            img = img.convert("RGBA")
        return img
    img = Image.open(GOLD_JPG).convert("RGB")
    gray = img.convert("L")
    # Near-white mask, dilated by 1px so the 4-connected flood fill below can cross
    # the diagonal-only links the gold flare leaves (a flood fill straight on the
    # photo misses the white pocket the flare cuts off in the top-right corner).
    # Interior whites like the sparkles stay: they are ringed by dark artwork.
    grown = gray.point(lambda v: 255 if v > 228 else 0, mode="L")
    grown = grown.filter(ImageFilter.MaxFilter(3))
    w, h = img.size
    for seed in [(0, 0), (w - 1, 0), (0, h - 1), (w - 1, h - 1),
                 (w // 2, 0), (w // 2, h - 1), (0, h // 2), (w - 1, h // 2)]:
        ImageDraw.floodfill(grown, seed, 128, thresh=28)
    filled = grown.point(lambda v: 255 if v == 128 else 0, mode="L")
    filled = filled.filter(ImageFilter.MinFilter(3))  # undo the dilation
    alpha = filled.point(lambda v: 0 if v == 255 else 255, mode="L")
    alpha = alpha.filter(ImageFilter.GaussianBlur(1))
    out = img.convert("RGBA")
    out.putalpha(alpha)
    return out


def artwork_crop(img):
    """Square crop around pixels with alpha > 64 (mirrors UiHelper.windowsLogoImage).

    64 cuts the faint outer glow that spreads wider than the artwork; lower thresholds
    measure the glow instead and produce no effective crop (the taskbar-icon bug).
    """
    alpha = img.getchannel("A")
    bbox = alpha.point(lambda v: 255 if v > 64 else 0).getbbox()
    if not bbox:
        return img
    x0, y0, x1, y1 = bbox
    side = max(x1 - x0, y1 - y0)
    cx, cy = (x0 + x1) // 2, (y0 + y1) // 2
    left = min(max(cx - side // 2, 0), img.width - side)
    top = min(max(cy - side // 2, 0), img.height - side)
    return img.crop((left, top, left + side, top + side))


def export_logos(master):
    for size in LOGO_SIZES:
        out = master.resize((size, size), Image.LANCZOS)
        path = IMAGES / f"isdm-logo-{size}.png"
        out.save(path, optimize=True)
        print(f"wrote {path.relative_to(ROOT)}")


def export_ico(master):
    art = artwork_crop(master.resize((512, 512), Image.LANCZOS))
    biggest = art.resize((256, 256), Image.LANCZOS)
    # Pillow scales the 256px source down for each entry (BMP under 256, PNG at 256).
    biggest.save(ICO_OUT, sizes=[(s, s) for s in ICO_SIZES])
    print(f"wrote {ICO_OUT.relative_to(ROOT)}")


def draw_glyph(d, kind, cx, cy, r, white, hue):
    if kind == "video":  # play triangle
        d.polygon([(cx - 0.30 * r, cy - 0.45 * r), (cx - 0.30 * r, cy + 0.45 * r),
                   (cx + 0.50 * r, cy)], fill=white)
    elif kind == "music":  # eighth note
        d.ellipse([cx - 0.43 * r, cy + 0.13 * r, cx + 0.13 * r, cy + 0.57 * r], fill=white)
        d.rectangle([cx - 0.02 * r, cy - 0.50 * r, cx + 0.12 * r, cy + 0.35 * r], fill=white)
        d.polygon([(cx + 0.05 * r, cy - 0.50 * r), (cx + 0.48 * r, cy - 0.38 * r),
                   (cx + 0.48 * r, cy - 0.12 * r), (cx + 0.12 * r, cy - 0.22 * r)], fill=white)
    elif kind == "document":  # page with folded corner and text lines
        d.rounded_rectangle([cx - 0.34 * r, cy - 0.50 * r, cx + 0.34 * r, cy + 0.50 * r],
                            radius=max(2, int(r * 0.08)), fill=white)
        d.polygon([(cx + 0.34 * r, cy - 0.50 * r), (cx + 0.06 * r, cy - 0.50 * r),
                   (cx + 0.34 * r, cy - 0.22 * r)], fill=hue)
        for i, yy in enumerate((-0.02, 0.18)):
            d.rectangle([cx - 0.20 * r, (cy + yy * r), cx + 0.20 * r, (cy + yy * r) + max(2, int(r * 0.07))],
                        fill=hue)
    elif kind == "compressed":  # case with zipper
        d.rounded_rectangle([cx - 0.42 * r, cy - 0.36 * r, cx + 0.42 * r, cy + 0.50 * r],
                            radius=max(2, int(r * 0.10)), fill=white)
        d.rectangle([cx - 0.05 * r, cy - 0.36 * r, cx + 0.05 * r, cy + 0.28 * r], fill=hue)
        d.ellipse([cx - 0.11 * r, cy + 0.24 * r, cx + 0.11 * r, cy + 0.46 * r], fill=hue)
    elif kind == "program":  # terminal prompt
        d.line([cx - 0.36 * r, cy - 0.20 * r, cx - 0.06 * r, cy,
                cx - 0.36 * r, cy + 0.20 * r], fill=white, width=max(2, int(r * 0.14)), joint="curve")
        d.rectangle([cx + 0.06 * r, cy + 0.14 * r, cx + 0.40 * r, cy + 0.28 * r], fill=white)
    else:  # down arrow
        d.rectangle([cx - 0.14 * r, cy - 0.52 * r, cx + 0.14 * r, cy + 0.08 * r], fill=white)
        d.polygon([(cx - 0.42 * r, cy + 0.06 * r), (cx + 0.42 * r, cy + 0.06 * r),
                   (cx, cy + 0.56 * r)], fill=white)


def export_type_icons():
    white = (255, 255, 255, 255)
    for density in DENSITIES:
        for kind, color in TYPE_COLORS.items():
            path = ICONS / density / f"{kind}.png"
            old = Image.open(path)
            size = old.size[0]
            hue = hex_rgb(color) + (255,)
            canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
            d = ImageDraw.Draw(canvas)
            pad = max(1, size // 24)
            rim = max(2, size // 28)
            d.ellipse([pad, pad, size - pad, size - pad], fill=hue,
                      outline=shade(hex_rgb(color), 0.15) + (255,), width=rim)
            r = (size - 2 * pad) / 2
            draw_glyph(d, kind, size / 2, size / 2, r * 0.92, white, hue)
            if old.mode == "RGB":
                canvas = Image.alpha_composite(
                    Image.new("RGBA", canvas.size, (255, 255, 255, 255)), canvas).convert("RGB")
            canvas.save(path, optimize=True)
            print(f"wrote {path.relative_to(ROOT)}")


def main():
    master = gold_master()
    export_logos(master)
    export_ico(master)
    export_type_icons()


if __name__ == "__main__":
    main()
