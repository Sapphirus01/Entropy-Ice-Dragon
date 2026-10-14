// Pure geometry and actual PNG/UV preview functions. No model changes.
import zlib from 'node:zlib';

function rot(p, angles, pivot) {
  var q=p.map(function(v,i){return v-(pivot?pivot[i]:0)}), r=(angles||[0,0,0]).map(function(a){return a*Math.PI/180}), c,s,a,b;
  c=Math.cos(r[0]);s=Math.sin(r[0]);a=q[1];b=q[2];q[1]=a*c-b*s;q[2]=a*s+b*c;
  c=Math.cos(r[1]);s=Math.sin(r[1]);a=q[0];b=q[2];q[0]=a*c+b*s;q[2]=-a*s+b*c;
  c=Math.cos(r[2]);s=Math.sin(r[2]);a=q[0];b=q[1];q[0]=a*c-b*s;q[1]=a*s+b*c;
  return q.map(function(v,i){return v+(pivot?pivot[i]:0)});
}
function modelGeometry(model, showScale) {
  var bb=model.bbmodel, ts=bb.textures||[], byId={}, ancestors={}, groups={};
  (bb.elements||[]).forEach(function(c){byId[c.uuid]=c});
  (bb.groups||[]).forEach(function(g){groups[g.uuid]=g});
  function walk(tree,chain){(tree||[]).forEach(function(n){if(typeof n==='string'){ancestors[n]=chain}else if(n&&n.children){var group=Object.assign({},groups[n.uuid]||{},n);walk(n.children,chain.concat([group]))}})}
  walk(bb.outliner,[]);
  var scale=showScale?(model.display_scale||1):1, faces=[], bounds={min:[Infinity,Infinity,Infinity],max:[-Infinity,-Infinity,-Infinity]};
  function tx(p,c){var q=rot(p,c.rotation,c.origin||[0,0,0]);(ancestors[c.uuid]||[]).slice().reverse().forEach(function(g){q=rot(q,g.rotation,g.origin||[0,0,0])});return q.map(function(v){return v*scale})}
  function nt(n,c){var q=rot(n,c.rotation);(ancestors[c.uuid]||[]).slice().reverse().forEach(function(g){q=rot(q,g.rotation)});return q}
  (bb.elements||[]).filter(function(c){return (!c.type||c.type==='cube')&&c.visibility!==false&&!(ancestors[c.uuid]||[]).some(function(g){return g.visibility===false})}).forEach(function(c){
    var f=c.from.map(function(v){return v-(c.inflate||0)}),t=c.to.map(function(v){return v+(c.inflate||0)}), x=f[0],X=t[0],y=f[1],Y=t[1],z=f[2],Z=t[2];
    [[x,y,z],[X,y,z],[x,Y,z],[X,Y,z],[x,y,Z],[X,y,Z],[x,Y,Z],[X,Y,Z]].forEach(function(p){var q=tx(p,c);q.forEach(function(v,i){bounds.min[i]=Math.min(v,bounds.min[i]);bounds.max[i]=Math.max(v,bounds.max[i])})});
    var specs={north:{p:[[X,Y,z],[x,Y,z],[x,y,z],[X,y,z]],n:[0,0,-1]},south:{p:[[x,Y,Z],[X,Y,Z],[X,y,Z],[x,y,Z]],n:[0,0,1]},east:{p:[[X,Y,Z],[X,Y,z],[X,y,z],[X,y,Z]],n:[1,0,0]},west:{p:[[x,Y,z],[x,Y,Z],[x,y,Z],[x,y,z]],n:[-1,0,0]},up:{p:[[x,Y,z],[X,Y,z],[X,Y,Z],[x,Y,Z]],n:[0,1,0]},down:{p:[[x,y,Z],[X,y,Z],[X,y,z],[x,y,z]],n:[0,-1,0]}};
    Object.keys(specs).forEach(function(k){var face=(c.faces||{})[k],sp=specs[k];if(!face||face.texture===null||face.texture===false||face.enabled===false)return;var texture=typeof face.texture==='number'?ts[face.texture]:ts.find(function(t){return t.uuid===face.texture||t.id===face.texture});if(!texture)return;
      var pp=sp.p.map(function(p){return tx(p,c)});var u=pp[1].map(function(v,i){return v-pp[0][i]}),v=pp[3].map(function(w,i){return w-pp[0][i]});if(Math.hypot.apply(null,u)<.00001||Math.hypot.apply(null,v)<.00001)return;
      faces.push({p:pp,n:nt(sp.n,c),uv:face.uv||[0,0,texture.width||16,texture.height||16],uvRotation:face.rotation||0,texture:texture.uuid||ts.indexOf(texture),name:c.name+'/'+k});
    });
  });
  if(!Number.isFinite(bounds.min[0]))bounds={min:[-8,-8,-8],max:[8,8,8]};
  return {faces:faces,bounds:bounds};
}
function camera(p,view){var yaw=view.yaw*Math.PI/180,pitch=view.pitch*Math.PI/180,x=p[0]*Math.cos(yaw)+p[2]*Math.sin(yaw),z=-p[0]*Math.sin(yaw)+p[2]*Math.cos(yaw);return [x,p[1]*Math.cos(pitch)-z*Math.sin(pitch),p[1]*Math.sin(pitch)+z*Math.cos(pitch)]}
function project(p,frame,view){var q=camera(p.map(function(v,i){return v-frame.center[i]}),view);return [frame.cx+q[0]*frame.scale,frame.cy-q[1]*frame.scale,q[2]]}
function frameFor(geoms,w,h,zoom){var min=[Infinity,Infinity,Infinity],max=[-Infinity,-Infinity,-Infinity];geoms.forEach(function(g){for(var i=0;i<3;i++){min[i]=Math.min(min[i],g.bounds.min[i]);max[i]=Math.max(max[i],g.bounds.max[i])}});var size=max.map(function(v,i){return v-min[i]});var d=Math.max(16,Math.hypot.apply(null,size));return {center:max.map(function(v,i){return (v+min[i])/2}),scale:Math.min(w*.72,h*.72)/d*(zoom||1),cx:w/2,cy:h*.46,min:min,max:max,size:size}}
function gridLines(frame,view){var plane=frame.min[1]-.65,span=32,lines=[];for(var q=-span;q<=span;q+=16){lines.push([project([-span,plane,q],frame,view),project([span,plane,q],frame,view)]);lines.push([project([q,plane,-span],frame,view),project([q,plane,span],frame,view)])}return lines}




function decodePNG(source) {
  const b = Buffer.from(source.replace(/^data:[^,]*,/, ''), 'base64');
  let o = 8, w, h, depth, type, palette, alpha; const idat = [];
  while (o < b.length) {
    const n = b.readUInt32BE(o), kind = b.toString('ascii', o + 4, o + 8), c = b.subarray(o + 8, o + 8 + n);
    if (kind === 'IHDR') { w = c.readUInt32BE(0); h = c.readUInt32BE(4); depth = c[8]; type = c[9]; if (c[12]) throw Error('Interlaced PNG is not supported'); }
    if (kind === 'IDAT') idat.push(c); if (kind === 'PLTE') palette = c; if (kind === 'tRNS') alpha = c;
    o += n + 12;
  }
  const channels = { 0: 1, 2: 3, 3: 1, 4: 2, 6: 4 }[type];
  if (depth !== 8 || !channels) throw Error('Preview textures must use 8-bit PNG');
  const raw = zlib.inflateSync(Buffer.concat(idat)), row = w * channels, bytes = Buffer.alloc(row * h); let i = 0;
  function paeth(a, b, c) { const p = a + b - c, x = Math.abs(p - a), y = Math.abs(p - b), z = Math.abs(p - c); return x <= y && x <= z ? a : y <= z ? b : c; }
  for (let y = 0; y < h; y++) {
    const filter = raw[i++];
    for (let x = 0; x < row; x++) {
      const a = x >= channels ? bytes[y * row + x - channels] : 0, b = y ? bytes[(y - 1) * row + x] : 0, c = y && x >= channels ? bytes[(y - 1) * row + x - channels] : 0;
      bytes[y * row + x] = (raw[i++] + (filter === 1 ? a : filter === 2 ? b : filter === 3 ? (a + b) >> 1 : filter === 4 ? paeth(a, b, c) : 0)) & 255;
    }
  }
  const data = new Uint8Array(w * h * 4);
  for (let j = 0; j < w * h; j++) {
    const k = j * 4, s = j * channels;
    if (type === 6) data.set(bytes.subarray(s, s + 4), k);
    else if (type === 2) { data.set(bytes.subarray(s, s + 3), k); data[k + 3] = 255; }
    else if (type === 3) { data.set(palette.subarray(bytes[s] * 3, bytes[s] * 3 + 3), k); data[k + 3] = alpha?.[bytes[s]] ?? 255; }
    else if (type === 4) data.set([bytes[s], bytes[s], bytes[s], bytes[s + 1]], k);
    else data.set([bytes[s], bytes[s], bytes[s], 255], k);
  }
  return { width: w, height: h, data, translucent: data.some((v, i) => i % 4 === 3 && v !== 255) };
}

// These pure functions are embedded in HTML as well as used for the PNG.
function rasterScene(geom, textures, width, height, frame, view, ss = 1, options = {}) {
  const w = Math.round(width * ss), h = Math.round(height * ss), data = new Uint8ClampedArray(w * h * 4), depth = new Float32Array(w * h); depth.fill(-Infinity); const mask = new Uint8Array(w * h), faceIndex = new Int32Array(w * h); faceIndex.fill(-1); const surfaceDepth = new Float32Array(w * h); surfaceDepth.fill(-Infinity); const background = options.background || [174, 181, 188];
  for (let k = 0; k < data.length; k += 4) { data[k] = background[0]; data[k + 1] = background[1]; data[k + 2] = background[2]; data[k + 3] = 255; }
  function line(a, b, color) {
    const dx = (b[0] - a[0]) * ss, dy = (b[1] - a[1]) * ss, length = Math.max(1, Math.ceil(Math.max(Math.abs(dx), Math.abs(dy))));
    for (let s = 0; s <= length; s++) { const x = Math.round(a[0] * ss + dx * s / length), y = Math.round(a[1] * ss + dy * s / length); if (x < 0 || x >= w || y < 0 || y >= h) continue; const k = (y * w + x) * 4; data[k] = color[0]; data[k + 1] = color[1]; data[k + 2] = color[2]; }
  }
  if (options.grid) gridLines(frame, view).forEach(p => line(p[0], p[1], options.gridColor || [158, 167, 176]));
  const faces = geom.faces.map((f, index) => { const n = camera(f.n, view), p = f.p.map(v => project(v, frame, view)); return { ...f, index, normal: n, screen: p, z: p.reduce((s, q) => s + q[2], 0) / 4 }; }).filter(f => f.normal[2] > .00001);
  function faceTriangles(face, transparent) {
    const tex = textures[face.texture]; if (!tex || (transparent && !tex.translucent)) return;
    const angle = face.uvRotation * Math.PI / 180, uv = face.uv;
    const v = face.screen.map((p, i) => { let a = [0, 1, 1, 0][i] - .5, b = [0, 0, 1, 1][i] - .5; return [p[0] * ss, p[1] * ss, p[2], uv[0] + (a * Math.cos(angle) - b * Math.sin(angle) + .5) * (uv[2] - uv[0]), uv[1] + (a * Math.sin(angle) + b * Math.cos(angle) + .5) * (uv[3] - uv[1])]; });
    const shade = options.lighting === false ? 1 : .83 + .17 * Math.max(0, face.normal[0] * -.3 + face.normal[1] * .72 + face.normal[2] * .65);
    triangle(v[0], v[1], v[2], tex, shade, transparent, face.index); triangle(v[0], v[2], v[3], tex, shade, transparent, face.index);
  }
  function triangle(a, b, c, tex, shade, transparent, faceId) {
    function edge(p, q, x, y) { return (q[0] - p[0]) * (y - p[1]) - (q[1] - p[1]) * (x - p[0]); }
    function topLeft(p, q) { return q[1] < p[1] || (q[1] === p[1] && q[0] > p[0]); }
    let area = edge(a, b, c[0], c[1]); if (Math.abs(area) < 1e-8) return; if (area < 0) { const tmp = b; b = c; c = tmp; area = -area; }
    const left = Math.max(0, Math.floor(Math.min(a[0], b[0], c[0]))), right = Math.min(w - 1, Math.ceil(Math.max(a[0], b[0], c[0]))), top = Math.max(0, Math.floor(Math.min(a[1], b[1], c[1]))), bottom = Math.min(h - 1, Math.ceil(Math.max(a[1], b[1], c[1])));
    const tl0 = topLeft(b, c), tl1 = topLeft(c, a), tl2 = topLeft(a, b);
    for (let y = top; y <= bottom; y++) for (let x = left; x <= right; x++) {
      const e0 = edge(b, c, x + .5, y + .5), e1 = edge(c, a, x + .5, y + .5), e2 = edge(a, b, x + .5, y + .5);
      if (e0 < 0 || e1 < 0 || e2 < 0 || (e0 === 0 && !tl0) || (e1 === 0 && !tl1) || (e2 === 0 && !tl2)) continue;
      const q0 = e0 / area, q1 = e1 / area, q2 = e2 / area, z = a[2] * q0 + b[2] * q1 + c[2] * q2, j = y * w + x;
      if (z < depth[j] - .00001) continue;
      const u = Math.max(0, Math.min(tex.width - 1, Math.floor(a[3] * q0 + b[3] * q1 + c[3] * q2))), v = Math.max(0, Math.min(tex.height - 1, Math.floor(a[4] * q0 + b[4] * q1 + c[4] * q2))), t = (v * tex.width + u) * 4, alpha = tex.data[t + 3];
      if (!alpha || (transparent ? alpha === 255 : alpha !== 255)) continue;
      const k = j * 4, opacity = alpha / 255;
      data[k] = Math.round(tex.data[t] * shade * opacity + data[k] * (1 - opacity)); data[k + 1] = Math.round(tex.data[t + 1] * shade * opacity + data[k + 1] * (1 - opacity)); data[k + 2] = Math.round(tex.data[t + 2] * shade * opacity + data[k + 2] * (1 - opacity));
      mask[j] = 1; if (z >= surfaceDepth[j]) { faceIndex[j] = faceId; surfaceDepth[j] = z; } if (!transparent) depth[j] = z;
    }
  }
  faces.forEach(f => faceTriangles(f, false)); faces.sort((a, b) => a.z - b.z).forEach(f => faceTriangles(f, true));
  return { width: w, height: h, data, mask, depth, surfaceDepth, faceIndex };
}

function crc32(b) { let c = -1; for (const v of b) { c ^= v; for (let q = 0; q < 8; q++) c = (c >>> 1) ^ ((c & 1) ? 0xedb88320 : 0); } return (c ^ -1) >>> 0; }
function pngChunk(type, b) { const t = Buffer.from(type), out = Buffer.alloc(b.length + 12); out.writeUInt32BE(b.length); t.copy(out, 4); b.copy(out, 8); out.writeUInt32BE(crc32(Buffer.concat([t, b])), out.length - 4); return out; }
function encodePNG(w, h, data) { const ihdr = Buffer.alloc(13); ihdr.writeUInt32BE(w); ihdr.writeUInt32BE(h, 4); ihdr[8] = 8; ihdr[9] = 6; const raw = Buffer.alloc((w * 4 + 1) * h); for (let y = 0; y < h; y++) { raw[y * (w * 4 + 1)] = 0; Buffer.from(data.buffer, data.byteOffset + y * w * 4, w * 4).copy(raw, y * (w * 4 + 1) + 1); } return Buffer.concat([Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]), pngChunk('IHDR', ihdr), pngChunk('IDAT', zlib.deflateSync(raw)), pngChunk('IEND', Buffer.alloc(0))]); }


export { rot, modelGeometry, camera, project, frameFor, gridLines, decodePNG, rasterScene, encodePNG };
