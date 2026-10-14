/** Editable 32px scale studies: deliberate pixel inlay, no noise or added geometry.
 * Input snapshot: source/scale.json. Node built-ins only; old candidates read-only.
 */
import fs from 'node:fs/promises';
import path from 'node:path';
import crypto from 'node:crypto';
import {deflateSync} from 'node:zlib';
import {fileURLToPath} from 'node:url';
const root=path.dirname(fileURLToPath(import.meta.url));
const source=JSON.parse(await fs.readFile(path.join(root,'source/scale.json'),'utf8'));
const roles=['front','back','rim','edge','core','gold'];
const variants=[
 {id:'royal',label:'蓝晶金纹',description:'深宝蓝鳞底承托三重冰白—冰青阶梯菱纹，紫晶徽形嵌纹与细金脉向中轴收束。',structure:'深色宝蓝主体，亮度集中在中上菱形晶环与细密冰棱。',palette:{shadow:'#10275f',body:'#204795',mid:'#326bb4',edge:'#90e6eb',white:'#e9faf7',core:'#ad69ce',gold:'#e4bd68'}},
 {id:'opal',label:'霜银虹彩',description:'银白上冠、湖蓝下片和丁香虹彩肩饰相接，深紫中菱嵌入粉紫切面，短金脉只作接点。',structure:'上部与两肩为大片银白亮面，下部湖蓝，中部深紫内嵌。',palette:{shadow:'#343b78',body:'#ddf0f1',mid:'#6796bd',edge:'#b5eff2',white:'#ffffff',core:'#a869c1',gold:'#d8b55e'}},
 {id:'astral',label:'紫晶星辉',description:'暗靛紫上冠接宽大的薰衣草下翼，紫粉中央结晶配青白短星纹，细金脉呼应内层菱纹。',structure:'上半为深暗靛紫，下半大面积薰衣草亮翼，明暗重心下移。',palette:{shadow:'#1e1c49',body:'#49326d',mid:'#b5a0df',edge:'#98dfe7',white:'#f2f5ff',core:'#e697d7',gold:'#d7b36b'}},
 {id:'aurora',label:'青碧极光',description:'深海蓝中脊两侧展开孔雀青晶翼，白端与淡青切面形成展开的极光形，紫粉镶纹和薄金脉点亮内翼。',structure:'明亮孔雀青集中在两侧，深蓝贯穿中轴，顶端和边翼呈白色。',palette:{shadow:'#143554',body:'#279eaa',mid:'#79d7d2',edge:'#c0f0e4',white:'#effdf4',core:'#cc81d0',gold:'#dfbf73'}},
];
const rgba=(hex)=>[...hex.slice(1).match(/../g).map(s=>parseInt(s,16)),255];
class Pixels{
 constructor(w=32,h=32,color='#000000'){this.width=w;this.height=h;this.data=Buffer.alloc(w*h*4);this.rect(0,0,w,h,color);}
 set(x,y,c){if(x<0||y<0||x>=this.width||y>=this.height)return;const cc=Array.isArray(c)?c:rgba(c);for(let n=0;n<4;n++)this.data[(y*this.width+x)*4+n]=cc[n];}
 rect(x,y,w,h,c){for(let j=y;j<y+h;j++)for(let i=x;i<x+w;i++)this.set(i,j,c);}
 poly(a,c){for(let y=0;y<this.height;y++)for(let x=0;x<this.width;x++){let inPoly=false;for(let i=0,j=a.length-1;i<a.length;j=i++){const u=a[i],v=a[j];if((u[1]>y+.5)!==(v[1]>y+.5)&&x+.5<(v[0]-u[0])*(y+.5-u[1])/(v[1]-u[1])+u[0])inPoly=!inPoly;}if(inPoly)this.set(x,y,c);}}
 line(a,c){for(let i=1;i<a.length;i++){let [x,y]=a[i-1];const [tx,ty]=a[i],dx=Math.abs(tx-x),dy=-Math.abs(ty-y),sx=x<tx?1:-1,sy=y<ty?1:-1;let e=dx+dy;while(true){this.set(x,y,c);if(x===tx&&y===ty)break;const twice=2*e;if(twice>=dy){e+=dy;x+=sx;}if(twice<=dx){e+=dx;y+=sy;}}}}
 diamond(cx,cy,rx,ry,c){this.poly([[cx,cy-ry],[cx+rx,cy],[cx,cy+ry],[cx-rx,cy]],c);}
}
const crcTable=Array.from({length:256},(_,n)=>{for(let i=0;i<8;i++)n=n&1?0xedb88320^(n>>>1):n>>>1;return n>>>0;});
function crc32(b){let c=0xffffffff;for(const n of b)c=crcTable[(c^n)&255]^(c>>>8);return (c^0xffffffff)>>>0;}
function chunk(t,d){const b=Buffer.alloc(d.length+12),tb=Buffer.from(t);b.writeUInt32BE(d.length);tb.copy(b,4);d.copy(b,8);b.writeUInt32BE(crc32(Buffer.concat([tb,d])),d.length+8);return b;}
function png(p){const h=Buffer.alloc(13);h.writeUInt32BE(p.width,0);h.writeUInt32BE(p.height,4);h[8]=8;h[9]=6;const raw=Buffer.alloc((p.width*4+1)*p.height);for(let y=0;y<p.height;y++)p.data.copy(raw,y*(p.width*4+1)+1,y*p.width*4,(y+1)*p.width*4);return Buffer.concat([Buffer.from([137,80,78,71,13,10,26,10]),chunk('IHDR',h),chunk('IDAT',deflateSync(raw)),chunk('IEND',Buffer.alloc(0))]);}
function symmetric(p,points,c){p.line(points,c);p.line(points.map(([x,y])=>[31-x,y]),c);}
function ornament(v,back=false){
 const c=v.palette,p=new Pixels(32,32,c.shadow);
 // Four independent field layouts. No blanket hue replacement or tiled scales.
 if(v.id==='royal'){
  p.poly([[16,-4],[33,14],[16,34],[-1,14]],c.body);
  p.poly([[16,0],[29,13],[16,29],[16,20],[7,13]],c.mid);
  p.diamond(16,13,13,13,c.edge);p.diamond(16,13,11,11,c.shadow);
  p.diamond(16,13,9,9,'#d6f7f3');p.diamond(16,13,7,7,c.body);
  p.diamond(16,13,5,7,'#70509e');p.diamond(16,13,3,5,c.core);
  p.poly([[16,8],[19,13],[16,18],[16,13],[14,12]],'#d4a1e3');
  symmetric(p,[[5,17],[8,21],[12,25],[14,29]],'#499abf');
  symmetric(p,[[7,18],[10,22],[13,25]],'#8ad4e0');
  p.line([[15,22],[15,30]],'#0a2858');
 }
 if(v.id==='opal'){
  p.rect(0,0,32,32,c.body);
  p.poly([[0,16],[8,13],[16,20],[24,13],[32,16],[32,32],[0,32]],'#5782b5');
  p.poly([[0,19],[10,16],[16,24],[22,16],[32,19],[32,32],[0,32]],'#365b94');
  p.poly([[0,9],[6,6],[11,11],[8,18],[0,15]],'#b3a2da');
  p.poly([[32,9],[26,6],[21,11],[24,18],[32,15]],'#d9afe1');
  p.diamond(16,13,8,11,'#fafaff');p.diamond(16,13,6,9,c.shadow);
  p.diamond(16,13,4,6,'#654482');p.diamond(16,13,3,4,c.core);
  p.poly([[16,9],[18,12],[16,16],[15,12]],'#efc1e6');
  symmetric(p,[[4,9],[7,12],[6,14]],'#f9f8ff');
  symmetric(p,[[8,21],[11,24],[14,27]],'#bfeaf1');
  symmetric(p,[[11,19],[13,21],[14,22]],'#83bcd9');
  p.line([[15,1],[15,4]],'#a1c2d8');
 }
 if(v.id==='astral'){
  p.rect(0,0,32,32,c.shadow);
  p.poly([[0,5],[8,8],[16,5],[24,8],[32,5],[32,21],[0,21]],c.body);
  p.poly([[0,13],[7,15],[16,10],[25,15],[32,13],[32,32],[0,32]],c.mid);
  p.poly([[0,18],[8,19],[16,14],[24,19],[32,18],[32,32],[0,32]],'#cdbbec');
  p.poly([[0,21],[8,23],[16,18],[24,23],[32,21],[32,32],[0,32]],'#937abb');
  p.diamond(16,11,7,9,'#251d52');p.diamond(16,11,5,7,'#75559d');
  p.diamond(16,11,3,5,c.core);p.poly([[16,6],[18,10],[16,15],[16,10],[14,9]],'#f4c9ed');
  symmetric(p,[[4,16],[8,19],[12,17]],'#e8e6fb');
  symmetric(p,[[8,24],[11,22],[14,25]],'#d5c8ec');
  symmetric(p,[[10,4],[10,7]],c.edge);symmetric(p,[[9,5],[11,5]],c.white);
  symmetric(p,[[3,11],[3,13]],c.edge);symmetric(p,[[2,12],[4,12]],c.white);
 }
 if(v.id==='aurora'){
  p.rect(0,0,32,32,c.mid);
  p.poly([[0,7],[6,4],[14,13],[12,27],[0,24]],c.body);
  p.poly([[32,7],[26,4],[18,13],[20,27],[32,24]],c.body);
  p.poly([[16,-4],[23,9],[20,18],[16,33],[12,18],[9,9]],c.shadow);
  p.poly([[16,-2],[19,3],[16,7],[13,3]],c.white);
  p.poly([[0,9],[5,7],[8,11],[5,15],[0,13]],c.white);
  p.poly([[32,9],[27,7],[24,11],[27,15],[32,13]],c.white);
  p.poly([[3,18],[8,21],[13,18],[12,24],[8,27]],'#b5efe1');
  p.poly([[29,18],[24,21],[19,18],[20,24],[24,27]],'#b5efe1');
  p.diamond(16,14,4,8,'#3a7692');p.diamond(16,14,3,6,'#8366a8');p.diamond(16,14,2,4,c.core);
  symmetric(p,[[8,10],[10,12],[9,16]],'#82d6d6');
  symmetric(p,[[5,17],[8,19],[10,18]],'#effdf4');
  symmetric(p,[[10,24],[12,22],[13,26]],'#328ba0');
 }
 // Thin warm veins, 26 native pixels before leaf clipping, 3–6% of leaf area.
 // A few short motifs leave blue/purple fields dominant instead of a gold frame.
 symmetric(p,[[8,8],[9,9],[10,10]],c.gold);
 symmetric(p,[[7,16],[8,17],[9,18]],c.gold);
 symmetric(p,[[12,23],[13,24],[14,25]],c.gold);
 symmetric(p,[[11,6],[12,6]],'#f0d99b');
 p.set(15,28,c.gold);p.set(16,28,c.gold);
 // Rear surface preserves each design's broad field, with a calmer inner seam.
 if(back){
  p.line([[15,8],[15,22]],v.id==='opal'?'#657b9e':v.id==='astral'?'#745d9f':v.id==='aurora'?'#24677d':'#365c94');
  p.line([[16,9],[16,21]],v.id==='opal'?'#abc4d7':v.id==='astral'?'#a997c7':v.id==='aurora'?'#679da6':'#638db8');
 }
 return p;
}
function auxiliary(v,role){
 const c=v.palette,p=new Pixels(32,32,c.shadow);
 for(let y=0;y<32;y++)for(let x=0;x<32;x++){
  let h=c.body;
  if(role==='rim')h=y<10?c.edge:y<22?c.body:c.shadow;
  if(role==='edge')h=x<9?c.shadow:x<16?c.edge:x<23?c.white:c.mid;
  if(role==='gold')h=x<8?'#806247':x<16?c.gold:x<23?'#f2dda0':'#b39456';
  if(role==='core'){const d=Math.abs(x-16)+Math.abs(y-16)*.7;h=d<4?'#f5ccf1':d<8?c.core:d<13?'#8553a6':c.shadow;}
  p.set(x,y,h);
 }
 return p;
}
function faceRole(c,f){if(c.material==='scale')return f==='south'?'front':f==='north'?'back':'rim';return c.material;}
const uuid=(s)=>{const h=crypto.createHash('sha256').update('ornate-scales-20261011/'+s).digest('hex');return `${h.slice(0,8)}-${h.slice(8,12)}-4${h.slice(13,16)}-a${h.slice(17,20)}-${h.slice(20,32)}`;};
const allSheets=[];
for(const v of variants){
 const folder=path.join(root,v.id,'entropy_ice_scale');await fs.mkdir(path.join(folder,'materials'),{recursive:true});
 const pixels={front:ornament(v),back:ornament(v,true),...Object.fromEntries(['rim','edge','core','gold'].map(r=>[r,auxiliary(v,r)]))};
 const buffers=Object.fromEntries(roles.map(r=>[r,png(pixels[r])]));
 for(const r of roles)await fs.writeFile(path.join(folder,'materials',r+'.png'),buffers[r]);
 const strip=new Pixels(6*40+8,48,'#273547');roles.forEach((r,i)=>{for(let y=0;y<32;y++)for(let x=0;x<32;x++)strip.set(8+i*40+x,8+y,[...pixels[r].data.subarray((y*32+x)*4,(y*32+x)*4+4)]);});
 await fs.writeFile(path.join(folder,'materials/texture-sheet.png'),png(strip));allSheets.push(strip);
 const textures=roles.map((r,i)=>({name:r+'.png',path:'materials/'+r+'.png',relative_path:'materials/'+r+'.png',source:'data:image/png;base64,'+buffers[r].toString('base64'),uuid:uuid(v.id+'/'+r),id:String(i),width:32,height:32,uv_width:32,uv_height:32,mode:'bitmap',saved:true,visible:true,particle:r==='front',render_mode:'default'}));
 const cubes=source.cubes.map(c=>({...structuredClone(c),uuid:uuid(v.id+'/'+c.name),faces:Object.fromEntries(Object.entries(c.faces).map(([f,t])=>[f,{...t,texture:roles.indexOf(faceRole(c,f))}]))}));
 const plan={name:v.id+'_entropy_ice_scale',model_identifier:'entropy_candidates:'+v.id+'/entropy_ice_scale',model_format:'free',format_version:'5.0',target_size:source.target_size,texture_width:32,texture_height:32,axis:source.axis,pivot:source.pivot,renderer:source.renderer,original_paths:source.original_paths,actual_bounds:source.bounds,variant:v,textures:textures.map(({source,...t})=>t),cubes,groups:[{name:'leaf_plate',origin:source.pivot,children:cubes.filter(c=>c.material==='scale').map(c=>c.name)},{name:'crystal_inlay',origin:source.pivot,children:cubes.filter(c=>c.material!=='scale').map(c=>c.name)}]};
 const groups=plan.groups.map((g,i)=>({name:g.name,origin:g.origin,color:i,uuid:uuid(v.id+'/group/'+g.name)}));
 const elements=cubes.map(({material,...c})=>({...c,type:'cube',box_uv:false,rescale:false,autouv:0,faces:Object.fromEntries(Object.entries(c.faces).map(([f,t])=>[f,{...t,texture:textures[t.texture].uuid}]))}));
 const model={meta:{format_version:'5.0',model_format:'free',box_uv:false},name:plan.name,model_identifier:plan.model_identifier,visible_box:[1,1,0],resolution:{width:32,height:32},elements,groups,outliner:groups.map((g,i)=>({uuid:g.uuid,isOpen:true,children:plan.groups[i].children.map(n=>cubes.find(c=>c.name===n).uuid)})),textures};
 const {cubes:ignored,...oldMetadata}=source;
 const metadata={...oldMetadata,variant:v.id,palette:v.palette,label:'熵冰鳞 · '+v.label,texture_paths:roles.map(r=>'entropy_ice_scale/materials/'+r+'.png'),design:v.description,structure:v.structure,material_mapping:'south/front; north/back; side/rim. Four variants have identical geometry, face UV and opaque alpha.'};
 await fs.writeFile(path.join(folder,'model.bbmodel'),JSON.stringify(model,null,2)+'\n');
 await fs.writeFile(path.join(folder,'plan.json'),JSON.stringify(plan,null,2)+'\n');
 await fs.writeFile(path.join(folder,'metadata.json'),JSON.stringify(metadata,null,2)+'\n');
 await fs.writeFile(path.join(folder,'notes.md'),`# 熵冰鳞 · ${v.label}\n\n${v.description}\n\n${v.structure}\n\n- 原生 32×32 像素，前后鳞面、侧边、晶脊、紫芯和金色分别可编辑；无随机噪点、平滑渐变或烘焙光晕。正面为 +Z，背面是较平静的对应鳞纹。\n- 18 个 cuboid，沿用现有几何、UV 矩形、pivot、旋转和尺寸；预算 16.5 × 21.5 × 2.7 units，实际 16.5 × 21.5 × 1.775 units。\n- 细金纹由原生像素短线构成，约占可见主鳞面 3–6%，另有原有两个金接点；无新增金色边框或几何。\n- 四款均使用一致的逐面材质绑定、UV 和不透明 alpha，便于比较真实明暗布局。板面整体 UV 连续；原有旋转内嵌晶体仍为局部 UV，不宣称跨旋转面的图案连续。\n- PNG 路径 materials/*.png 与 .bbmodel 内嵌数据同步，plan.json 可编辑，source/scale.json 是独立几何输入快照。\n- renderer 元数据只记录，不烘入几何。不接入正式资源。未运行 Blockbench GUI、Minecraft、Gradle 或测试；接入后需在 IntelliJ IDEA 中确认显示方向及缩放。\n`);
}
// Native strips in four rows; enlargement is supplied by image viewers.
const native=new Pixels(248,48*4,'#273547');for(let k=0;k<4;k++)for(let y=0;y<48;y++)for(let x=0;x<248;x++){const i=(y*248+x)*4;native.set(x,k*48+y,[...allSheets[k].data.subarray(i,i+4)]);}
await fs.writeFile(path.join(root,'scale-texture-studies.png'),png(native));
const enlarged=new Pixels(native.width*4,native.height*4,'#273547');
for(let y=0;y<enlarged.height;y++)for(let x=0;x<enlarged.width;x++){const i=(Math.floor(y/4)*native.width+Math.floor(x/4))*4;enlarged.set(x,y,[...native.data.subarray(i,i+4)]);}
await fs.writeFile(path.join(root,'scale-texture-studies-large.png'),png(enlarged));
console.log('Created four ornate scales, 24 native material PNGs and editable models.');
