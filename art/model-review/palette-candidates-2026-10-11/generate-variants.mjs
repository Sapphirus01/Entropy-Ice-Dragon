/** Four editable Minecraft pixel-material studies. Node built-ins only.
 * Geometry + UV are frozen in source/geometry.json; this file authors new pixels.
 * No original candidates or game resources are written. No randomness or blur.
 */
import fs from 'node:fs/promises';
import path from 'node:path';
import crypto from 'node:crypto';
import {deflateSync} from 'node:zlib';
import {fileURLToPath} from 'node:url';
const root=path.dirname(fileURLToPath(import.meta.url));
const roles=['ice','edge','core','scale','gold','glass'];
const variants=[
  {id:'frostwhite',label:'A · 霜白冰蓝',description:'霜白主晶面、天青过渡和成片钴蓝冰影相接，浅紫内芯。鳞面由浅色冰鳞和偏右的蓝色阴面构成。',path:'frostwhite',palette:{shadow:'#244785',body:'#b3dceb',transition:'#54a4c5',light:'#edf9f6',edge:'#79cfe2',core:'#ccb3ee',gold:'#eab85e'},structure:'左上霜白、中央天青，右下有约四分之一的钴蓝斜切晶面。',ice:['#244785','#5484ac','#54a4c5','#b3dceb','#edf9f6'],core:['#51487d','#8175a9','#b09ad9','#ccb3ee','#eadcfa']},
  {id:'amethyst',label:'B · 靛蓝紫晶',description:'深靛底壳配宝石蓝侧晶和较大的紫晶面，冰青切口、玫紫内芯。鳞面交错呈现蓝晶阴面与紫色盾状切面。',path:'amethyst',palette:{shadow:'#191c45',body:'#363064',blue:'#235d98',facet:'#8256b2',edge:'#75cfda',core:'#e178c5',gold:'#c89559'},structure:'暗靛底壳；宝石蓝侧晶、中央紫晶楔面和少量青亮切口。',ice:['#191c45','#214574','#235d98','#643c91','#8256b2'],core:['#422454','#714173','#a64c91','#d477bd','#f2b9df']},
  {id:'glacier',label:'C · 青碧冰川',description:'青碧主体上有成片深海蓝对切面与局部霜白断层，紫色内芯。鳞面用青碧叠层、海蓝阴面和薄霜白边呈现冰川质感。',path:'glacier',palette:{shadow:'#163e69',body:'#218d98',facet:'#32a5ad',light:'#d0ece9',edge:'#c6efee',core:'#8750bb',gold:'#dcaf54'},structure:'中明度青碧主体；左上深海蓝斜面，右中部有霜白断层。',ice:['#163e69','#247280','#218d98','#32a5ad','#d0ece9'],core:['#422666','#643b8c','#8750bb','#a778d2','#d4b5ed']},
  {id:'moonstone',label:'D · 月白堇紫',description:'蓝紫、雾紫与珍珠色组成连续的三档晶面转折，亮面集中在晶体下半和鳞片右侧；青晶棱、紫粉内芯。',path:'moonstone',palette:{shadow:'#393569',body:'#655d91',mist:'#9692b9',light:'#dddff3',edge:'#61bccb',core:'#d0a0db',gold:'#dfb87c'},structure:'上部蓝紫、中部雾紫、下部月白的三档斜切晶面，和A明暗重心相反。',ice:['#393569','#514779','#78719f','#a9abc9','#dddff3'],core:['#583368','#825387','#ab78b6','#d0a0db','#f0d4ef']},
];
const rgb=h=>h.slice(1).match(/../g).map(s=>parseInt(s,16));
const rgba=(h,a=255)=>[...rgb(h),a];
class Pixels{
 constructor(w=32,h=32,color='#000000'){this.width=w;this.height=h;this.data=Buffer.alloc(w*h*4);this.rect(0,0,w,h,color);}
 set(x,y,color,a=255){if(x<0||y<0||x>=this.width||y>=this.height)return;const p=(y*this.width+x)*4,c=Array.isArray(color)?color:rgba(color,a);for(let i=0;i<4;i++)this.data[p+i]=c[i];}
 rect(x,y,w,h,c,a=255){for(let yy=y;yy<y+h;yy++)for(let xx=x;xx<x+w;xx++)this.set(xx,yy,c,a);}
 poly(points,c,a=255){for(let y=0;y<this.height;y++)for(let x=0;x<this.width;x++){let inside=false;for(let i=0,j=points.length-1;i<points.length;j=i++){const u=points[i],v=points[j];if(((u[1]>y+.5)!=(v[1]>y+.5))&&(x+.5<(v[0]-u[0])*(y+.5-u[1])/(v[1]-u[1])+u[0]))inside=!inside;}if(inside)this.set(x,y,c,a);}}
 line(points,c,a=255){for(let i=1;i<points.length;i++){let [x,y]=points[i-1];const [x1,y1]=points[i],dx=Math.abs(x1-x),dy=-Math.abs(y1-y),sx=x<x1?1:-1,sy=y<y1?1:-1;let e=dx+dy;while(true){this.set(x,y,c,a);if(x===x1&&y===y1)break;const e2=2*e;if(e2>=dy){e+=dy;x+=sx;}if(e2<=dx){e+=dx;y+=sy;}}}}
}
const crcTable=Array.from({length:256},(_,n)=>{for(let i=0;i<8;i++)n=n&1?0xedb88320^(n>>>1):n>>>1;return n>>>0;});
function crc32(b){let c=0xffffffff;for(const n of b)c=crcTable[(c^n)&255]^(c>>>8);return (c^0xffffffff)>>>0;}
function chunk(t,d){const b=Buffer.alloc(d.length+12),tb=Buffer.from(t);b.writeUInt32BE(d.length);tb.copy(b,4);d.copy(b,8);b.writeUInt32BE(crc32(Buffer.concat([tb,d])),d.length+8);return b;}
function png(p){const ihdr=Buffer.alloc(13);ihdr.writeUInt32BE(p.width,0);ihdr.writeUInt32BE(p.height,4);ihdr[8]=8;ihdr[9]=6;const raw=Buffer.alloc((p.width*4+1)*p.height);for(let y=0;y<p.height;y++)p.data.copy(raw,y*(p.width*4+1)+1,y*p.width*4,(y+1)*p.width*4);return Buffer.concat([Buffer.from([137,80,78,71,13,10,26,10]),chunk('IHDR',ihdr),chunk('IDAT',deflateSync(raw)),chunk('IEND',Buffer.alloc(0))]);}
function icePixels(v){const p=new Pixels(),c=v.ice;
 for(let y=0;y<32;y++)for(let x=0;x<32;x++){
  // Side islands also receive broad planes; main island u8..24 includes every
  // principal color. A few discrete sloped boundaries replace repeated stripes.
  const q=x<8?x+12:x>23?x-12:x;let index;
  if(v.id==='frostwhite'){const cut=y+Math.floor((q-16)*.9);index=cut>21?0:cut>17?2:cut>13?3:4;}
  if(v.id==='amethyst'){const blueFace=q<15+Math.floor((y-16)/7);index=blueFace?(y<19?1:2):y<10||y>25?0:q>20?3:4;}
  if(v.id==='glacier'){const cut=y-Math.floor((q-16)*.8);index=cut<12?0:cut<15?1:cut<21?2:3;if(q>15&&cut>=16&&cut<=19)index=4;}
  if(v.id==='moonstone'){const cut=y+Math.floor((q-16)*.6);index=cut<11?0:cut<14?1:cut<20?2:cut<23?3:4;}
  p.set(x,y,c[index]);
 }
 // Sparse, deliberate pixel seams: broad material planes remain legible.
 if(v.id==='frostwhite'){p.line([[9,5],[11,3],[13,3]],'#f6ffff');p.line([[16,18],[18,16],[19,16]],'#83c4d8');p.line([[5,20],[6,18]],'#4c80ac');p.line([[24,12],[26,10]],'#f6ffff');}
 if(v.id==='amethyst'){p.poly([[16,12],[19,10],[20,13],[18,16],[16,16]],'#bbabd9');p.poly([[12,26],[15,24],[17,27],[15,30],[12,29]],'#7da2cc');p.line([[10,10],[12,8],[14,8]],'#72c5d1');p.line([[20,22],[22,20]],'#a278cb');p.line([[3,19],[5,17]],'#3282a5');p.line([[25,6],[27,4]],'#473064');}
 if(v.id==='glacier'){p.line([[12,10],[14,8],[16,8]],'#639db4');p.line([[18,20],[20,18],[21,18]],'#effcf6');p.line([[4,15],[6,13]],'#61c4ca');p.line([[24,26],[27,23]],'#18556b');}
 if(v.id==='moonstone'){p.line([[10,24],[12,22],[14,22]],'#f4f3fa');p.line([[19,9],[21,7]],'#756ba5');p.line([[3,24],[5,22]],'#c9cbe1');p.line([[25,14],[27,12]],'#61bccb');}
 return p;
}
function scalePixels(v){const p=icePixels(v),c=v.ice;
 // Large staggered scale facets, with variant-specific light placement.
 for(let row=-1;row<5;row++)for(let col=-1;col<5;col++){
  const y=row*9,x=col*10+(row%2?5:0),left=[[x,y+2],[x+5,y],[x+5,y+6],[x+2,y+7]],right=[[x+5,y],[x+9,y+2],[x+9,y+5],[x+5,y+9],[x+5,y+6]];
  if(v.id==='frostwhite'){p.poly(left,c[4]);p.poly(right,c[2]);p.poly([[x+7,y+3],[x+9,y+2],[x+9,y+5],[x+5,y+9],[x+6,y+6]],c[0]);p.line([[x,y+2],[x+1,y+5],[x+5,y+9]],c[1]);p.line([[x+1,y+2],[x+4,y+1]],'#f6ffff');}
  if(v.id==='amethyst'){p.poly(left,c[1]);p.poly(right,c[0]);p.poly([[x+3,y+3],[x+5,y+2],[x+8,y+4],[x+5,y+7]],c[4]);p.poly([[x+1,y+3],[x+3,y+2],[x+4,y+5],[x+3,y+6]],c[2]);p.poly([[x+3,y+3],[x+5,y+2],[x+5,y+4],[x+4,y+5]],'#bbabd9');p.line([[x+1,y+2],[x+4,y+1]],'#4995ac');}
  if(v.id==='glacier'){p.poly(left,c[2]);p.poly(right,c[3]);p.poly([[x+1,y+3],[x+4,y+2],[x+4,y+5],[x+2,y+6]],c[0]);p.line([[x+6,y+7],[x+9,y+4]],c[0]);p.line([[x+1,y+2],[x+3,y+1]],c[4]);}
  if(v.id==='moonstone'){p.poly(left,c[2]);p.poly(right,c[3]);p.poly([[x+6,y+2],[x+9,y+2],[x+9,y+5],[x+6,y+7]],c[4]);p.line([[x,y+2],[x+1,y+5],[x+5,y+9]],c[0]);p.line([[x+2,y+3],[x+4,y+2]],c[1]);}
 }
 // Gold is supplied solely by the two small geometry junctions using gold.png.
 return p;
}
function edgePixels(v){const p=new Pixels(),r={frostwhite:['#638eaf','#92d8e2','#d9f9f2'],amethyst:['#244759','#4995ac','#92e1e4'],glacier:['#247883','#75c8ce','#e1f9f1'],moonstone:['#284d68','#61b6c7','#b2e8eb']}[v.id];
 for(let y=0;y<32;y++)for(let x=0;x<32;x++){const d=(x+Math.floor(y/4))%8;p.set(x,y,r[d<2?0:d<6?1:2]);}p.line([[12,15],[14,13],[16,13]],v.id==='amethyst'?'#b4ebec':'#eefefa');return p;}
function corePixels(v){const p=new Pixels(),c=v.core;
 for(let y=0;y<32;y++)for(let x=0;x<32;x++){const d=Math.abs(x-16)/1.25+Math.abs(y-16)/1.75;let i=d>16?0:d>12?1:d>7?2:d>4?3:4;if(x>16&&y>16)i=Math.max(0,i-1);p.set(x,y,c[i]);}
 p.line([[11,13],[13,11],[15,11]],v.id==='amethyst'?'#83b9d3':'#d4def4');p.line([[17,16],[18,15],[19,15]],c[4]);return p;}
function glassPixels(v){const p=icePixels(v);p.line([[10,13],[12,11],[14,11]],v.palette.edge);for(let i=0;i<glassAlpha.length;i++)p.data[i*4+3]=glassAlpha[i];return p;}
function goldPixels(v){const p=new Pixels();const c=['#725239','#a67b45',v.palette.gold,'#f7dea0'];for(let y=0;y<32;y++)for(let x=0;x<32;x++)p.set(x,y,c[Math.min(3,Math.floor(((x+Math.floor(y/2))%16)/4))]);return p;}
function sheet(materials){const p=new Pixels(6*40+8,48,'#202636');for(let j=0;j<roles.length;j++){const src=materials[roles[j]];for(let y=0;y<32;y++)for(let x=0;x<32;x++){const i=(y*32+x)*4;p.set(8+j*40+x,8+y,[...src.data.slice(i,i+4)]);}}return p;}
const uuid=key=>{const h=crypto.createHash('sha256').update('sapphirus-palettes-20261011/'+key).digest('hex');return `${h.slice(0,8)}-${h.slice(8,12)}-4${h.slice(13,16)}-a${h.slice(17,20)}-${h.slice(20,32)}`;};
const geometry=JSON.parse(await fs.readFile(path.join(root,'source/geometry.json'),'utf8'));
const glassAlpha=JSON.parse(await fs.readFile(path.join(root,'source/glass-alpha.json'),'utf8'));
const publicVariant=({ice,core,...v})=>v;
await fs.writeFile(path.join(root,'variants.json'),JSON.stringify({schema_version:1,created:'2026-10-11',geometry_source:'source/geometry.json',variants:variants.map(publicVariant)},null,2)+'\n');
for(const v of variants){
 const folder=path.join(root,v.id);await fs.mkdir(path.join(folder,'materials'),{recursive:true});
 const materialPixels={ice:icePixels(v),edge:edgePixels(v),core:corePixels(v),scale:scalePixels(v),gold:goldPixels(v),glass:glassPixels(v)};
 const materialBuffers=Object.fromEntries(roles.map(r=>[r,png(materialPixels[r])]));
 for(const r of roles)await fs.writeFile(path.join(folder,'materials',r+'.png'),materialBuffers[r]);
 await fs.writeFile(path.join(folder,'materials/texture-sheet.png'),png(sheet(materialPixels)));
 const models=[];
 for(const source of geometry.models){
  const spec=structuredClone(source),asset=spec.asset;spec.variant=v.id;spec.palette={...v.palette};if(asset!=='entropy_ice_scale')delete spec.palette.gold;
  const used=roles.filter(r=>spec.cubes.some(c=>c.material===r)),modelFolder=path.join(folder,asset);await fs.mkdir(modelFolder,{recursive:true});
  const textures=used.map((r,i)=>({name:r+'.png',path:'../materials/'+r+'.png',relative_path:'../materials/'+r+'.png',source:'data:image/png;base64,'+materialBuffers[r].toString('base64'),uuid:uuid(v.id+'/material/'+r),id:String(i),width:32,height:32,uv_width:32,uv_height:32,mode:'bitmap',saved:true,visible:true,particle:r==='ice'||r==='scale',render_mode:'default'}));
  spec.cubes.forEach(c=>c.uuid=uuid(v.id+'/'+asset+'/'+c.name));
  const plan={name:v.id+'_'+asset,model_identifier:'entropy_candidates:'+v.id+'/'+asset,model_format:'free',format_version:'5.0',target_size:spec.target_size,texture_width:32,texture_height:32,axis:spec.axis,pivot:spec.pivot,renderer:spec.renderer,original_paths:spec.original_paths,actual_bounds:spec.bounds,variant:publicVariant(v),textures:textures.map(({source,...t})=>t),cubes:spec.cubes.map(c=>({...c,faces:Object.fromEntries(Object.entries(c.faces).map(([f,t])=>[f,{...t,texture:used.indexOf(c.material)}]))})),groups:used.map(r=>({name:r,origin:spec.pivot,children:spec.cubes.filter(c=>c.material===r).map(c=>c.name)}))};
  const groups=plan.groups.map((g,i)=>({name:g.name,origin:g.origin,color:i,uuid:uuid(v.id+'/'+asset+'/group/'+g.name)}));
  const elements=spec.cubes.map(({material,...c})=>({...c,type:'cube',box_uv:false,rescale:false,autouv:0,color:used.indexOf(material),faces:Object.fromEntries(Object.entries(c.faces).map(([f,t])=>[f,{...t,texture:textures[used.indexOf(material)].uuid}]))}));
  const model={meta:{format_version:'5.0',model_format:'free',box_uv:false},name:plan.name,model_identifier:plan.model_identifier,visible_box:[1,1,0],resolution:{width:32,height:32},elements,groups,outliner:groups.map(g=>({uuid:g.uuid,isOpen:true,children:spec.cubes.filter(c=>c.material===g.name).map(c=>c.uuid)})),textures};
  await fs.writeFile(path.join(modelFolder,'plan.json'),JSON.stringify(plan,null,2)+'\n');await fs.writeFile(path.join(modelFolder,'model.bbmodel'),JSON.stringify(model,null,2)+'\n');
  await fs.writeFile(path.join(modelFolder,'notes.md'),`# ${v.label} · ${spec.label}\n\n${v.description}\n\n- 明暗结构：${v.structure}\n- 沿用用户确认的现有几何、UV、尺寸与缩放元数据；没有变更顶点、旋转、轴向或厚度。目标预算 ${spec.target_size.blockbench_units.join(' × ')} units（16 units = 1 block），实际范围 ${spec.bounds.from.join(', ')} → ${spec.bounds.to.join(', ')}。\n- ${spec.cube_count} 个可编辑 cuboid，主轴 ${spec.axis}，pivot [${spec.pivot.join(', ')}]；先 X 后 Y 后 Z 旋转。\n- 使用材质 ${used.join('、')}，均为 32×32 像素；PNG 同时保存在相对路径及模型内嵌数据中。主岛和侧岛均重新绘制明暗块形状，不是整图色相替换。\n- 金色只用于鳞片上的两个小接点。只有 glass 材质带透明通道，其余材质不透明。\n- renderer 元数据 ${JSON.stringify(spec.renderer)} 仅记录，未烘入几何。${asset==='entropy_chaos_icicle'?'对接实体时注意共用普通24单位层和0.82、28/24的已有缩放，避免重复应用。':''}\n- 未接入正式资源，未运行 Blockbench GUI、游戏、Gradle 或测试。预览中的方向性阴影仅帮助识别体积，像素材质本身没有平滑渐变或噪声。\n`);
  const {cubes,...metadata}=spec;models.push(metadata);
 }
 await fs.writeFile(path.join(folder,'manifest.json'),JSON.stringify({schema_version:1,created:'2026-10-11',design:v.description,variant:publicVariant(v),materials:geometry.materials,rotation_order:geometry.rotation_order,models,preview_status:'Candidate files only; Blockbench/game acceptance not performed.'},null,2)+'\n');
 await fs.writeFile(path.join(folder,'notes.md'),`# ${v.label}\n\n${v.description}\n\n${v.structure}\n\n五件模型只调整像素材质，沿用同一源几何与UV，因此可直接横向比较。全部材质原生32×32，用离散色阶绘制晶面和鳞纹；透明仅存在局部冰窗。金色仅出现在鳞片接点。\n\n源文件位于上一层 generate-variants.mjs；只需本目录集内的 source/geometry.json 即可重新生成，无需读取旧候选。\n`);
}
await fs.writeFile(path.join(root,'source/README.md'),'# Frozen geometry input\n\ngeometry.json is an input snapshot of the sibling sapphirus-redesign-2026-10-11/geometry.json taken for the four palette studies on 2026-10-11. Geometry, UV rectangles, dimensions, pivots and renderer metadata are retained. glass-alpha.json stores the 32×32 alpha channel of that same candidate set’s materials/glass.png, in row-major order; every palette uses this identical alpha channel. New variants only change RGB texture pixels, UUIDs, names and palette metadata. generate-variants.mjs reads these local snapshots and never writes or rereads the previous candidate set.\n');
console.log('Created four palette studies, 20 editable BBmodels and 24 native 32x32 textures.');
