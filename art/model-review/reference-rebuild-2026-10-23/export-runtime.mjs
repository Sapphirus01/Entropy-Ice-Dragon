// Native artwork export only. No game data generation, Gradle, Java or dependency steps.
import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import {fileURLToPath} from 'node:url';
import {readGeometry} from './geometry.mjs';
import {decodePNG,encodePNG} from '../release-0.20.16/source/runtime/preview-core.mjs';

const here=path.dirname(fileURLToPath(import.meta.url)),repo=path.resolve(here,'../../..');
const assetRoot='src/main/resources/assets/entropy_ice_dragon',ns='entropy_ice_dragon';
const read=p=>JSON.parse(fs.readFileSync(p,'utf8').replace(/^\uFEFF/,''));
const sha=b=>crypto.createHash('sha256').update(b).digest('hex');
const save=(p,b)=>{fs.mkdirSync(path.dirname(p),{recursive:true});fs.writeFileSync(p,b)};
const json=(p,v)=>save(p,JSON.stringify(v,null,2)+'\n');
const source=read(path.join(here,'source-manifest.json'));
const baselineFiles=read(path.join(here,'baseline.json')).files;
const priorPath=path.join(here,'manifest.json'),prior=fs.existsSync(priorPath)?read(priorPath):null;
const output=new Map(),models=[];
const add=(rel,bytes)=>{if(!rel.startsWith(assetRoot+'/'))throw Error('Runtime output outside namespace');output.set(rel,Buffer.isBuffer(bytes)?bytes:Buffer.from(bytes))};
const addJSON=(rel,value)=>add(rel,JSON.stringify(value,null,2)+'\n');
const original=rel=>{
  const backup=path.join(here,'before',rel);
  return read(fs.existsSync(backup)?backup:path.join(repo,rel));
};

function packTextures(bb){
  const decoded=bb.textures.map((t,i)=>({t,key:t.uuid||i,...decodePNG(t.source)}));
  if(decoded.some(t=>t.translucent))throw Error('This revision requires fully opaque materials');
  let size=64,tiles;
  for(;size<=512;size*=2){
    tiles={};let x=2,y=2,row=0,ok=true;
    for(const t of decoded){
      if(t.width+4>size||t.height+4>size){ok=false;break}
      if(x+t.width+2>size){x=2;y+=row+4;row=0}
      if(y+t.height+2>size){ok=false;break}
      tiles[t.key]={x,y,width:t.width,height:t.height,name:t.t.name};
      x+=t.width+4;row=Math.max(row,t.height);
    }
    if(ok)break;
  }
  if(size>512)throw Error('Material atlas budget exceeded');
  const pixels=new Uint8Array(size*size*4);
  for(const t of decoded){
    const slot=tiles[t.key];
    for(let y=-2;y<t.height+2;y++)for(let x=-2;x<t.width+2;x++){
      const k=(Math.max(0,Math.min(t.height-1,y))*t.width+Math.max(0,Math.min(t.width-1,x)))*4;
      pixels.set(t.data.subarray(k,k+4),((slot.y+y)*size+slot.x+x)*4);
    }
  }
  return {size,tiles,png:encodePNG(size,size,pixels),particle:Buffer.from(bb.textures[0].source.split(',')[1],'base64')};
}

for(const m of source.models){
  const input=path.resolve(here,m.model_path);
  if(!input.startsWith(here+path.sep))throw Error('Editable outside revision');
  const bb=read(input),geom=readGeometry(bb),packed=packTextures(bb);
  const dimensions=geom.bounds.max.map((n,i)=>n-geom.bounds.min[i]);
  const target=m.target_size.blockbench_units;
  if(dimensions.some((n,i)=>n>target[i]+1e-4))throw Error(`Size budget exceeded: ${m.asset} ${dimensions}`);
  const offset=m.asset==='entropy_order_missile'?8:0;
  const objPath=`${assetRoot}/models/mesh/${m.asset}_solid.obj`,mtlPath=`${assetRoot}/models/mesh/${m.asset}.mtl`;
  const atlasPath=`${assetRoot}/textures/item/${m.asset}.png`,particlePath=`${assetRoot}/textures/item/${m.asset}_particle.png`;
  const texture=`${ns}:item/${m.asset}`,particleTexture=`${texture}_particle`;
  const obj=[`# Reference crystal-plane rebuild 2026-10-23; block units; UV origin top-left`,`mtllib ${m.asset}.mtl`,'usemtl artwork'];
  const fmt=n=>Number(n.toFixed(9)).toString();let index=1;
  for(const f of geom.faces){
    const tile=packed.tiles[f.texture];if(!tile)throw Error(`Missing material: ${f.name}`);
    const uv=f.vertexUV.map(v=>{
      if(v[0]<-1e-5||v[0]>tile.width+1e-5||v[1]<-1e-5||v[1]>tile.height+1e-5)throw Error(`UV out of native tile: ${m.asset}/${f.name}`);
      return [(tile.x+v[0])/packed.size,(tile.y+v[1])/packed.size];
    });
    obj.push('g '+f.name.replace(/[^A-Za-z0-9_/-]/g,'_'));
    for(const p of f.p)obj.push('v '+p.map(n=>fmt((n+offset)/16)).join(' '));
    for(const p of uv)obj.push('vt '+p.map(fmt).join(' '));
    for(const p of f.p)obj.push('vn '+f.n.map(fmt).join(' '));
    obj.push('f '+f.p.map((_,i)=>`${index+i}/${index+i}/${index+i}`).join(' '));index+=f.p.length;
  }
  add(objPath,obj.join('\n')+'\n');
  add(mtlPath,`# Flat opaque ice; colors and pixel texture come from the atlas.\nnewmtl artwork\nKd 1 1 1\nKa 0 0 0\nmap_Kd ${texture}\n`);
  add(atlasPath,packed.png);add(particlePath,packed.particle);
  const entity=['entropy_icicle','entropy_chaos_icicle','entropy_order_missile'].includes(m.asset);
  const item=m.asset!=='entropy_order_missile';
  const child={loader:'neoforge:obj',model:`${ns}:models/mesh/${m.asset}_solid.obj`,automatic_culling:false,shade_quads:true,flip_v:false,emissive_ambient:false,render_type:'minecraft:cutout',textures:{particle:particleTexture}};
  const replace=old=>({...old,loader:'neoforge:composite',ambientocclusion:false,textures:{...old.textures,particle:particleTexture},children:{solid:child},item_render_order:['solid']});
  let itemPath=null,entityPath=null,legacyPath=null;
  if(item){itemPath=`${assetRoot}/models/item/${m.asset}.json`;addJSON(itemPath,replace(original(itemPath)))}
  if(entity){
    entityPath=`${assetRoot}/models/entity/${m.asset}.json`;addJSON(entityPath,replace(original(entityPath)));
    const folder=m.asset==='entropy_order_missile'?'entropy_order_missile':'entropy_icicle';
    legacyPath=`${assetRoot}/textures/entity/${folder}/${m.asset}.png`;add(legacyPath,packed.png);
  }
  models.push({...m,dimensions,bounds:geom.bounds,element_count:bb.elements.length,mesh_stats:geom.meshStats,editable_sha256:sha(fs.readFileSync(input)),runtime:{solid_obj:objPath,glass_obj:null,mtl:mtlPath,atlas:atlasPath,particle:particlePath,item_json:itemPath,entity_json:entityPath,legacy_texture:legacyPath,atlas_size:packed.size,coordinate_offset:offset,faces:geom.faces.length,triangles:geom.faces.filter(f=>f.p.length===3).length,quads:geom.faces.filter(f=>f.p.length===4).length},atlas_sha256:sha(packed.png),particle_sha256:sha(packed.particle),material_tiles:packed.tiles});
}

// A staging export permits visual review without replacing production resources.
if(process.argv.includes('--stage')){
  const prefix='art/model-review/reference-rebuild-2026-10-23/stage/';
  for(const [rel,bytes] of output)save(path.join(repo,prefix,rel),bytes);
  const staged=models.map(m=>({...m,runtime:Object.fromEntries(Object.entries(m.runtime).map(([k,v])=>[k,typeof v==='string'&&v.startsWith(assetRoot+'/')?prefix+v:v]))}));
  json(path.join(here,'stage-manifest.json'),{schema_version:1,date:'2026-10-23',revision:'reference-rebuild-staging',models:staged});
  console.log(JSON.stringify({staged_models:staged.length,files:output.size,production_files_written:0}));
  process.exit(0);
}
// Validate every intended destination before replacing any file. Backups never change.
for(const [rel] of output){
  const dest=path.join(repo,rel),backup=path.join(here,'before',rel);
  if(!fs.existsSync(dest))throw Error(`Unexpected new runtime destination: ${rel}`);
  const current=sha(fs.readFileSync(dest));
  if(fs.existsSync(backup)){
    const baseline=sha(fs.readFileSync(backup)),previous=prior?.written_files?.find(f=>f.path===rel)?.after_sha256;
    if(current!==baseline&&current!==previous)throw Error(`Newer external edit protected: ${rel}`);
  }else if(current!==baselineFiles[rel])throw Error(`Runtime destination changed since inspection: ${rel}`);
}
const written=[];
for(const [rel,bytes] of output){
  const dest=path.join(repo,rel),backup=path.join(here,'before',rel);
  if(!fs.existsSync(backup))save(backup,fs.readFileSync(dest));
  const before=sha(fs.readFileSync(backup));save(dest,bytes);
  written.push({path:rel,before_sha256:before,after_sha256:sha(bytes)});
}
json(priorPath,{schema_version:1,date:'2026-10-23',revision:'reference-rebuild',approved_reference:'approved-reference.png',approved_reference_sha256:sha(fs.readFileSync(path.join(here,'approved-reference.png'))),game_version_changed:false,java_changed:false,models,written_files:written,validation:'Native source and exported resource checks only; IDEA game validation pending.'});
console.log(JSON.stringify({models:models.length,runtime_files:written.length,faces:models.reduce((s,m)=>s+m.runtime.faces,0),alpha:'fully opaque',backup:'before/'}));
