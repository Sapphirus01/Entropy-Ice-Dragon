// Offline image inspection only. No API requests, credentials, dependencies or game tooling.
import { readFile, writeFile, mkdir } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import path from 'node:path';
import { inflateSync, deflateSync } from 'node:zlib';
import { createHash } from 'node:crypto';

const reviewDir = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(reviewDir, '../../..');
const sourceDir = path.join(root, 'output/imagegen/release-0.20.20');
const textureDir = path.join(root, 'src/main/resources/assets/entropy_ice_dragon/textures');
const items = ['crystalline_mint', 'frost_honey', 'echo_ice_marrow',
  'entropy_frost_berry_seeds', 'golden_scale_crisp', 'frost_berry_fish',
  'echo_marrow_soup', 'dual_phase_cup', 'chaos_crystal_candy', 'entropy_ice_dragon_treat'];
const entries = [...items.map(id => ({ id, category: 'item' })),
  ...Array.from({ length: 4 }, (_, stage) => ({
    id: `entropy_frost_berry_stage${stage}`, category: 'block'
  }))];
const hash = data => createHash('sha256').update(data).digest('hex');
const signature = Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]);
const crcTable = Array.from({ length: 256 }, (_, n) => {
  for (let k = 0; k < 8; k++) n = n & 1 ? 0xedb88320 ^ (n >>> 1) : n >>> 1;
  return n >>> 0;
});
function crc32(data) {
  let crc = 0xffffffff;
  for (const value of data) crc = crcTable[(crc ^ value) & 255] ^ (crc >>> 8);
  return (crc ^ 0xffffffff) >>> 0;
}
function chunk(type, data) {
  const name = Buffer.from(type), size = Buffer.alloc(4), crc = Buffer.alloc(4);
  size.writeUInt32BE(data.length);
  crc.writeUInt32BE(crc32(Buffer.concat([name, data])));
  return Buffer.concat([size, name, data, crc]);
}
function encode(image) {
  const { width, height, rgba } = image;
  const header = Buffer.alloc(13);
  header.writeUInt32BE(width, 0);
  header.writeUInt32BE(height, 4);
  header[8] = 8;
  header[9] = 6;
  const scanlines = Buffer.alloc(height * (1 + width * 4));
  for (let y = 0; y < height; y++)
    rgba.copy(scanlines, y * (1 + width * 4) + 1, y * width * 4, (y + 1) * width * 4);
  return Buffer.concat([signature, chunk('IHDR', header),
    chunk('IDAT', deflateSync(scanlines)), chunk('IEND', Buffer.alloc(0))]);
}
function decode(bytes) {
  if (!bytes.subarray(0, 8).equals(signature)) throw new Error('Not a PNG file');
  let header, palette, transparency, end = false;
  const data = [];
  for (let offset = 8; offset + 12 <= bytes.length;) {
    const length = bytes.readUInt32BE(offset);
    if (offset + length + 12 > bytes.length) throw new Error('Truncated PNG chunk');
    const type = bytes.toString('ascii', offset + 4, offset + 8);
    const body = bytes.subarray(offset + 8, offset + 8 + length);
    if (crc32(bytes.subarray(offset + 4, offset + 8 + length)) !== bytes.readUInt32BE(offset + 8 + length))
      throw new Error(`PNG checksum mismatch: ${type}`);
    if (type === 'IHDR') header = body;
    else if (type === 'PLTE') palette = body;
    else if (type === 'tRNS') transparency = body;
    else if (type === 'IDAT') data.push(body);
    else if (type === 'IEND') { end = true; break; }
    offset += length + 12;
  }
  if (!header || header.length !== 13 || !end || data.length === 0) throw new Error('Incomplete PNG');
  const width = header.readUInt32BE(0), height = header.readUInt32BE(4), colorType = header[9];
  if (width < 1 || height < 1 || width > 4096 || height > 4096) throw new Error('PNG size outside 1..4096');
  if (header[8] !== 8 || header[10] !== 0 || header[11] !== 0 || header[12] !== 0)
    throw new Error('Only non-interlaced 8-bit PNG is supported; keep the original and inspect manually');
  const channels = ({ 2: 3, 3: 1, 6: 4 })[colorType];
  if (!channels) throw new Error(`Unsupported PNG color type ${colorType}; no conversion performed`);
  if (colorType === 3 && (!palette || palette.length % 3 !== 0)) throw new Error('Invalid PNG palette');
  const stride = width * channels, expected = height * (stride + 1);
  const raw = inflateSync(Buffer.concat(data), { maxOutputLength: expected });
  if (raw.length !== expected) throw new Error('Unexpected decompressed PNG size');
  const pixels = Buffer.alloc(width * height * channels);
  for (let y = 0; y < height; y++) {
    const filter = raw[y * (stride + 1)];
    if (filter > 4) throw new Error(`Unsupported PNG filter ${filter}`);
    for (let x = 0; x < stride; x++) {
      const i = y * stride + x;
      const a = x >= channels ? pixels[i - channels] : 0;
      const b = y ? pixels[i - stride] : 0;
      const c = y && x >= channels ? pixels[i - stride - channels] : 0;
      let predictor = 0;
      if (filter === 1) predictor = a;
      else if (filter === 2) predictor = b;
      else if (filter === 3) predictor = Math.floor((a + b) / 2);
      else if (filter === 4) {
        const p = a + b - c, pa = Math.abs(p - a), pb = Math.abs(p - b), pc = Math.abs(p - c);
        predictor = pa <= pb && pa <= pc ? a : pb <= pc ? b : c;
      }
      pixels[i] = (raw[y * (stride + 1) + x + 1] + predictor) & 255;
    }
  }
  const rgba = Buffer.alloc(width * height * 4);
  for (let i = 0; i < width * height; i++) {
    if (colorType === 3) {
      const index = pixels[i];
      if (index * 3 + 2 >= palette.length) throw new Error('PNG palette index out of range');
      rgba.set(palette.subarray(index * 3, index * 3 + 3), i * 4);
      rgba[i * 4 + 3] = transparency?.[index] ?? 255;
    } else {
      rgba.set(pixels.subarray(i * channels, i * channels + 3), i * 4);
      const transparentRGB = colorType === 2 && transparency?.length === 6 &&
        pixels[i * channels] === transparency.readUInt16BE(0) &&
        pixels[i * channels + 1] === transparency.readUInt16BE(2) &&
        pixels[i * channels + 2] === transparency.readUInt16BE(4);
      rgba[i * 4 + 3] = colorType === 6 ? pixels[i * channels + 3] : transparentRGB ? 0 : 255;
    }
    if (rgba[i * 4 + 3] === 0) rgba.fill(0, i * 4, i * 4 + 3);
  }
  return { width, height, rgba, hasAlpha: colorType === 6 || Boolean(transparency) };
}
function sample(image, width, height) {
  const rgba = Buffer.alloc(width * height * 4);
  for (let y = 0; y < height; y++) for (let x = 0; x < width; x++) {
    const sourceX = Math.floor((x + 0.5) * image.width / width);
    const sourceY = Math.floor((y + 0.5) * image.height / height);
    image.rgba.copy(rgba, (y * width + x) * 4,
      (sourceY * image.width + sourceX) * 4, (sourceY * image.width + sourceX) * 4 + 4);
  }
  return { width, height, rgba };
}
function inspect(image) {
  const errors = [], warnings = [];
  const sampled = sample(image, 16, 16);
  let transparent = 0, opaque = 0, partial = 0;
  const colors = new Set();
  for (let i = 0; i < image.rgba.length; i += 4) {
    const alpha = image.rgba[i + 3];
    if (alpha === 0) transparent++;
    else if (alpha === 255) opaque++;
    else partial++;
  }
  for (let i = 0; i < sampled.rgba.length; i += 4)
    if (sampled.rgba[i + 3]) colors.add(sampled.rgba.subarray(i, i + 4).toString('hex'));
  if (!image.hasAlpha || transparent === 0) errors.push('No true transparent background; refusing to remove a guessed background');
  if (opaque === 0) errors.push('No fully opaque sprite pixels');
  if (partial > 0) errors.push('Partial alpha/antialiasing present; review and correct the source before applying');
  const gridAligned = image.width === image.height && image.width >= 16 && image.width % 16 === 0;
  const mismatchedCells = [];
  if (!gridAligned) errors.push('Canvas is not a square integer multiple of 16; crop/alignment must be reviewed manually');
  else {
    const cell = image.width / 16;
    for (let gy = 0; gy < 16; gy++) for (let gx = 0; gx < 16; gx++) {
      const expected = sampled.rgba.subarray((gy * 16 + gx) * 4, (gy * 16 + gx) * 4 + 4);
      let mismatches = 0;
      for (let dy = 0; dy < cell; dy++) for (let dx = 0; dx < cell; dx++) {
        const offset = ((gy * cell + dy) * image.width + gx * cell + dx) * 4;
        if (!image.rgba.subarray(offset, offset + 4).equals(expected)) mismatches++;
      }
      if (mismatches) mismatchedCells.push({ x: gx, y: gy, mismatches, pixels: cell * cell });
    }
    if (mismatchedCells.length)
      errors.push(`${mismatchedCells.length} logical cells contain multiple pixel values; the claimed 16x16 grid is not exact`);
  }
  if (colors.size > 24) warnings.push(`Center sample uses ${colors.size} opaque colors; review palette cohesion`);
  return { passed: errors.length === 0, width: image.width, height: image.height,
    transparentPixels: transparent, opaquePixels: opaque, partialAlphaPixels: partial,
    sampledOpaqueColors: colors.size, errors, warnings, mismatchedCells, sampled };
}
function mechanicalCandidate(image, { ground = false } = {}) {
  const sampled = sample(image, 16, 16);
  let rgba = Buffer.from(sampled.rgba);
  let alphaChangedSamples = 0;
  const counts = new Map();
  for (let i = 0; i < rgba.length; i += 4) {
    const alpha = rgba[i + 3] < 128 ? 0 : 255;
    if (alpha !== rgba[i + 3]) alphaChangedSamples++;
    rgba[i + 3] = alpha;
    if (alpha === 0) { rgba.fill(0, i, i + 3); continue; }
    const key = rgba.subarray(i, i + 3).toString('hex');
    const current = counts.get(key);
    if (current) current.count++;
    else counts.set(key, { color: [...rgba.subarray(i, i + 3)], count: 1 });
  }
  // Weighted median cut, deterministic, at most sixteen opaque colors. No dithering.
  const boxes = counts.size ? [[...counts.values()]] : [];
  const spread = box => [0, 1, 2].map(channel =>
    Math.max(...box.map(item => item.color[channel])) - Math.min(...box.map(item => item.color[channel])));
  while (boxes.length < 16) {
    let chosen = -1, best = -1;
    for (let i = 0; i < boxes.length; i++) {
      if (boxes[i].length < 2) continue;
      const score = Math.max(...spread(boxes[i])) * boxes[i].reduce((sum, item) => sum + item.count, 0);
      if (score > best) { chosen = i; best = score; }
    }
    if (chosen < 0) break;
    const box = boxes[chosen], ranges = spread(box), channel = ranges.indexOf(Math.max(...ranges));
    box.sort((a, b) => a.color[channel] - b.color[channel] ||
      a.color[0] - b.color[0] || a.color[1] - b.color[1] || a.color[2] - b.color[2]);
    const half = box.reduce((sum, item) => sum + item.count, 0) / 2;
    let cumulative = 0, split = 1;
    for (let i = 0; i < box.length - 1; i++) {
      cumulative += box[i].count;
      split = i + 1;
      if (cumulative >= half) break;
    }
    boxes.splice(chosen, 1, box.slice(0, split), box.slice(split));
  }
  const palette = boxes.map(box => {
    const total = box.reduce((sum, item) => sum + item.count, 0);
    return [0, 1, 2].map(channel => Math.round(box.reduce((sum, item) =>
      sum + item.color[channel] * item.count, 0) / total));
  });
  let colorChangedSamples = 0, opaqueSamples = 0;
  for (let i = 0; i < rgba.length; i += 4) {
    if (!rgba[i + 3]) continue;
    opaqueSamples++;
    let nearest = palette[0], distance = Infinity;
    for (const color of palette) {
      const error = 2 * (color[0] - rgba[i]) ** 2 + 4 * (color[1] - rgba[i + 1]) ** 2 + 3 * (color[2] - rgba[i + 2]) ** 2;
      if (error < distance) { distance = error; nearest = color; }
    }
    if (distance > 0) colorChangedSamples++;
    rgba.set(nearest, i);
  }
  let shiftY = 0;
  if (ground && opaqueSamples > 0) {
    let bottom = 15;
    while (bottom >= 0 && !rgba.subarray(bottom * 64, (bottom + 1) * 64).some((value, index) => index % 4 === 3 && value > 0)) bottom--;
    shiftY = 15 - bottom;
    if (shiftY > 0) {
      const grounded = Buffer.alloc(rgba.length);
      rgba.copy(grounded, shiftY * 64, 0, (16 - shiftY) * 64);
      rgba = grounded;
    }
  }
  const errors = [];
  let transparentSourcePixels = 0;
  for (let i = 3; i < image.rgba.length; i += 4) if (image.rgba[i] === 0) transparentSourcePixels++;
  if (!image.hasAlpha || transparentSourcePixels < image.width * image.height * 0.05)
    errors.push('Fewer than 5% truly transparent source pixels; background removal requires separate review');
  if (image.width !== image.height || image.width < 16)
    errors.push('Non-square or undersized source; crop must be reviewed manually');
  if (opaqueSamples === 0 || opaqueSamples === 256) errors.push('Candidate has no readable opaque silhouette or no transparent background');
  return { image: { width: 16, height: 16, rgba }, report: {
    safeForVisualReview: errors.length === 0, errors,
    method: '16x16 center nearest-neighbor; alpha <128 ->0, >=128 ->255; weighted median cut to at most 16 opaque colors; no dithering',
    alphaChangedSamples, colorChangedSamples, opaqueSamples, shiftY,
    sourceTransparentRatio: transparentSourcePixels / (image.width * image.height),
    palette: palette.map(color => '#' + Buffer.from(color).toString('hex'))
  } };
}
function preview(images) {
  const columns = 5, cell = 160, width = columns * cell;
  const height = Math.ceil(images.length / columns) * cell;
  const rgba = Buffer.alloc(width * height * 4);
  for (let y = 0; y < height; y++) for (let x = 0; x < width; x++) {
    const shade = (Math.floor(x / 8) + Math.floor(y / 8)) % 2 ? 58 : 77;
    rgba.set([shade, shade + 3, shade + 8, 255], (y * width + x) * 4);
  }
  images.forEach((source, index) => {
    if (!source) return;
    const icon = sample(source, 128, 128);
    for (let y = 0; y < 128; y++) for (let x = 0; x < 128; x++) {
      const src = (y * 128 + x) * 4;
      const dst = ((Math.floor(index / columns) * cell + 16 + y) * width + index % columns * cell + 16 + x) * 4;
      const alpha = icon.rgba[src + 3] / 255;
      for (let c = 0; c < 3; c++) rgba[dst + c] = Math.round(icon.rgba[src + c] * alpha + rgba[dst + c] * (1 - alpha));
    }
  });
  return encode({ width, height, rgba });
}
async function main(args = [], log = () => {}) {
  if (args.includes('--help')) {
    log('node art/food-review/release-0.20.20/review-png.mjs --review-dir reviews/01 [--candidate] [--apply]\nNew review directories must not exist. --apply requires that exact previously reviewed run and unchanged source/candidate hashes. No API calls.');
    return;
  }
  const directoryIndex = args.indexOf('--review-dir');
  if (directoryIndex < 0 || directoryIndex === args.length - 1) throw new Error('--review-dir <relative directory> is required');
  const directoryArgument = args[directoryIndex + 1];
  const flags = args.filter((_, index) => index !== directoryIndex && index !== directoryIndex + 1);
  if (flags.some(arg => !['--apply', '--candidate'].includes(arg))) throw new Error('Only --review-dir, --candidate, --apply or --help is supported');
  const outputDir = path.resolve(reviewDir, directoryArgument);
  const relativeOutput = path.relative(reviewDir, outputDir);
  if (path.isAbsolute(directoryArgument) || !relativeOutput || relativeOutput.startsWith('..') || path.isAbsolute(relativeOutput))
    throw new Error('Review directory must be a child of this release directory');
  const candidateMode = args.includes('--candidate');
  const applying = args.includes('--apply');
  let previous;
  if (applying) {
    previous = JSON.parse(await readFile(path.join(outputDir, 'png-review.json'), 'utf8'));
    if (previous.mode !== (candidateMode ? 'mechanical-candidate' : 'strict') || !previous.passed)
      throw new Error('The selected run did not pass in this conversion mode');
    for (const filename of ['application.json', 'preview.png']) {
      try { await readFile(path.join(outputDir, filename)); }
      catch (error) { if (error.code === 'ENOENT') continue; throw error; }
      throw new Error(`This run has already been applied or has conflicting output: ${filename}`);
    }
  } else {
    await mkdir(path.dirname(outputDir), { recursive: true });
    await mkdir(outputDir); // EEXIST deliberately rejects overwriting an earlier review.
  }
  const results = [], originals = [], candidates = [], pending = [];
  for (const entry of entries) {
    const filename = path.join(sourceDir, `${entry.id}.png`);
    try {
      const bytes = await readFile(filename), original = decode(bytes), check = inspect(original);
      const { sampled, ...diagnostics } = check;
      const converted = candidateMode ? mechanicalCandidate(original, { ground: entry.category === 'block' }) : null;
      const output = converted?.image ?? sampled;
      const outputBytes = encode(output);
      results.push({ ...entry, source: path.relative(root, filename).replaceAll('\\', '/'),
        sha256: hash(bytes), candidateSha256: hash(outputBytes), ...diagnostics,
        ...(converted ? { candidate: converted.report } : {}) });
      originals.push(original);
      candidates.push(output);
      pending.push({ ...entry, bytes: outputBytes });
    } catch (error) {
      results.push({ ...entry, passed: false, errors: [error.message] });
      originals.push(null); candidates.push(null);
    }
  }
  const report = { applied: false, mode: candidateMode ? 'mechanical-candidate' : 'strict',
    passed: results.every(item => candidateMode ? item.candidate?.safeForVisualReview : item.passed),
    strictPassed: results.every(item => item.passed),
    gridRule: 'Every source macrocell must exactly equal its center sample; transparent RGB is normalized to zero.',
    visualReviewRequired: true, results };
  if (!applying) {
    await writeFile(path.join(outputDir, 'png-review.json'), JSON.stringify(report, null, 2) + '\n', { flag: 'wx' });
    await writeFile(path.join(outputDir, 'source-review.png'), preview(originals), { flag: 'wx' });
    await writeFile(path.join(outputDir, 'unapproved-center-samples.png'), preview(candidates), { flag: 'wx' });
    await mkdir(path.join(outputDir, 'candidates'));
    for (const item of pending) await writeFile(path.join(outputDir, 'candidates', `${item.id}.png`), item.bytes, { flag: 'wx' });
  }
  for (const item of results) {
    log(`${item.passed ? 'STRICT PASS' : 'STRICT DIFFERENCE'} ${item.id}: ${(item.errors ?? []).join('; ') || 'exact transparent 16x16 grid'}`);
    if (item.candidate) log(`  CANDIDATE ${item.candidate.safeForVisualReview ? 'REVIEWABLE' : 'BLOCKED'}: ${(item.candidate.errors ?? []).join('; ') || `${item.candidate.alphaChangedSamples} alpha and ${item.candidate.colorChangedSamples} color samples changed; shiftY=${item.candidate.shiftY}`}`);
  }
  if (!report.passed) {
    log('No runtime textures were written. Inspect png-review.json and originals; the center-sample sheet is NOT an approved deliverable.');
    return report;
  }
  if (!applying) {
    log('Runtime textures unchanged. Review both PNG sheets and all 14 silhouettes before choosing --apply in the same mode.');
    return report;
  }
  const backups = JSON.parse(await readFile(path.join(reviewDir, 'backup/manifest.json'), 'utf8'));
  for (const item of pending) {
    const oldResult = previous.results.find(result => result.id === item.id);
    const newResult = results.find(result => result.id === item.id);
    const reviewedBytes = await readFile(path.join(outputDir, 'candidates', `${item.id}.png`));
    if (!oldResult || oldResult.sha256 !== newResult.sha256 ||
        oldResult.candidateSha256 !== hash(item.bytes) || hash(reviewedBytes) !== hash(item.bytes))
      throw new Error(`Source or candidate changed since the selected review: ${item.id}`);
    const target = path.join(textureDir, item.category, `${item.id}.png`);
    try {
      const current = await readFile(target), currentHash = hash(current);
      if (currentHash !== hash(item.bytes) && currentHash !== backups[item.id]?.sha256)
        throw new Error(`Refusing to overwrite unexpected existing texture: ${item.id}`);
    } catch (error) { if (error.code !== 'ENOENT') throw error; }
  }
  for (const item of pending) {
    await mkdir(path.join(textureDir, item.category), { recursive: true });
    await writeFile(path.join(textureDir, item.category, `${item.id}.png`), item.bytes);
  }
  const installed = [];
  for (const item of pending) {
    const bytes = await readFile(path.join(textureDir, item.category, `${item.id}.png`));
    if (hash(bytes) !== hash(item.bytes)) throw new Error(`Written texture differs from approved bytes: ${item.id}`);
    installed.push(decode(bytes));
    const entry = report.results.find(result => result.id === item.id);
    entry.output = `src/main/resources/assets/entropy_ice_dragon/textures/${item.category}/${item.id}.png`;
    entry.outputSha256 = hash(bytes);
  }
  report.applied = true;
  await writeFile(path.join(outputDir, 'preview.png'), preview(installed), { flag: 'wx' });
  await writeFile(path.join(outputDir, 'application.json'), JSON.stringify(report, null, 2) + '\n', { flag: 'wx' });
  log('Wrote 14 RGBA 16x16 textures and preview.png from the installed bytes. This is not in-game validation.');
  return report;
}
export { decode, encode, inspect, mechanicalCandidate, preview, main };
if (typeof process !== 'undefined' && process.argv[1] && path.resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
  main(process.argv.slice(2), console.log).then(report => {
    if (report && !report.passed) process.exitCode = 2;
  }).catch(error => { console.error(error.message); process.exitCode = 1; });
}
