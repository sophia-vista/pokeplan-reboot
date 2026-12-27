const { chromium } = require('playwright');
const fs = require('fs');
const path = require('path');

const [models, three, out] = process.argv.slice(2).map((p) => path.resolve(p));
const PAGE = `<!doctype html><body style="margin:0">
<script type="importmap">{"imports":{"three":"/three/build/three.module.js","three/addons/":"/three/examples/jsm/"}}</script>
<script type="module">
import * as THREE from 'three';
import { ColladaLoader } from 'three/addons/loaders/ColladaLoader.js';
const renderer = new THREE.WebGLRenderer({ antialias: true, preserveDrawingBuffer: true, alpha: true });
renderer.outputColorSpace = THREE.SRGBColorSpace;
document.body.appendChild(renderer.domElement);
const flat = (mesh) => (m) => {
  if (m.map) { m.map.magFilter = THREE.LinearFilter; m.map.anisotropy = 8; m.map.colorSpace = THREE.SRGBColorSpace; }
  return new THREE.MeshBasicMaterial({ map: m.map, transparent: true, alphaTest: 0.05, side: THREE.DoubleSide, vertexColors: !!mesh.geometry.attributes.color, color: m.map ? 0xffffff : m.color });
};
const chandelier = (c) => c.x > -0.55 && c.x < 0.65 && c.y > 0.42 && c.z > -0.62 && c.z < 0.5;
function without(mesh, inside) {
  mesh.updateWorldMatrix(true, false);
  const from = mesh.geometry.index ? mesh.geometry.toNonIndexed() : mesh.geometry;
  const at = from.attributes.position, v = new THREE.Vector3(), keep = [];
  for (let t = 0; t < at.count; t += 3) {
    const c = new THREE.Vector3();
    for (let k = 0; k < 3; k++) c.add(v.fromBufferAttribute(at, t + k).applyMatrix4(mesh.matrixWorld));
    if (!inside(c.divideScalar(3))) keep.push(t, t + 1, t + 2);
  }
  const next = new THREE.BufferGeometry();
  for (const [name, a] of Object.entries(from.attributes)) {
    const data = new a.array.constructor(keep.length * a.itemSize);
    keep.forEach((s, j) => { for (let k = 0; k < a.itemSize; k++) data[j * a.itemSize + k] = a.array[s * a.itemSize + k]; });
    next.setAttribute(name, new THREE.BufferAttribute(data, a.itemSize, a.normalized));
  }
  mesh.geometry = next;
}
window.shot = (file, pitch, wide, high, open) => new Promise((done) => {
  const manager = new THREE.LoadingManager();
  let scene;
  manager.onLoad = () => {
    const box = new THREE.Box3().setFromObject(scene);
    if (open) scene.traverse((o) => { if (o.isMesh) without(o, chandelier); });
    const centre = box.getCenter(new THREE.Vector3());
    centre.y = box.min.y;
    const half = (box.max.x - box.min.x) / 2, a = pitch * Math.PI / 180;
    const camera = new THREE.OrthographicCamera(-half, half, half * high / wide, -half * high / wide, 1, 100000);
    camera.position.set(centre.x, centre.y + 20000 * Math.sin(a), centre.z + 20000 * Math.cos(a));
    camera.lookAt(centre);
    renderer.setSize(wide, high);
    renderer.render(scene, camera);
    done(renderer.domElement.toDataURL());
  };
  new ColladaLoader(manager).load('/models/' + file, (collada) => {
    scene = new THREE.Scene();
    collada.scene.traverse((o) => { if (o.isMesh) o.material = Array.isArray(o.material) ? o.material.map(flat(o)) : flat(o)(o.material); });
    scene.add(collada.scene);
  });
});
window.ready = true;
</script>`;
const TYPES = { '.js': 'text/javascript', '.png': 'image/png', '.dae': 'text/xml' };

(async () => {
  const browser = await chromium.launch({ args: ['--use-gl=swiftshader', '--enable-unsafe-swiftshader'] });
  const page = await browser.newPage();
  await page.route('http://x/**', (route) => {
    const url = decodeURIComponent(new URL(route.request().url()).pathname);
    if (url === '/') return route.fulfill({ body: PAGE, contentType: 'text/html' });
    const file = url.startsWith('/three/') ? path.join(three, url.slice(7)) : path.join(models, path.basename(url));
    if (!fs.existsSync(file)) return route.fulfill({ status: 404 });
    return route.fulfill({ body: fs.readFileSync(file), contentType: TYPES[path.extname(file)] });
  });
  await page.goto('http://x/');
  await page.waitForFunction('window.ready');
  for (const [name, file, pitch, open] of [['hall', 'c09r1002_00_00.dae', 60, true], ['lobby', 'c09r1001_00_00.dae', 45, false]]) {
    const data = await page.evaluate((args) => window.shot(...args), [file, pitch, 4000, 3500, open]);
    fs.writeFileSync(path.join(out, `${name}.png`), Buffer.from(data.split(',')[1], 'base64'));
  }
  await browser.close();
})();
