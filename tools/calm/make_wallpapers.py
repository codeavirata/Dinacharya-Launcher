#!/usr/bin/env python3
"""Draws the calm wallpapers that the site serves (server/public/calm/*.jpg). Run it once; the pictures are committed.

    python3 tools/calm/make_wallpapers.py

Each picture is smooth gradients and soft layered shapes, with a whisper of noise so there is no banding. Portrait, 1080 x 2400.
Then run tools/calm/manifest.py to write the list the app reads.
"""
import math
import os
import sys

import numpy as np
from PIL import Image, ImageFilter

W, H = 540, 1200            # drawn small, then scaled up: the shapes are soft, so nothing is lost
OUT_W, OUT_H = 1080, 2400
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "server", "public", "calm")


def hexc(h):
    h = h.lstrip("#")
    return np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)], dtype=np.float32)


def vgrad(stops):
    """A vertical gradient through (position 0..1, colour) stops."""
    y = np.linspace(0, 1, H, dtype=np.float32)
    img = np.zeros((H, W, 3), np.float32)
    pos = [s[0] for s in stops]
    for c in range(3):
        col = np.interp(y, pos, [hexc(s[1])[c] for s in stops])
        img[:, :, c] = col[:, None]
    return img


def ridge(seed, base, amp, waves=4, scale=1.0):
    """The height (in pixels from the top) of a soft ridge along the width."""
    rng = np.random.RandomState(seed)
    x = np.linspace(0, 1, W, dtype=np.float32)
    y = np.full(W, base * H, np.float32)
    for k in range(waves):
        f = (k + 1) * 1.15 * scale + rng.rand() * 0.6
        a = amp * H / (1.0 + k * 1.35)
        y += a * np.sin(2 * math.pi * f * x + rng.rand() * 6.28)
    return y


def fill_below(img, edge, colour, alpha=1.0):
    """Paints the area under a ridge, with a soft one-pixel edge."""
    yy = np.arange(H, dtype=np.float32)[:, None]
    cover = np.clip(yy - edge[None, :], 0, 1)[:, :, None] * alpha
    img[:] = img * (1 - cover) + colour[None, None, :] * cover


def glow(img, cx, cy, r, colour, strength):
    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
    d = np.sqrt((xx - cx * W) ** 2 + (yy - cy * H) ** 2) / (r * W)
    a = np.clip(1 - d, 0, 1) ** 2.2 * strength
    img[:] = img * (1 - a[:, :, None]) + colour[None, None, :] * a[:, :, None]


def disc(img, cx, cy, r, colour, soft=1.5):
    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
    d = np.sqrt((xx - cx * W) ** 2 + (yy - cy * H) ** 2)
    a = np.clip((r * W - d) / soft + 0.5, 0, 1)
    img[:] = img * (1 - a[:, :, None]) + colour[None, None, :] * a[:, :, None]


def save(img, name, seed):
    rng = np.random.RandomState(seed)
    big = Image.fromarray(np.clip(img, 0, 255).astype(np.uint8)).resize((OUT_W, OUT_H), Image.LANCZOS)
    arr = np.asarray(big).astype(np.int16)
    arr += rng.randint(-1, 2, size=arr.shape[:2])[:, :, None]   # a whisper of noise against banding
    big = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8))
    path = os.path.join(OUT, name + ".jpg")
    big.save(path, "JPEG", quality=86, optimize=True, progressive=True)
    print(name, os.path.getsize(path))


def meadow():
    img = vgrad([(0, "#cfe6f2"), (0.45, "#e9f1e4"), (1, "#bcd8a8")])
    glow(img, 0.7, 0.2, 0.7, hexc("#fff6d8"), 0.35)
    for i, (b, a, col) in enumerate([(0.62, 0.035, "#a9cf94"), (0.72, 0.04, "#8dbd7c"), (0.84, 0.03, "#6fa564")]):
        fill_below(img, ridge(10 + i, b, a, 3), hexc(col))
    save(img, "meadow", 1)


def harbour():
    img = vgrad([(0, "#2c2a55"), (0.30, "#8a5a7e"), (0.52, "#f0a574"), (0.53, "#27304f"), (1, "#0f1527")])
    glow(img, 0.5, 0.52, 0.55, hexc("#ffc98f"), 0.55)
    yy = np.arange(H)[:, None]
    for i, x in enumerate(np.linspace(0.2, 0.8, 6)):
        w = 6 + 7 * (i % 3)
        band = np.exp(-((np.arange(W)[None, :] - x * W) ** 2) / (2 * w * w)) * np.clip((yy - 0.53 * H) / (0.3 * H), 0, 1) ** 0.6
        img[:] = img + band[:, :, None] * hexc("#ffb27a")[None, None, :] * 0.09
    fill_below(img, ridge(21, 0.515, 0.012, 3), hexc("#1d2340"), 0.0)
    save(img, "harbour", 2)


def mountains():
    img = vgrad([(0, "#dfeaf3"), (0.5, "#f4efe6"), (1, "#c8d5e3")])
    glow(img, 0.3, 0.3, 0.8, hexc("#ffffff"), 0.45)
    cols = ["#c9d6e6", "#a9bdd4", "#8aa3c1", "#6a86a8", "#506c8e"]
    for i, c in enumerate(cols):
        fill_below(img, ridge(30 + i, 0.46 + i * 0.1, 0.04 - i * 0.004, 5, 1.1 + i * 0.25), hexc(c))
    save(img, "mountains", 3)


def forest():
    img = vgrad([(0, "#1d3a3a"), (0.5, "#2f5a50"), (1, "#0e2422")])
    glow(img, 0.5, 0.35, 0.8, hexc("#9fd1b8"), 0.22)
    for i, c in enumerate(["#3d7266", "#2c5c50", "#1f4740", "#143430"]):
        fill_below(img, ridge(40 + i, 0.55 + i * 0.1, 0.03, 6, 1.4 + i * 0.5), hexc(c), 0.92)
    save(img, "forest", 4)


def moonrise():
    img = vgrad([(0, "#070c1b"), (0.45, "#14223f"), (0.6, "#26405f"), (0.61, "#0d1830"), (1, "#060b18")])
    glow(img, 0.5, 0.34, 0.6, hexc("#9db8e0"), 0.28)
    disc(img, 0.5, 0.34, 0.085, hexc("#f4f1e6"))
    yy = np.arange(H)[:, None]
    for i in range(7):
        w = 4 + i * 3
        band = np.exp(-((np.arange(W)[None, :] - 0.5 * W) ** 2) / (2 * (w * 2.2) ** 2)) * np.clip((yy - 0.61 * H) / (0.12 * H), 0, 1) * np.clip(1 - (yy - 0.61 * H) / (0.3 * H), 0, 1)
        img[:] = img + band[:, :, None] * hexc("#d6e0f0")[None, None, :] * 0.045
    rng = np.random.RandomState(5)
    for _ in range(60):
        x, y = rng.rand(), rng.rand() * 0.38
        disc(img, x, y, 0.0016 + rng.rand() * 0.0016, hexc("#e8eefc"), 1.2)
    save(img, "moonrise", 5)


def paper():
    img = vgrad([(0, "#f6ecdc"), (0.6, "#f1e3ce"), (1, "#e6d2b6")])
    disc(img, 0.5, 0.62, 0.17, hexc("#ecc3a0"), 6)
    glow(img, 0.5, 0.62, 0.5, hexc("#f4d5b8"), 0.35)
    save(img, "paper", 6)


def coast():
    img = vgrad([(0, "#dff1ef"), (0.38, "#b7e0dc"), (0.55, "#6fb8b4"), (0.78, "#4a9ca0"), (1, "#e8dcc2")])
    fill_below(img, ridge(61, 0.80, 0.012, 3, 1.0), hexc("#efe3c8"))
    fill_below(img, ridge(62, 0.835, 0.01, 3, 1.3), hexc("#e4d5b4"), 0.9)
    glow(img, 0.25, 0.12, 0.7, hexc("#ffffff"), 0.4)
    save(img, "coast", 7)


def aurora():
    img = vgrad([(0, "#06101c"), (0.5, "#0b1d2e"), (1, "#050a14")])
    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
    for i, (col, cy, s) in enumerate([("#2fd3a3", 0.30, 0.5), ("#7a6cf0", 0.42, 0.4), ("#4fb8ff", 0.22, 0.3)]):
        wave = cy * H + 0.07 * H * np.sin(2 * math.pi * (xx / W * (1.0 + 0.3 * i) + 0.2 * i)) + 0.03 * H * np.sin(2 * math.pi * xx / W * 3 + i)
        a = np.exp(-((yy - wave) ** 2) / (2 * (0.07 * H) ** 2)) * s * 0.55
        img[:] = img * (1 - a[:, :, None]) + hexc(col)[None, None, :] * a[:, :, None]
    fill_below(img, ridge(71, 0.9, 0.02, 4, 1.2), hexc("#04070d"))
    save(img, "aurora", 8)


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for f in (meadow, harbour, mountains, forest, moonrise, paper, coast, aurora):
        f()
