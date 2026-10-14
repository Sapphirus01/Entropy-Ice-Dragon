// Standalone preview creation. Uses actual BBmodel geometry and PNG UV pixels.
// Run only to regenerate this review folder: node render-preview.mjs
import fs from 'node:fs';
import path from 'node:path';
import zlib from 'node:zlib';
import { fileURLToPath } from 'node:url';
import { execFileSync } from 'node:child_process';

const base = path.dirname(fileURLToPath(import.meta.url));
const manifest = JSON.parse(fs.readFileSync(path.join(base, 'manifest.json'), 'utf8'));
const models = manifest.models.map(m => {
  const bbmodel = JSON.parse(fs.readFileSync(path.join(base, m.model_path), 'utf8'));
  return { ...m, key: m.asset, display_scale: (m.renderer?.extra_scale || 1) * (m.renderer?.item_fixed_scale || 1), bbmodel };
});

function rot(p, angles, pivot) {
  var q=p.map(function(v,i){return v-(pivot?pivot[i]:0)}), r=(angles||[0,0,0]).map(function(a){return a*Math.PI/180}), c,s,a,b;
  c=Math.cos(r[0]);s=Math.sin(r[0]);a=q[1];b=q[2];q[1]=a*c-b*s;q[2]=a*s+b*c;
  c=Math.cos(r[1]);s=Math.sin(r[1]);a=q[0];b=q[2];q[0]=a*c+b*s;q[2]=-a*s+b*c;
  c=Math.cos(r[2]);s=Math.sin(r[2]);a=q[0];b=q[1];q[0]=a*c-b*s;q[1]=a*s+b*c;
  return q.map(function(v,i){return v+(pivot?pivot[i]:0)});
}
function modelGeometry(model, showScale) {
  var bb=model.bbmodel, ts=bb.textures||[], byId={}, ancestors={};
  (bb.elements||[]).forEach(function(c){byId[c.uuid]=c});
  function walk(tree,chain){(tree||[]).forEach(function(n){if(typeof n==='string'){ancestors[n]=chain}else if(n&&n.children){walk(n.children,chain.concat([n]))}})}
  walk(bb.outliner,[]);
  var scale=showScale?(model.display_scale||1):1, faces=[], bounds={min:[Infinity,Infinity,Infinity],max:[-Infinity,-Infinity,-Infinity]};
  function tx(p,c){var q=rot(p,c.rotation,c.origin||[0,0,0]);(ancestors[c.uuid]||[]).slice().reverse().forEach(function(g){q=rot(q,g.rotation,g.origin||[0,0,0])});return q.map(function(v){return v*scale})}
  function nt(n,c){var q=rot(n,c.rotation);(ancestors[c.uuid]||[]).slice().reverse().forEach(function(g){q=rot(q,g.rotation)});return q}
  (bb.elements||[]).filter(function(c){return (!c.type||c.type==='cube')&&c.visibility!==false}).forEach(function(c){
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
function facePixels(geom,textures,frame,view){
  var faces=geom.faces.map(function(f){var n=camera(f.n,view),pp=f.p.map(function(p){return project(p,frame,view)});return {face:f,normal:n,projected:pp,depth:pp.reduce(function(s,p){return s+p[2]},0)/4}}).filter(function(f){return f.normal[2]>.0001}).sort(function(a,b){return a.depth-b.depth});var pixels=[];
  faces.forEach(function(ff){var f=ff.face,tex=textures[f.texture];if(!tex||!tex.data)return;var uv=f.uv,u0=uv[0],v0=uv[1],u1=uv[2],v1=uv[3],du=u1-u0,dv=v1-v0;if(!du||!dv)return;
    var left=Math.max(0,Math.floor(Math.min(u0,u1))),right=Math.min(tex.width,Math.ceil(Math.max(u0,u1))),top=Math.max(0,Math.floor(Math.min(v0,v1))),bottom=Math.min(tex.height,Math.ceil(Math.max(v0,v1))),rotation=f.uvRotation*Math.PI/180;
    function map(u,v){var a=(u-u0)/du-.5,b=(v-v0)/dv-.5,t=a*Math.cos(rotation)+b*Math.sin(rotation)+.5,s=-a*Math.sin(rotation)+b*Math.cos(rotation)+.5;return ff.projected[0].map(function(p,i){return p+t*(ff.projected[1][i]-p)+s*(ff.projected[3][i]-p)})}
    var light=[-.28,.72,.64],nl=ff.normal[0]*light[0]+ff.normal[1]*light[1]+ff.normal[2]*light[2],shade=.83+.17*Math.max(0,nl),a,b,index,color,next;
    for(var yy=top;yy<bottom;yy++){var vA=Math.max(yy,Math.min(v0,v1)),vB=Math.min(yy+1,Math.max(v0,v1));for(var xx=left;xx<right;){index=(yy*tex.width+xx)*4;color=Array.from(tex.data.slice(index,index+4));var end=xx+1;
      while(end<right){next=(yy*tex.width+end)*4;if(tex.data[next]!==color[0]||tex.data[next+1]!==color[1]||tex.data[next+2]!==color[2]||tex.data[next+3]!==color[3])break;end++}
      if(color[3]){var uA=Math.max(xx,Math.min(u0,u1)),uB=Math.min(end,Math.max(u0,u1));var pp=[map(uA,vA),map(uB,vA),map(uB,vB),map(uA,vB)];pixels.push({p:pp,color:color.slice(0,3).map(function(v){return Math.round(v*shade)}),alpha:color[3]/255,depth:pp.reduce(function(s,p){return s+p[2]},0)/4});}xx=end;
    }}
  });return pixels.sort(function(a,b){return a.depth-b.depth});
}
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
function rasterScene(geom, textures, width, height, frame, view, ss = 1) {
  const w = Math.round(width * ss), h = Math.round(height * ss), data = new Uint8ClampedArray(w * h * 4), depth = new Float32Array(w * h); depth.fill(-Infinity);
  for (let k = 0; k < data.length; k += 4) { data[k] = 16; data[k + 1] = 25; data[k + 2] = 32; data[k + 3] = 255; }
  function line(a, b, color) {
    const dx = (b[0] - a[0]) * ss, dy = (b[1] - a[1]) * ss, length = Math.max(1, Math.ceil(Math.max(Math.abs(dx), Math.abs(dy))));
    for (let s = 0; s <= length; s++) { const x = Math.round(a[0] * ss + dx * s / length), y = Math.round(a[1] * ss + dy * s / length); if (x < 0 || x >= w || y < 0 || y >= h) continue; const k = (y * w + x) * 4; data[k] = color[0]; data[k + 1] = color[1]; data[k + 2] = color[2]; }
  }
  gridLines(frame, view).forEach(p => line(p[0], p[1], [35, 53, 65]));
  const faces = geom.faces.map(f => { const n = camera(f.n, view), p = f.p.map(v => project(v, frame, view)); return { ...f, normal: n, screen: p, z: p.reduce((s, q) => s + q[2], 0) / 4 }; }).filter(f => f.normal[2] > .00001);
  function faceTriangles(face, transparent) {
    const tex = textures[face.texture]; if (!tex || (transparent && !tex.translucent)) return;
    const angle = face.uvRotation * Math.PI / 180, uv = face.uv;
    const v = face.screen.map((p, i) => { let a = [0, 1, 1, 0][i] - .5, b = [0, 0, 1, 1][i] - .5; return [p[0] * ss, p[1] * ss, p[2], uv[0] + (a * Math.cos(angle) - b * Math.sin(angle) + .5) * (uv[2] - uv[0]), uv[1] + (a * Math.sin(angle) + b * Math.cos(angle) + .5) * (uv[3] - uv[1])]; });
    const shade = .83 + .17 * Math.max(0, face.normal[0] * -.3 + face.normal[1] * .72 + face.normal[2] * .65);
    triangle(v[0], v[1], v[2], tex, shade, transparent); triangle(v[0], v[2], v[3], tex, shade, transparent);
  }
  function triangle(a, b, c, tex, shade, transparent) {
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
      if (!transparent) depth[j] = z;
    }
  }
  faces.forEach(f => faceTriangles(f, false)); faces.sort((a, b) => a.z - b.z).forEach(f => faceTriangles(f, true));
  return { width: w, height: h, data };
}

function crc32(b) { let c = -1; for (const v of b) { c ^= v; for (let q = 0; q < 8; q++) c = (c >>> 1) ^ ((c & 1) ? 0xedb88320 : 0); } return (c ^ -1) >>> 0; }
function pngChunk(type, b) { const t = Buffer.from(type), out = Buffer.alloc(b.length + 12); out.writeUInt32BE(b.length); t.copy(out, 4); b.copy(out, 8); out.writeUInt32BE(crc32(Buffer.concat([t, b])), out.length - 4); return out; }
function encodePNG(w, h, data) { const ihdr = Buffer.alloc(13); ihdr.writeUInt32BE(w); ihdr.writeUInt32BE(h, 4); ihdr[8] = 8; ihdr[9] = 6; const raw = Buffer.alloc((w * 4 + 1) * h); for (let y = 0; y < h; y++) { raw[y * (w * 4 + 1)] = 0; Buffer.from(data.buffer, data.byteOffset + y * w * 4, w * 4).copy(raw, y * (w * 4 + 1) + 1); } return Buffer.concat([Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]), pngChunk('IHDR', ihdr), pngChunk('IDAT', zlib.deflateSync(raw)), pngChunk('IEND', Buffer.alloc(0))]); }

const textureData = Object.fromEntries(models.map(m => [m.key, Object.fromEntries(m.bbmodel.textures.map((t, i) => [t.uuid || i, decodePNG(t.source)]))]));
const view = { yaw: -24, pitch: 19 };
const esc = s => String(s).replace(/[&<>"]/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]));
const fmt = n => Number(n.toFixed(2)).toString();
const geoms = models.map(m => modelGeometry(m, false));
const DATA = { design: manifest.design || {}, models: models.map(m => ({ ...m, bbmodel: { elements: m.bbmodel.elements, outliner: m.bbmodel.outliner, textures: m.bbmodel.textures } })) };

const htmlStyle = `:root{color-scheme:dark;--bg:#101722;--panel:#172230;--line:#30445b;--text:#d4e2ef;--muted:#8da3bb}*{box-sizing:border-box}body{margin:0;background:var(--bg);color:var(--text);font:14px/1.6 "Microsoft YaHei",system-ui,sans-serif}main{max-width:2000px;margin:auto;padding:28px}h1{font-size:28px;margin:0 0 8px}p{color:var(--muted);margin:5px 0}button,input{font:inherit}button{border:1px solid #365273;background:#1b2c42;color:var(--text);padding:7px 12px;border-radius:5px;cursor:pointer}button.active{background:#315681;border-color:#6791c1}a{color:#96c3ee;text-decoration:none}a:hover{text-decoration:underline}.controls{display:flex;gap:8px;align-items:center;flex-wrap:wrap;margin:20px 0 17px;padding:12px;border:1px solid var(--line);border-radius:8px}.controls label{display:flex;gap:7px;align-items:center;margin-left:8px}input[type=range]{width:110px;accent-color:#81b6ee}.cards{display:grid;grid-template-columns:repeat(5,minmax(0,1fr));gap:13px}.card{border:1px solid var(--line);background:var(--panel);border-radius:8px;overflow:hidden}.head{padding:14px 14px 9px;min-height:91px}h2{margin:0;font-size:17px}.description{color:var(--muted);font-size:12px;margin-top:5px}.viewport{position:relative;background:#101920;border-top:1px solid var(--line);border-bottom:1px solid var(--line)}canvas{display:block;width:100%;height:375px;touch-action:none;cursor:grab}canvas:active{cursor:grabbing}.axis{position:absolute;right:10px;top:8px;font-size:11px;color:#7f9ab4;pointer-events:none}.foot{padding:12px 13px;font-size:11px;color:var(--muted)}.stats{display:grid;grid-template-columns:1fr;gap:3px}.links{display:flex;gap:14px;font-size:12px;margin:10px 0}.textures{display:flex;gap:8px;flex-wrap:wrap}.tex img{display:block;width:32px;height:32px;image-rendering:pixelated;background:repeating-conic-gradient(#243449 0 25%,#182638 0 50%) 0/8px 8px;border:1px solid #425a75}.tex span{display:block;font-size:10px;max-width:80px;overflow-wrap:anywhere}.enlarged .tex img{width:160px;height:160px}footer{margin-top:20px;border-top:1px solid var(--line);padding-top:13px;color:var(--muted);font-size:12px}.error{color:#ddb199}#loading{padding:10px;color:#8da3bb}@media(max-width:1400px){.cards{grid-template-columns:repeat(3,minmax(0,1fr))}}@media(max-width:900px){.cards{grid-template-columns:repeat(2,minmax(0,1fr))}main{padding:18px}}@media(max-width:570px){.cards{grid-template-columns:1fr}}`;
const app = `
var state={yaw:-24,pitch:19,zoom:1,displayScale:false,preset:'iso'},textures={},pending=false;
var cards=document.getElementById('cards'),presets={iso:{yaw:-24,pitch:19},front:{yaw:0,pitch:0},back:{yaw:180,pitch:0},left:{yaw:90,pitch:0},right:{yaw:-90,pitch:0}};
function clearPreset(){document.querySelectorAll('[data-view]').forEach(b=>b.classList.remove('active'))}
function schedule(){if(pending)return;pending=true;requestAnimationFrame(()=>{pending=false;render()})}
function render(){cards.querySelectorAll('canvas').forEach((canvas,i)=>{var m=DATA.models[i],bare=modelGeometry(m,false),geom=state.displayScale?modelGeometry(m,true):bare,w=canvas.clientWidth,h=canvas.clientHeight,frame=frameFor([bare],w,h,state.zoom),ss=Math.min(1.5,window.devicePixelRatio||1),cameraView={yaw:state.yaw,pitch:state.pitch-(state.preset==='iso'&&m.asset==='entropy_order_missile'?38:0)};frame.center=geom.bounds.max.map((v,j)=>(v+geom.bounds.min[j])/2);frame.min=geom.bounds.min;frame.max=geom.bounds.max;var image=rasterScene(geom,textures[m.key],w,h,frame,cameraView,ss);canvas.width=image.width;canvas.height=image.height;canvas.getContext('2d').putImageData(new ImageData(image.data,image.width,image.height),0,0)})}
function zoomSync(){document.getElementById('zoomvalue').textContent=state.zoom.toFixed(2)+'×';document.getElementById('zoom').value=state.zoom}
function build(){DATA.models.forEach((m,i)=>{var g=modelGeometry(m,false),size=g.bounds.max.map((v,j)=>v-g.bounds.min[j]),c=document.createElement('article');c.className='card';c.innerHTML='<div class="head"><h2>'+m.label+'</h2><div class="description">'+(m.description||'实际晶刃分面与原生像素材质')+'</div></div><div class="viewport"><canvas aria-label="'+m.label+'实际模型"></canvas><span class="axis">主轴 '+m.axis+'</span></div><div class="foot"><div class="stats"><span>'+m.cube_count+' 个立方体 · 裸模型 '+size.map(n=>Number(n.toFixed(2))).join(' × ')+' 单位</span><span>现有展示倍率 '+Number(m.display_scale.toFixed(3))+'× · 基准体型倍率 1</span><span>16 单位 = 1 方块 · 正交镜头按每件尺寸取景</span></div><div class="links"><a href="'+encodeURI(m.model_path)+'" download="'+m.asset+'.bbmodel">Blockbench 源文件</a><a href="'+encodeURI(m.plan_path)+'">立方体计划</a></div><details open><summary>实际材质 · 32² 像素</summary><div class="textures">'+m.bbmodel.textures.map(t=>'<div class="tex"><img src="'+t.source+'" alt="'+t.name+'"><span>'+t.name+'</span></div>').join('')+'</div></details></div>';cards.appendChild(c);var canvas=c.querySelector('canvas'),last=null;canvas.addEventListener('pointerdown',e=>{last=[e.clientX,e.clientY];canvas.setPointerCapture(e.pointerId)});canvas.addEventListener('pointermove',e=>{if(!last)return;state.yaw+=(e.clientX-last[0])*.45;state.pitch=Math.max(-82,Math.min(82,state.pitch+(e.clientY-last[1])*.35));last=[e.clientX,e.clientY];clearPreset();schedule()});canvas.addEventListener('pointerup',()=>last=null);canvas.addEventListener('pointercancel',()=>last=null);canvas.addEventListener('wheel',e=>{e.preventDefault();state.zoom=Math.max(.55,Math.min(2.5,state.zoom-e.deltaY*.001));zoomSync();schedule()},{passive:false})});schedule()}
document.querySelectorAll('[data-view]').forEach(b=>b.addEventListener('click',()=>{Object.assign(state,presets[b.dataset.view],{preset:b.dataset.view});clearPreset();b.classList.add('active');schedule()}));document.getElementById('zoom').addEventListener('input',e=>{state.zoom=Number(e.target.value);zoomSync();schedule()});document.getElementById('runtime').addEventListener('change',e=>{state.displayScale=e.target.checked;schedule()});document.getElementById('texSize').addEventListener('change',e=>cards.classList.toggle('enlarged',e.target.checked));document.getElementById('reset').addEventListener('click',()=>{Object.assign(state,presets.iso,{zoom:1,displayScale:false,preset:'iso'});document.getElementById('runtime').checked=false;zoomSync();clearPreset();document.querySelector('[data-view="iso"]').classList.add('active');schedule()});window.addEventListener('resize',schedule);
Promise.all(DATA.models.map(m=>{textures[m.key]={};return Promise.all(m.bbmodel.textures.map((t,i)=>new Promise((resolve,reject)=>{var img=new Image();img.onload=()=>{var c=document.createElement('canvas');c.width=img.naturalWidth;c.height=img.naturalHeight;var ctx=c.getContext('2d');ctx.drawImage(img,0,0);var data=ctx.getImageData(0,0,c.width,c.height).data;textures[m.key][t.uuid||i]={width:c.width,height:c.height,data:data,translucent:data.some((v,j)=>j%4===3&&v!==255)};resolve()};img.onerror=reject;img.src=t.source})))})).then(()=>{document.getElementById('loading').remove();build()}).catch(()=>document.getElementById('loading').textContent='贴图无法解码，请打开 Blockbench 源文件查看。');`;
const html = `<!doctype html><html lang="zh-CN"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>熵冰龙 · 像素晶刃重设计</title><style>${htmlStyle}</style></head><body><main><h1>熵冰龙 · 像素晶刃重设计</h1><p>五件实际模型与原生像素材质。拖动任意模型可同步旋转；正反面、侧面和斜视便于观察晶刃分面与内核。</p><div class="controls"><button data-view="iso" class="active">三分之四斜视</button><button data-view="front">正面 +Z</button><button data-view="back">背面 −Z</button><button data-view="left">左侧 −X</button><button data-view="right">右侧 +X</button><label>缩放 <input id="zoom" type="range" min="0.55" max="2.5" step="0.05" value="1"><span id="zoomvalue">1.00×</span></label><label><input type="checkbox" id="runtime">现有展示缩放</label><label><input type="checkbox" id="texSize">放大材质像素</label><button id="reset">重置</button></div><div id="loading">准备实际贴图…</div><div class="cards" id="cards"></div><footer>默认裸模型，基准体型倍率 1；不透明面使用深度缓冲与背面剔除，UV 采用最近邻。静态预览中的光照和半透明叠层与游戏表现存在差别。<br><a href="preview.png">PNG 总览与核心、鳞片近景</a> · <a href="preview.svg">SVG 总览</a> · <a href="README.md">候选说明</a> · <a href="manifest.json">尺寸与资源清单</a></footer></main><script>const DATA=${JSON.stringify(DATA).replace(/</g, '\\u003c')};\n${rot.toString()}\n${modelGeometry.toString()}\n${camera.toString()}\n${project.toString()}\n${frameFor.toString()}\n${gridLines.toString()}\n${rasterScene.toString()}\n${app}</script></body></html>`;
fs.writeFileSync(path.join(base, 'preview.html'), html, 'utf8');

const W = 2000, H = 1280, SS = 2, labels = [], svg = [`<svg xmlns="http://www.w3.org/2000/svg" width="${W}" height="${H}" viewBox="0 0 ${W} ${H}"><title>熵冰龙像素晶刃实际模型总览</title><rect width="${W}" height="${H}" fill="#101722"/><g font-family="Microsoft YaHei,system-ui,sans-serif">`];
const bitmap = new Uint8Array(W * SS * H * SS * 4);
for (let i = 0; i < bitmap.length; i += 4) bitmap.set([16, 23, 34, 255], i);
function label(text, x, y, size = 17, color = '#afc7df') { labels.push({ text, x, y, size, color }); svg.push(`<text x="${x}" y="${y + size}" fill="${color}" font-size="${size}">${esc(text)}</text>`); }
function panel(m, g, x, y, w, h, specialFrame = null, cameraView = m.asset === 'entropy_order_missile' ? { ...view, pitch: -19 } : view) {
  const frame = specialFrame || frameFor([g], w, h, 1.13), image = rasterScene(g, textureData[m.key], w, h, frame, cameraView, SS);
  for (let yy = 0; yy < image.height; yy++) bitmap.set(image.data.subarray(yy * image.width * 4, (yy + 1) * image.width * 4), (((Math.round(y * SS) + yy) * W * SS) + Math.round(x * SS)) * 4);
  svg.push(`<g transform="translate(${x} ${y})"><rect width="${w}" height="${h}" fill="#101920" stroke="#30445b"/><clipPath id="c-${x}-${y}"><rect width="${w}" height="${h}"/></clipPath><g clip-path="url(#c-${x}-${y})">`);
  gridLines(frame, cameraView).forEach(p => svg.push(`<path d="M${p[0][0].toFixed(2)},${p[0][1].toFixed(2)}L${p[1][0].toFixed(2)},${p[1][1].toFixed(2)}" fill="none" stroke="#233541" stroke-width=".7"/>`));
  facePixels(g, textureData[m.key], frame, cameraView).forEach(p => { const color = '#' + p.color.map(v => v.toString(16).padStart(2, '0')).join(''), points = p.p.map(q => q.slice(0, 2).map(v => v.toFixed(2)).join(',')).join(' '); svg.push(`<polygon points="${points}" fill="${color}" ${p.alpha < 1 ? `fill-opacity="${p.alpha.toFixed(3)}"` : `stroke="${color}" stroke-width=".12"`}/>`); });
  svg.push('</g></g>');
}
label('熵冰龙 · 像素晶刃重设计', 36, 25, 30, '#d8e6f2');
label('实际 BBmodel 几何与 PNG 最近邻 UV · 默认裸模型 · 基准体型倍率 1', 37, 70, 15, '#8da3bb');
models.forEach((m, i) => { const x = 36 + i * 391, y = 144, size = geoms[i].bounds.max.map((v, j) => v - geoms[i].bounds.min[j]); label(m.label, x + 5, 108, 20, '#bfd7ed'); panel(m, geoms[i], x, y, 365, 375); label(`${m.cube_count} cubes · ${size.map(v => Number(v.toFixed(1))).join(' × ')}`, x + 7, 528, 12); label(`展示倍率 ${fmt(m.display_scale)}× · 主轴 ${m.axis}`, x + 7, 551, 12, '#7695b7'); });
const scaleIndex = models.findIndex(m => m.asset === 'entropy_ice_scale'), coreIndex = models.findIndex(m => m.asset === 'entropy_order_missile');
if (coreIndex >= 0) {
  const m = models[coreIndex], g = geoms[coreIndex], focus = { ...m, bbmodel: { ...m.bbmodel, elements: m.bbmodel.elements.filter(c => /core|lens|heart|inner|nucleus/i.test(c.name)) } }, focusGeom = focus.bbmodel.elements.length ? modelGeometry(focus, false) : g, frame = frameFor([focusGeom], 950, 525, 1.65);
  label('熵序冰弹 · 晶刃与紫核近景', 41, 605, 22, '#c5d9ed'); panel(m, g, 36, 650, 950, 525, frame);
}
if (scaleIndex >= 0) {
  const m = models[scaleIndex], g = geoms[scaleIndex];
  label('熵冰鳞 · 分面、中脊与背面', 1036, 605, 22, '#c5d9ed'); panel(m, g, 1030, 650, 932, 525);
  panel(m, g, 1712, 856, 238, 270, frameFor([g], 238, 270, 1.5), { yaw: 180, pitch: 0 });
  label('背面 −Z', 1730, 1137, 13, '#98b5d2');
}
label('每件按自身尺寸取景。下排为实际模型近景；彩色区域来自真实 UV 材质，光照只作轻度分面。', 37, 1194, 14, '#8da3bb');
label('预览不替代 Minecraft 中的体型缩放、运动、粒子与真实光照检查。', 37, 1226, 13, '#7892ad');
svg.push('</g></svg>'); fs.writeFileSync(path.join(base, 'preview.svg'), svg.join(''), 'utf8');

// 2x geometry antialiasing; texels were sampled with nearest neighbor throughout.
const final = new Uint8Array(W * H * 4);
for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) for (let c = 0; c < 4; c++) {
  let value = 0; for (let yy = 0; yy < SS; yy++) for (let xx = 0; xx < SS; xx++) value += bitmap[(((y * SS + yy) * W * SS) + x * SS + xx) * 4 + c];
  final[(y * W + x) * 4 + c] = Math.round(value / (SS * SS));
}
fs.writeFileSync(path.join(base, 'preview.png'), encodePNG(W, H, final));

// Windows' installed font renderer supplies Chinese labels without extra packages.
const labelData = Buffer.from(JSON.stringify({ file: path.join(base, 'preview.png'), labels }), 'utf8').toString('base64');
const ps = `$ErrorActionPreference='Stop';Add-Type -AssemblyName System.Drawing;$spec=[Text.Encoding]::UTF8.GetString([Convert]::FromBase64String('${labelData}'))|ConvertFrom-Json;$stream=New-Object IO.MemoryStream(,[IO.File]::ReadAllBytes($spec.file));$original=[Drawing.Image]::FromStream($stream);$bmp=New-Object Drawing.Bitmap($original);$original.Dispose();$stream.Dispose();$g=[Drawing.Graphics]::FromImage($bmp);$g.TextRenderingHint=[Drawing.Text.TextRenderingHint]::AntiAliasGridFit;foreach($row in $spec.labels){$color=[Drawing.ColorTranslator]::FromHtml($row.color);$brush=New-Object Drawing.SolidBrush($color);$font=New-Object Drawing.Font('Microsoft YaHei',[single]$row.size,[Drawing.FontStyle]::Regular,[Drawing.GraphicsUnit]::Pixel);$g.DrawString([string]$row.text,$font,$brush,[single]$row.x,[single]$row.y);$font.Dispose();$brush.Dispose()};$g.Dispose();$bmp.Save($spec.file,[Drawing.Imaging.ImageFormat]::Png);$bmp.Dispose()`;
try { execFileSync('powershell.exe', ['-NoProfile', '-NonInteractive', '-ExecutionPolicy', 'Bypass', '-EncodedCommand', Buffer.from(ps, 'utf16le').toString('base64')], { windowsHide: true, stdio: 'pipe' }); }
catch (e) { console.error('PNG text overlay unavailable; SVG and HTML retain full labels:', e.message); }
console.log(JSON.stringify({ models: models.length, output: ['preview.html', 'preview.svg', 'preview.png'], png: [W, H] }));
