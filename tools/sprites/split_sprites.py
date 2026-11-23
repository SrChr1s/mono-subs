#!/usr/bin/env python3
"""Separa las 12 poses del sprite sheet del mono (PNG con alfa real) y exporta cada una como WebP.

La hoja ya viene con transparencia, así que no hay que quitar fondo: se etiquetan los componentes
conectados del canal alfa y cada uno se asigna a la celda de la grilla 4x3 donde cae su centro de
masa (un pie o una cola que cruzan el límite de la celda viajan con su mono; monedas, zZ y paneles
quedan con el suyo).

Uso:
    python split_sprites.py [--sheet RUTA] [--out DIR] [--size 512] [--preview DIR]

Requiere: pillow, numpy, scipy
"""
import argparse
from pathlib import Path

import numpy as np
from PIL import Image
from scipy import ndimage

COLS, ROWS = 4, 3
POSES = [
    "wave", "celebrate", "thinking", "confused",
    "saving", "analyzing", "rich", "broke",
    "shopping", "sleeping", "sitting", "presenting",
]

ROOT = Path(__file__).resolve().parents[2]
DEFAULT_SHEET = ROOT / "assets" / "ElevenLabs_image_seedream-5-5_Create a profes_2026-11-17T16_50_24 (1).png"
DEFAULT_OUT = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi"

ALPHA_MIN = 8     # alfa (0-255) a partir del cual un píxel cuenta como contenido
LINK_PX = 6       # px de dilatación para unir fragmentos del mismo objeto (a la resolución de la hoja)


def split_poses(rgba: np.ndarray) -> list[Image.Image]:
    h, w = rgba.shape[:2]
    cw, ch = w / COLS, h / ROWS
    lab, n = ndimage.label(ndimage.binary_dilation(rgba[..., 3] > ALPHA_MIN, iterations=LINK_PX))

    cell_masks = [np.zeros((h, w), dtype=bool) for _ in range(COLS * ROWS)]
    for k in range(1, n + 1):
        mask = lab == k
        cy, cx = ndimage.center_of_mass(mask)
        cell_masks[min(int(cy // ch), ROWS - 1) * COLS + min(int(cx // cw), COLS - 1)] |= mask

    poses = []
    for idx, mask in enumerate(cell_masks):
        if not mask.any():
            raise SystemExit(f"La celda {idx} ({POSES[idx]}) quedó vacía.")
        # El dilatado solo sirve para agrupar: el recorte se hace con el alfa original.
        content = mask & (rgba[..., 3] > 0)
        ys, xs = np.where(content)
        sl = (slice(ys.min(), ys.max() + 1), slice(xs.min(), xs.max() + 1))
        crop = rgba[sl].copy()
        crop[..., 3] = np.where(mask[sl], crop[..., 3], 0)
        poses.append(Image.fromarray(crop, "RGBA"))
    return poses


def resize_premultiplied(img: Image.Image, size: tuple[int, int]) -> Image.Image:
    """Reduce sin halos oscuros: interpolar color y alfa por separado mezcla el RGB de los píxeles
    transparentes (que suele ser negro) con el del borde."""
    a = np.asarray(img).astype(np.float32)
    alpha = a[..., 3:4] / 255.0
    pre = Image.fromarray(np.dstack([a[..., :3] * alpha, a[..., 3:4]]).astype(np.uint8), "RGBA")
    p = np.asarray(pre.resize(size, Image.LANCZOS)).astype(np.float32)
    al = p[..., 3:4] / 255.0
    rgb = np.where(al > 0, p[..., :3] / np.maximum(al, 1e-4), 0)
    return Image.fromarray(np.dstack([rgb, p[..., 3:4]]).clip(0, 255).astype(np.uint8), "RGBA")


def to_square(img: Image.Image, size: int, pad_ratio: float = 0.04) -> Image.Image:
    side = int(max(img.size) * (1 + 2 * pad_ratio))
    canvas = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    canvas.paste(img, ((side - img.width) // 2, (side - img.height) // 2))
    return resize_premultiplied(canvas, (size, size))


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--sheet", type=Path, default=DEFAULT_SHEET)
    ap.add_argument("--out", type=Path, default=DEFAULT_OUT)
    ap.add_argument("--size", type=int, default=512)
    ap.add_argument("--preview", type=Path, default=None,
                    help="Si se indica, guarda contact sheets sobre fondo claro y oscuro para revisión")
    args = ap.parse_args()

    rgba = np.asarray(Image.open(args.sheet).convert("RGBA"))
    args.out.mkdir(parents=True, exist_ok=True)

    results = []
    for name, pose in zip(POSES, split_poses(rgba)):
        sprite = to_square(pose, args.size)
        sprite.save(args.out / f"mono_{name}.webp", "WEBP", quality=92, method=6)
        results.append(sprite)
        print(f"mono_{name}.webp  ({pose.width}x{pose.height} px de origen)")

    if args.preview:
        args.preview.mkdir(parents=True, exist_ok=True)
        t = 300
        for label, color in (("light", (246, 251, 244, 255)), ("dark", (28, 32, 30, 255))):
            grid = Image.new("RGBA", (COLS * t, ROWS * t), color)
            for i, s in enumerate(results):
                r, c = divmod(i, COLS)
                grid.alpha_composite(s.resize((t, t), Image.LANCZOS), (c * t, r * t))
            grid.convert("RGB").save(args.preview / f"contact_{label}.png")


if __name__ == "__main__":
    main()
