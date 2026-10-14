// Candidate artwork exporter. Node built-ins only; never writes runtime resources.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import zlib from 'node:zlib';
import crypto from 'node:crypto';

const root=path.dirname(fileURLToPath(import.meta.url));
const snapshot=path.join(root,'source','missile.json');
fs.mkdirSync(path.dirname(snapshot),{recursive:true});
if(!fs.existsSync(snapshot)) {
  const old=JSON.parse(fs.readFileSync(path.join(root,'../palette-candidates-2026-10-11/source/geometry.json'),'utf8'));
  fs.writeFileSync(snapshot,JSON.stringify(old.models.find(m=>m.asset==='entropy_order_missile'),null,2)+'\n');
}
const source=JSON.parse(fs.readFileSync(snapshot,'utf8'));
const roles=['long_shell','short_shell','nucleus','core','edge','glass'];
const variants={
  royal:{label:'蓝晶华冠',description:'深宝蓝前瓣、冰青后瓣与玫紫晶核，亮边沿晶棱收束。',palette:{dark:'#132a6b',body:'#225fba',mid:'#418bd5',light:'#d9f4fb',edge:'#89e8f4',violet:'#6637b4',rose:'#da78d8',core:'#eda9ed',white:'#effbff',accent:'#6e9ff2'},structure:'前长壳深宝蓝，后短壳明亮冰青；白色嵌线围绕宝石切面。'},
  opal:{label:'霜银虹彩',description:'霜银长瓣包住紫核，湖蓝短瓣和局部粉紫折光形成冷暖宝石对照。',palette:{dark:'#204578',body:'#579cbe',mid:'#9ac6df',light:'#ebf9f5',edge:'#d5f1f9',violet:'#8369c0',rose:'#e7a3d8',core:'#bd74df',white:'#fffbff',accent:'#aba4e5'},structure:'前长壳大面积霜银白、后短壳湖蓝，虹彩只占局部斜切面。'},
  astral:{label:'紫晶星辉',description:'靛紫壳面承托薰衣草晶棱，青白短星纹和玫紫核集中在切面交界。',palette:{dark:'#271d58',body:'#563491',mid:'#9367bd',light:'#c2b0ed',edge:'#b1daec',violet:'#4b256f',rose:'#f395d8',core:'#df6aca',white:'#e8f5ff',accent:'#927ee0'},structure:'长瓣上半部薰衣草亮面、下半部靛紫；短瓣反向分区，形成环抱星核的明暗节奏。'},
  aurora:{label:'青碧极光',description:'孔雀青大晶面、深海蓝阴面与月白端部交接，粉紫核心留作焦点。',palette:{dark:'#123954',body:'#156482',mid:'#27acb0',light:'#78d6d3',edge:'#a9ede2',violet:'#5d3c96',rose:'#e38bd5',core:'#bc68d0',white:'#e3faf3',accent:'#46c5bb'},structure:'长瓣下半部青碧亮面、上半部深海蓝；短瓣反向，月白尖端与蓝晶方案形成不同光区。'}
};
const rgb=h=>[1,3,5].map(i=>parseInt(h.slice(i,i+2),16));
const mix=(a,b,t)=>a.map((x,i)=>Math.round(x+(b[i]-x)*t));
function uuid(s){const h=crypto.createHash('sha256').update(s).digest('hex');return `${h.slice(0,8)}-${h.slice(8,12)}-4${h.slice(13,16)}-a${h.slice(17,20)}-${h.slice(20,32)}`;}
function crc(buf){let c=0xffffffff;for(const x of buf){c^=x;for(let i=0;i<8;i++)c=(c>>>1)^((c&1)?0xedb88320:0);}return(c^0xffffffff)>>>0;}
function chunk(type,data){const t=Buffer.from(type),out=Buffer.alloc(12+data.length);out.writeUInt32BE(data.length);t.copy(out,4);data.copy(out,8);out.writeUInt32BE(crc(Buffer.concat([t,data])),8+data.length);return out;}
function png(pixels){const ih=Buffer.alloc(13);ih.writeUInt32BE(32,0);ih.writeUInt32BE(32,4);ih[8]=8;ih[9]=6;const raw=Buffer.alloc(32*(1+128));for(let y=0;y<32;y++)Buffer.from(pixels.subarray(y*128,(y+1)*128)).copy(raw,y*129+1);return Buffer.concat([Buffer.from([137,80,78,71,13,10,26,10]),chunk('IHDR',ih),chunk('IDAT',zlib.deflateSync(raw)),chunk('IEND',Buffer.alloc(0))]);}

// Every texture contains a longitudinal 8x32 jewel panel in x=0..7,
// an 8x32 narrow bevel at x=8..15, and an end facet at x=16..31.
// All shell faces explicitly sample these areas; decoration is never hidden in unused UVs.
function texture(id,role){
  const p=Object.fromEntries(Object.entries(variants[id].palette).map(([k,v])=>[k,rgb(v)]));
  const pixels=new Uint8Array(4096);
  for(let y=0;y<32;y++)for(let x=0;x<32;x++){
    let col=p.body,alpha=255;
    const u=x%8, v=y, end=x>=16;
    const long=role==='long_shell'||role==='glass';
    let bright;
    if(id==='royal')bright=!long;
    if(id==='opal')bright=long;
    if(id==='astral')bright=long?v<16:v>=16;
    if(id==='aurora')bright=long?v>=16:v<16;
    if(role==='long_shell'||role==='short_shell'||role==='glass'){
      col=bright?p.light:p.dark;
      // Three broad gem facets, with one stair-stepped diagonal rather than noise.
      const diagonal=2+Math.floor(y/8);
      if(u>=diagonal&&u<=6)col=bright?mix(p.light,p.mid,.32):p.body;
      if(u===0||u===7)col=bright?p.mid:mix(p.dark,p.body,.25);
      if(u===1)col=p.edge;
      if(u===6)col=bright?mix(p.light,p.white,.55):p.mid;
      // A violet lozenge at the junction, surrounded by a narrow pearl setting.
      const diamond=Math.abs(u-3.5)+Math.abs(v-16)/2;
      if(diamond<=3.8&&diamond>=2.2)col=bright?p.mid:p.edge;
      if(diamond<2.2)col=v<16?p.rose:p.violet;
      if(diamond<.9)col=p.core;
      if(role==='short_shell'&&v>=28)col=u<4?p.white:p.edge;
      // End caps are large, cut crystal planes instead of carrying stretched bars.
      if(end){const a=x-16,b=y;col=a+b/2<14?(bright?p.light:p.body):(bright?p.mid:p.dark);if(a===0||a===15||b===0||b===31)col=p.edge;}
      if(x>=8&&x<16){col=mix(col,p.dark,.15);if(u===0)col=p.edge;}
      if(id==='opal'&&u>=4&&v>=7&&v<=12&&!end)col=v<10?p.rose:p.accent;
      if(id==='astral'&&!end&&((u===4&&v>=5&&v<=9)||(v===7&&u>=3&&u<=5)))col=p.white;
      if(id==='aurora'&&!end&&v<=3)col=u<5?p.white:p.light;
      if(role==='glass'){
        // One local translucent window. Alpha layout is identical in every style.
        alpha=(u===0||u===7)?208:((u===1||u===6)?172:104);
        if(end)alpha=172;
      }
    } else if(role==='nucleus'){
      const d=Math.abs((x%16)-7.5)+Math.abs(y-15.5)*.55;
      col=d<5?p.rose:d<10?p.violet:p.dark;
      if(d>=9&&d<10)col=p.edge;
      if((x%16)<4)col=mix(col,p.mid,.28);
    } else if(role==='core'){
      const q=x%8;col=q<=1?p.violet:q<=3?p.rose:q<=5?p.core:p.violet;
      if(y<6||y>27)col=p.violet;
      if((q===3||q===4)&&y>=10&&y<=20)col=mix(p.core,p.white,.6);
      if(y===15&&q>=2&&q<=5)col=p.white;
    } else if(role==='edge'){
      col=u<2?p.mid:u<5?p.edge:p.white;
      if(y<3||y>28)col=p.light;
      if(y===10||y===22)col=p.white;
    }
    const i=(y*32+x)*4;pixels.set([...col,alpha],i);
  }
  return png(pixels);
}
function roleFor(c){if(c.name.includes('converging'))return c.material==='glass'?'glass':'long_shell';if(c.name.includes('short_shell'))return 'short_shell';if(c.material==='edge')return 'edge';if(c.material==='core')return 'core';return 'nucleus';}
function facesFor(c){const role=roleFor(c),index=roles.indexOf(role),faces={};for(const face of ['north','east','south','west','up','down']){
  const uv=face==='north'||face==='south'?[16,0,32,32]:face==='east'||face==='west'?[0,0,8,32]:[8,0,16,32];
  faces[face]={uv,texture:index,...(face==='east'||face==='west'?{rotation:90}:{})};
}return faces;}
for(const [id,v] of Object.entries(variants)){
  const dir=path.join(root,id,source.asset);fs.mkdirSync(path.join(dir,'materials'),{recursive:true});
  const textures=roles.map((role,i)=>{const bytes=texture(id,role),rel=`materials/${role}.png`;fs.writeFileSync(path.join(dir,rel),bytes);return {name:`${role}.png`,path:rel,relative_path:rel,uuid:uuid(`missile-texture-${role}`),id:String(i),width:32,height:32,uv_width:32,uv_height:32,mode:'bitmap',saved:true,visible:true,particle:i===0,render_mode:'default',source:`data:image/png;base64,${bytes.toString('base64')}`};});
  const cubes=source.cubes.map(c=>({...structuredClone(c),material:roleFor(c),faces:facesFor(c)}));
  const groups=roles.map((r,i)=>({name:r,origin:source.pivot,color:i,uuid:uuid(`missile-group-${r}`)}));
  const elements=cubes.map(c=>({name:c.name,from:c.from,to:c.to,rotation:c.rotation,origin:c.origin,faces:Object.fromEntries(Object.entries(c.faces).map(([k,f])=>[k,{...f,texture:textures[f.texture].uuid}])),uuid:c.uuid,type:'cube',box_uv:false,rescale:false,autouv:0,color:roles.indexOf(c.material)}));
  const model={meta:{format_version:'5.0',model_format:'free',box_uv:false},name:`${id}_${source.asset}`,model_identifier:`entropy_candidates:${id}/${source.asset}`,visible_box:[1,1,0],resolution:{width:32,height:32},elements,textures,groups,outliner:groups.map((g,i)=>({uuid:g.uuid,isOpen:true,children:cubes.filter(c=>c.material===roles[i]).map(c=>c.uuid)}))};
  const plan={name:model.name,model_identifier:model.model_identifier,model_format:'free',format_version:'5.0',target_size:source.target_size,texture_width:32,texture_height:32,textures:roles.map(role=>({name:role,path:`materials/${role}.png`,width:32,height:32})),cubes,groups:groups.map(g=>({name:g.name,origin:g.origin,children:cubes.filter(c=>c.material===g.name).map(c=>c.name)}))};
  const {cubes:discard,...meta}=source;
  const metadata={...meta,variant:id,label:'熵序冰弹',palette:v.palette,design:v.description,structure:v.structure,texture_paths:roles.map(role=>`${source.asset}/materials/${role}.png`),cube_count:cubes.length};
  for(const [name,data]of Object.entries({'model.bbmodel':model,'plan.json':plan,'metadata.json':metadata}))fs.writeFileSync(path.join(dir,name),JSON.stringify(data,null,2)+'\n');
  fs.writeFileSync(path.join(dir,'notes.md'),`# ${v.label} · 熵序冰弹\n\n${v.description}\n\n${v.structure}\n\n- 几何：冻结上一轮 15 个立方体，尺寸预算 8 × 8 × 18.5 Blockbench 单位；主轴 +Z。全部顶点、旋转及枢轴保留。\n- 材质：六张独立 32 × 32 像素 PNG；长壳、短壳、中心宝石、内芯、亮棱和晶窗独立编辑。冰弹不使用金色。\n- 配色对比：四款使用完全相同几何、UV、面绑定和 alpha，仅 RGB 分布变化。候选间差异见总目录的差异报告。\n- UV：侧面按纵向面板采样，晶面主装饰在实际采样区内；端面为独立切面。紫粉内芯与晶窗共同体现晶核。\n- 透明：仅 glass.png 使用半透明；同款不同面的透明排序还需 Blockbench 与游戏内确认。\n- 渲染缩放：extra_scale = 1.7，现有龙龄缩放仅记录为元数据，未烘焙进模型。\n- 此处为独立 generic/free Blockbench 候选，未导出或替换正式 Java / GeckoLib 资源。\n`);
  console.log(`${id}: ${cubes.length} cubes, ${textures.length} embedded 32x32 textures`);
}
