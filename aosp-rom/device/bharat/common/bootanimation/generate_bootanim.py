#!/usr/bin/env python3
"""
Bharat OS 2.0 • Tiranga Edition — Flashable AOSP bootanimation.zip Generator
Creates an official Android-compliant uncompressed (ZIP_STORED) bootanimation.zip
with part0 (intro reveal) and part1 (seamless Tiranga Liquid Ring & Ashoka Chakra loop).
"""
import io
import math
import os
import struct
import zipfile
import zlib

WIDTH = 360
HEIGHT = 640
FPS = 60

try:
    from PIL import Image, ImageDraw, ImageFont
    HAS_PIL = True
except ImportError:
    HAS_PIL = False


def render_frame_pil(phase: float, intro_t: float) -> bytes:
    img = Image.new("RGB", (WIDTH, HEIGHT), (4, 6, 11))
    draw = ImageDraw.Draw(img)
    cx, cy = WIDTH // 2, int(HEIGHT * 0.44)
    scale = 0.45 + 0.55 * intro_t
    alpha_f = min(1.0, max(0.0, intro_t))

    # Ambient Tiranga radial glow rings
    for i in range(6, 0, -1):
        r = int((76 + i * 16) * scale)
        glow_c = (
            int(255 * 0.08 * alpha_f),
            int(153 * 0.08 * alpha_f),
            int(51 * 0.12 * alpha_f),
        )
        draw.ellipse((cx - r, cy - r, cx + r, cy + r), outline=glow_c, width=2)

    # Rotating 3-arc Liquid Tiranga Ring (Saffron, Crisp White, India Green)
    r_outer = int(84 * scale)
    start_deg = int((phase * 360.0) % 360)
    arcs = [
        (start_deg, start_deg + 112, (int(255 * alpha_f), int(153 * alpha_f), int(51 * alpha_f))),
        (start_deg + 120, start_deg + 232, (int(242 * alpha_f), int(246 * alpha_f), int(255 * alpha_f))),
        (start_deg + 240, start_deg + 352, (int(19 * alpha_f), int(168 * alpha_f), int(68 * alpha_f))),
    ]
    for a0, a1, col in arcs:
        draw.arc((cx - r_outer, cy - r_outer, cx + r_outer, cy + r_outer), a0, a1, fill=col, width=10)

    # Inner Ashoka Chakra (24 spokes) rotating smoothly
    r_chakra = int(42 * scale)
    chakra_col = (int(56 * alpha_f), int(189 * alpha_f), int(248 * alpha_f))
    draw.ellipse((cx - r_chakra, cy - r_chakra, cx + r_chakra, cy + r_chakra), outline=chakra_col, width=3)
    for k in range(24):
        ang = math.radians(k * 15.0 - phase * 180.0)
        x1 = cx + int(math.cos(ang) * (r_chakra - 2))
        y1 = cy + int(math.sin(ang) * (r_chakra - 2))
        draw.line((cx, cy, x1, y1), fill=chakra_col, width=1)
    draw.ellipse((cx - 5, cy - 5, cx + 5, cy + 5), fill=chakra_col)

    # Clean "BHARAT OS" & "2.0 • TIRANGA EDITION" text
    try:
        font_lg = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 30)
        font_sm = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSansMono-Bold.ttf", 12)
    except Exception:
        font_lg = ImageFont.load_default()
        font_sm = ImageFont.load_default()

    txt_col = (int(255 * alpha_f), int(255 * alpha_f), int(255 * alpha_f))
    sub_col = (int(255 * alpha_f), int(178 * alpha_f), int(102 * alpha_f))
    draw.text((cx, int(HEIGHT * 0.66)), "BHARAT OS", fill=txt_col, font=font_lg, anchor="mm")
    draw.text((cx, int(HEIGHT * 0.715)), "2.0 • TIRANGA EDITION", fill=sub_col, font=font_sm, anchor="mm")
    draw.text((cx, int(HEIGHT * 0.90)), "ANDROID 17 CORE • 120Hz", fill=(110, 128, 156), font=font_sm, anchor="mm")

    buf = io.BytesIO()
    img.save(buf, format="PNG", optimize=True)
    return buf.getvalue()


def encode_png_rgb(w: int, h: int, rgb_bytes: bytes) -> bytes:
    def chunk(ctype: bytes, data: bytes) -> bytes:
        c = ctype + data
        return struct.pack("!I", len(data)) + c + struct.pack("!I", zlib.crc32(c) & 0xFFFFFFFF)

    raw = bytearray()
    stride = w * 3
    for y in range(h):
        raw.append(0)
        raw.extend(rgb_bytes[y * stride : (y + 1) * stride])
    ihdr = struct.pack("!IIBBBBB", w, h, 8, 2, 0, 0, 0)
    return b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", zlib.compress(bytes(raw), 6)) + chunk(b"IEND", b"")


def render_frame_fallback(phase: float, intro_t: float) -> bytes:
    w, h = 180, 320
    cx, cy = w // 2, int(h * 0.45)
    buf = bytearray([4, 6, 11] * (w * h))
    r_mid = 44.0 * (0.45 + 0.55 * intro_t)
    for y in range(cy - 60, cy + 60):
        for x in range(cx - 60, cx + 60):
            dx, dy = x - cx, y - cy
            dist = math.hypot(dx, dy)
            if abs(dist - r_mid) <= 4.5:
                ang = (math.degrees(math.atan2(dy, dx)) + 360.0 - phase * 360.0) % 360.0
                if ang < 120:
                    col = (int(255 * intro_t), int(153 * intro_t), int(51 * intro_t))
                elif ang < 240:
                    col = (int(240 * intro_t), int(244 * intro_t), int(255 * intro_t))
                else:
                    col = (int(19 * intro_t), int(168 * intro_t), int(68 * intro_t))
                idx = (y * w + x) * 3
                buf[idx : idx + 3] = bytes(col)
    return encode_png_rgb(w, h, bytes(buf))


def main():
    out_dir = os.path.dirname(os.path.abspath(__file__))
    zip_path = os.path.join(out_dir, "bootanimation.zip")
    render = render_frame_pil if HAS_PIL else render_frame_fallback
    desc_w, desc_h = (WIDTH, HEIGHT) if HAS_PIL else (180, 320)

    desc = f"{desc_w} {desc_h} {FPS}\np 1 0 part0\np 0 0 part1\n"
    with zipfile.ZipFile(zip_path, "w", compression=zipfile.ZIP_STORED) as zf:
        zf.writestr("desc.txt", desc.encode("utf-8"))
        # part0: 24-frame smooth scale/fade intro
        for i in range(24):
            t = (i + 1) / 24.0
            zf.writestr(f"part0/{i:04d}.png", render(phase=i / 24.0, intro_t=t))
        # part1: 24-frame seamless rotating Tiranga ring loop
        for i in range(24):
            zf.writestr(f"part1/{i:04d}.png", render(phase=i / 24.0, intro_t=1.0))

    size_kb = os.path.getsize(zip_path) / 1024.0
    print(f"Generated {zip_path} ({size_kb:.1f} KB, PIL={HAS_PIL}, ZIP_STORED)")


if __name__ == "__main__":
    main()
