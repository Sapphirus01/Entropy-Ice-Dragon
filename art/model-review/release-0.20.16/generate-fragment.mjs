// Editable release artwork. Writes only the fragment source assets in this folder.
import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import {fileURLToPath} from 'node:url';

const root=path.dirname(fileURLToPath(import.meta.url));
const sourceDir=path.join(root,'source','fragment');
fs.mkdirSync(sourceDir,{recursive:true});
const snapshot=path.join(sourceDir,'geometry.json');
if(!fs.existsSync(snapshot)) {
  const geometry=JSON.parse(fs.readFileSync(path.join(root,'../palette-candidates-2026-10-11/source/geometry.json'),'utf8'));
  fs.writeFileSync(snapshot,JSON.stringify(geometry.models.find(m=>m.asset==='entropy_order_fragment'),null,2)+'\n');
}
const source=JSON.parse(fs.readFileSync(snapshot,'utf8'));
const roles=['long_shell','short_shell','edge','core'];
const reference=path.join(root,'../ornate-candidates-2026-10-11/royal/entropy_order_missile');
const paletteFile=path.join(sourceDir,'palette.json');
if(!fs.existsSync(paletteFile)) {
  const metadata=JSON.parse(fs.readFileSync(path.join(reference,'metadata.json'),'utf8'));
  fs.writeFileSync(paletteFile,JSON.stringify(metadata.palette,null,2)+'\n');
}
const palette=JSON.parse(fs.readFileSync(paletteFile,'utf8'));
for(const role of roles) {
  const target=path.join(sourceDir,role+'.png');
  if(!fs.existsSync(target))fs.copyFileSync(path.join(reference,'materials',role+'.png'),target);
}
const output=path.join(root,source.asset);
fs.mkdirSync(path.join(output,'materials'),{recursive:true});
function uuid(value){const h=crypto.createHash('sha256').update(value).digest('hex');return `${h.slice(0,8)}-${h.slice(8,12)}-4${h.slice(13,16)}-a${h.slice(17,20)}-${h.slice(20,32)}`;}
function roleFor(c){
  if(c.material==='core'||c.material==='edge')return c.material;
  return c.name==='slanted_short_broken_end'?'short_shell':'long_shell';
}
// Fragment faces sample the selected missile's jewel panel; widths and heights
// are cropped for the short broken pieces instead of stretching an entire atlas.
function facesFor(c){
  const role=roleFor(c),texture=roles.indexOf(role),faces={};
  let panel=[0,0,8,32];
  if(c.name==='left_lower_residual_crystal')panel=[0,23,8,32];
  if(c.name==='slanted_short_broken_end')panel=[0,14,8,32];
  if(c.name==='thin_blue_backing_behind_core')panel=[2,20,7,32];
  if(role==='edge')panel=[2,2,6,30];
  if(role==='core')panel=[0,5,8,29];
  for(const face of ['north','east','south','west','up','down']){
    let uv=panel;
    if(face==='east'||face==='west')uv=role==='edge'?panel:role==='core'?[0,5,8,29]:[8,panel[1],16,panel[3]];
    if(face==='up'||face==='down')uv=role==='edge'?[2,10,6,14]:role==='core'?[0,11,8,19]:[16,8,32,24];
    faces[face]={uv:[...uv],texture};
  }
  return faces;
}
const textures=roles.map((role,index)=>{
  const bytes=fs.readFileSync(path.join(sourceDir,role+'.png')),rel=`materials/${role}.png`;
  fs.writeFileSync(path.join(output,rel),bytes);
  return {name:role+'.png',path:rel,relative_path:rel,uuid:uuid('fragment-royal-texture-'+role),id:String(index),width:32,height:32,uv_width:32,uv_height:32,mode:'bitmap',saved:true,visible:true,particle:index===0,render_mode:'default',source:'data:image/png;base64,'+bytes.toString('base64')};
});
const cubes=source.cubes.map(c=>({...structuredClone(c),material:roleFor(c),faces:facesFor(c)}));
const groups=roles.map((role,index)=>({name:role,origin:source.pivot,color:index,uuid:uuid('fragment-royal-group-'+role)}));
const elements=cubes.map(c=>({name:c.name,from:c.from,to:c.to,rotation:c.rotation,origin:c.origin,faces:Object.fromEntries(Object.entries(c.faces).map(([name,face])=>[name,{...face,texture:textures[face.texture].uuid}])),uuid:c.uuid,type:'cube',box_uv:false,rescale:false,autouv:0,color:roles.indexOf(c.material)}));
const model={meta:{format_version:'5.0',model_format:'free',box_uv:false},name:'royal_entropy_order_fragment',model_identifier:'entropy_ice_dragon:entropy_order_fragment',visible_box:[1,1,0],resolution:{width:32,height:32},elements,textures,groups,outliner:groups.map(g=>({uuid:g.uuid,isOpen:true,children:cubes.filter(c=>c.material===g.name).map(c=>c.uuid)}))};
const plan={name:model.name,model_identifier:model.model_identifier,model_format:'free',format_version:'5.0',target_size:source.target_size,texture_width:32,texture_height:32,axis:source.axis,pivot:source.pivot,renderer:source.renderer,textures:roles.map(role=>({name:role,path:`materials/${role}.png`,width:32,height:32})),cubes,groups:groups.map(g=>({name:g.name,origin:g.origin,children:cubes.filter(c=>c.material===g.name).map(c=>c.name)}))};
const {cubes:discard,...metadataSource}=source;
const metadata={...metadataSource,variant:'royal',label:'熵冰碎片',palette,design:'宝蓝薄晶片保留冰青断口与紫粉残芯，与选定的蓝晶冰弹使用相同材质。',structure:'主薄片深宝蓝，短断端冰青；晶棱和断口呈冰白亮面，紫芯集中在断裂处。',texture_paths:roles.map(role=>`${source.asset}/materials/${role}.png`),cube_count:cubes.length,material_mapping:'long_shell/short_shell/edge/core; all opaque; no gold',source_materials:'ornate-candidates-2026-10-11/royal/entropy_order_missile/materials'};
for(const [name,data] of Object.entries({'model.bbmodel':model,'plan.json':plan,'metadata.json':metadata}))fs.writeFileSync(path.join(output,name),JSON.stringify(data,null,2)+'\n');
fs.writeFileSync(path.join(output,'notes.md'),`# 蓝晶配色 · 熵冰碎片\n\n与本版选定的熵序冰弹共用宝蓝长壳、冰青短壳、冰白晶棱及紫粉晶芯材质，按薄碎片重新分配 UV。金色仅用于鳞片，碎片无金色。\n\n- 几何：保留上一版 10 个立方体的坐标、旋转、枢轴与薄片轮廓。\n- 尺寸预算：7.778175 × 11 × 7.778175 Blockbench 单位；实际边界 4.749627 × 10.406553 × 1.364961；主轴 +Y，枢轴 [8, 8, 8]。\n- 材质：四张独立 32 × 32 PNG，完整内嵌到 model.bbmodel；均为不透明像素。\n- UV：前后晶面使用纵向宝石面板；薄侧面采样窄斜面，断端独立采样端面；短碎片裁切面板，避免把整张材质压缩进小面。\n- 缩放：extra_scale = 1.05，item_fixed_scale = 1.15，现有龙龄缩放记录为元数据，未烘焙进几何。\n- 编辑源：../generate-fragment.mjs 与 ../source/fragment/；生成器只写本碎片编辑资源，不替换正式运行时资源。\n- Blockbench 打开效果和游戏内运动仍需人工确认；文件存在与静态预览不能证明游戏效果。\n`,'utf8');
console.log(JSON.stringify({output,models:1,cubes:cubes.length,textures:roles.length}));
