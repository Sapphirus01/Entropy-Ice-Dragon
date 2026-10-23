// Edit the existing native pixel materials and publish textures only.
import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import {fileURLToPath} from 'node:url';
import {decodePNG,encodePNG} from '../release-0.20.16/source/runtime/preview-core.mjs';

const root=path.dirname(fileURLToPath(import.meta.url));
const repo=path.resolve(root,'../../..');
const release=path.resolve(root,'../release-0.20.16');
const prefix='art/model-review/release-0.20.16';
const before=path.join(root,'before');
const read=p=>JSON.parse(fs.readFileSync(p,'utf8').replace(/^\uFEFF/,''));
const save=(p,data)=>{fs.mkdirSync(path.dirname(p),{recursive:true});fs.writeFileSync(p,data);};
const json=(p,data)=>save(p,JSON.stringify(data,null,2)+'\n');
const sha=data=>crypto.createHash('sha256').update(data).digest('hex');
const rgb=h=>h.slice(1).match(/../g).map(v=>parseInt(v,16));
const mix=(a,b,f)=>a.map((v,i)=>Math.round(v*(1-f)+b[i]*f));
const soften=c=>{const l=.2126*c[0]+.7152*c[1]+.0722*c[2];return c.map(v=>Math.round(l+(v-l)*.88));};
const hex=c=>'#'+c.map(v=>v.toString(16).padStart(2,'0')).join('');
const decode=bytes=>decodePNG('data:image/png;base64,'+bytes.toString('base64'));
const manifestPath=path.join(release,'manifest.json');
const frozenManifest=path.join(before,'manifest.json');

if(!fs.existsSync(frozenManifest))save(frozenManifest,fs.readFileSync(manifestPath));
const baseline=read(frozenManifest);
const previousPath=path.join(root,'revision.json');
const previous=fs.existsSync(previousPath)?read(previousPath):null;
const outputs=new Map();
const geometries=[];
const allMaterials=[];
const legacyEntity=asset=>asset==='entropy_order_missile'
  ?'src/main/resources/assets/entropy_ice_dragon/textures/entity/entropy_order_missile/entropy_order_missile.png'
  :`src/main/resources/assets/entropy_ice_dragon/textures/entity/entropy_icicle/${asset}.png`;
const owned=[`${prefix}/manifest.json`];
// Previews are derived from current runtime textures and may be refreshed independently.
for(const name of ['preview.png','preview.svg','preview.html']){
  const relative=`${prefix}/${name}`,snapshot=path.join(before,relative);
  if(!fs.existsSync(snapshot))save(snapshot,fs.readFileSync(path.join(repo,relative)));
}
for(const model of baseline.models){
  owned.push(`${prefix}/${model.model_path}`,...model.texture_paths.map(p=>`${prefix}/${p}`));
  owned.push(model.runtime.atlas,model.runtime.particle);
  if(model.runtime.entity_json)owned.push(legacyEntity(model.asset));
  geometries.push(model.runtime.solid_obj,model.runtime.glass_obj,model.runtime.mtl,model.runtime.item_json,model.runtime.entity_json);
}
for(const relative of owned){
  const source=path.join(repo,relative),snapshot=path.join(before,relative);
  if(!fs.existsSync(snapshot))save(snapshot,fs.readFileSync(source));
  const current=sha(fs.readFileSync(source)),original=sha(fs.readFileSync(snapshot));
  if(current!==original && current!==previous?.written_files?.[relative]?.after_sha256){
    throw Error(`Changed outside this revision: ${relative}`);
  }
}
const geometryHashes=Object.fromEntries(geometries.filter(Boolean).map(p=>[p,sha(fs.readFileSync(path.join(repo,p)))]));
for(const [relative,hash] of Object.entries(previous?.geometry_hashes||{})){
  if(geometryHashes[relative]!==hash)throw Error(`Geometry changed since this revision: ${relative}`);
}
const beforeData=relative=>fs.readFileSync(path.join(before,relative));

class Pixels{
  constructor(color){this.data=new Uint8Array(32*32*4);this.rect(0,0,32,32,color);}
  set(x,y,c){if(x<0||y<0||x>=32||y>=32)return;this.data.set([...c,255],(y*32+x)*4);}
  rect(x,y,w,h,c){for(let j=y;j<y+h;j++)for(let i=x;i<x+w;i++)this.set(i,j,c);}
  poly(points,c){
    for(let y=0;y<32;y++)for(let x=0;x<32;x++){
      let inside=false;
      for(let i=0,j=points.length-1;i<points.length;j=i++){
        const a=points[i],b=points[j];
        if((a[1]>y+.5)!==(b[1]>y+.5)&&x+.5<(b[0]-a[0])*(y+.5-a[1])/(b[1]-a[1])+a[0])inside=!inside;
      }
      if(inside)this.set(x,y,c);
    }
  }
  line(points,c){
    for(let i=1;i<points.length;i++){
      let [x,y]=points[i-1];const [tx,ty]=points[i],dx=Math.abs(tx-x),dy=-Math.abs(ty-y),sx=x<tx?1:-1,sy=y<ty?1:-1;
      let error=dx+dy;
      while(true){this.set(x,y,c);if(x===tx&&y===ty)break;const e=error*2;if(e>=dy){error+=dy;x+=sx;}if(e<=dx){error+=dx;y+=sy;}}
    }
  }
}

function scaleSurface(model,back){
  const c=Object.fromEntries(Object.entries(model.palette).map(([k,v])=>[k,rgb(v)]));
  const id=model.variant;
  // Removing pale ornament must not turn its whole area into saturated shadow.
  // Use broad, quieter facets to keep the original style's brightness hierarchy.
  if(id==='royal'){
    c.shadow=mix(c.shadow,c.edge,.16);
    c.body=mix(c.body,c.edge,.16);
    c.mid=mix(c.mid,c.edge,.12);
  }else if(id==='astral'){
    c.shadow=mix(c.shadow,c.mid,.08);
    c.body=mix(c.body,c.mid,.18);
  }else if(id==='aurora'){
    c.body=mix(c.body,c.edge,.27);
    c.shadow=mix(c.shadow,c.edge,.12);
  }
  const p=new Pixels(c.shadow);
  if(id==='royal'){
    p.poly([[16,-4],[33,14],[16,34],[-1,14]],c.body);
    p.poly([[16,1],[16,20],[9,25],[3,14]],mix(c.mid,c.edge,.12));
    p.poly([[16,1],[28,14],[16,30],[16,20],[7,13]],mix(c.body,c.mid,.55));
    p.poly([[16,7],[23,14],[16,26],[16,18],[11,13]],mix(c.body,c.mid,.25));
  }else if(id==='opal'){
    p.rect(0,0,32,32,c.body);
    p.poly([[0,16],[8,13],[16,20],[24,13],[32,16],[32,32],[0,32]],rgb('#678bab'));
    p.poly([[0,21],[10,18],[16,26],[22,18],[32,21],[32,32],[0,32]],rgb('#496a93'));
    p.poly([[0,10],[6,8],[10,12],[7,17],[0,15]],rgb('#c2bdd7'));
    p.poly([[32,10],[26,8],[22,12],[25,17],[32,15]],rgb('#d0bfd9'));
  }else if(id==='astral'){
    p.rect(0,0,32,32,c.shadow);
    p.poly([[0,5],[8,8],[16,5],[24,8],[32,5],[32,21],[0,21]],c.body);
    p.poly([[0,15],[7,17],[16,12],[25,17],[32,15],[32,32],[0,32]],rgb('#a18bc6'));
    p.poly([[0,23],[8,24],[16,19],[24,24],[32,23],[32,32],[0,32]],rgb('#8972ad'));
  }else if(id==='aurora'){
    p.rect(0,0,32,32,mix(c.mid,c.body,.30));
    p.poly([[0,7],[6,4],[14,13],[12,27],[0,24]],c.body);
    p.poly([[32,7],[26,4],[18,13],[20,27],[32,24]],c.body);
    p.poly([[16,-4],[22,9],[19,18],[16,33],[13,18],[10,9]],c.shadow);
    p.poly([[16,0],[18,3],[16,5],[14,3]],mix(c.mid,c.edge,.30));
  }else throw Error(`Unknown scale style ${id}`);
  // One quiet growth seam replaces the nested rings, stars and painted gold veins.
  const seam=mix(c.body,c.shadow,back?.35:.20);
  p.line([[15,7],[15,21],[16,25]],seam);
  p.line([[16,9],[16,20]],mix(c.body,c.mid,back?.18:.35));
  return p.data;
}

function plainShell(model,role){
  const p=Object.fromEntries(Object.entries(model.palette).map(([k,v])=>[k,rgb(v)]));
  const pixels=new Uint8Array(4096),bright=role==='short_shell';
  for(let y=0;y<32;y++)for(let x=0;x<32;x++){
    const u=x%8,end=x>=16;
    let col=bright?p.light:p.dark;
    const diagonal=2+Math.floor(y/8);
    if(u>=diagonal&&u<=6)col=bright?mix(p.light,p.mid,.32):p.body;
    if(u===0||u===7)col=bright?p.mid:mix(p.dark,p.body,.25);
    if(u===1)col=p.edge;
    if(u===6)col=bright?mix(p.light,p.white,.55):p.mid;
    if(role==='short_shell'&&y>=28)col=u<4?p.white:p.edge;
    if(end){const a=x-16;col=a+y/2<14?(bright?p.light:p.body):(bright?p.mid:p.dark);if(a===0||a===15||y===0||y===31)col=p.edge;}
    if(x>=8&&x<16){col=mix(col,p.dark,.15);if(u===0)col=p.edge;}
    pixels.set([...col,255],(y*32+x)*4);
  }
  return pixels;
}

const updated=structuredClone(baseline);
for(const model of updated.models){
  const bbRelative=`${prefix}/${model.model_path}`;
  const original=JSON.parse(beforeData(bbRelative).toString('utf8'));
  const bb=structuredClone(original),materials=[];
  for(const t of bb.textures){
    const old=decodePNG(t.source),role=path.basename(t.name,'.png');
    if(old.width!==32||old.height!==32)throw Error('Expected a native 32px material');
    let pixels=new Uint8Array(old.data);
    if(model.asset.startsWith('entropy_ice_scale')&&(role==='front'||role==='back'))pixels=scaleSurface(model,role==='back');
    if((model.asset==='entropy_order_missile'||model.asset==='entropy_order_fragment')&&['long_shell','short_shell','glass'].includes(role))pixels=plainShell(model,role);
    for(let i=0;i<pixels.length;i+=4){
      pixels.set(soften([...pixels.subarray(i,i+3)]),i);
      pixels[i+3]=old.data[i+3];
    }
    const bytes=encodePNG(32,32,pixels);
    t.source='data:image/png;base64,'+bytes.toString('base64');
    const relative=`${prefix}/selected/${model.asset}/materials/${path.basename(t.name)}`;
    outputs.set(relative,bytes);
    materials.push({texture:t,data:pixels});
    allMaterials.push({asset:model.asset,material:t.name,alpha_preserved:true,sha256:sha(bytes)});
  }
  const withoutTextures=m=>{const copy=structuredClone(m);delete copy.textures;return JSON.stringify(copy);};
  if(withoutTextures(bb)!==withoutTextures(original))throw Error('Geometry or UV changed');
  const textureMetadata=m=>m.textures.map(({source,...rest})=>rest);
  if(JSON.stringify(textureMetadata(bb))!==JSON.stringify(textureMetadata(original)))throw Error('Material binding changed');
  outputs.set(bbRelative,Buffer.from(JSON.stringify(bb,null,2)+'\n'));
  // Preserve the existing UV atlas tiles and their two-pixel edge padding.
  const oldAtlas=decode(beforeData(model.runtime.atlas));
  const atlas=new Uint8Array(oldAtlas.data);
  for(const {texture,data} of materials){
    const tile=model.material_tiles[texture.uuid||texture.id];
    if(!tile)throw Error(`No atlas tile for ${model.asset}/${texture.name}`);
    for(let y=-2;y<34;y++)for(let x=-2;x<34;x++){
      const source=(Math.max(0,Math.min(31,y))*32+Math.max(0,Math.min(31,x)))*4;
      atlas.set(data.subarray(source,source+4),((tile.y+y)*128+tile.x+x)*4);
    }
  }
  for(let i=3;i<atlas.length;i+=4)if(atlas[i]!==oldAtlas.data[i])throw Error('Atlas alpha changed');
  const atlasPNG=encodePNG(128,128,atlas);
  const particlePNG=encodePNG(32,32,materials[0].data);
  outputs.set(model.runtime.atlas,atlasPNG);
  outputs.set(model.runtime.particle,particlePNG);
  if(model.runtime.entity_json)outputs.set(legacyEntity(model.asset),atlasPNG);
  model.atlas_sha256=sha(atlasPNG);
  model.particle_sha256=sha(particlePNG);
  model.editable_sha256=sha(outputs.get(bbRelative));
  model.palette=Object.fromEntries(Object.entries(model.palette).map(([k,v])=>[k,hex(soften(rgb(v)))]));
  model.material_revision='softened-materials-2026-10-22';
  if(model.asset.startsWith('entropy_ice_scale')){
    model.design='保留原款主色分区与几何晶脊，移除多重菱框、星点和绘制金脉，轻度降饱和。';
    model.structure='原有轮廓和色块布局，单一低对比中央生长纹。';
  }else if(model.asset==='entropy_order_missile'||model.asset==='entropy_order_fragment'){
    model.design='保留冰蓝晶面与独立紫晶内芯，移除壳面重复紫粉徽纹，轻度降饱和。';
  }
}
updated.material_revision={
  date:'2026-10-22',
  id:'softened-materials-2026-10-22',
  source_snapshot:'source/selected remains the historical 0.20.16 input',
  active_editables:'selected/*/model.bbmodel',
  rgb_chroma_retention:.88,
  scope:'texture-only; geometry, UV, alpha, runtime JSON and Java unchanged'
};
outputs.set(`${prefix}/manifest.json`,Buffer.from(JSON.stringify(updated,null,2)+'\n'));
for(const [relative,data] of outputs)save(path.join(repo,relative),data);
for(const [relative,hash] of Object.entries(geometryHashes)){
  if(sha(fs.readFileSync(path.join(repo,relative)))!==hash)throw Error(`Geometry resource changed: ${relative}`);
}
const record={
  date:'2026-10-22',source:'existing editable pixel materials',models:updated.models.length,
  native_materials:allMaterials.length,runtime_textures:updated.models.length*2+3,
  rgb_chroma_retention:.88,geometry_uv_bindings_alpha_preserved:true,
  geometry_hashes:geometryHashes,materials:allMaterials,
  written_files:Object.fromEntries([...outputs].map(([p,data])=>[p,{before_sha256:sha(beforeData(p)),after_sha256:sha(data)}])),
  not_run:['Gradle','Java','Minecraft','tests','build','Blockbench GUI']
};
json(previousPath,record);
console.log(JSON.stringify({models:record.models,native_materials:record.native_materials,runtime_textures:record.runtime_textures,written:outputs.size,geometry_uv_alpha_preserved:true}));
