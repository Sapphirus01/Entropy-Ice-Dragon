// Assemble the preserved icicle directions and four independently authored pairs.
// Uses only this folder's source snapshots. Never writes old candidates or src/.
import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import { fileURLToPath } from 'node:url';
const root=path.dirname(fileURLToPath(import.meta.url));
const read=p=>JSON.parse(fs.readFileSync(path.join(root,p),'utf8').replace(/^\uFEFF/,''));
const write=(p,data)=>fs.writeFileSync(path.join(root,p),JSON.stringify(data,null,2)+'\n');
const variants=[
  {id:'royal',path:'royal',label:'A · 蓝晶金纹',description:'宝蓝晶壳、冰青镶边与紫晶内芯；鳞面以细金纹串联晶纹。',palette:{body:'#194ba4',edge:'#82dfec',core:'#ce80e5',gold:'#dfba61'}},
  {id:'opal',path:'opal',label:'B · 霜银虹彩',description:'霜银与湖蓝晶面，局部丁香、粉紫虹彩和深色晶芯。',palette:{body:'#d9edf5',side:'#498bbc',core:'#bd80d0',gold:'#e4c78b'}},
  {id:'astral',path:'astral',label:'C · 紫晶星辉',description:'暗靛紫衬出薰衣草晶面、青白短纹和玫紫核心。',palette:{body:'#292449',facet:'#8d76ba',edge:'#aee8e9',core:'#ea83c9'}},
  {id:'aurora',path:'aurora',label:'D · 青碧极光',description:'深海蓝与孔雀青相接，月白断面和粉紫内嵌纹形成冷色对比。',palette:{body:'#133d64',facet:'#299a9f',edge:'#d3f4ee',core:'#d69adf'}},
];
const pairAssets=['entropy_order_missile','entropy_ice_scale'];
for(const v of variants){
  const models=pairAssets.map(asset=>({...read(`${v.id}/${asset}/metadata.json`),label:asset==='entropy_ice_scale'?'熵冰鳞':'熵序冰弹'}));
  write(`${v.id}/manifest.json`,{schema_version:1,created:'2026-10-11',variant:v,design:v.description,models});
}
write('variants.json',{schema_version:1,created:'2026-10-11',variants,retained:'locked/manifest.json'});
const choices=[['entropy_icicle','frostwhite','浅霜白冰蓝'],['entropy_chaos_icicle','amethyst','深靛蓝紫晶']];
const lockedModels=[];
const retainedEvidence=[];
for(const [asset,choice,label] of choices){
  const original=read(`source/${asset}.bbmodel`),model=structuredClone(original),plan=read(`source/${asset}-plan.json`),metadata=read(`source/${asset}-metadata.json`);
  const folder=path.join(root,'locked',asset);fs.mkdirSync(path.join(folder,'materials'),{recursive:true});
  for(const t of model.textures){
    const filename=path.basename(t.name),data=Buffer.from(t.source.split(',')[1],'base64');
    fs.writeFileSync(path.join(folder,'materials',filename),data);
    t.path=t.relative_path=`materials/${filename}`;
  }
  plan.textures.forEach(t=>{t.path=t.relative_path=`materials/${path.basename(t.name)}`});
  fs.writeFileSync(path.join(folder,'model.bbmodel'),JSON.stringify(model,null,2)+'\n');
  fs.writeFileSync(path.join(folder,'plan.json'),JSON.stringify(plan,null,2)+'\n');
  fs.writeFileSync(path.join(folder,'notes.md'),`# ${metadata.label} · 保留方向\n\n保留用户截图中认可的${label}版本，来自上一轮 ${choice}。本轮只整理外部纹理相对路径，几何、UV、内嵌纹理像素和缩放元数据均保持原样。\n`);
  lockedModels.push({...metadata,description:label,model_path:`${asset}/model.bbmodel`,plan_path:`${asset}/plan.json`,texture_paths:model.textures.map(t=>`${asset}/${t.path}`)});
  const hash=data=>crypto.createHash('sha256').update(data).digest('hex');
  retainedEvidence.push({asset,chosen_variant:choice,geometry_identical:JSON.stringify(model.elements)===JSON.stringify(original.elements),embedded_textures_identical:model.textures.every((t,i)=>t.source===original.textures[i].source),source_sha256:hash(fs.readFileSync(path.join(root,`source/${asset}.bbmodel`))),output_sha256:hash(fs.readFileSync(path.join(folder,'model.bbmodel')))});
}
write('locked/manifest.json',{schema_version:1,design:'用户截图认可的普通浅色、熵乱深色搭配，本轮保留',models:lockedModels});
write('retained-icicles.json',retainedEvidence);
console.log(JSON.stringify({new_variants:variants.length,new_models:variants.length*pairAssets.length,retained_models:lockedModels.length,retained_evidence:retainedEvidence.map(({asset,geometry_identical,embedded_textures_identical})=>({asset,geometry_identical,embedded_textures_identical}))}));
