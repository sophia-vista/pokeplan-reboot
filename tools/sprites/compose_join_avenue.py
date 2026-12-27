#!/usr/bin/env python3
import json
import os
import struct
import sys

import numpy as np
from PIL import Image

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
OUT = os.path.join(ROOT, 'assets/avenue')
if len(sys.argv) < 2:
    sys.exit('usage: compose_join_avenue.py <checkout of fuddlesworth/pokebw2>')
CHECKOUT = os.path.abspath(sys.argv[1])
HALL = 'res/field/maps/models/join_avenue_m_resonance02_00_2/model.glb'
FRONTS = 'res/field/props/interior/models/join_avenue/ja_public{:02d}/model.glb'
ACTORS = 'res/field/actors/{}/sprite.png'
KINDS = ('market', 'cafe', 'flower', 'antique')
LEVELS = 3
SHOPPERS = ('backpacker_f', 'gentleman', 'lass', 'hiker', 'dancer', 'cyclist_m', 'lady', 'backpacker_m')
HALL_BOX = (0, 188, 336, 724)
FRAME = 32
COMPONENTS = {5120: np.int8, 5121: np.uint8, 5122: np.int16, 5123: np.uint16, 5125: np.uint32, 5126: np.float32}
WIDTHS = {'SCALAR': 1, 'VEC2': 2, 'VEC3': 3, 'VEC4': 4}
CLAMP, MIRROR = 33071, 33648
ROOFS = {
    'market_2': ((-18, 46, -56), (42, 62, 40)),
    'market_3': ((-12, 68, -52), (44, 88, 36)),
}


def inside(path):
    full = os.path.realpath(path)
    if not full.startswith(os.path.realpath(CHECKOUT) + os.sep):
        sys.exit(f'{path} leaves the checkout')
    return full


def render(relative, roof=None):
    path = inside(os.path.join(CHECKOUT, relative))
    with open(path, 'rb') as f:
        data = f.read()
    length = struct.unpack('<I', data[12:16])[0]
    model, blob = json.loads(data[20:20 + length]), data[20 + length + 8:]

    def read(i):
        a = model['accessors'][i]
        view = model['bufferViews'][a['bufferView']]
        kind, width = COMPONENTS[a['componentType']], WIDTHS[a['type']]
        start = view.get('byteOffset', 0) + a.get('byteOffset', 0)
        stride, size = view.get('byteStride', 0), kind().itemsize * width
        if stride and stride != size:
            out = np.stack([np.frombuffer(blob, kind, width, start + k * stride) for k in range(a['count'])])
        else:
            out = np.frombuffer(blob, kind, width * a['count'], start).reshape(a['count'], width)
        out = out.astype(np.float64)
        return out / np.iinfo(kind).max if a.get('normalized') else out

    textures = [
        np.asarray(Image.open(inside(os.path.join(os.path.dirname(path), im['uri']))).convert('RGBA'), dtype=np.float64)
        for im in model['images']
    ]

    def project(points):
        return np.stack([points[:, 0], points[:, 2] - points[:, 1], points[:, 2] + points[:, 1]], 1)

    parts = [p for mesh in model['meshes'] for p in mesh['primitives']]
    every = project(np.concatenate([read(p['attributes']['POSITION']) for p in parts]))
    low, high = np.floor(every.min(0)), np.ceil(every.max(0))
    wide, tall = int(high[0] - low[0]), int(high[1] - low[1])
    image = np.zeros((tall, wide, 4))
    depth = np.full((tall, wide), -1e18)
    for part in sorted(parts, key=lambda p: model['materials'][p['material']].get('alphaMode') == 'BLEND'):
        material = model['materials'][part['material']]
        if 'roof' in material['name']:
            continue
        base = material.get('pbrMetallicRoughness', {}).get('baseColorTexture')
        texture = textures[model['textures'][base['index']].get('source', 0)] if base else np.full((1, 1, 4), 255.0)
        sampler = {}
        if base and 'sampler' in model['textures'][base['index']]:
            sampler = model['samplers'][model['textures'][base['index']]['sampler']]
        raw = read(part['attributes']['POSITION'])
        points = project(raw)
        points[:, 0] -= low[0]
        points[:, 1] -= low[1]
        uv = read(part['attributes']['TEXCOORD_0'])
        colour = read(part['attributes']['COLOR_0']) if 'COLOR_0' in part['attributes'] else np.ones((len(points), 4))
        if colour.shape[1] == 3:
            colour = np.c_[colour, np.ones(len(colour))]
        order = read(part['indices']).astype(int).ravel() if 'indices' in part else np.arange(len(points))
        rows, columns = texture.shape[:2]

        def wrap(c, n, mode):
            i = np.floor(c * n).astype(int)
            if mode == CLAMP:
                return np.clip(i, 0, n - 1)
            if mode == MIRROR:
                i = i % (2 * n)
                return np.where(i >= n, 2 * n - 1 - i, i)
            return i % n

        for triangle in order.reshape(-1, 3):
            v = points[triangle]
            if roof and ((raw[triangle] >= np.array(roof[0]) - .5) & (raw[triangle] <= np.array(roof[1]) + .5)).all():
                continue
            x0, y0 = np.maximum(np.floor(v[:, :2].min(0)).astype(int), 0)
            x1, y1 = np.minimum(np.ceil(v[:, :2].max(0)).astype(int), (wide, tall))
            if x1 <= x0 or y1 <= y0:
                continue
            x, y = np.meshgrid(np.arange(x0, x1) + .5, np.arange(y0, y1) + .5)
            (ax, ay), (bx, by), (cx, cy) = v[:, :2]
            area = (by - cy) * (ax - cx) + (cx - bx) * (ay - cy)
            if abs(area) < 1e-9:
                continue
            a = ((by - cy) * (x - cx) + (cx - bx) * (y - cy)) / area
            b = ((cy - ay) * (x - cx) + (ax - cx) * (y - cy)) / area
            covered = (a >= -1e-6) & (b >= -1e-6) & (1 - a - b >= -1e-6)
            if not covered.any():
                continue
            weights = np.stack([a[covered], b[covered], 1 - a[covered] - b[covered]], 1)
            z = weights @ v[:, 2]
            at = weights @ uv[triangle]
            sample = texture[wrap(at[:, 1], rows, sampler.get('wrapT')), wrap(at[:, 0], columns, sampler.get('wrapS'))] * (weights @ colour[triangle])
            ys, xs = (y[covered] - .5).astype(int), (x[covered] - .5).astype(int)
            alpha = sample[:, 3] / 255
            keep = (alpha > 0.02) & (z >= depth[ys, xs] - 1e-6)
            ys, xs, alpha, sample, z = ys[keep], xs[keep], alpha[keep], sample[keep], z[keep]
            image[ys, xs, :3] = sample[:, :3] * alpha[:, None] + image[ys, xs, :3] * (1 - alpha[:, None])
            image[ys, xs, 3] = np.maximum(image[ys, xs, 3], sample[:, 3])
            solid = alpha > 0.9
            depth[ys[solid], xs[solid]] = z[solid]
    return Image.fromarray(image.clip(0, 255).astype(np.uint8), 'RGBA')


def save(image, name):
    image.save(os.path.join(OUT, name + '.png'), optimize=True)
    print(name, image.size)


def main():
    os.makedirs(OUT, exist_ok=True)
    save(render(HALL).crop(HALL_BOX), 'hall')
    for i, kind in enumerate(KINDS):
        for level in range(LEVELS):
            name = f'{kind}_{level + 1}'
            front = render(FRONTS.format(i * LEVELS + level + 1), ROOFS.get(name))
            save(front.crop(front.getbbox()), name)
    for name in SHOPPERS:
        sheet = Image.open(inside(os.path.join(CHECKOUT, ACTORS.format(name)))).convert('RGBA')
        save(sheet.crop((0, 0, FRAME * 2, FRAME)), f'shopper_{name}')


if __name__ == '__main__':
    main()
