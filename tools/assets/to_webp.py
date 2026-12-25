#!/usr/bin/env python3
"""Copy an asset tree, storing each PNG as lossless WebP (under its .png name) when that is smaller.

Usage: python3 tools/assets/to_webp.py <from-dir> <to-dir>
"""
from __future__ import annotations

import io
import shutil
import sys
from multiprocessing import Pool
from pathlib import Path

try:
    from PIL import Image
except ImportError:
    raise SystemExit("to_webp.py needs Pillow: python3 -m pip install pillow")

PNG = b"\x89PNG\r\n\x1a\n"
COLOUR_CHUNKS = (b"gAMA", b"cHRM", b"iCCP")


def has_colour_chunk(data: bytes) -> bool:
    head = data[: data.find(b"IDAT")]
    return any(chunk in head for chunk in COLOUR_CHUNKS)


def smaller(data: bytes) -> bytes:
    if not data.startswith(PNG) or has_colour_chunk(data) or data[24] == 16:
        return data
    pixels = Image.open(io.BytesIO(data)).convert("RGBA")
    out = io.BytesIO()
    pixels.save(out, "WEBP", lossless=True, quality=100, method=4, exact=True)
    webp = out.getvalue()
    if len(webp) >= len(data):
        return data
    if Image.open(io.BytesIO(webp)).convert("RGBA").tobytes() != pixels.tobytes():
        raise ValueError("WebP changed pixels")
    return webp


def convert(job: tuple[Path, Path]) -> tuple[int, int]:
    source, target = job
    data = source.read_bytes()
    result = smaller(data) if source.suffix == ".png" else data
    target.write_bytes(result)
    return len(data), len(result)


def main() -> None:
    source, target = Path(sys.argv[1]), Path(sys.argv[2])
    if target.exists():
        shutil.rmtree(target)
    jobs = []
    for path in sorted(source.rglob("*")):
        out = target / path.relative_to(source)
        if path.is_dir():
            out.mkdir(parents=True, exist_ok=True)
        else:
            out.parent.mkdir(parents=True, exist_ok=True)
            jobs.append((path, out))
    with Pool() as pool:
        sizes = pool.map(convert, jobs, chunksize=64)
    print(f"{len(jobs)} files, {sum(a for a, _ in sizes) / 1e6:.1f} MB in, {sum(b for _, b in sizes) / 1e6:.1f} MB out")


if __name__ == "__main__":
    main()
