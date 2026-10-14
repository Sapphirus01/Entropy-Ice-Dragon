// Produces the requested pairwise palette-layout measurements from actual model UVs.
// No Minecraft, Gradle, browser, dependency installation, or project tests involved.
import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import { fileURLToPath } from 'node:url';
import { modelGeometry, frameFor, decodePNG, rasterScene } from './preview-core.mjs';

const root = path.dirname(fileURLToPath(import.meta.url));
const read = p => JSON.parse(fs.readFileSync(path.join(root, p), 'utf8'));
const variants = read('variants.json').variants;
const views = [
  { id: 'front', yaw: 0, pitch: 0 },
  { id: 'back', yaw: 180, pitch: 0 },
  { id: 'left', yaw: 90, pitch: 0 },
  { id: 'right', yaw: -90, pitch: 0 },
  { id: 'oblique', yaw: -24, pitch: 19 },
  { id: 'reverse_oblique', yaw: 156, pitch: -19 },
];
const resolution = 320;
const background = [174, 181, 188];
const threshold = 20;
const sha = data => crypto.createHash('sha256').update(data).digest('hex');
const entries = variants.map(v => ({
  ...v,
  models: read(`${v.path}/manifest.json`).models.map(m => {
    const file = `${v.path}/${m.model_path}`;
    const bbmodel = read(file);
    const textures = Object.fromEntries(bbmodel.textures.map((t, i) => [t.uuid || i, decodePNG(t.source)]));
    return { ...m, bbmodel, textures, file, sha256: sha(fs.readFileSync(path.join(root, file))) };
  }),
}));

// Guard the comparison setup. Material pixels may differ; geometry, UV and alpha may not.
function shapeSignature(m) {
  const names = Object.fromEntries(m.bbmodel.textures.map((t, i) => [t.uuid || i, t.name]));
  const cubeNames = Object.fromEntries(m.bbmodel.elements.map(c => [c.uuid, c.name]));
  const groupDefinitions = Object.fromEntries((m.bbmodel.groups || []).map(g => [g.uuid, g]));
  function groupTree(node) {
    if (typeof node === 'string') return cubeNames[node];
    const group = { ...groupDefinitions[node.uuid], ...node };
    return { name: group.name, origin: group.origin, rotation: group.rotation, visibility: group.visibility, children: (group.children || []).map(groupTree) };
  }
  return JSON.stringify({
    elements: m.bbmodel.elements.map(c => ({
      type: c.type, name: c.name, from: c.from, to: c.to, origin: c.origin,
      rotation: c.rotation, inflate: c.inflate, visibility: c.visibility,
      faces: Object.fromEntries(Object.entries(c.faces).map(([side, f]) => [side, { ...f, texture: names[f.texture] }])),
    })),
    // UUIDs do not alter shape; group transforms do.
    groups: (m.bbmodel.outliner || []).map(groupTree),
  });
}
function alphaSignature(m) {
  return JSON.stringify(m.bbmodel.textures.map((t, i) => {
    const image = m.textures[t.uuid || i];
    const alpha = Buffer.alloc(image.width * image.height);
    for (let j = 0; j < alpha.length; j++) alpha[j] = image.data[j * 4 + 3];
    return { name: t.name, width: image.width, height: image.height, alpha: sha(alpha) };
  }));
}
const baseline = entries[0].models;
for (const variant of entries) {
  if (variant.models.length !== baseline.length) throw Error('Model counts differ between palettes.');
  for (let i = 0; i < baseline.length; i++) {
    if (variant.models[i].asset !== baseline[i].asset || shapeSignature(variant.models[i]) !== shapeSignature(baseline[i])) {
      throw Error(`Geometry/UV mismatch: ${variant.id}/${baseline[i].asset}`);
    }
    if (alphaSignature(variant.models[i]) !== alphaSignature(baseline[i])) throw Error(`Alpha layout mismatch: ${variant.id}/${baseline[i].asset}`);
  }
}

const linear = Array.from({ length: 256 }, (_, n) => {
  const s = n / 255;
  return s <= .04045 ? s / 12.92 : ((s + .055) / 1.055) ** 2.4;
});
const lightnessCache = new Map();
function lightness(data, index) {
  const r = data[index], g = data[index + 1], b = data[index + 2], key = (r << 16) | (g << 8) | b;
  if (lightnessCache.has(key)) return lightnessCache.get(key);
  const y = .2126 * linear[r] + .7152 * linear[g] + .0722 * linear[b];
  const value = y > 216 / 24389 ? 116 * Math.cbrt(y) - 16 : (24389 / 27) * y;
  lightnessCache.set(key, value);
  return value;
}
const band = l => l < 35 ? 0 : l < 65 ? 1 : 2;
const rounded = n => Math.round(n * 100) / 100;
const rendered = entries.map(() => []);
for (let m = 0; m < baseline.length; m++) {
  const geometry = modelGeometry(baseline[m], false);
  const frame = frameFor([geometry], resolution, resolution, 1.2);
  for (let v = 0; v < entries.length; v++) {
    const current = entries[v].models[m];
    const geom = modelGeometry(current, false);
    rendered[v][m] = views.map(view => {
      const image = rasterScene(geom, current.textures, resolution, resolution, frame, view, 1, { background, lighting: false, grid: false });
      const l = new Float32Array(image.mask.length);
      for (let p = 0; p < l.length; p++) if (image.mask[p]) l[p] = lightness(image.data, p * 4);
      return { lightness: l, mask: image.mask };
    });
  }
}

const pairs = [];
for (let a = 0; a < entries.length; a++) for (let b = a + 1; b < entries.length; b++) {
  const models = baseline.map((base, m) => {
    const perView = views.map((view, k) => {
      const aa = rendered[a][m][k], bb = rendered[b][m][k];
      let covered = 0, changed = 0, lighter = 0, darker = 0;
      for (let p = 0; p < aa.mask.length; p++) {
        if (aa.mask[p] !== bb.mask[p]) throw Error(`Coverage mismatch at ${base.asset}/${view.id}`);
        if (!aa.mask[p]) continue;
        covered++;
        const l1 = aa.lightness[p], l2 = bb.lightness[p], d = l2 - l1;
        if (band(l1) !== band(l2) && Math.abs(d) >= 15) {
          changed++;
          if (d > 0) lighter++; else darker++;
        }
      }
      if (!covered) throw Error(`No visible model surface: ${base.asset}/${view.id}`);
      return { view: view.id, covered, changed, lighter, darker, percent: rounded(100 * changed / covered) };
    });
    const totals = perView.reduce((acc, r) => {
      for (const key of ['covered', 'changed', 'lighter', 'darker']) acc[key] += r[key];
      return acc;
    }, { covered: 0, changed: 0, lighter: 0, darker: 0 });
    const ratio = 100 * totals.changed / totals.covered;
    return { asset: base.asset, label: base.label, ...totals, percent: rounded(ratio), lighter_percent: rounded(100 * totals.lighter / totals.covered), darker_percent: rounded(100 * totals.darker / totals.covered), meets_threshold: ratio >= threshold, views: perView };
  });
  pairs.push({ a: entries[a].id, b: entries[b].id, labels: [entries[a].label, entries[b].label], minimum_model_percent: Math.min(...models.map(m => m.percent)), meets_threshold: models.every(m => m.meets_threshold), models });
}
const report = {
  schema: 'palette-layout-comparison/1',
  metric: 'Fraction of visible same-position surface pixels changing CIELAB lightness class with absolute delta L* >= 15.',
  bands: { dark: 'L* < 35', mid: '35 <= L* < 65', light: 'L* >= 65' },
  threshold_percent: threshold,
  aggregation: 'Per-model ratio = sum changed / sum covered across six fixed views; each pair uses the minimum of the two new model ratios.',
  setup: { resolution: [resolution, resolution], frame_zoom: 1.2, views, background, lighting: false, antialiasing: false, grid: false, coverage: 'Independent raster mask, all visible alpha>0 surfaces; background excluded.', transparency: 'Same alpha distribution, geometry, UV and draw order; composited over the same neutral background.' },
  limitations: 'A project-specific tonal-layout proxy, not a universal human-perception or beauty score. Pure hue shifts with unchanged lightness do not count. Report includes brighter/darker shares to expose global brightness bias. Transparent results depend on the specified composition background.',
  files: entries.map(v => ({ variant: v.id, models: v.models.map(m => ({ path: m.file, sha256: m.sha256 })) })),
  pairs, minimum_percent: Math.min(...pairs.map(p => p.minimum_model_percent)), meets_threshold: pairs.every(p => p.meets_threshold),
};
fs.writeFileSync(path.join(root, 'palette-differences.json'), JSON.stringify(report, null, 2) + '\n');
const lines = [
  '# 四款冰弹与鳞片的配色结构差异', '',
  '本轮采用可复算的**明暗布局差异指标**。它用于落实“任意两套至少 20%”的要求，不代表通用美感评分或人眼感知百分比。', '',
  '同一模型、几何、UV、透明度、取景与六个视角下，逐可见像素比较 CIELAB L*：暗面 <35、中间面 35–65、浅亮面 ≥65。只有跨越明度档位且 |ΔL*|≥15 的像素才计入；细微色相漂移及同明度换色不计。', '',
  '从实际 .bbmodel 的面 UV 取样嵌入 PNG，关闭光照和抗锯齿，以 320×320 单采样缓冲计算。独立模型遮罩排除背景；局部半透明晶窗在一致中灰底色上合成。每件模型将六个视角的变化像素相加后除以覆盖像素总数，每对候选取两件模型中的最低比例，不用大鳞片或某一件的高分掩盖其他件。', '',
  '| 两套候选 | 两件中最低比例 | ≥20% |', '| --- | ---: | :---: |',
  ...pairs.map(p => `| ${p.labels.join(' ↔ ')} | ${p.minimum_model_percent.toFixed(2)}% | ${p.meets_threshold ? '是' : '否'} |`), '',
  '## 两件分别计算', '',
  '| 两套候选 | 模型 | 差异 | 后者变亮 | 后者变暗 |', '| --- | --- | ---: | ---: | ---: |',
  ...pairs.flatMap(p => p.models.map(m => `| ${p.labels.join(' ↔ ')} | ${m.label} | ${m.percent.toFixed(2)}% | ${m.lighter_percent.toFixed(2)}% | ${m.darker_percent.toFixed(2)}% |`)), '',
  '变亮/变暗列均仅统计满足跨档和 ΔL* 门槛的像素，并以全部可见表面为分母；两者相加等于差异比例（可能有舍入差）。用于辨别整体明度偏移，不能单靠高分推断构图或美术质量。', '',
  '六视角为正、背、左、右及两组相对斜视，角度、逐视角样本数量和 8 个新模型文件的 SHA-256 均记录在 [完整数据](palette-differences.json)。计算源文件为 [measure-palette-structure.mjs](measure-palette-structure.mjs)。这项配色测量不构成 Blockbench、浏览器或 Minecraft 验收。', '',
];
fs.writeFileSync(path.join(root, 'palette-differences.md'), lines.join('\n'));
console.log(JSON.stringify({ minimum_percent: report.minimum_percent, meets_threshold: report.meets_threshold, pairs: pairs.map(p => ({ a: p.a, b: p.b, min: p.minimum_model_percent, models: p.models.map(m => ({ asset: m.asset, percent: m.percent, lighter: m.lighter_percent, darker: m.darker_percent })) })) }, null, 2));
