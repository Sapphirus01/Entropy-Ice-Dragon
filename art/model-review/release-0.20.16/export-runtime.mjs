// Export the selected editable artwork using NeoForge's built-in OBJ/composite loaders.
// No Gradle, Java, Minecraft or data-generator tasks. Only owned art resources are written.
import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import {fileURLToPath} from 'node:url';
import {modelGeometry,decodePNG,encodePNG} from './source/runtime/preview-core.mjs';

const root=path.dirname(fileURLToPath(import.meta.url));
const repo=path.resolve(root,'../../..');
const assets='src/main/resources/assets/entropy_ice_dragon';
const namespace='entropy_ice_dragon';
const read=p=>JSON.parse(fs.readFileSync(p,'utf8').replace(/^\uFEFF/,''));
const save=(p,data)=>{fs.mkdirSync(path.dirname(p),{recursive:true});fs.writeFileSync(p,data)};
const json=(p,data)=>save(p,JSON.stringify(data,null,2)+'\n');
const sha=data=>crypto.createHash('sha256').update(data).digest('hex');
const currentManifest=path.join(root,'manifest.json');
if(fs.existsSync(currentManifest)&&read(currentManifest).material_revision){
  throw Error('Historical full export stopped: active selected materials have a newer revision. See ../softened-materials-2026-10-22/README.md for the texture-only revision entry point. No files were written.');
}
const src='../ornate-candidates-2026-10-11';
const choices=[
  {asset:'entropy_icicle',label:'熵冰锥 · 浅霜白冰蓝',source:`${src}/locked/entropy_icicle/model.bbmodel`,meta:`${src}/source/entropy_icicle-metadata.json`,item:'entropy_icicle',entity:true},
  {asset:'entropy_chaos_icicle',label:'熵乱冰锥 · 深靛蓝紫晶',source:`${src}/locked/entropy_chaos_icicle/model.bbmodel`,meta:`${src}/source/entropy_chaos_icicle-metadata.json`,item:'entropy_chaos_icicle',entity:true},
  {asset:'entropy_order_missile',label:'熵序冰弹 · 蓝晶金纹',source:`${src}/royal/entropy_order_missile/model.bbmodel`,meta:`${src}/royal/entropy_order_missile/metadata.json`,entity:true},
  {asset:'entropy_order_fragment',label:'熵序碎片 · 蓝晶金纹',source:'entropy_order_fragment/model.bbmodel',meta:'entropy_order_fragment/metadata.json',item:'entropy_order_fragment'},
  ...[['royal','蓝晶金纹',1],['opal','霜银虹彩',3],['astral','紫晶星辉',4],['aurora','青碧极光',5]].map(([variant,label,modelData])=>({asset:variant==='royal'?'entropy_ice_scale':`entropy_ice_scale_${variant}`,label:`熵冰鳞 · ${label}`,source:`${src}/${variant}/entropy_ice_scale/model.bbmodel`,meta:`${src}/${variant}/entropy_ice_scale/metadata.json`,item:'entropy_ice_scale',variant,modelData})),
];
const atlasSize=128,tile=32,padding=2,stride=36;
const models=[];
for(const choice of choices){
  // Freeze the selected project and metadata locally; later reexports need no old candidates.
  const snap=path.join(root,'source/selected',choice.asset);
  const modelFile=path.join(snap,'model.bbmodel'),metaFile=path.join(snap,'metadata.json');
  if(!fs.existsSync(modelFile)){save(modelFile,fs.readFileSync(path.resolve(root,choice.source)));save(metaFile,fs.readFileSync(path.resolve(root,choice.meta)))}
  const bbmodel=read(modelFile),meta=read(metaFile);
  const atlas=new Uint8Array(atlasSize*atlasSize*4),tiles={};
  bbmodel.textures.forEach((t,i)=>{
    const decoded=decodePNG(t.source);
    if(decoded.width!==tile||decoded.height!==tile)throw Error(`Expected native 32px material: ${choice.asset}/${t.name}`);
    const tx=padding+(i%3)*stride,ty=padding+Math.floor(i/3)*stride;
    if(ty+tile+padding>atlasSize)throw Error('Too many materials for the atlas.');
    for(let y=-padding;y<tile+padding;y++)for(let x=-padding;x<tile+padding;x++){
      const from=(Math.max(0,Math.min(tile-1,y))*tile+Math.max(0,Math.min(tile-1,x)))*4;
      atlas.set(decoded.data.subarray(from,from+4),((ty+y)*atlasSize+tx+x)*4);
    }
    tiles[t.uuid||i]={x:tx,y:ty,width:tile,height:tile,translucent:decoded.translucent,name:t.name};
  });
  const texture=`item/${choice.asset}`;
  const atlasPath=`${assets}/textures/${texture}.png`;
  const png=encodePNG(atlasSize,atlasSize,atlas);
  save(path.join(repo,atlasPath),png);
  // Item particles sample a random quarter of the sprite. Give them a complete
  // opaque material rather than the atlas, whose unused area is transparent.
  const particleTexture=`item/${choice.asset}_particle`;
  const particlePath=`${assets}/textures/${particleTexture}.png`;
  const particlePNG=Buffer.from(bbmodel.textures[0].source.split(',')[1],'base64');
  save(path.join(repo,particlePath),particlePNG);
  if(choice.entity){
    const legacy=choice.asset==='entropy_order_missile'?'entropy_order_missile/entropy_order_missile':`entropy_icicle/${choice.asset}`;
    save(path.join(repo,`${assets}/textures/entity/${legacy}.png`),png);
  }
  const geom=modelGeometry({...meta,bbmodel},false);
  const offset=choice.asset==='entropy_order_missile'?8:0;
  const meshBase=`${assets}/models/mesh/${choice.asset}`;
  const meshResource=`${namespace}:models/mesh/${choice.asset}`;
  const passes={solid:[],glass:[]};
  const faceEvidence=[];
  for(const face of geom.faces){
    const material=tiles[face.texture];
    if(!material)throw Error(`Unbound texture ${choice.asset}/${face.name}`);
    const angle=face.uvRotation*Math.PI/180,uv=face.uv;
    const corners=face.p.map((p,i)=>{
      const a=[0,1,1,0][i]-.5,b=[0,0,1,1][i]-.5;
      const u=uv[0]+(a*Math.cos(angle)-b*Math.sin(angle)+.5)*(uv[2]-uv[0]);
      const v=uv[1]+(a*Math.sin(angle)+b*Math.cos(angle)+.5)*(uv[3]-uv[1]);
      return {p:p.map(n=>(n+offset)/16),uv:[(material.x+u)/atlasSize,(material.y+v)/atlasSize]};
    });
    const a=corners[1].p.map((n,i)=>n-corners[0].p[i]),b=corners[2].p.map((n,i)=>n-corners[0].p[i]);
    const cross=[a[1]*b[2]-a[2]*b[1],a[2]*b[0]-a[0]*b[2],a[0]*b[1]-a[1]*b[0]];
    const order=cross.reduce((s,n,i)=>s+n*face.n[i],0)<0?[0,3,2,1]:[0,1,2,3];
    const entry={name:face.name,corners:order.map(i=>corners[i]),normal:face.n};
    passes[material.translucent?'glass':'solid'].push(entry);
    faceEvidence.push({name:face.name,material:material.name,pass:material.translucent?'glass':'solid'});
  }
  const fmt=n=>Number(n.toFixed(9)).toString();
  const exported={};
  for(const [pass,faces] of Object.entries(passes)){
    if(!faces.length){exported[pass]=null;continue}
    const obj=[`# 0.20.16 ${choice.label}; block units; UV origin top-left`,`mtllib ${choice.asset}.mtl`,'usemtl artwork'];
    let index=1;
    for(const face of faces){
      obj.push(`# ${face.name}`);
      face.corners.forEach(v=>obj.push('v '+v.p.map(fmt).join(' ')));
      face.corners.forEach(v=>obj.push('vt '+v.uv.map(fmt).join(' ')));
      face.corners.forEach(()=>obj.push('vn '+face.normal.map(fmt).join(' ')));
      obj.push('f '+face.corners.map((_,i)=>`${index+i}/${index+i}/${index+i}`).join(' '));
      index+=4;
    }
    const p=`${meshBase}_${pass}.obj`;save(path.join(repo,p),obj.join('\n')+'\n');exported[pass]=p;
  }
  save(path.join(repo,`${meshBase}.mtl`),`# Alpha is supplied by the PNG, rendered in separate composite passes.\nnewmtl artwork\nKd 1 1 1\nKa 0 0 0\nmap_Kd ${namespace}:${texture}\n`);
  const child=pass=>({loader:'neoforge:obj',model:`${meshResource}_${pass}.obj`,automatic_culling:false,shade_quads:true,flip_v:false,emissive_ambient:false,render_type:pass==='glass'?'minecraft:translucent':'minecraft:cutout',textures:{particle:`${namespace}:${particleTexture}`}});
  const resource={loader:'neoforge:composite',ambientocclusion:false,textures:{particle:`${namespace}:${particleTexture}`},children:Object.fromEntries(Object.keys(passes).filter(p=>passes[p].length).map(p=>[p,child(p)])),item_render_order:Object.keys(passes).filter(p=>passes[p].length)};
  let itemPath=null,entityPath=null;
  if(choice.item){
    const old=read(path.join(root,`source/runtime/${choice.item}-item-original.json`));
    const item={...resource,gui_light:old.gui_light||'front',display:old.display};
    if(choice.asset==='entropy_icicle')item.overrides=[
      {predicate:{custom_model_data:1},model:`${namespace}:item/entropy_ice_scale`},
      {predicate:{custom_model_data:2},model:`${namespace}:item/entropy_order_fragment`},
      {predicate:{custom_model_data:3},model:`${namespace}:item/entropy_ice_scale_opal`},
      {predicate:{custom_model_data:4},model:`${namespace}:item/entropy_ice_scale_astral`},
      {predicate:{custom_model_data:5},model:`${namespace}:item/entropy_ice_scale_aurora`},
    ];
    else if(old.overrides)item.overrides=old.overrides;
    itemPath=`${assets}/models/item/${choice.asset}.json`;json(path.join(repo,itemPath),item);
  }
  if(choice.entity){entityPath=`${assets}/models/entity/${choice.asset}.json`;json(path.join(repo,entityPath),resource)}
  const editableDir=path.join(root,'selected',choice.asset);
  const editable=structuredClone(bbmodel);
  for(const t of editable.textures){t.path=t.relative_path=`materials/${path.basename(t.name)}`;save(path.join(editableDir,t.path),Buffer.from(t.source.split(',')[1],'base64'))}
  json(path.join(editableDir,'model.bbmodel'),editable);
  const entry={...meta,asset:choice.asset,label:choice.label,variant:choice.variant||meta.variant,model_path:`selected/${choice.asset}/model.bbmodel`,texture_paths:editable.textures.map(t=>`selected/${choice.asset}/${t.relative_path}`),custom_model_data:choice.modelData||null,runtime:{solid_obj:exported.solid,glass_obj:exported.glass,mtl:`${meshBase}.mtl`,atlas:atlasPath,particle:particlePath,item_json:itemPath,entity_json:entityPath,atlas_size:atlasSize,coordinate_offset:offset,solid_quads:passes.solid.length,glass_quads:passes.glass.length},source_sha256:sha(fs.readFileSync(modelFile)),atlas_sha256:sha(png),particle_sha256:sha(particlePNG),material_tiles:tiles,faces:faceEvidence};
  delete entry.plan_path;
  if(entry.renderer){
    entry.renderer={...entry.renderer};
    delete entry.renderer.shared_entity_width_scale;
    delete entry.renderer.shared_entity_length_scale;
    delete entry.renderer.crystal_tint;
    if(choice.entity && choice.asset!=='entropy_order_missile'){
      entry.renderer.extra_scale=1;
      entry.renderer.owner_scale='icicleModelRelativeTo(owner, SCALE_AT_GROWTH_70)';
      entry.renderer.authored_axis_rotation_x=90;
    }
  }
  models.push(entry);
}
json(path.join(root,'manifest.json'),{schema_version:1,version:'0.20.16',created:'2026-10-11',design:'普通冰锥浅色，熵乱深色；蓝晶冰弹及碎片；四款鳞片按次随机。',models});
json(path.join(root,'backup-info.json'),{commit:'970ead9',remote_master:'c29253909743b27ca4e4ded404cb9b33b2e49fc9',remote:'https://github.com/Sapphirus01/Entropy-Ice-Dragon.git',checked:'2026-10-11',archive:'backup-0.20.15.zip',archive_sha256:sha(fs.readFileSync(path.join(root,'backup-0.20.15.zip'))),notes:'Read-only remote master lookup matched the local archive-doc commit descending from the 0.20.15 resource release. No push was made for 0.20.16.'});
console.log(JSON.stringify({models:models.length,solid_quads:models.reduce((s,m)=>s+m.runtime.solid_quads,0),glass_quads:models.reduce((s,m)=>s+m.runtime.glass_quads,0),version:'0.20.16',runtime_resources:models.map(m=>({asset:m.asset,atlas:m.runtime.atlas,solid:m.runtime.solid_obj,glass:m.runtime.glass_obj}))},null,2));
