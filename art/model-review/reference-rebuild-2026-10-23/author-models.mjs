// Native model reconstruction from named solid facets. No build/game operations.
import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import {fileURLToPath} from 'node:url';
import {encodePNG} from '../release-0.20.16/source/runtime/preview-core.mjs';
import {scaleParts} from './scale-parts.mjs';
import {projectileParts} from './projectile-parts.mjs';
import {voxelizePlanes} from './voxelize-planes.mjs';
const here=path.dirname(fileURLToPath(import.meta.url)),repo=path.resolve(here,'../../..');
const sha=b=>crypto.createHash('sha256').update(b).digest('hex');
const uid=s=>{const h=sha(s);return `${h.slice(0,8)}-${h.slice(8,12)}-${h.slice(12,16)}-${h.slice(16,20)}-${h.slice(20,32)}`};
const save=(p,b)=>{fs.mkdirSync(path.dirname(p),{recursive:true});fs.writeFileSync(p,b)};
const json=(p,v)=>save(p,JSON.stringify(v,null,2)+'\n');
// Freeze source/runtime state once, including earlier editable iterations.
if(!fs.existsSync(path.join(here,'baseline.json'))){
 const files={};
 const visit=p=>{if(path.resolve(p)===here)return;for(const e of fs.readdirSync(p,{withFileTypes:true})){const q=path.join(p,e.name);if(e.isDirectory())visit(q);else if(e.isFile())files[path.relative(repo,q).replaceAll('\\','/')]=sha(fs.readFileSync(q))}};
 for(const rel of ['src','art','doc','archive'])if(fs.existsSync(path.join(repo,rel)))visit(path.join(repo,rel));
 for(const e of fs.readdirSync(repo,{withFileTypes:true}))if(e.isFile())files[e.name]=sha(fs.readFileSync(path.join(repo,e.name)));
 json(path.join(here,'baseline.json'),{date:'2026-10-23',files});
}
const specs=[
 ['entropy_icicle','熵冰锥 · 霜晶长刃','frost',[4.4,24,4.4],'+Y',null],
 ['entropy_chaos_icicle','熵乱冰锥 · 靛紫裂刃','chaos',[3.608,28,3.608],'+Y',null],
 ['entropy_order_missile','熵序冰弹 · 蓝晶枪锋','order',[8,8,18.5],'+Z',null],
 ['entropy_order_fragment','熵冰碎片 · 断晶锋片','shard',[7.778175,11,7.778175],'+Y',2],
 ['entropy_ice_scale','熵冰鳞 · 蓝晶金纹','cobalt',[16.5,21.5,2.7],'-Y',1],
 ['entropy_ice_scale_opal','熵冰鳞 · 霜银虹彩','opal',[16.5,21.5,2.7],'-Y',3],
 ['entropy_ice_scale_astral','熵冰鳞 · 紫晶星辉','astral',[16.5,21.5,2.7],'-Y',4],
 ['entropy_ice_scale_aurora','熵冰鳞 · 青碧极光','aurora',[16.5,21.5,2.7],'-Y',5],
];
const colors={
 frost:{body:'#3979d1',plate:'#65b7f5',edge:'#b2e9ff',dark:'#254a9b',lower:'#365fba',core:'#537fca'},
 chaos:{body:'#4644ba',plate:'#5058c7',edge:'#72cdf8',dark:'#2b2974',lower:'#5549b3',core:'#b961d8'},
 order:{body:'#306ad6',plate:'#569af0',edge:'#73dffc',dark:'#254795',lower:'#3d55bc',core:'#c35bdc'},
 shard:{body:'#346bd3',plate:'#568de6',edge:'#9ae1ff',dark:'#2c448e',lower:'#7850b7',core:'#a158c5'},
 cobalt:{body:'#315fc8',plate:'#467ed9',edge:'#64d9f0',dark:'#233e86',lower:'#3f57b5',core:'#b054d2'},
 opal:{body:'#9fc5f3',plate:'#badcf9',edge:'#cbf2f6',dark:'#6c86c5',lower:'#b094e5',core:'#a758c6'},
 astral:{body:'#3a3b94',plate:'#4d60bd',edge:'#66adf3',dark:'#2c2d73',lower:'#8559c1',core:'#b761d2'},
 aurora:{body:'#247fa9',plate:'#3eabbc',edge:'#8ce6d8',dark:'#225881',lower:'#4db0b8',core:'#9f57c3'},
};
const roles=['body','plate','edge','dark','lower','core','gold','pale','tip','transition'];
const rgb=h=>[1,3,5].map(i=>parseInt(h.slice(i,i+2),16));
function h(x,y){let v=Math.imul(x+927,374761393)^Math.imul(y+541,668265263);v=Math.imul(v^(v>>>13),1274126177);return(v^(v>>>16))>>>0}
function texture(family,role){
 const c=colors[family],special={gold:'#dfc48c',pale:family==='frost'?'#c4efff':'#b4dff7',tip:family==='aurora'?'#c1e5b4':c.edge,transition:family==='opal'?'#b1bdf0':family==='astral'?'#6055ad':c.body};
 const base=rgb(special[role]||c[role]),data=new Uint8Array(32*64*4);
 for(let y=0;y<64;y++)for(let x=0;x<32;x++){
  // Coarse individual color tiles and small linked pairs, no tiny noise grain.
  const link=h(Math.floor(x/2),Math.floor(y/2))%4===0;
  const n=link?h(Math.floor(x/2),Math.floor(y/2)):h(x,y);
  const factor=[.88,.94,.985,1.025,1.075,1.13][n%6];
  data.set([...base.map(v=>Math.min(255,Math.round(v*factor))),255],(y*32+x)*4);
 }
 return encodePNG(32,64,data);
}
const cross2=(a,b,c)=>(b[0]-a[0])*(c[1]-a[1])-(b[1]-a[1])*(c[0]-a[0]);
function cleanPolygon(input){
 let p=input.map(v=>v.map(Number));
 p=p.filter((v,i)=>Math.hypot(v[0]-p[(i+p.length-1)%p.length][0],v[1]-p[(i+p.length-1)%p.length][1])>1e-8);
 let changed=true;while(changed&&p.length>3){changed=false;for(let i=0;i<p.length;i++)if(Math.abs(cross2(p[(i+p.length-1)%p.length],p[i],p[(i+1)%p.length]))<1e-9){p.splice(i,1);changed=true;break}}
 const area=p.reduce((s,a,i)=>{const b=p[(i+1)%p.length];return s+a[0]*b[1]-a[1]*b[0]},0);
 if(Math.abs(area)<1e-8)throw Error('Zero polygon area');
 if(area<0)p.reverse();return p;
}
function triangulate(p){
 const left=p.map((_,i)=>i),out=[];
 const inside=(q,a,b,c)=>cross2(a,b,q)>=-1e-8&&cross2(b,c,q)>=-1e-8&&cross2(c,a,q)>=-1e-8;
 while(left.length>3){let found=false;for(let j=0;j<left.length;j++){
  const a=left[(j+left.length-1)%left.length],b=left[j],c=left[(j+1)%left.length];
  if(cross2(p[a],p[b],p[c])<=1e-9)continue;
  if(left.some(k=>k!==a&&k!==b&&k!==c&&inside(p[k],p[a],p[b],p[c])))continue;
  out.push([a,b,c]);left.splice(j,1);found=true;break;
 }if(!found)throw Error('Polygon not simple or has unresolved collinear edges: '+JSON.stringify(left.map(i=>p[i])));}
 out.push(left);return out;
}
const height=(v,x,y)=>Array.isArray(v)?v[0]+v[1]*x+v[2]*y:v;
function prism(part,asset,axis,textures){
 const poly=cleanPolygon(part.polygon),vertices={},faces={},scale=(part.uvScale||1.4)*.82;
 let triangles;try{triangles=triangulate(poly)}catch(error){throw Error(`${asset}/${part.name}: ${error.message}; polygon=${JSON.stringify(poly)}`)}
 const map=v=>axis==='+Z'?[v[0],v[2],v[1]]:v;
 for(let i=0;i<poly.length;i++){
  const [x,y]=poly[i],lo=height(part.bottom,x,y),hi=height(part.top,x,y);
  if(!Number.isFinite(hi)||!Number.isFinite(lo)||hi-lo<.0001)throw Error(`Invalid thickness ${asset}/${part.name} at ${x},${y}: ${lo}..${hi}`);
  vertices['b'+i]=map([x,y,lo]);vertices['t'+i]=map([x,y,hi]);
 }
 const texture=role=>{const index=roles.indexOf(role);if(index<0)throw Error('Unknown material '+role);return textures[index].uuid};
 const put=(name,keys,role,side=false)=>{
  const uv={};
  const raw=keys.map(k=>{const i=Number(k.slice(1)),[x,y]=poly[i];return [x,y,height(k[0]==='t'?part.top:part.bottom,x,y)]});
  const dx=raw[1][0]-raw[0][0],dy=raw[1][1]-raw[0][1];
  keys.forEach((k,j)=>{const [x,y,z]=raw[j];uv[k]=side?(Math.abs(dx)>=Math.abs(dy)?[16+x*scale,32-z*scale]:[16+z*scale,32-y*scale]):[16+x*scale,32-y*scale]});
  if(axis==='+Z')keys.reverse();
  faces[name]={vertices:keys,uv,texture:texture(role)};
 };
 triangles.forEach((t,i)=>{put('front_'+i,t.map(k=>'t'+k),part.front||'body');put('back_'+i,[...t].reverse().map(k=>'b'+k),part.back||'body')});
 for(let i=0;i<poly.length;i++){const j=(i+1)%poly.length;put('edge_'+i,['b'+i,'b'+j,'t'+j,'t'+i],part.wall||'dark',true)}
 return {name:part.name,type:'mesh',uuid:uid(asset+':'+part.name),origin:axis==='+Z'?[0,0,0]:[8,8,8],rotation:[0,0,0],vertices,faces};
}
function voxelCubes(vox,asset,axis,textures){
 const ref=role=>textures[roles.indexOf(role)].uuid;
 return vox.boxes.map((b,index)=>{
  const [x0,y0,z0]=b.from,[x1,y1,z1]=b.to,s=1.4*.82;
  const uv={south:[16+x0*s,32-y1*s,16+x1*s,32-y0*s],north:[16+x1*s,32-y1*s,16+x0*s,32-y0*s],east:[16+z1*s,32-y1*s,16+z0*s,32-y0*s],west:[16+z0*s,32-y1*s,16+z1*s,32-y0*s],up:[16+x0*s,32+z0*s,16+x1*s,32+z1*s],down:[16+x0*s,32+z1*s,16+x1*s,32+z0*s]};
  const faceRole={south:b.style.front,north:b.style.back,east:b.style.wall,west:b.style.wall,up:b.style.wall,down:b.style.wall};
  const map=axis==='+Z'?{up:'south',down:'north',south:'up',north:'down',east:'east',west:'west'}:Object.fromEntries(Object.keys(uv).map(k=>[k,k]));
  const faces=Object.fromEntries(Object.keys(uv).map(k=>[k,{uv:uv[map[k]],texture:ref(faceRole[map[k]])}]));
  const transform=v=>axis==='+Z'?[v[0],v[2],v[1]]:v.map(n=>n+8);
  return {name:b.style.name+'_'+index,type:'cube',uuid:uid(asset+':voxel:'+index),from:transform(b.from),to:transform(b.to),origin:axis==='+Z'?[0,0,0]:[8,8,8],rotation:[0,0,0],box_uv:false,autouv:0,faces};
 });
}
const models=[];
for(const [asset,label,family,size,axis,cmd] of specs){
 const directory=path.join(here,'models',asset);
 const textures=roles.map((role,i)=>{const png=texture(family,role);save(path.join(directory,'materials',role+'.png'),png);return {uuid:uid(asset+':'+role),id:String(i),name:role+'.png',path:'materials/'+role+'.png',relative_path:'materials/'+role+'.png',source:'data:image/png;base64,'+png.toString('base64'),width:32,height:64,uv_width:32,uv_height:64,mode:'bitmap',saved:true,visible:true,particle:i===0}});
 const parts=asset.includes('scale')?scaleParts(family):projectileParts(family);
 const names=new Set();for(const p of parts){if(names.has(p.name))throw Error('Duplicate part '+p.name);names.add(p.name)}
 // A small number of depth levels retains broad crystal faces and block steps.
 // The smooth planar experiment remains available only via --planar.
 const planar=parts.map(part=>prism(part,asset,axis,textures));
 const vox=voxelizePlanes(parts,family);
 const voxel=!process.argv.includes('--planar');
 const elements=voxel?voxelCubes(vox,asset,axis,textures):planar;
 const construction=voxel?'named solid planes on a coarse crystal lattice':'closed inclined crystal prisms with authored stepped boundaries';
 const group=uid(asset+':root'),pivot=axis==='+Z'?[0,0,0]:[8,8,8];
 const bb={meta:{format_version:'5.0',model_format:'free',box_uv:false},name:label,model_identifier:'entropy_ice_dragon:'+asset,resolution:{width:32,height:64},elements,textures,groups:[{uuid:group,name:'reference_crystal_planes',origin:pivot,rotation:[0,0,0]}],outliner:[{uuid:group,children:elements.map(e=>e.uuid)}]};
 json(path.join(directory,'model.bbmodel'),bb);
 json(path.join(directory,'plan.json'),{name:label,target_size:{blockbench_units:size},format:'free',construction,axis,pivot,texture_width:32,texture_height:64,parts,...(voxel?{lattice:{grid:vox.grid,pitch:vox.pitch,occupied_cells:vox.cells},cubes:elements}:{})});
 save(path.join(directory,'notes.md'),`# ${label}\n\n依据唯一概念图重建的 ${parts.length} 个命名实体部件，以${voxel?elements.length+' 个长方体':'封闭的倾斜晶面网格'}表达。尺寸包络 ${size.join(' × ')} BB 单位；轴向 ${axis}。\n\n正面轮廓、晶片叠压与色区按参考重建；背面和隐藏厚度为三维补全。${voxel?'主晶面采用较少的厚度台阶，外缘保留方块轮廓。':'宽大晶面保持连续倾斜，阶梯集中在轮廓和晶片交接处。'}\n\n工作源 model.bbmodel；原生材质 materials/；部件参数见 ../../${asset.includes('scale')?'scale':'projectile'}-parts.mjs。运行 author-models.mjs 会覆盖本目录模型与材质，人工修改前另存副本。\n`);
 models.push({asset,label,family,model_path:`models/${asset}/model.bbmodel`,plan_path:`models/${asset}/plan.json`,target_size:{blockbench_units:size},axis,pivot,custom_model_data:cmd,construction,part_count:parts.length,cuboid_count:voxel?elements.length:0,closed_mesh_count:voxel?0:elements.length});
}
json(path.join(here,'source-manifest.json'),{revision:'reference-rebuild-2026-10-23',reference:{path:'approved-reference.png',sha256:sha(fs.readFileSync(path.join(here,'approved-reference.png')))},models});
console.log(JSON.stringify({models:models.length,parts:models.map(m=>({asset:m.asset,count:m.part_count}))}));
