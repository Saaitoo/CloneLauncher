"""Tạo adaptive icon cho Clone Launcher từ ảnh PNG nền trong suốt.

Cách dùng: python make_icons.py <ảnh nguồn> <thư mục res của app> <thư mục xem trước>
"""
import sys
from pathlib import Path
from PIL import Image, ImageChops, ImageDraw

src, res, preview = Path(sys.argv[1]), Path(sys.argv[2]), Path(sys.argv[3])
preview.mkdir(parents=True, exist_ok=True)

im = Image.open(src).convert("RGBA")
im = im.crop(im.getchannel("A").getbbox())  # bỏ viền trong suốt

# Adaptive icon: canvas 108dp, launcher chỉ chắc chắn hiện vùng tròn 66dp ở giữa.
# Nội dung khá ngang (vành quỹ đạo) nên cho cạnh dài chiếm 62% canvas (~67dp).
CONTENT = 0.60
DENSITIES = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}


def foreground(size: int) -> Image.Image:
    canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    scale = size * CONTENT / max(im.size)
    w, h = round(im.width * scale), round(im.height * scale)
    art = im.resize((w, h), Image.LANCZOS)
    canvas.alpha_composite(art, ((size - w) // 2, (size - h) // 2))
    return canvas


def monochrome(fg: Image.Image) -> Image.Image:
    # Icon theo chủ đề (Android 13+) chỉ dùng kênh alpha. Giữ các phần sáng (thẻ trắng, vành quỹ đạo),
    # khoét các ô màu đậm để icon vẫn có chi tiết thay vì một mảng đặc.
    r, g, b, a = fg.split()
    lum = ImageChops.lighter(ImageChops.lighter(r, g), b)  # kênh sáng nhất
    low = Image.eval(ImageChops.darker(ImageChops.darker(r, g), b), lambda v: 255 if v > 95 else 0)
    keep = ImageChops.multiply(a, low)
    out = Image.new("RGBA", fg.size, (255, 255, 255, 0))
    out.putalpha(keep)
    return out


for name, f in DENSITIES.items():
    size = round(108 * f)
    d = res / f"mipmap-{name}"
    d.mkdir(parents=True, exist_ok=True)
    fg = foreground(size)
    fg.save(d / "ic_launcher_foreground.png", optimize=True)
    monochrome(fg).save(d / "ic_launcher_monochrome.png", optimize=True)

# Logo dùng trong app (màn hình chọn ngôn ngữ).
nodpi = res / "drawable-nodpi"
nodpi.mkdir(parents=True, exist_ok=True)
logo = im.copy()
logo.thumbnail((512, 512), Image.LANCZOS)
logo.save(nodpi / "logo.png", optimize=True)

# Ảnh xem trước: nền gradient như icon thật, cắt theo mặt nạ tròn và vuông bo góc, cùng bản monochrome.
def bg(size: int) -> Image.Image:
    top, bottom = (0x24, 0x4C, 0x8F), (0x0F, 0x1E, 0x3D)
    g = Image.new("RGBA", (size, size))
    px = g.load()
    for y in range(size):
        t = y / (size - 1)
        c = tuple(round(top[i] + (bottom[i] - top[i]) * t) for i in range(3)) + (255,)
        for x in range(size):
            px[x, y] = c
    return g


S = 432
fg = foreground(S)
full = bg(S)
full.alpha_composite(fg)
inner = full.crop((S // 6, S // 6, S - S // 6, S - S // 6))  # vùng 72dp nhìn thấy
sheet = Image.new("RGBA", (inner.width * 3 + 40, inner.height + 20), (40, 40, 40, 255))
for i, shape in enumerate(["circle", "squircle", "mono"]):
    mask = Image.new("L", inner.size, 0)
    dr = ImageDraw.Draw(mask)
    if shape == "circle":
        dr.ellipse((0, 0, *inner.size), fill=255)
        tile = inner
    elif shape == "squircle":
        dr.rounded_rectangle((0, 0, *inner.size), radius=inner.width // 4, fill=255)
        tile = inner
    else:
        dr.ellipse((0, 0, *inner.size), fill=255)
        mono = monochrome(fg).crop((S // 6, S // 6, S - S // 6, S - S // 6))
        tile = Image.new("RGBA", inner.size, (0xD8, 0xE2, 0xFF, 255))
        ink = Image.new("RGBA", inner.size, (0x1B, 0x2A, 0x4A, 255))
        tile.paste(ink, (0, 0), mono.getchannel("A"))
    sheet.paste(tile, (10 + i * (inner.width + 10), 10), mask)
sheet.save(preview / "icon_preview.png")
print("ok", {k: round(108 * v) for k, v in DENSITIES.items()})
