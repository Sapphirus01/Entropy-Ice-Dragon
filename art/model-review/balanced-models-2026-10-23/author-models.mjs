// Editable native geometry/texture authoring for the explicitly approved concept.
import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import {fileURLToPath} from 'node:url';
import {encodePNG} from '../release-0.20.16/source/runtime/preview-core.mjs';
const root=path.dirname(fileURLToPath(import.meta.url));
const uid=s=>{const h=crypto.createHash('sha256').update(s).digest('hex');return `${h.slice(0,8)}-${h.slice(8,12)}-${h.slice(12,16)}-${h.slice(16,20)}-${h.slice(20,32)}`};
const save=(p,b)=>{fs.mkdirSync(path.dirname(p),{recursive:true});fs.writeFileSync(p,b)};
const json=(p,v)=>save(p,JSON.stringify(v,null,2)+'\n');
const cross=(a,b)=>[a[1]*b[2]-a[2]*b[1],a[2]*b[0]-a[0]*b[2],a[0]*b[1]-a[1]*b[0]];
const sub=(a,b)=>a.map((n,i)=>n-b[i]);
const dot=(a,b)=>a.reduce((s,n,i)=>s+n*b[i],0);
const palettes={
  frost:['#315994','#508bc1','#83b9d8','#b5dce9','#d8edf0'],
  chaos:['#192448','#253568','#354b8c','#4865ad','#649ac0'],
  order:['#21366b','#285199','#3067b8','#4a99d3','#78cbdf'],
  fragment:['#21366b','#285199','#3067b8','#4a99d3','#78cbdf'],
  cobalt:['#1c3976','#244b92','#336dc2','#518cdb','#79c9e0'],
  opal:['#697aa8','#a0aad0','#c6dce5','#dbe9e9','#b3a3cf'],
  astral:['#1b2047','#2b3164','#454a83','#7765ad','#a08ac5'],
  aurora:['#163d59','#255573','#298f9c','#52b4b2','#89d5c8'],
};
const gold=['#887454','#b99f6d','#d2bd8b','#e1d3a6'];
const seam=['#40376c','#655089','#9564ac','#b68bc4'];
const edges={frost:['#6faec8','#9dcedd','#c4e5e8'],chaos:['#335880','#508eae','#78b6cf'],order:['#408ca8','#67becf','#a5dae0'],fragment:['#408ca8','#67becf','#a5dae0'],cobalt:['#3f8cad','#65becf','#99d9de'],opal:['#91bfd2','#b8dce0','#d8e9e5'],astral:['#4c72a1','#739ac3','#a6c5dc'],aurora:['#48a5ad','#7ac8bc','#b0dfca']};
const specs=[
  ['entropy_icicle','熵冰锥 · 霜蓝金根','frost',[4.4,24,4.4],'+Y'],
  ['entropy_chaos_icicle','熵乱冰锥 · 深靛裂锋','chaos',[3.608,28,3.608],'+Y'],
  ['entropy_order_missile','熵序冰弹 · 蓝晶金纹','order',[8,8,18.5],'+Z'],
  ['entropy_order_fragment','熵冰碎片 · 蓝晶断刃','fragment',[7.778175,11,7.778175],'+Y'],
  ['entropy_ice_scale','熵冰鳞 · 蓝晶金纹','cobalt',[16.5,21.5,2.7],'-Y',1],
  ['entropy_ice_scale_opal','熵冰鳞 · 霜银虹彩','opal',[16.5,21.5,2.7],'-Y',3],
  ['entropy_ice_scale_astral','熵冰鳞 · 紫晶星辉','astral',[16.5,21.5,2.7],'-Y',4],
  ['entropy_ice_scale_aurora','熵冰鳞 · 青碧极光','aurora',[16.5,21.5,2.7],'-Y',5],
];
const rgb=h=>[1,3,5].map(i=>parseInt(h.slice(i,i+2),16));

// Discrete native pixel clusters. No continuous gradients, photographic grain or painted shine.
function pixels(family,role,height){
  const w=32,p=palettes[family],data=new Uint8Array(w*height*4),scale=height===32;
  for(let y=0;y<height;y++)for(let x=0;x<w;x++){
    const cx=Math.floor((x+(Math.floor(y/4)%2))/2),cy=Math.floor(y/2),pattern=(cx*7+cy*11+Math.floor(y/6)*3)%23;
    let i=2,color;
    if(role==='gold')color=gold[Math.floor((x+Math.floor(y/4))/4)%4];
    else if(role==='seam')color=seam[pattern<4?3:pattern<10?1:2];
    else if(role==='edge')color=edges[family][pattern<4?2:pattern<9?0:1];
    else{
      if(family==='frost')i=y>44?1:y>37?2:3;
      else if(family==='chaos')i=y<18?2:y>42?1:2;
      else if(family==='cobalt')i=2;
      else if(family==='opal')i=y<17?3:4;
      else if(family==='astral')i=y<16?1:3;
      else if(family==='aurora')i=Math.abs(x-16)<5?0:3;
      else i=y<16?3:2;
      if(role==='back'){
        if(family==='opal')i=y<17?2:4;
        else if(family==='aurora')i=Math.abs(x-16)<5?0:2;
        else if(family==='astral')i=y<16?0:3;
        else i=Math.max(0,i-1);
      }
      if(role==='plate'&&family!=='opal')i=Math.min(4,i+1);
      if(pattern<5)i=Math.min(4,i+1);
      else if(pattern>=9&&pattern<=12)i=Math.max(0,i-1);
      color=p[i];
      // A short recessed split is painted into the solid facet, never mounted as a gem.
      const split=scale?(y>=16&&y<=20&&Math.abs(x-16)<=(y<18?1:0))
        :family==='chaos'?(y>=20&&y<=37&&x>=15+Math.floor((y-20)/7)&&x<=16+Math.floor((y-20)/7))
        :family==='order'?(y>=16&&y<=24&&Math.abs(x-16)<=1)
        :family==='fragment'?(y>=18&&y<=22&&x>=14&&x<=17)
        :(y>=38&&y<=42&&Math.abs(x-16)<=1);
      if(role==='body'&&split)color=seam[pattern<8?1:2];
    }
    data.set([...rgb(color),255],(y*w+x)*4);
  }
  return encodePNG(w,height,data);
}

function makeContext(asset,family,axis,scale){
  const base=axis==='+Z'?[0,0,0]:[8,0,8],height=scale?32:64;
  const tex={},textures=[];
  for(const role of ['body','back','edge','gold','plate']){
    const png=pixels(family,role,height),uuid=uid(`${asset}:texture:${role}`),filename=`${role}.png`;
    tex[role]=uuid;textures.push({uuid,id:String(textures.length),name:filename,path:`materials/${filename}`,relative_path:`materials/${filename}`,source:'data:image/png;base64,'+png.toString('base64'),width:32,height,uv_width:32,uv_height:height,mode:'bitmap',saved:true,visible:true,particle:role==='body'});
  }
  const longitudinalMax=scale?18.75:family==='frost'?20:family==='chaos'?22:family==='order'?11:13.5;
  const density=scale?1.3:family==='chaos'?2:family==='fragment'?2.5:2.3;
  const elements=[];
  function world(p){return axis==='+Z'?[p[0],p[2],p[1]]:[p[0]+base[0],p[1],p[2]+base[2]]}
  function uv(p,n,role){
    const lateral=Math.abs(n[0])>.95?p[2]:p[0];
    return [Math.max(.1,Math.min(31.9,16+lateral*density)),Math.max(.1,Math.min(height-.1,1+(longitudinalMax-p[1])*density))];
  }
  function mesh(name,points,polygons,role='body'){
    const vertices=Object.fromEntries(points.map((p,i)=>['v'+i,world(p)])),faces={};
    let counter=0,volume=0;
    for(const poly of polygons){
      const idx=poly.indices||poly,material=poly.role||role;
      const initial=idx.map(i=>points[i]),nn=cross(sub(initial[1],initial[0]),sub(initial[2],initial[0]));
      const flatQuad=idx.length===4&&Math.abs(dot(sub(initial[3],initial[0]),nn))<1e-8&&idx.every((_,i)=>dot(cross(sub(initial[(i+1)%4],initial[i]),sub(initial[(i+2)%4],initial[(i+1)%4])),nn)>=0);
      const pieces=flatQuad?[idx]:Array.from({length:idx.length-2},(_,j)=>[idx[0],idx[j+1],idx[j+2]]);
      // Keep coplanar quads; explicitly triangulate folded transitions.
      for(const ids of pieces){
        const pp=ids.map(i=>points[i]),norm=cross(sub(pp[1],pp[0]),sub(pp[2],pp[0]));
        if(Math.hypot(...norm)<1e-9)throw Error(`${asset}/${name}: degenerate triangle`);
        const n=norm.map(v=>v/Math.hypot(...norm)),keys=ids.map(i=>'v'+i);
        const actualRole=material==='auto'?(n[2]<-.05?'back':Math.abs(n[0])>.95?'back':'body'):material;
        const p=keys.map(k=>vertices[k]);for(let j=1;j<p.length-1;j++)volume+=dot(p[0],cross(p[j],p[j+1]))/6;
        faces['f'+counter++]={vertices:keys,uv:Object.fromEntries(ids.map((i,k)=>[keys[k],uv(points[i],n,actualRole)])),texture:tex[actualRole]};
      }
    }
    if(volume<0)for(const f of Object.values(faces))f.vertices.reverse();
    elements.push({name,type:'mesh',uuid:uid(`${asset}:element:${name}`),origin:[0,0,0],rotation:[0,0,0],vertices,faces,visibility:true,export:true});
  }
  function loft(name,rings,role='auto'){
    const points=[],indices=[];
    for(const r of rings){
      const [y,w,front,back,cx=0]=r;
      const section=w===0?[[cx,y,0]]:[[-w,0],[0,front],[w,0],[0,-back]].map(([x,z])=>[x+cx,y,z]);
      const ids=[];for(const p of section){ids.push(points.length);points.push(p)}indices.push(ids);
    }
    const polygons=[];
    for(let r=0;r<indices.length-1;r++){
      const a=indices[r],b=indices[r+1];
      for(let i=0;i<4;i++){
        const j=(i+1)%4;
        polygons.push(a.length===1?[a[0],b[j],b[i]]:b.length===1?[a[i],a[j],b[0]]:[a[i],a[j],b[j],b[i]]);
      }
    }
    for(const [which,bottom] of [[0,true],[indices.length-1,false]]){
      const row=indices[which];if(row.length===1)continue;
      const center=points.length;points.push([rings[which][4]||0,rings[which][0],0]);
      for(let i=0;i<4;i++)polygons.push(bottom?[center,row[(i+1)%4],row[i]]:[center,row[i],row[(i+1)%4]]);
    }
    mesh(name,points,polygons,role);
    return (x,y)=>{
      let a=rings[0],b=rings.at(-1);
      for(let i=0;i<rings.length-1;i++)if(y>=rings[i][0]&&y<=rings[i+1][0]){a=rings[i];b=rings[i+1];break}
      const t=Math.max(0,Math.min(1,(y-a[0])/(b[0]-a[0]||1))),w=a[1]+(b[1]-a[1])*t,f=a[2]+(b[2]-a[2])*t,cx=(a[4]||0)+((b[4]||0)-(a[4]||0))*t,q=Math.abs(x-cx)/Math.max(.0001,w);
      return Math.max(0,f*(1-q));
    };
  }
  function patch(name,outline,elevation,role,depth=.16){
    // Closed surface-following prism. A small penetration joins it to the continuous main body.
    const lift=role==='gold'?(scale?.46:.12):role==='edge'?(scale?.45:.3):.32;
    const points=outline.map(([x,y])=>[x,y,elevation(x,y)+lift]);
    points.push(...outline.map(([x,y])=>[x,y,elevation(x,y)-depth]));
    const n=outline.length,center=outline.reduce((a,p)=>a.map((v,i)=>v+p[i]/n),[0,0]);
    points.push([center[0],center[1],elevation(...center)+lift],[center[0],center[1],elevation(...center)-depth]);
    const polygons=[];
    for(let i=0;i<n;i++){
      const j=(i+1)%n;
      polygons.push({indices:[n*2,i,j],role},{indices:[n*2+1,n+j,n+i],role:'back'},{indices:[i,n+i,n+j,j],role:'back'});
    }
    mesh(name,points,polygons,role);
  }
  return {textures,elements,loft,patch};
}

const entries=[];
for(const [asset,label,family,size,axis,modelData] of specs){
  const scale=asset.includes('scale'),c=makeContext(asset,family,axis,scale);
  if(family==='frost'){
    const front=c.loft('solid_frost_blade',[[-4,.65,.65,.6],[-2.5,1.0,.8,.7],[-1,1.6,1.05,.8],[.2,1.5,1,.8],[2.5,1.8,1.15,.9],[6,1.5,1.05,.8],[10,1.05,.8,.65],[14,.65,.5,.4],[18,.24,.19,.16],[20,0,0,0]]);
    c.patch('left_ice_root',[[-.6,-3.4],[-1.75,-3.3],[-2.15,-.8],[-1.65,1.5],[-1.05,.7]],front,'body',.35);
    c.patch('right_ice_root',[[.6,-3.4],[1.75,-3.3],[2.15,-.8],[1.65,1.5],[1.05,.7]],front,'edge',.35);
    c.patch('upper_cyan_cutting_face',[[-.22,5],[.22,5],[.18,13],[0,19.2]],front,'edge',.12);
    c.patch('pale_gold_root',[[-.6,-2.6],[.6,-2.6],[.55,-.9],[-.55,-.9]],front,'gold',.1);
  }else if(family==='chaos'){
    const front=c.loft('solid_chaos_blade',[[-6,.42,.4,.4],[-4.2,1.0,.7,.55],[-2,1.55,.9,.7],[1,1.45,.88,.68],[5,1.25,.8,.62],[9,1,.68,.5],[13,.72,.5,.38],[17,.38,.28,.22],[20,.15,.13,.1],[22,0,0,0]]);
    c.patch('broken_rear_shoulder',[[-.7,-4.4],[-1.65,-3.7],[-1.77,-.6],[-1.1,2.5],[-.85,.4]],front,'body',.25);
    c.patch('cold_leading_edge',[[.27,6],[.62,6],[.35,13],[.05,20.8]],front,'edge',.1);
  }else if(family==='order'){
    const front=c.loft('solid_order_foreblade',[[-7.5,.55,.5,.5],[-5.7,.65,.55,.5],[-4.5,1.2,.7,.6],[-3,3.1,1.35,1.05],[0,3.2,1.5,1.1],[3,2.4,1.2,.9],[6.5,1.3,.72,.58],[9,.48,.28,.23],[11,0,0,0]]);
    c.patch('left_swept_shoulder',[[-1.05,-4.2],[-2.7,-4],[-3.9,-1.7],[-3.15,.9],[-1.7,3.7],[-1.4,.2]],front,'plate',.45);
    c.patch('right_swept_shoulder',[[1.05,-4.2],[2.7,-4],[3.9,-1.7],[3.15,.9],[1.7,3.7],[1.4,.2]],front,'plate',.45);
    c.patch('cyan_forward_keel',[[-.55,4.2],[.55,4.2],[.32,7.8],[0,10.7]],front,'edge',.13);
    c.patch('left_gold_root',[[-.65,-5.8],[-1.1,-4.7],[-.35,-4.4],[-.2,-5.7]],front,'gold',.15);
    c.patch('right_gold_root',[[.65,-5.8],[1.1,-4.7],[.35,-4.4],[.2,-5.7]],front,'gold',.15);
    c.patch('cyan_tail',[[-.4,-7.4],[.4,-7.4],[.5,-6.4],[-.5,-6.4]],front,'edge',.16);
  }else if(family==='fragment'){
    const front=c.loft('broken_solid_ice_blade',[[2.5,2,.55,.4,-.3],[3.2,1.9,.75,.45],[5,1.7,.78,.48],[7.5,1.35,.62,.4],[10,.8,.4,.27],[12,.25,.19,.12],[13.5,0,0,0]]);
    c.patch('cyan_fractured_edge',[[-1.6,3.8],[-.95,4.1],[-.45,9.5],[0,13.3],[-.85,10]],front,'edge',.14);
  }else{
    const front=c.loft('folded_main_scale',[[-2.75,0,0,0],[.4,1.9,.38,.28],[3.8,4.15,.7,.4],[7.6,6.65,.95,.55],[9.1,7.2,1.02,.58],[10,8.25,1.08,.6],[12.5,8.25,1.1,.6],[14.4,6.7,1.13,.6],[16.6,3.65,1.08,.55],[18.75,1,.8,.4]]);
    c.patch('left_overlap',[[-1.7,16.6],[-5.6,15.2],[-8.15,12.4],[-8.1,10.2],[-5.9,8.7],[-6.8,6.4],[-3.7,9.1]],front,'plate',.32);
    c.patch('right_overlap',[[1.7,16.6],[5.6,15.2],[8.15,12.4],[8.1,10.2],[5.9,8.7],[6.8,6.4],[3.7,9.1]],front,'plate',.32);
    c.patch('upper_fold_keel',[[-1.0,17.8],[1.0,17.8],[.7,9.8],[0,8.7],[-.7,9.8]],front,'edge',.1);
    c.patch('lower_fold_keel',[[-.32,2.9],[.32,2.9],[0,-2.35]],front,'edge',.1);
    c.patch('left_gold_root',[[-3.15,16.3],[-4.35,15.8],[-4.9,14.4],[-3.55,14.9]],front,'gold',.1);
    c.patch('right_gold_root',[[3.15,16.3],[4.35,15.8],[4.9,14.4],[3.55,14.9]],front,'gold',.1);
  }
  const folder=path.join(root,'models',asset);
  for(const t of c.textures)save(path.join(folder,t.relative_path),Buffer.from(t.source.split(',')[1],'base64'));
  const group={uuid:uid(asset+':group'),name:'solid_ice_and_root_details',origin:axis==='+Z'?[0,0,0]:[8,8,8],rotation:[0,0,0]};
  const bb={meta:{format_version:'5.0',model_format:'free',box_uv:false},name:asset,model_identifier:`entropy_ice_dragon:${asset}`,resolution:{width:32,height:scale?32:64},elements:c.elements,textures:c.textures,groups:[group],outliner:[{...group,isOpen:true,children:c.elements.map(e=>e.uuid)}],visible_box:[2,3,0]};
  json(path.join(folder,'model.bbmodel'),bb);
  const plan={name:asset,model_format:'free',target_size:{blockbench_units:size,fit_policy:'Entire solid geometry, including root details.'},axis,pivot:group.origin,texture_width:32,texture_height:scale?32:64,cubes:[],meshes:c.elements,textures:c.textures.map(({source,...t})=>t),notes:'Mesh plan extension: closed tapered folded volumes with per-corner UVs. author-models.mjs is the generator; cube-only skill converter cannot reproduce these meshes.'};
  json(path.join(folder,'plan.json'),plan);
  save(path.join(folder,'notes.md'),`# ${label}\n\n- 依据用户选定的初版概念图，保留该图的淡金根部、短尾与四款鳞片。\n- 尺寸预算：${size.join(' × ')} Blockbench 单位；方向 ${axis}；枢轴 [${group.origin.join(', ')}]。\n- ${c.elements.length} 个闭合可编辑网格组成连续主冰体、有限根部／肩部和贴合表面的折脊。尖端是实体闭合顶点，正轴向仍有主体厚度。\n- 使用 ${scale?'32×32':'32×64'} 离散像素 PNG；宽面使用统一投影 UV，像素贴在平面上。紫色短裂隙直接画在主体材质中。\n- 未知背面采用同族深色冰面；原概念图的不同视角不是严格三维蓝图。整件尺寸、前后方向与连续体积优先。\n- 通用 Blockbench free 格式保留网格编辑；运行时沿用现有 OBJ/composite 路径。模型不能直接导出为仅允许 cuboid 的原版 elements JSON。\n`);
  entries.push({asset,label,model_path:`models/${asset}/model.bbmodel`,plan_path:`models/${asset}/plan.json`,target_size:{blockbench_units:size},axis,pivot:group.origin,custom_model_data:modelData||null,functional_parts:c.elements.map(e=>e.name)});
}
json(path.join(root,'source-manifest.json'),{revision:'balanced-models-2026-10-23',reference:{path:'approved-reference.png',sha256:crypto.createHash('sha256').update(fs.readFileSync(path.join(root,'approved-reference.png'))).digest('hex')},texture_policy:'Discrete opaque native pixel colors. Models include embedded and identical external PNGs.',models:entries});
save(path.join(root,'AUTHOR-REPORT.md'),'# Editable source report\n\nEight native Blockbench free projects authored from the selected initial concept. Closed folded meshes replace the former thin shells. Texture UVs use consistent planar projection; native pixel textures contain discrete clustered colors, not continuous gradients. Runtime export and visual evidence are recorded separately in manifest.json, inspection.json and README.md.\n');
console.log(JSON.stringify({models:entries.length,elements:entries.map(m=>({asset:m.asset,count:m.functional_parts.length}))}));
