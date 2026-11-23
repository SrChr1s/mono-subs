#!/usr/bin/env python3
"""Genera el ícono del launcher y el logo del splash a partir de los logos con alfa de assets/.

Salidas (en app/src/main/res/drawable-nodpi):
  ic_launcher_foreground.png   capa de primer plano del ícono adaptativo (108dp @ xxxhdpi)
  ic_launcher_monochrome.png   capa monocromática (themed icons)
  splash_logo.webp             logo circular para el splash (Android 12+)
y assets/brand/play_store_icon_512.png (ícono completo para la ficha de Play Store).

Uso: python make_icon.py [--icon RUTA] [--splash RUTA]
Requiere: pillow, numpy
"""
import argparse
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi"
BRAND = ROOT / "assets" / "brand"
DEFAULT_ICON = ROOT / "assets" / "ElevenLabs_image_seedream-5-5_vamos a generar_2026-11-17T17_00_54.png"
DEFAULT_SPLASH = ROOT / "assets" / "ElevenLabs_image_seedream-5-5_vamos a generar_2026-11-17T17_00_55.png"

CANVAS = 432            # 108dp @ xxxhdpi
SAFE_FRACTION = 0.58    # ancho del logo respecto del lienzo (zona segura = 66/108 = 0.61; la silueta no es un cuadrado)
ICON_BG = (214, 240, 211)  # debe coincidir con @color/ic_launcher_background
SPLASH_CIRCLE = 2 / 3   # el sistema recorta el ícono del splash a un círculo de 2/3 del lienzo


def trim(img: Image.Image) -> Image.Image:
    a = np.asarray(img)[..., 3]
    ys, xs = np.where(a > 8)
    return img.crop((xs.min(), ys.min(), xs.max() + 1, ys.max() + 1))


def fit(img: Image.Image, box: int) -> Image.Image:
    """Escala img para que su lado mayor mida `box`, interpolando con alfa premultiplicado."""
    s = box / max(img.size)
    size = (round(img.width * s), round(img.height * s))
    a = np.asarray(img).astype(np.float32)
    al = a[..., 3:4] / 255.0
    pre = Image.fromarray(np.dstack([a[..., :3] * al, a[..., 3:4]]).astype(np.uint8), "RGBA")
    p = np.asarray(pre.resize(size, Image.LANCZOS)).astype(np.float32)
    pa = p[..., 3:4] / 255.0
    rgb = np.where(pa > 0, p[..., :3] / np.maximum(pa, 1e-4), 0)
    return Image.fromarray(np.dstack([rgb, p[..., 3:4]]).clip(0, 255).astype(np.uint8), "RGBA")


def centered(img: Image.Image, canvas: int) -> Image.Image:
    out = Image.new("RGBA", (canvas, canvas), (0, 0, 0, 0))
    out.alpha_composite(img, ((canvas - img.width) // 2, (canvas - img.height) // 2))
    return out


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--icon", type=Path, default=DEFAULT_ICON)
    ap.add_argument("--splash", type=Path, default=DEFAULT_SPLASH)
    args = ap.parse_args()
    RES.mkdir(parents=True, exist_ok=True)
    BRAND.mkdir(parents=True, exist_ok=True)

    # --- Ícono adaptativo ---
    logo = fit(trim(Image.open(args.icon).convert("RGBA")), round(CANVAS * SAFE_FRACTION))
    fg = centered(logo, CANVAS)
    fg.save(RES / "ic_launcher_foreground.png")

    # Monocromo: solo importa el alfa. Lo oscuro (pelaje, billetera) más opaco, lo claro (cara) más translúcido.
    a = np.asarray(fg).astype(np.float32)
    lum = a[..., :3].max(axis=2) / 255.0
    mono = np.zeros_like(a)
    mono[..., :3] = 255
    mono[..., 3] = a[..., 3] * np.clip(1.3 - 1.1 * lum, 0.4, 1.0)
    Image.fromarray(mono.astype(np.uint8), "RGBA").save(RES / "ic_launcher_monochrome.png")

    # Ícono completo para la tienda: fondo + logo (la tienda aplica su propia máscara).
    store = Image.new("RGBA", (512, 512), ICON_BG + (255,))
    store.alpha_composite(centered(fit(trim(Image.open(args.icon).convert("RGBA")), round(512 * 0.78)), 512))
    store.convert("RGB").save(BRAND / "play_store_icon_512.png")

    # --- Splash: el círculo del logo ocupa 2/3 del lienzo para que el recorte del sistema no lo corte ---
    circle = trim(Image.open(args.splash).convert("RGBA"))
    side = 768
    centered(fit(circle, round(side * SPLASH_CIRCLE)), side).save(RES / "splash_logo.webp", "WEBP", quality=92, method=6)

    # Vista previa con máscara circular (zona segura) para revisar el encuadre.
    prev = Image.new("RGBA", (CANVAS, CANVAS), ICON_BG + (255,))
    prev.alpha_composite(fg)
    ImageDraw.Draw(prev).ellipse([(CANVAS - 288) // 2] * 2 + [(CANVAS + 288) // 2] * 2, outline=(255, 0, 0, 255), width=2)
    prev.convert("RGB").save(BRAND / "_preview_safe_zone.png")
    print("ic_launcher_foreground.png, ic_launcher_monochrome.png, splash_logo.webp, brand/play_store_icon_512.png")


if __name__ == "__main__":
    main()
