// Native editable voxel/cuboid artwork. No game/build/dependency operations.
import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import {fileURLToPath} from 'node:url';
import {encodePNG} from '../release-0.20.16/source/runtime/preview-core.mjs';
const here=path.dirname(fileURLToPath(import.meta.url));
const save=(p,b)=>{fs.mkdirSync(path.dirname(p),{recursive:true});fs.writeFileSync(p,b)};
const json=(p,o)=>save(p,JSON.stringify(o,null,2)+'\n');
const uid=s=>{const h=crypto.createHash('sha256').update(s).digest('hex');return `${h.slice(0,8)}-${h.slice(8,12)}-${h.slice(12,16)}-${h.slice(16,20)}-${h.slice(20,32)}`};
const specs=[
 ['entropy_icicle','熵冰锥 · 霜蓝阶晶','frost',[4.4,24,4.4],'+Y',null],
 ['entropy_chaos_icicle','熵乱冰锥 · 靛紫裂锋','chaos',[3.608,28,3.608],'+Y',null],
 ['entropy_order_missile','熵序冰弹 · 蓝晶穿甲','order',[8,8,18.5],'+Z',null],
 ['entropy_order_fragment','熵冰碎片 · 阶晶断刃','shard',[7.778175,11,7.778175],'+Y',2],
 ['entropy_ice_scale','熵冰鳞 · 蓝晶金纹','cobalt',[16.5,21.5,2.7],'-Y',1],
 ['entropy_ice_scale_opal','熵冰鳞 · 霜银虹彩','opal',[16.5,21.5,2.7],'-Y',3],
 ['entropy_ice_scale_astral','熵冰鳞 · 紫晶星辉','astral',[16.5,21.5,2.7],'-Y',4],
 ['entropy_ice_scale_aurora','熵冰鳞 · 青碧极光','aurora',[16.5,21.5,2.7],'-Y',5],
];
// Role colors form connected plates/ridges. Small low-contrast pixel clusters support them.
const colors={
 frost:{body:'#438de1',plate:'#74c2fa',edge:'#b7e9ff',dark:'#2444a5',lower:'#3358b7',core:'#4c7bd6'},
 chaos:{body:'#2d2e91',plate:'#3d3da9',edge:'#4aafe6',dark:'#1e1b50',lower:'#40388f',core:'#a14bcc'},
 order:{body:'#2864d3',plate:'#397fe5',edge:'#68ddff',dark:'#193277',lower:'#354ab4',core:'#b650d3'},
 shard:{body:'#2862d1',plate:'#367fe2',edge:'#73d7fb',dark:'#263777',lower:'#6943b1',core:'#8f4ac8'},
 cobalt:{body:'#2d62cd',plate:'#3479df',edge:'#58d4ef',dark:'#192f78',lower:'#3a42a1',core:'#ae51d5'},
 opal:{body:'#97c4f4',plate:'#b9dfff',edge:'#c7f0ff',dark:'#566bb2',lower:'#9c78db',core:'#ac52cf'},
 astral:{body:'#29277b',plate:'#414bb8',edge:'#559eea',dark:'#252163',lower:'#8249c0',core:'#b454d5'},
 aurora:{body:'#168da5',plate:'#28adbb',edge:'#72e5d8',dark:'#164c79',lower:'#329eac',core:'#9a4cc8'},
};
const roles=['body','plate','edge','dark','lower','core','gold','pale','tip','transition'];
const rgb=h=>[1,3,5].map(i=>parseInt(h.slice(i,i+2),16));
function hash(x,y){let a=(Math.imul(x+173,374761393)+Math.imul(y+991,668265263))|0;a=Math.imul(a^(a>>>13),1274126177);return (a^(a>>>16))>>>0}
function texture(family,role){
 const data=new Uint8Array(32*64*4),c=colors[family];
 const special={gold:'#d8bd78',pale:'#a6ddf7',tip:family==='aurora'?'#b2e7ae':c.edge,transition:family==='opal'?'#a0b5ed':family==='astral'?'#4d459f':c.body};
 for(let y=0;y<64;y++)for(let x=0;x<32;x++){
  const regional=family==='aurora'&&role==='body'&&Math.abs(x-15)>=4?'#49bfbb':null;
  const col=rgb(regional||special[role]||c[role]);
  // Irregular short, low-amplitude clusters: no fixed checker lattice or contrasting specks.
  const yy=Math.floor((y+(x%5===0?1:0))/2),xx=Math.floor((x+(yy%3===0?1:0))/2);
  const cluster=(hash(xx,yy)%7)-3,grain=(hash(x+41,y+13)%5)-2;
  const factor=1+cluster*.045+grain*.012;
  data.set([...col.map(n=>Math.max(0,Math.min(255,Math.round(n*factor)))),255],(y*32+x)*4);
 }
 return encodePNG(32,64,data);
}
function lattice(){
 const cells=new Map();
 const put=(x,y,z,role)=>cells.set(`${x},${y},${z}`,role);
 const column=(x,y,a,b,role)=>{for(let z=a;z<=b;z++)put(x,y,z,role)};
 const box=(x0,x1,y0,y1,z0,z1,role)=>{for(let x=x0;x<=x1;x++)for(let y=y0;y<=y1;y++)column(x,y,z0,z1,role)};
 return {cells,put,column,box};
}
function scaleShape(grid,family){
 // A finer geometric grid describes the bevels; texture pixels retain the old scale.
 const remap=key=>{const [x,y,z]=key.split(',').map(Number);return `${Math.round(x*2)},${Math.round(y*2)},${z}`};
 const g={put:(x,y,z,role)=>grid.put(Math.round(x*2),Math.round(y*2),z,role),column:(x,y,a,b,role)=>grid.column(Math.round(x*2),Math.round(y*2),a,b,role),cells:{has:key=>grid.cells.has(remap(key)),delete:key=>grid.cells.delete(remap(key))}};
 const widths=[0,0,1,1,2,2,3,4,4,5,6,6,7,8,8,9,7,8,9,10,11,11,10,9,8,7,5,4,2,1];
 for(let iy=0;iy<60;iy++){
  const y=iy/2,wy=widths[Math.floor(y)],next=widths[Math.min(29,Math.floor(y)+1)],w=Math.round((wy+(next-wy)*(y%1))*2)/2;
  for(let x=-w;x<=w;x+=.5){
  const ax=Math.abs(x),rim=ax>=w-.5;
  // Shallow convex back, not a flat extrusion of the front outline.
  const back=-1-Math.floor(1.6*Math.max(0,1-ax/(w+.5)));
  g.column(x,y,back,0, rim&&y<18?'lower':'body');
  g.put(x,y,back,ax<w-1?'body':'dark');
  if(ax<=2&&y>=12&&y<=24)g.column(x,y,-3,back-1,'body');
  // Two separate swept plate footprints. Their lower edges climb diagonally.
  const shoulderStart=17+Math.floor(ax*.43),shoulderEnd=28-Math.floor(ax*.38);
  if(ax>=2&&ax<w&&y>=shoulderStart&&y<=shoulderEnd){
   const h=Math.max(1,Math.min(6,Math.floor(6.7-(ax-2)*.52-Math.abs(y-23)*.38)));
   const inner=ax<=w*.48&&['cobalt','aurora'].includes(family);
   g.column(x,y,1,h,inner?'dark':ax>w*.45&&family!=='opal'?'plate':'body');
   if(y===shoulderStart)g.put(x,y,h,'plate');
  }
  const lowerStart=4+Math.floor(ax*.8),lowerEnd=16+Math.floor(ax*.33);
  if(ax>=2&&ax<w&&y>=lowerStart&&y<=lowerEnd){
   const h=Math.max(1,Math.min(5,Math.floor(5.9-(ax-2)*.44-Math.abs(y-12)*.22)));
   const inner=ax<=w*.48&&['cobalt','aurora'].includes(family);
   g.column(x,y,1,h,inner?'dark':family==='opal'||family==='astral'?'transition':'body');
   if(ax===w-1)g.put(x,y,h,'plate');
  }
  // The keel swells and slopes into the inset; no parallel-sided cyan railway.
  const upperWidth=y>=28?0:y>=26?1:y>=21?2:1;
  if(y>=18&&ax<=upperWidth){
   const h=Math.round(5+3*Math.max(0,1-Math.abs(y-25)/8));
   g.column(x,y,1,h,ax===0?'plate':'body');
   if(y>=28?Math.abs(x)<=.25:x>=-1.5&&x<=-.5)g.put(x,y,h,'edge');
  }
  const lowerWidth=y<5?0:y<8?1:y<11?2:1;
  if(y>=2&&y<=11&&ax<=Math.min(lowerWidth,w)){
   const h=y>=8?6:y>=5?5:3;
   g.column(x,y,1,h,x===0?'plate':'body');
   if(y>=7?x>=-1&&x<=0:Math.abs(x)<=.25)g.put(x,y,h,family==='aurora'&&y<7?'tip':'edge');
  }
  // Short tapered violet cleft, flanked by blue walls rather than a black stripe.
  if(y>=12&&y<=17&&ax<=1){g.column(x,y,1,5,'body');if(ax<.3){g.cells.delete(`${x},${y},5`);g.put(x,y,4,y===12||y===17?'dark':'core')}}
  if(y>=13.5&&y<=15.5&&ax===.5){g.cells.delete(`${x},${y},5`);g.put(x,y,4,'core')}
  // Gold follows the diagonal shoulder line and sits flush on its upper facet.
  if(ax>=5&&ax<=7&&Math.abs(y-(27-ax*.5))<=.5&&ax<=w){
   let h=0;while(g.cells.has(`${x},${y},${h+1}`))h++;
   g.put(x,y,h,'gold');
   if(y>=24)g.put(x,y,back,'gold');
  }
  if(y<8&&family==='aurora'&&rim)g.put(x,y,0,'tip');
  if(y<13&&family==='opal'&&rim)g.put(x,y,0,'lower');
 }}
 return {pitch:[16.5/45,21.5/60,.225],offset:[8,-2.75,7.325],uv_scale:.5};
}
function frostShape(g){
 // 48 longitudinal steps: connected blade, a gold neck, then a block cross cap.
 for(let y=7;y<48;y++){
  const t=(48-y)/41,w=Math.max(0,Math.min(8,Math.floor((47-y)/4))),d=Math.max(0,Math.min(3,Math.floor(t*4)));
  for(let x=-w;x<=w;x++){
   const edge=Math.abs(x)===w;g.column(x,y,-d-1,d-1,'dark');
   g.column(x,y,d,Math.max(d,d+(Math.abs(x)<=2&&y<39?1:0)),x<-2?'body':x>=3?'plate':'body');
   if(y>40)g.column(x,y,-d,d,'edge');
  }
 }
 g.box(-2,2,3,9,-1,1,'dark');g.box(-3,3,5,7,1,2,'gold');
 g.box(-5,5,0,3,-2,2,'plate');g.box(-8,8,1,2,-1,1,'pale');
 g.box(-2,2,0,3,-3,3,'pale');g.box(-2,2,1,2,-4,4,'edge');
 return {pitch:[4.4/17,.5,4.4/9],offset:[8,-4,7.755555556]};
}
function chaosShape(g){
 for(let y=3;y<56;y++){
  const w=y<14?Math.max(1,Math.floor(y*.45)):y<18?6:Math.max(0,Math.ceil((55-y)/6)),d=y<23?Math.min(2,Math.floor(w/2)):y<39?1:0;
  const shift=y>=10&&y<=21?-1:0;
  for(let x=-w;x<=w;x++){
   const xx=Math.max(-6,Math.min(6,x+shift));g.column(xx,y,-d,d,'body');
   if(Math.abs(x)<2&&y<30)g.put(xx,y,d+1,'plate');
   if((x===-w&&y>=28)||(y>47))g.put(xx,y,d,'edge');
  }
 }
 for(let y=0;y<=9;y++){const w=y<3?0:y<6?1:2;g.box(-w,0,y,y,-1,y<3?0:2,'body')}
 g.box(3,5,6,15,-1,1,'dark');
 // Off-axis dorsal teeth and chips stay connected to the dark main body.
 g.box(-6,-4,9,15,1,3,'plate');g.box(3,5,13,20,1,2,'plate');
 g.box(-4,-2,19,24,1,2,'body');
 for(let y=13;y<=23;y++){const x=y<18?0:-1;g.put(x,y,3,'dark');g.put(x,y,2,'core');g.cells.delete(`${x},${y},3`)}
 g.box(4,6,14,16,-1,0,'edge');g.box(-4,-2,27,30,-1,0,'edge');
 return {pitch:[3.608/13,.5,3.608/7],offset:[8,-6,7.484571429]};
}
function orderShape(g){
 for(let y=8;y<37;y++){
  const w=y<12?[3,5,6,8][y-8]:Math.max(0,Math.floor((37-y)/25*8)),depth=Math.max(0,Math.floor(w*.57));
  for(let x=-w;x<=w;x++){
   const ax=Math.abs(x),localDepth=Math.max(0,depth-Math.floor(ax*.44));g.column(x,y,-localDepth,localDepth,ax>w-2?'plate':'body');
   if(ax<=Math.max(0,w-2))g.put(x,y,-localDepth-1,'dark');
   // Independent swept crystal plates; crest heights taper along and across each plate.
   const ridge=Math.max(0,2-Math.floor(Math.abs(ax-w*.55)*.75));
   if(w>2&&ax>=2&&ax<=Math.max(2,w-1)&&ridge>0)g.column(x,y,localDepth+1,localDepth+ridge,x<0?'edge':'plate');
   if(y>=17&&y<=25&&ax<=1){
    g.column(x,y,localDepth,localDepth+1,'dark');
    const center=y>=19&&y<=23;
    if(x===0||(x===-1&&center))g.put(x,y,localDepth+(center?1:0),'core');
    if(!center||x===1)g.cells.delete(`${x},${y},${localDepth+1}`);
   }
   if(y>=28)g.put(x,y,localDepth,'edge');
  }
 }
 // Swept connected shoulder nubs, short collar, and pale cyan stem.
 g.box(-7,-5,7,10,0,3,'body');g.box(5,7,7,10,0,3,'plate');
 g.box(-1,1,4,8,-1,1,'body');g.box(-2,2,5,7,-2,2,'gold');g.box(-1,1,0,4,-1,1,'pale');g.box(-1,1,0,3,2,2,'edge');
 return {pitch:[8/17,.5,8/17],offset:[0,0,-9.25]};
}
function shardShape(g){
 // Half-width and half-length steps refine only the broken blade's cutting edge.
 for(let y=0;y<60;y++){
  const left=-Math.floor((60-y)/60*10),right=Math.floor((60-y)/60*13);
  for(let x=left;x<=right;x++){
   const d=y<20?2:y<44?1:0;g.column(x,y,-d,d,'body');
   if(x===left&&y<18)g.put(x,y,d+1,'lower');
   if(x>=right-1)g.put(x,y,d+1,'edge');
   else if(x>Math.floor((left+right)/2)&&y<44-Math.floor(Math.abs(x)*.4))g.put(x,y,d+1,'plate');
   if(x===left&&y>=20&&y<30)g.put(x,y,-d,'lower');
  }
 }
 g.box(8,11,0,9,-1,1,'body');g.box(4,7,0,5,-2,2,'lower');
 return {pitch:[.25,11/60,.45],offset:[7.625,2.5,7.775],uv_scale:.5};
}
function greedy(cells){
 const left=new Map(cells),boxes=[];
 const coords=[...cells.keys()].map(k=>k.split(',').map(Number)).sort((a,b)=>a[2]-b[2]||a[1]-b[1]||a[0]-b[0]);
 for(const [x,y,z] of coords){
  const role=left.get(`${x},${y},${z}`);if(!role)continue;
  let X=x+1,Y=y+1,Z=z+1;
  while(left.get(`${X},${y},${z}`)===role)X++;
  const layer=(yy,zz)=>{for(let xx=x;xx<X;xx++)if(left.get(`${xx},${yy},${zz}`)!==role)return false;return true};
  while(layer(Y,z))Y++;
  outer:while(true){for(let yy=y;yy<Y;yy++)if(!layer(yy,Z))break outer;Z++}
  for(let xx=x;xx<X;xx++)for(let yy=y;yy<Y;yy++)for(let zz=z;zz<Z;zz++)left.delete(`${xx},${yy},${zz}`);
  boxes.push({from:[x,y,z],to:[X,Y,Z],role});
 }
 return boxes;
}
const sourceModels=[];
for(const [asset,label,family,size,axis,cmd] of specs){
 const dir=path.join(here,'models',asset),g=lattice();
 const setup=family==='frost'?frostShape(g):family==='chaos'?chaosShape(g):family==='order'?orderShape(g):family==='shard'?shardShape(g):scaleShape(g,family);
 if(family==='frost'||family==='chaos'){
  const radii=new Map();
  for(const key of g.cells.keys()){const [x,y,z]=key.split(',').map(Number);const r=radii.get(y)||[0,0];r[0]=Math.max(r[0],Math.abs(x)+.5);r[1]=Math.max(r[1],Math.abs(z)+.5);radii.set(y,r)}
  for(const [key,role] of g.cells){const [x,y,z]=key.split(',').map(Number),[rx,rz]=radii.get(y);if(y>=(family==='frost'?7:5)&&Math.abs(x)>1&&Math.abs(z)>0&&Math.abs(x)/rx+Math.abs(z)/rz>1.55&&!['core','edge'].includes(role))g.cells.delete(key)}
 }
 const isScale=asset.includes('scale'),terminal={frost:44,chaos:52,order:33,shard:56}[family];
 // Reserve the very end for a short cascade of smaller cuboids, not a long square rod.
 for(const key of g.cells.keys()){const yy=Number(key.split(',')[1]);if(isScale?yy<2:yy>=terminal)g.cells.delete(key)}
 const textures=roles.map((role,i)=>{const png=texture(family,role);save(path.join(dir,'materials',role+'.png'),png);return {uuid:uid(asset+':'+role),id:String(i),name:role+'.png',path:'materials/'+role+'.png',relative_path:'materials/'+role+'.png',source:'data:image/png;base64,'+png.toString('base64'),width:32,height:64,uv_width:32,uv_height:64,mode:'bitmap',saved:true,visible:true,particle:i===0}});
 const trans=p=>{
  const q=p.map((n,i)=>(n+(i===0?-.5:0))*setup.pitch[i]);
  return axis==='+Z'?[q[0]+setup.offset[0],q[2]+setup.offset[1],q[1]+setup.offset[2]]:q.map((n,i)=>n+setup.offset[i]);
 };
 const boxes=greedy(g.cells),elements=[];
 for(let i=0;i<boxes.length;i++){
  const b=boxes[i],a=b.from.map(n=>n*(setup.uv_scale||1)),c=b.to.map(n=>n*(setup.uv_scale||1)),f=trans(b.from),t=trans(b.to),textureRef=textures[roles.indexOf(b.role)].uuid;
  const uv={south:[a[0]+15,63-c[1],c[0]+15,63-a[1]],north:[c[0]+15,63-c[1],a[0]+15,63-a[1]],east:[c[2]+15,63-c[1],a[2]+15,63-a[1]],west:[a[2]+15,63-c[1],c[2]+15,63-a[1]],up:[a[0]+15,a[2]+15,c[0]+15,c[2]+15],down:[a[0]+15,c[2]+15,c[0]+15,a[2]+15]};
  // Convert local forward +Y to world +Z for the missile, including texture axes.
  const map=axis==='+Z'?{up:'south',down:'north',south:'up',north:'down',east:'east',west:'west'}:Object.fromEntries(Object.keys(uv).map(k=>[k,k]));
  const faces=Object.fromEntries(Object.keys(uv).map(k=>[k,{uv:uv[map[k]],texture:textureRef}]));
  // The reference's frost blade is pale along the cutting facet, cobalt on its broad belly.
  // Face assignments follow the real edge, including when the object is rotated.
  if(family==='frost'&&a[1]>=7&&!['gold','pale'].includes(b.role)){
   faces.east.texture=textures[roles.indexOf('edge')].uuid;
   faces.west.texture=textures[roles.indexOf('dark')].uuid;
   if(b.role==='dark')faces.south.texture=textures[roles.indexOf('body')].uuid;
  }
  elements.push({name:`${b.role}_${String(i).padStart(3,'0')}`,type:'cube',uuid:uid(asset+':cube:'+i),from:f,to:t,origin:axis==='+Z'?[0,0,0]:[8,8,8],rotation:[0,0,0],box_uv:false,autouv:0,color:roles.indexOf(b.role)%8,faces});
 }
 const tips=isScale?[[.28,.4],[.10,.15]]:family==='frost'?[[.65,.70],[.43,.47],[.24,.26],[.09,.10]]:family==='chaos'?[[.64,.48],[.42,.34],[.23,.23],[.08,.10]]:family==='order'?[[1.10,.47],[.74,.34],[.40,.23],[.12,.10]]:[[.40,.35],[.26,.24],[.14,.14],[.10,.10]];
 tips.forEach(([width,depth],i)=>{
  let from,to;
  if(isScale){const yy=-2.75+(1-i)*setup.pitch[1];from=[8-width/2,yy,setup.offset[2]-depth/2];to=[8+width/2,yy+setup.pitch[1],setup.offset[2]+depth/2]}
  else {
   const start=terminal*setup.pitch[1]+(axis==='+Z'?setup.offset[2]:setup.offset[1]),long=start+i*setup.pitch[1];
   const centerX=family==='shard'?8:axis==='+Z'?0:8,centerD=family==='shard'?8.225:axis==='+Z'?8/34:setup.offset[2];
   from=axis==='+Z'?[centerX-width/2,centerD-depth/2,long]:[centerX-width/2,long,centerD-depth/2];
   to=axis==='+Z'?[centerX+width/2,centerD+depth/2,long+setup.pitch[1]]:[centerX+width/2,long+setup.pitch[1],centerD+depth/2];
  }
  const role=isScale&&family==='aurora'?'tip':'edge',ref=textures[roles.indexOf(role)].uuid;
  const faces=Object.fromEntries(['north','south','east','west','up','down'].map(k=>[k,{uv:[15+i,5,16+i,6],texture:ref}]));
  elements.push({name:`terminal_taper_${i}`,type:'cube',uuid:uid(asset+':tip:'+i),from,to,origin:axis==='+Z'?[0,0,0]:[8,8,8],rotation:[0,0,0],box_uv:false,faces});
 });
 const group=uid(asset+':root');
 const bb={meta:{format_version:'5.0',model_format:'free',box_uv:false},name:label,model_identifier:'entropy_ice_dragon:'+asset,visible_box:[0,0,0],resolution:{width:32,height:64},elements,textures,groups:[{uuid:group,name:'stepped_crystal',origin:axis==='+Z'?[0,0,0]:[8,8,8],rotation:[0,0,0]}],outliner:[{uuid:group,children:elements.map(e=>e.uuid)}]};
 json(path.join(dir,'model.bbmodel'),bb);
 json(path.join(dir,'plan.json'),{name:label,model_identifier:bb.model_identifier,model_format:'free',format_version:'5.0',target_size:{blockbench_units:size,fit_policy:'All geometry remains in the approved existing envelope.'},texture_width:32,texture_height:64,textures:textures.map(t=>({name:t.name,path:t.relative_path,width:t.width,height:t.height})),cubes:elements.map(e=>({...e,faces:Object.fromEntries(Object.entries(e.faces).map(([k,v])=>[k,{...v,texture:textures.findIndex(t=>t.uuid===v.texture)}]))})),voxel_grid:{pitch:setup.pitch,occupied_cells:g.cells.size,greedy_cuboids:boxes.length},notes:'Approved concept (current image 2): independently swept crystal plates, convex scale back, tapered keel and face-specific frost cutting edge. Unseen sides inferred within existing size envelope.'});
 save(path.join(dir,'notes.md'),`# ${label}\n\n图2参照细化：斜向晶片、宽窄变化的亮脊与短紫芯；原尺寸包络 ${size.join(' × ')} BB 单位，朝向 ${axis}。\n\n模型由 ${elements.length} 个可编辑长方体构成。像素材质与真实晶片、边缘、凹缝对应。鳞片采用浅拱背面和更突出的正面肩甲；概念图未展示的面在既定尺寸内补全。\n\n工作源：model.bbmodel；材质：materials/；结构参数：../../author-models.mjs。重新运行 author-models.mjs 会覆盖本目录的模型与材质。\n`);
 sourceModels.push({asset,label,model_path:`models/${asset}/model.bbmodel`,plan_path:`models/${asset}/plan.json`,target_size:{blockbench_units:size},axis,pivot:axis==='+Z'?[0,0,0]:[8,8,8],custom_model_data:cmd,construction:'axis-aligned stepped cuboids',voxel_count:g.cells.size,cuboid_count:elements.length});
}
json(path.join(here,'source-manifest.json'),{revision:'reference-refinement-2026-10-23',reference:{path:'approved-reference.png',sha256:crypto.createHash('sha256').update(fs.readFileSync(path.join(here,'approved-reference.png'))).digest('hex')},models:sourceModels});
console.log(JSON.stringify(sourceModels.map(m=>({asset:m.asset,cuboids:m.cuboid_count,voxels:m.voxel_count}))));
