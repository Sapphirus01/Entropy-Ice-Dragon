// Offline artwork inspection only. Reads authored files; writes the four review artifacts.
import fs from 'node:fs/promises';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import crypto from 'node:crypto';
import vm from 'node:vm';
import { rot, modelGeometry, camera, project, frameFor, gridLines, decodePNG, rasterScene, encodePNG } from '../release-0.20.16/source/runtime/preview-core.mjs';

const here = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(here, '../../..');
const manifest = JSON.parse(await fs.readFile(path.join(here, 'manifest.json'), 'utf8'));
const names = ['Chaos vane', 'Exile corner', 'Timeline core', 'Timeline prong', 'Avatar crack'];
const models = [], textures = {}, sources = {}, evidence = [];
const hash = b => crypto.createHash('sha256').update(b).digest('hex');
const readJSON = async p => JSON.parse(await fs.readFile(p, 'utf8'));

function checkRuntime(bb, runtime) {
  let geometryMatches = bb.elements.length === runtime.elements.length, uvMatches = geometryMatches, faces = 0;
  const close = (a, b) => a.length === b.length && a.every((v, i) => Math.abs(v - b[i]) < 1e-7);
  bb.elements.forEach((c, i) => {
    const r = runtime.elements[i];
    if (!r || !close(c.from, r.from) || !close(c.to, r.to)) geometryMatches = false;
    for (const [face, f] of Object.entries(c.faces || {})) {
      if (f.texture == null || f.texture === false) continue;
      faces++;
      const t = typeof f.texture === 'number' ? bb.textures[f.texture] : bb.textures.find(t => t.uuid === f.texture);
      const uv = f.uv.map((v, j) => v * 16 / (j % 2 ? t.height : t.width));
      if (!r?.faces?.[face] || !close(uv, r.faces[face].uv)) uvMatches = false;
    }
  });
  return { geometryMatches, uvMatches, faces };
}

for (const [i, entry] of manifest.models.entries()) {
  const item = { name: entry.name, label: names[i] };
  const record = { name: entry.name, versions: {} };
  for (const version of ['before', 'after']) {
    const folder = path.join(here, version === 'before' ? 'before' : '', entry.name);
    const sourceBytes = await fs.readFile(path.join(folder, 'model.bbmodel'));
    const bb = JSON.parse(sourceBytes);
    const runtimePath = version === 'before' ? path.join(folder, 'runtime.json') : path.join(root, entry.runtime);
    const runtimeBytes = await fs.readFile(runtimePath);
    const runtime = JSON.parse(runtimeBytes);
    const material = runtime.textures.material;
    const [namespace, resource] = material.split(':');
    const texturePath = path.join(root, 'src/main/resources/assets', namespace, 'textures', resource + '.png');
    const textureBytes = await fs.readFile(texturePath);
    const runtimeSource = 'data:image/png;base64,' + textureBytes.toString('base64');
    const embeddedEqualsRuntime = bb.textures.every(t => hash(Buffer.from(t.source.split(',')[1], 'base64')) === hash(textureBytes));
    const checks = checkRuntime(bb, runtime);
    // Historical files stay untouched; before uses the texture its runtime resource resolves today.
    if (version === 'before') bb.textures.forEach(t => { t.source = runtimeSource; });
    const g = modelGeometry({ bbmodel: bb }, false);
    for (const t of bb.textures) {
      const key = entry.name + ':' + version + ':' + t.uuid;
      textures[key] = decodePNG(t.source);
      sources[key] = t.source;
      g.faces.filter(f => f.texture === t.uuid).forEach(f => { f.texture = key; });
    }
    item[version] = g;
    record.versions[version] = {
      sourceSHA256: hash(sourceBytes), runtimeSHA256: hash(runtimeBytes), textureSHA256: hash(textureBytes),
      runtimeMaterial: material, embeddedEqualsRuntime, previewTexture: version === 'before' ? 'runtime reference, in-memory override' : 'exact embedded texture',
      cubes: bb.elements.length, renderedFaces: g.faces.length, bounds: g.bounds, ...checks
    };
  }
  models.push(item);
  evidence.push(record);
}

function boundsOf(faces) {
  const min = [Infinity, Infinity, Infinity], max = [-Infinity, -Infinity, -Infinity];
  for (const f of faces) for (const p of f.p) for (let i = 0; i < 3; i++) { min[i] = Math.min(min[i], p[i]); max[i] = Math.max(max[i], p[i]); }
  return { min, max };
}
function transformed(g, operations) {
  function apply(p, normal) {
    let q = normal ? p.slice() : p.map(v => v - 8);
    for (const op of operations) {
      if (op.rotation) q = rot(q, op.rotation);
      if (op.scale && !normal) q = q.map(v => v * op.scale);
      if (op.translation && !normal) q = q.map((v, i) => v + op.translation[i]);
    }
    return q;
  }
  const faces = g.faces.map(f => ({ ...f, p: f.p.map(p => apply(p, false)), n: apply(f.n, true) }));
  return { faces, bounds: boundsOf(faces) };
}
function merged(geoms) { const faces = geoms.flatMap(g => g.faces); return { faces, bounds: boundsOf(faces) }; }
function spring(t) { t = Math.max(0, t); return 1 - Math.exp(-6 * t) * (Math.cos(9 * t) + 2 / 3 * Math.sin(9 * t)); }
function timeline(version, progress = 1, live = false) {
  const open = spring(live ? 1.1 : Math.max(0, progress - .25) / .75);
  const gap = live ? .08 + .035 * open : .025 + .12 * open;
  const angle = live ? (1 - open) * 35 : -18 * open;
  return merged([transformed(models[2][version], []), ...[-1, 1].map(side => transformed(models[3][version], [
    { rotation: [0, side < 0 ? 180 : 0, 0] }, { rotation: [0, 0, -side * angle] }, { translation: [side * gap * 16, 0, 0] }
  ]))]);
}
function exile(version, frame = 1) {
  // Stable frame, zero pressure-wave sample: align=separate=visibility=1, fold=0.
  const radius = .35 + frame * .15, z = .08 + .20 + frame * .40;
  return merged([0, 1, 2, 3].map(corner => transformed(models[1][version], [
    { scale: radius * 1.04 }, { translation: [0, radius * 16, 0] }, { rotation: [0, 0, -corner * 90] }, { translation: [0, 0, z * 16] }
  ])));
}
const assemblies = [
  { label: 'Timeline charge / opening', before: timeline('before', .35), after: timeline('after', .35) },
  { label: 'Timeline charge / open', before: timeline('before'), after: timeline('after') },
  { label: 'Timeline / live marker', before: timeline('before', 1, true), after: timeline('after', 1, true) },
  { label: 'Exile / four V corners', before: exile('before'), after: exile('after') }
];

// Minimal embedded bitmap lettering keeps PNG generation dependency-free.
const alphabet = {
  A:['01110','10001','10001','11111','10001','10001','10001'], B:['11110','10001','10001','11110','10001','10001','11110'],
  C:['01111','10000','10000','10000','10000','10000','01111'], D:['11110','10001','10001','10001','10001','10001','11110'],
  E:['11111','10000','10000','11110','10000','10000','11111'], F:['11111','10000','10000','11110','10000','10000','10000'],
  G:['01111','10000','10000','10111','10001','10001','01111'], H:['10001','10001','10001','11111','10001','10001','10001'],
  I:['11111','00100','00100','00100','00100','00100','11111'], J:['00111','00010','00010','00010','10010','10010','01100'],
  K:['10001','10010','10100','11000','10100','10010','10001'], L:['10000','10000','10000','10000','10000','10000','11111'],
  M:['10001','11011','10101','10101','10001','10001','10001'], N:['10001','11001','10101','10011','10001','10001','10001'],
  O:['01110','10001','10001','10001','10001','10001','01110'], P:['11110','10001','10001','11110','10000','10000','10000'],
  Q:['01110','10001','10001','10001','10101','10010','01101'], R:['11110','10001','10001','11110','10100','10010','10001'],
  S:['01111','10000','10000','01110','00001','00001','11110'], T:['11111','00100','00100','00100','00100','00100','00100'],
  U:['10001','10001','10001','10001','10001','10001','01110'], V:['10001','10001','10001','10001','10001','01010','00100'],
  W:['10001','10001','10001','10101','10101','10101','01010'], X:['10001','10001','01010','00100','01010','10001','10001'],
  Y:['10001','10001','01010','00100','00100','00100','00100'], Z:['11111','00001','00010','00100','01000','10000','11111'],
  0:['01110','10001','10011','10101','11001','10001','01110'], 1:['00100','01100','00100','00100','00100','00100','01110'],
  2:['01110','10001','00001','00010','00100','01000','11111'], 3:['11110','00001','00001','01110','00001','00001','11110'],
  4:['00010','00110','01010','10010','11111','00010','00010'], 5:['11111','10000','10000','11110','00001','00001','11110'],
  6:['01110','10000','10000','11110','10001','10001','01110'], 7:['11111','00001','00010','00100','01000','01000','01000'],
  8:['01110','10001','10001','01110','10001','10001','01110'], 9:['01110','10001','10001','01111','00001','00001','01110'],
  '/':['00001','00010','00010','00100','01000','01000','10000'], '-':['00000','00000','00000','11111','00000','00000','00000'],
  '.':['00000','00000','00000','00000','00000','00110','00110'], ':':['00000','00110','00110','00000','00110','00110','00000'],
  '+':['00000','00100','00100','11111','00100','00100','00000']
};
function canvas(w, h, color) { const data = new Uint8Array(w * h * 4); for (let i = 0; i < data.length; i += 4) data.set([...color, 255], i); return { width: w, height: h, data }; }
function rect(c, x, y, w, h, rgb) { for (let py = Math.max(0, y); py < Math.min(c.height, y + h); py++) for (let px = Math.max(0, x); px < Math.min(c.width, x + w); px++) c.data.set([...rgb, 255], (py * c.width + px) * 4); }
function text(c, str, x, y, size = 2, rgb = [31, 49, 63]) {
  for (const ch of str.toUpperCase()) { const glyph = alphabet[ch]; if (glyph) glyph.forEach((r, dy) => [...r].forEach((v, dx) => { if (v === '1') rect(c, x + dx * size, y + dy * size, size, size, rgb); })); x += size * 6; }
}
function paste(c, image, x, y) { for (let j = 0; j < image.height; j++) c.data.set(image.data.subarray(j * image.width * 4, (j + 1) * image.width * 4), ((y + j) * c.width + x) * 4); }
const views = [{ label: 'Three-quarter', yaw: 31, pitch: 18 }, { label: 'Front +Z', yaw: 0, pitch: 0 }, { label: 'Back -Z', yaw: 180, pitch: 0 }, { label: 'Side +X', yaw: -90, pitch: 0 }];
const paper = [238, 241, 242], panel = [207, 218, 223], ink = [32, 50, 65], accent = [188, 137, 58];
const cw = 288, ch = 276, gap = 10, margin = 30, rowHeight = 337;
const sheet = canvas(margin * 2 + cw * 8 + gap * 7, 130 + rowHeight * 5 + 75, paper);
rect(sheet, 0, 0, sheet.width, 108, ink);
text(sheet, 'ENTROPY / SKILL MODEL REFINEMENT', 30, 24, 4, [246, 239, 219]);
text(sheet, 'ACTUAL GEOMETRY + ATLAS / IDENTICAL CAMERA AND SCALE WITHIN EACH ROW', 30, 72, 2, [198, 215, 225]);
for (const [r, item] of models.entries()) {
  const y = 130 + r * rowHeight;
  text(sheet, `${r + 1}. ${item.label} / ${evidence[r].versions.before.cubes} TO ${evidence[r].versions.after.cubes} CUBES`, margin, y, 2);
  const frame = frameFor([item.before, item.after], cw, ch, 1.29); frame.cy = ch * .52;
  views.forEach((view, v) => ['before', 'after'].forEach((version, b) => {
    const x = margin + (v * 2 + b) * (cw + gap);
    rect(sheet, x, y + 28, cw, 4, b ? accent : [97, 120, 132]);
    text(sheet, view.label + ' / ' + version, x + 5, y + 38, 1);
    const image = rasterScene(item[version], textures, cw, ch, frame, view, 1, { background: panel });
    paste(sheet, image, x, y + 52);
  }));
}
text(sheet, 'BEFORE USES THE CURRENT PNG REFERENCED BY ITS SAVED RUNTIME JSON. HISTORICAL BBMODEL FILES ARE UNCHANGED.', 30, sheet.height - 50, 2);
text(sheet, 'AFTER: 1.148 ATLAS PIXELS PER BB UNIT. LIGHTING IS A SHAPE AID. THIS IS AN OFFLINE ART PREVIEW.', 30, sheet.height - 25, 2);
const comparisonPNG = encodePNG(sheet.width, sheet.height, sheet.data);
await fs.writeFile(path.join(here, 'comparison.png'), comparisonPNG);

const aw = 380, ah = 345, sequence = canvas(1620, 910, paper);
rect(sequence, 0, 0, sequence.width, 106, ink);
text(sequence, 'ASSEMBLY / CURRENT RENDERER TRANSFORMS', 30, 23, 4, [246, 239, 219]);
text(sequence, 'CORE + TWO PRONGS / LEFT PRONG Y180 / FOUR V CORNERS / BB UNITS CONVERTED AT 16 PER BLOCK', 30, 73, 2, [198, 215, 225]);
assemblies.forEach((item, i) => {
  const ox = 30 + i % 2 * 800, oy = 127 + Math.floor(i / 2) * 372;
  text(sequence, item.label, ox, oy, 2);
  const frame = frameFor([item.before, item.after], aw, ah, 1.32); frame.cy = ah * .52;
  ['before', 'after'].forEach((version, j) => {
    text(sequence, version, ox + j * 390, oy + 24, 1);
    const image = rasterScene(item[version], textures, aw, ah - 36, { ...frame, cy: (ah - 36) * .52 }, i === 3 ? views[1] : { yaw: 19, pitch: 12 }, 1, { background: panel });
    paste(sequence, image, ox + j * 390, oy + 37);
  });
});
text(sequence, 'EXILE: STABLE MIDDLE FRAME, NO PRESSURE WAVE. WORLD POSITION / OWNER SCALE / GHOST ARE OMITTED.', 30, 882, 2);
const sequencePNG = encodePNG(sequence.width, sequence.height, sequence.data);
await fs.writeFile(path.join(here, 'sequence.png'), sequencePNG);

const geometryData = JSON.stringify(models).replace(/</g, '\\u003c');
const textureData = JSON.stringify(sources);
const browserFunctions = [rot, camera, project, frameFor, gridLines, rasterScene, boundsOf, transformed, merged, spring, timeline, exile].map(f => f.toString()).join('\n');
const browserScript = `const models=${geometryData}; const sources=${textureData}; const textures={};
${browserFunctions}
const select=document.getElementById('model'), yaw=document.getElementById('yaw'), pitch=document.getElementById('pitch'), zoom=document.getElementById('zoom'), progress=document.getElementById('progress');
const canvases=[document.getElementById('before'),document.getElementById('after')]; let pending=false, ready=false;
function selected(version) { const n=Number(select.value); return n<5?models[n][version]:n===5?timeline(version,Number(progress.value)/100):n===6?timeline(version,1,true):exile(version); }
function draw(){pending=false;if(!ready)return;const geoms=['before','after'].map(selected),w=640,h=520,view={yaw:Number(yaw.value),pitch:Number(pitch.value)},frame=frameFor(geoms,w,h,Number(zoom.value));frame.cy=h*.52;
document.getElementById('angles').textContent='Yaw '+yaw.value+' / pitch '+pitch.value;document.getElementById('progressLabel').textContent=progress.value+'%';
document.getElementById('opening').hidden=Number(select.value)!==5;
geoms.forEach((g,i)=>{const r=rasterScene(g,textures,w,h,frame,view,1,{background:[207,218,223],lighting:document.getElementById('shade').checked});canvases[i].getContext('2d').putImageData(new ImageData(r.data,w,h),0,0);});}
function requestDraw(){if(!pending){pending=true;requestAnimationFrame(draw);}}
document.querySelectorAll('input,select').forEach(e=>e.addEventListener('input',requestDraw));document.querySelectorAll('[data-yaw]').forEach(b=>b.addEventListener('click',()=>{yaw.value=b.dataset.yaw;pitch.value=b.dataset.pitch;requestDraw();}));
for(const c of canvases){let last=null;c.addEventListener('pointerdown',e=>{last=[e.clientX,e.clientY];c.setPointerCapture(e.pointerId);});c.addEventListener('pointermove',e=>{if(!last)return;yaw.value=((Number(yaw.value)+(e.clientX-last[0])*.5+540)%360)-180;pitch.value=Math.max(-75,Math.min(75,Number(pitch.value)+(e.clientY-last[1])*.4));last=[e.clientX,e.clientY];requestDraw();});c.addEventListener('pointerup',()=>last=null);c.addEventListener('pointercancel',()=>last=null);}
Promise.all(Object.entries(sources).map(([key,src])=>new Promise((resolve,reject)=>{const img=new Image();img.onload=()=>{const c=document.createElement('canvas');c.width=img.width;c.height=img.height;const ctx=c.getContext('2d');ctx.drawImage(img,0,0);const data=ctx.getImageData(0,0,c.width,c.height).data;textures[key]={width:c.width,height:c.height,data,translucent:data.some((v,i)=>i%4===3&&v!==255)};resolve();};img.onerror=reject;img.src=src;}))).then(()=>{ready=true;draw();document.getElementById('status').textContent='Ready / drag either model to rotate both';}).catch(()=>document.getElementById('status').textContent='Texture loading failed');`;
// Syntax inspection is limited to this review page's embedded JavaScript.
new vm.Script(browserScript, { filename: 'preview.html:embedded-script' });
const html = `<!doctype html>
<html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Entropy | Skill model review</title>
<style>:root{--ink:#203241;--paper:#eef1f2;--gold:#bc893a;--panel:#cfdadf}*{box-sizing:border-box}body{margin:0;background:linear-gradient(120deg,#f4f0e5,#e7eff3);color:var(--ink);font-family:Georgia,'Times New Roman',serif}header,main,footer{max-width:1440px;margin:auto;padding:24px 32px}header{padding-top:38px}small,.controls,figcaption,.note,footer{font:14px/1.5 Consolas,'Courier New',monospace}h1{font-weight:400;font-size:clamp(32px,4vw,54px);margin:8px 0 14px}header p{max-width:880px;line-height:1.7;margin-bottom:0}.eyebrow{letter-spacing:.16em;color:#7b5b28}.controls{background:#ffffffc9;padding:18px;display:flex;align-items:center;gap:15px;flex-wrap:wrap;border-top:3px solid var(--gold)}label{display:flex;gap:8px;align-items:center}select,button{font:inherit;border:1px solid #a3b2b9;background:#f7fafb;color:var(--ink);padding:7px 10px}button{cursor:pointer}input[type=range]{width:135px;accent-color:#47748b}.pair{display:grid;grid-template-columns:1fr 1fr;gap:16px;margin-top:18px}.pair figure{margin:0;background:#cfdadf;border-bottom:3px solid #8ba2ae}.pair figure:last-child{border-bottom-color:var(--gold)}figcaption{padding:12px 16px;background:#ffffffb3}canvas{display:block;width:100%;height:auto;touch-action:none;cursor:grab}canvas:active{cursor:grabbing}.note{margin:15px 0 34px;color:#516775}h2{font-weight:400;font-size:28px;margin-top:40px}.sheet{width:100%;display:block;border:1px solid #c0cbd1}.wide{overflow:auto}.wide img{min-width:1000px}.legend{display:flex;gap:20px;flex-wrap:wrap}.legend p{flex:1;min-width:230px;font-size:16px;line-height:1.6}.legend strong{display:block;font:13px Consolas,monospace;letter-spacing:.06em;margin-bottom:7px;color:#8b672c}footer{padding-bottom:40px;color:#627680}@media(max-width:700px){header,main,footer{padding:20px 16px}.pair{grid-template-columns:1fr}.controls{gap:10px}input[type=range]{width:100px}.note{font-size:12px}}</style>
<header><small class="eyebrow">ENTROPY ICE DRAGON / ART REVIEW / 24 OCT 2026</small><h1>Five forms, one material language.</h1><p>Compare the saved shapes with the newly authored models at a shared camera and scale. Rotate the pair to inspect thickness, plate overlaps and open space. The assembly views use the current renderer's local transforms.</p></header>
<main><div class="controls"><label>Model <select id="model">${names.map((n,i)=>`<option value="${i}">${n}</option>`).join('')}<option value="5">Timeline / charge assembly</option><option value="6">Timeline / live marker</option><option value="7">Exile / four V corners</option></select></label><label>Yaw <input id="yaw" type="range" min="-180" max="180" value="31"></label><label>Pitch <input id="pitch" type="range" min="-75" max="75" value="18"></label><label>Zoom <input id="zoom" type="range" min=".65" max="2.3" step=".05" value="1.35"></label><label><input type="checkbox" id="shade" checked>Shape lighting</label><span id="opening" hidden><label>Opening <input id="progress" type="range" min="0" max="100" value="100"><span id="progressLabel"></span></label></span><button data-yaw="31" data-pitch="18">3/4</button><button data-yaw="0" data-pitch="0">Front</button><button data-yaw="180" data-pitch="0">Back</button><button data-yaw="-90" data-pitch="0">Side</button><span id="angles"></span></div>
<div class="pair"><figure><figcaption>BEFORE / saved geometry + runtime-referenced material</figcaption><canvas id="before" width="640" height="520"></canvas></figure><figure><figcaption>AFTER / authored geometry + exact embedded material</figcaption><canvas id="after" width="640" height="520"></canvas></figure></div><p class="note" id="status">Loading embedded textures...</p>
<div class="legend"><p><strong>FAIR COMPARISON</strong>The before views use the current PNG referenced by each saved runtime JSON. A stale embedded texture in the old chaos vane is corrected only in memory. Historical files remain intact.</p><p><strong>MATERIAL SCALE</strong>The revised UV density is 1.148 atlas pixels per Blockbench unit. The PNG textures are unchanged. Geometry, UV placement and material assignment create the new surface treatment.</p><p><strong>ASSEMBLY SCOPE</strong>The left timeline prong rotates 180 degrees around Y before its Z opening rotation. Four V corners use the middle exile frame's stable radius. Owner scale, ghost projection and world lighting are omitted.</p></div>
<h2>Five shapes / four views</h2><p class="note">Every adjacent pair shares a camera. Every row shares one scale. Front is +Z; back is -Z; side is +X. Zoom the page or open the PNG to inspect small features.</p><div class="wide"><img class="sheet" alt="Five before and after models at three-quarter, front, back and side views" src="data:image/png;base64,${comparisonPNG.toString('base64')}"></div>
<h2>Assembled silhouette</h2><img class="sheet" alt="Timeline opening, open, live, and four-corner exile frame before and after" src="data:image/png;base64,${sequencePNG.toString('base64')}">
<p class="note">The avatar crack is the revised model shown here. The existing avatar blur is outside this review; avatar fragment size remains a separate 1.3 multiplier change.</p></main><footer>Self-contained offline artwork preview. This page does not run Minecraft or validate in-game rendering, animation, lighting, or performance. Review those in IntelliJ IDEA.</footer><script>${browserScript}</script></html>`;
await fs.writeFile(path.join(here, 'preview.html'), html, 'utf8');
await fs.writeFile(path.join(here, 'inspection-preview.json'), JSON.stringify({
  generatedAt: new Date().toISOString(), renderer: '../release-0.20.16/source/runtime/preview-core.mjs',
  evidence, comparison: { width: sheet.width, height: sheet.height, views, sharedScale: 'All views and versions within each model row', oldTexturePolicy: 'Use PNG currently referenced by saved before/runtime.json; source bbmodel is never modified' },
  assemblies: { timeline: 'Subtract BB pivot 8; left Y180; rotate Z -side*angle; translate x side*gap*16', exile: 'Subtract BB pivot 8; scale radius*1.04; translate y radius*16; rotate Z -corner*90; translate z (.28+frame*.40)*16', assumption: 'Exile middle frame, stable open state, zero pressure wave; no owner/world transform' },
  embeddedJavaScriptSyntax: 'parsed via vm.Script without execution; no browser runtime claim',
  scope: 'Offline model/UV raster review only; no Java, Gradle, tests, game, Git mutation, model-authoring scripts or texture modification'
}, null, 2) + '\n');
export const previewResult = { comparison: [sheet.width, sheet.height], sequence: [sequence.width, sequence.height], models: evidence.map(e => ({ name: e.name, after: e.versions.after.cubes, runtimeUV: e.versions.after.uvMatches })) };
