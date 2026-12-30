#!/usr/bin/env python3
"""
Bharat OS 3.0 — "1857 Sepoy Mutiny Edition" Flashable AOSP bootanimation.zip Generator
Pure dark screen -> Glowing Metallic Gold "Bharat OS" with rising golden fire sparks
-> compact 120Hz liquid loading bar directly underneath (ZIP_STORED compliant).
"""
import io
import math
import os
import zipfile
from PIL import Image, ImageDraw, ImageFont

WIDTH = 360
HEIGHT = 640
FPS = 60


def render_frame(phase: float, intro_t: float) -> bytes:
    img = Image.new("RGB", (WIDTH, HEIGHT), (4, 3, 5))
    draw = ImageDraw.Draw(img)
    cx, cy = WIDTH // 2, int(HEIGHT * 0.48)
    a = min(1.0, max(0.0, intro_t))

    # Subtle golden warm radial halo behind "Bharat OS"
    for r_i in range(6, 0, -1):
        r = 35 + r_i * 18
        glow = (int(42 * a * (1 - r_i / 8)), int(28 * a * (1 - r_i / 8)), int(10 * a * (1 - r_i / 8)))
        draw.ellipse((cx - r, cy - r // 2, cx + r, cy + r // 2), fill=glow)

    # Rising golden fire sparks
    for i in range(28):
        seed = (i * 73 + 17) % 100
        lt = (phase * (0.7 + (seed % 4) * 0.15) + seed / 100.0) % 1.0
        x = int(((seed * 37) % 100) / 100.0 * WIDTH + math.sin(lt * 6.28 + i) * 14)
        y = int(HEIGHT * (1.02 - lt * 1.08))
        spark_a = min(1.0, (lt / 0.15) if lt < 0.15 else ((1.0 - lt) / 0.22 if lt > 0.78 else 1.0)) * a
        rad = max(1, int(2.6 * (1.0 - lt * 0.4)))
        col = (int(255 * spark_a), int(208 * spark_a), int(92 * spark_a))
        draw.ellipse((x - rad, y - rad, x + rad, y + rad), fill=col)

    try:
        font_lg = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSerif-Bold.ttf", 40)
        font_sm = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSansMono-Bold.ttf", 11)
    except Exception:
        font_lg = ImageFont.load_default()
        font_sm = ImageFont.load_default()

    gold = (int(238 * a), int(196 * a), int(86 * a))
    sub = (int(212 * a), int(175 * a), int(55 * a))
    draw.text((cx, cy - 16), "Bharat OS", fill=gold, font=font_lg, anchor="mm")

    # Compact sleek liquid loading bar right underneath "Bharat OS"
    bar_w, bar_h = 152, 6
    bx0, by0 = cx - bar_w // 2, cy + 24
    draw.rounded_rectangle((bx0, by0, bx0 + bar_w, by0 + bar_h), radius=3, fill=(32, 26, 20))
    fill_w = max(10, int(bar_w * (intro_t if intro_t < 1.0 else (0.35 + 0.65 * abs(math.sin(phase * math.pi))))))
    draw.rounded_rectangle((bx0, by0, bx0 + fill_w, by0 + bar_h), radius=3, fill=gold)

    draw.text((cx, cy + 48), "3.0 • 1857 SEPOY MUTINY EDITION", fill=sub, font=font_sm, anchor="mm")

    buf = io.BytesIO()
    img.save(buf, format="PNG", optimize=True)
    return buf.getvalue()


def main():
    out_dir = os.path.dirname(os.path.abspath(__file__))
    zip_path = os.path.join(out_dir, "bootanimation.zip")
    desc = f"{WIDTH} {HEIGHT} {FPS}\np 1 0 part0\np 0 0 part1\n"
    with zipfile.ZipFile(zip_path, "w", compression=zipfile.ZIP_STORED) as zf:
        zf.writestr("desc.txt", desc.encode("utf-8"))
        for i in range(24):
            zf.writestr(f"part0/{i:04d}.png", render_frame(phase=i / 24.0, intro_t=(i + 1) / 24.0))
        for i in range(24):
            zf.writestr(f"part1/{i:04d}.png", render_frame(phase=i / 24.0, intro_t=1.0))
    print(f"Generated 3.0 bootanimation.zip ({os.path.getsize(zip_path)/1024:.1f} KB, ZIP_STORED)")


if __name__ == "__main__":
    main()
