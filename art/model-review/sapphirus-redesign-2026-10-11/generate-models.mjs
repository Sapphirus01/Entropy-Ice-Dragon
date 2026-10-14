/** Editable cuboid authoring source for the approved Sapphirus redesign.
 * Node built-ins only. --geometry-only writes the geometry handoff without
 * waiting for the independent material authoring pass. No runtime exporters,
 * tests, validators, Gradle, Java, Minecraft or Git commands are invoked. */
import fs from 'node:fs/promises';
import path from 'node:path';
import crypto from 'node:crypto';
import {fileURLToPath} from 'node:url';
const root=path.dirname(fileURLToPath(import.meta.url));
const round=n=>Math.round(n*1e6)/1e6;
const faces=['north','east','south','west','up','down'];
const roles=['ice','edge','core','scale','gold','glass'];
const materialIndex=Object.fromEntries(roles.map((r,i)=>[r,i]));
const uuid=key=>{const h=crypto.createHash('sha256').update('sapphirus-2026-10-11/'+key).digest('hex');return `${h.slice(0,8)}-${h.slice(8,12)}-4${h.slice(13,16)}-a${h.slice(17,20)}-${h.slice(20,32)}`;};
const vec=v=>v.map(round);
function cube(name,from,to,material='ice',rotation=[0,0,0],origin=null){return {name,from:vec(from),to:vec(to),material,rotation:vec(rotation),origin:vec(origin||from.map((v,i)=>(v+to[i])/2))};}
// A long cuboid is aligned between actual silhouette points. This supplies
// sloping crystal planes instead of the previous five upright stacked boxes.
function blade(name,a,b,width,depth,material='ice'){
  const d=b.map((v,i)=>v-a[i]),length=Math.hypot(...d),center=a.map((v,i)=>(v+b[i])/2);
  const pitch=Math.asin(d[2]/length)*180/Math.PI,roll=Math.atan2(-d[0],d[1])*180/Math.PI;
  return cube(name,[center[0]-width/2,center[1]-length/2,center[2]-depth/2],[center[0]+width/2,center[1]+length/2,center[2]+depth/2],material,[pitch,0,roll],center);
}
const local=(name,a,b,w,d,role='ice')=>blade(name,a.map((v,i)=>v+(i===1?0:8)),b.map((v,i)=>v+(i===1?0:8)),w,d,role);
function lens(name,x,y,z,width,height,depth,material='core'){
  return [cube(name+'_left',[x-width/2,y-height/2,z-depth/2],[x,y+height/2,z+depth/2],material,[0,0,-18],[x,y,z]),cube(name+'_right',[x,y-height/2,z-depth/2],[x+width/2,y+height/2,z+depth/2],material,[0,0,18],[x,y,z])];
}
const normal=[
  local('long_left_crystal_plane',[-1.42,5.6,0],[0,19.6,0],.62,1.7),
  local('long_right_crystal_plane',[1.42,5.6,0],[0,19.6,0],.62,1.7),
  local('short_left_heel_plane',[0,-3.65,0],[-1.42,5.6,0],.58,1.7),
  local('short_right_heel_plane',[0,-3.65,0],[1.42,5.6,0],.58,1.7),
  local('long_front_crystal_plane',[0,8.6,1.09],[0,19.5,.04],1.3,.48),
  local('long_back_crystal_plane',[0,5.6,-1.35],[0,19.5,-.04],1.3,.48),
  local('short_front_heel_plane',[0,-3.6,.04],[0,5.6,1.35],1.3,.45),
  local('short_back_heel_plane',[0,-3.6,-.04],[0,5.6,-1.35],1.3,.45),
  cube('ordered_inner_spine',[7.38,.8,7.35],[8.62,14.3,8.65]),
  local('cyan_left_cutting_ridge',[-1.65,5.9,.9],[-.16,18.5,.28],.25,.23,'edge'),
  local('cyan_right_cutting_ridge',[1.65,5.9,.9],[.16,18.5,.28],.25,.23,'edge'),
  ...lens('small_embedded_violet_lens',8,6.35,8.9,.95,3.1,.43),
  cube('lens_ice_window',[7.48,4.8,9.14],[8.52,7.9,9.24],'glass',[0,0,0]),
  local('bluewhite_forward_tip',[0,18.4,.02],[0,19.93,.02],.19,.19,'edge'),
];
const chaos=[
  local('offset_left_long_plane',[-1.09,5.8,-.12],[-.18,21.65,-.2],.56,1.18),
  local('offset_right_long_plane',[1.44,6.2,.28],[.45,21.65,.3],.56,1.18),
  local('left_short_heel',[.02,-5.65,-.08],[-1.09,5.8,-.12],.54,1.18),
  local('right_short_heel',[.02,-5.65,-.08],[1.44,6.2,.28],.54,1.18),
  local('split_front_upper_plane',[.25,10.4,.96],[.18,21.4,.15],1.11,.4),
  local('back_upper_plane',[-.12,5.8,-1.18],[-.14,21.4,-.14],1.15,.41),
  local('front_short_plane',[-.18,-5.5,.02],[-.1,2.9,1.04],1.15,.42),
  local('back_short_plane',[.03,-5.5,-.04],[-.12,5.8,-1.18],1.15,.42),
  cube('octagonal_left_diagonal_facet',[7.37,.3,7.55],[8.35,16.5,7.93],'ice',[0,45,0],[8,8.4,8]),
  cube('octagonal_right_diagonal_facet',[7.65,.3,8.07],[8.63,16.5,8.45],'ice',[0,-45,0],[8,8.4,8]),
  local('exposed_left_crystal_edge',[-1.25,6.1,.7],[-.26,19.9,.24],.21,.2,'edge'),
  local('exposed_right_crystal_edge',[1.61,6.4,.8],[.52,20.1,.42],.21,.2,'edge'),
  ...lens('large_unstable_lens',8.11,6.65,8.83,1.0,6.4,.5),
  cube('lens_split_window',[7.06,3.4,9.1],[9.16,9.9,9.2],'glass',[0,0,-3],[8.11,6.65,9.15]),
  local('long_cyan_tip',[.15,20.2,.14],[.15,21.95,.14],.16,.16,'edge'),
];
const fragment=[
  local('left_lower_residual_crystal',[-1.7,6.4,0],[-1.18,8.3,.03],1.2,1.05),
  local('left_upper_residual_crystal',[-.9,8.9,.05],[.15,13.15,.08],1.2,1.05),
  local('right_thin_residual_crystal',[1.75,6.75,.08],[.15,13.15,.08],1.2,1.05),
  local('slanted_short_broken_end',[-1.2,3.15,-.07],[-1.7,6.4,-.03],1.45,1.05),
  cube('side_notch_fracture_face',[6.3,8.2,7.46],[7.6,8.48,8.58],'edge',[0,0,16]),
  local('left_upper_cutting_edge',[-1.15,9.05,.53],[.12,12.95,.33],.28,.22,'edge'),
  local('right_sharp_cutting_edge',[2.09,6.95,.55],[.12,12.95,.33],.28,.22,'edge'),
  cube('short_violet_core_remnant',[7.4,6.45,8.44],[8.17,8.85,8.77],'core',[0,0,-18]),
  cube('thin_blue_backing_behind_core',[7.22,6.65,7.46],[9.23,10.0,7.75],'ice',[0,0,-9],[8.225,8.325,7.605]),
  local('cyan_point',[.15,12.85,.08],[.15,13.44,.08],.19,.19,'edge'),
];
const scale=[
  cube('leaf_band_0',[7,-2.75,7.3],[9,0,8.45],'scale'),
  cube('leaf_band_1',[5,0,7.3],[11,3,8.45],'scale'),
  cube('leaf_band_2',[3,3,7.3],[13,6,8.45],'scale'),
  cube('leaf_band_3',[1,6,7.3],[15,9,8.45],'scale'),
  cube('leaf_band_4',[-.25,9,7.3],[16.25,12,8.45],'scale'),
  cube('leaf_band_5',[1,12,7.3],[15,15,8.45],'scale'),
  cube('leaf_band_6',[3,15,7.3],[13,17.3,8.45],'scale'),
  cube('leaf_band_7',[5,17.3,7.3],[11,18.75,8.45],'scale'),
  cube('central_low_relief_scale_overlap',[3.75,6.8,8.56],[12.25,11.6,8.78],'scale'),
  blade('short_lower_cyan_keel',[8,3.2,8.92],[8,5.8,8.92],.23,.26,'edge'),
  blade('short_central_cyan_keel',[8,6.15,8.92],[8,10.8,8.92],.46,.31,'edge'),
  blade('short_upper_cyan_keel',[8,11.35,8.92],[8,13.4,8.92],.23,.26,'edge'),
  ...lens('inscribed_violet_lens',8,10.45,8.84,1.25,3.15,.41),
  cube('left_short_violet_inscription',[4.88,7.8,8.74],[5.17,10.25,8.97],'core',[0,0,27]),
  cube('right_short_violet_inscription',[10.83,7.8,8.74],[11.12,10.25,8.97],'core',[0,0,-27]),
  cube('left_small_golden_junction',[2.6,12.9,8.55],[2.89,14.32,8.85],'gold',[0,0,-29]),
  cube('right_small_golden_junction',[13.11,12.9,8.55],[13.4,14.32,8.85],'gold',[0,0,29]),
];
// Build the order missile in Y, then turn the complete authoring coordinates
// through +90deg around X, matching the existing Java model's forward +Z.
const missileY=[
  blade('left_converging_shell',[-2.85,1.05,0],[-.18,10.58,.02],1.16,2.2),
  blade('right_converging_shell',[2.85,1.05,0],[.18,10.58,.02],1.16,2.2),
  blade('front_converging_shell',[0,1.05,2.85],[.02,10.45,.18],2.2,.94,'glass'),
  blade('back_converging_shell',[0,1.05,-2.85],[-.02,10.45,-.18],2.2,.94),
  blade('left_short_shell',[-1.05,-7.1,0],[-2.85,1.05,0],.94,2.2),
  blade('right_short_shell',[1.05,-7.1,0],[2.85,1.05,0],.94,2.2),
  blade('front_short_shell',[0,-7.1,1.05],[0,1.05,2.85],2.2,.94),
  blade('back_short_shell',[0,-7.1,-1.05],[0,1.05,-2.85],2.2,.94),
  cube('compressed_blue_inner_nucleus',[-1.9,-1.35,-1.8],[1.9,4.4,1.65]),
  ...lens('ordered_violet_nucleus',0,1.45,2.21,1.2,3.25,.55),
  cube('blue_back_of_inner_lens',[-.8,-.25,1.75],[.8,3.1,1.95]),
  blade('left_cyan_shell_ridge',[-3.2,1.5,1.02],[-.32,9.8,.3],.25,.23,'edge'),
  blade('right_cyan_shell_ridge',[3.2,1.5,1.02],[.32,9.8,.3],.25,.23,'edge'),
  cube('rear_ice_white_tip',[-.19,-7.44,-.19],[.19,-6.88,.19],'edge'),
];
const turn=c=>({...c,from:vec([c.from[0],-c.to[2],c.from[1]]),to:vec([c.to[0],-c.from[2],c.to[1]]),origin:vec([c.origin[0],-c.origin[2],c.origin[1]]),rotation:vec([c.rotation[0],-c.rotation[2],c.rotation[1]])});
const missile=missileY.map(turn);
const definitions={entropy_icicle:normal,entropy_chaos_icicle:chaos,entropy_order_missile:missile,entropy_order_fragment:fragment,entropy_ice_scale:scale};
const labels={entropy_icicle:'熵冰锥',entropy_chaos_icicle:'熵乱冰锥',entropy_order_missile:'熵序冰弹',entropy_order_fragment:'熵序碎片',entropy_ice_scale:'熵冰鳞'};
const descriptions={
  entropy_icicle:'长向六棱感的钴蓝晶面形成长短不等的双尖；两条冰青切刃属于实际立体几何。中央小紫晶 lens 藏在晶面围出的窗口内，前方只有一层局部透明冰面。',
  entropy_chaos_icicle:'八面感的斜晶面中有两片45°中段切面，前晶刃上下略错开，露出更大的紫晶 lens；局部透明窗口封住紫芯，主体钴蓝冰保持不透明，没有武器式额外长刺。',
  entropy_order_missile:'压缩的钴蓝冰核外有四瓣相向收束的立体冰壳；只有靠局部 -Y 的前瓣透明，内含小紫晶核。由另一侧看，紫核会被完整蓝冰瓣正确遮挡，候选不会通过发光或整体变透明掩盖这一结构。',
  entropy_order_fragment:'厚度只有1.4 units的薄刃残晶，两端长度不等，短端有明确截断面；青色只在断面和两条短切边。紫芯残留一小段，无透明材质，也没有完整小水晶的厚十字结构。',
  entropy_ice_scale:'填实的深蓝鳞片用重叠V形纹理和一块低浮雕覆片表达护甲层次；冰青中脊分三段收窄且不贯穿两端，小紫晶 lens 与两条短刻痕嵌在鳞面中。两点局部金色只用于鳞片接点；本件没有透明材质或珠宝包边。',
};
const metadata=JSON.parse(await fs.readFile(path.join(root,'source-metadata.json'),'utf8'));
function rotate(p,c){let a=p.map((v,i)=>v-c.origin[i]);for(let axis=0;axis<3;axis++){const t=c.rotation[axis]*Math.PI/180,co=Math.cos(t),si=Math.sin(t);if(axis===0)a=[a[0],a[1]*co-a[2]*si,a[1]*si+a[2]*co];if(axis===1)a=[a[0]*co+a[2]*si,a[1],-a[0]*si+a[2]*co];if(axis===2)a=[a[0]*co-a[1]*si,a[0]*si+a[1]*co,a[2]];}return a.map((v,i)=>v+c.origin[i]);}
function bounds(cubes){const points=cubes.flatMap(c=>Array.from({length:8},(_,i)=>rotate([c[i&1?'to':'from'][0],c[i&2?'to':'from'][1],c[i&4?'to':'from'][2]],c)));const from=[0,1,2].map(i=>round(Math.min(...points.map(p=>p[i])))),to=[0,1,2].map(i=>round(Math.max(...points.map(p=>p[i]))));return {from,to,size:from.map((v,i)=>round(to[i]-v))};}
function uv(c,asset){
  const role=c.material,texture=materialIndex[role],dims=c.from.map((v,i)=>c.to[i]-v),long=asset==='entropy_order_missile'?2:1;
  // Every authored pattern is in a sampled UV island. Side islands stay dark;
  // edge/core/glass explicitly sample their lit central material regions.
  if(role==='scale'){
    const b=bounds([c]),clamp=n=>round(Math.max(0,Math.min(32,n)));
    const area=[clamp((b.from[0]+.25)*32/16.5),clamp((18.75-b.to[1])*32/21.5),clamp((b.to[0]+.25)*32/16.5),clamp((18.75-b.from[1])*32/21.5)];
    return Object.fromEntries(faces.map(f=>[f,{uv:f==='south'||f==='north'?area:[8,8,24,24],texture}]));
  }
  if(['edge','core','glass','gold'].includes(role))return Object.fromEntries(faces.map(f=>[f,{uv:['east','west','down'].includes(f)?[0,8,8,24]:[8,8,24,24],texture}]));
  const h=Math.min(28,Math.max(3,dims[long])),w=Math.min(16,Math.max(6,dims[0]*3));
  const mainUV=[round(16-w/2),round((32-h)/2),round(16+w/2),round((32+h)/2)];
  const sideUV=[0,round((32-h)/2),8,round((32+h)/2)];
  const result=Object.fromEntries(faces.map(f=>[f,{uv:mainUV,texture}]));
  for(const f of ['east','west'])result[f]={uv:sideUV,texture};
  for(const f of long===1?['up','down']:['north','south'])result[f]={uv:[8,8,24,24],texture};
  return result;
}
const palette={cobalt:'#002a88',mid:'#004192',azure:'#0062c4',cyan:'#1cb9de',ice:'#49cdea',violet:'#6530a7',magenta:'#b744d1',gold:'#f9bc42'};
const models=Object.entries(definitions).map(([asset,cubes])=>{const previous=metadata.models.find(m=>m.asset===asset),b=bounds(cubes);return {...previous,palette:{...palette,...(asset==='entropy_ice_scale'?{}:{gold:undefined})},variant:'sapphirus',label:labels[asset],model_path:asset+'/model.bbmodel',plan_path:asset+'/plan.json',texture_paths:roles.filter(r=>cubes.some(c=>c.material===r)).map(r=>'materials/'+r+'.png'),cube_count:cubes.length,bounds:b,cubes:cubes.map(c=>({...c,faces:uv(c,asset),uuid:uuid(asset+'/'+c.name)}))};});
const geometry={schema_version:1,created:'2026-10-11',design:'Sapphirus crystalline ice — asymmetric double-ended leaf, cobalt planes, cyan physical ridges, enclosed local violet lens; gold only on scale.',materials:roles.map(role=>({role,path:'materials/'+role+'.png',width:32,height:32})),rotation_order:'Apply X, then Y, then Z about origin.',models};
await fs.mkdir(root,{recursive:true});
await fs.writeFile(path.join(root,'geometry.json'),JSON.stringify(geometry,null,2)+'\n');
if(process.argv.includes('--geometry-only')){console.log('Wrote geometry.json for five Sapphirus assets.');}
else {
  for(const spec of models){
    const folder=path.join(root,spec.asset);await fs.mkdir(folder,{recursive:true});
    const used=roles.filter(role=>spec.cubes.some(c=>c.material===role));
    const textures=[];
    for(const role of used){const image=await fs.readFile(path.join(root,'materials',role+'.png'));const rel='../materials/'+role+'.png';textures.push({name:role+'.png',path:rel,relative_path:rel,source:'data:image/png;base64,'+image.toString('base64'),uuid:uuid('material/'+role),id:String(textures.length),width:32,height:32,uv_width:32,uv_height:32,mode:'bitmap',saved:true,visible:true,particle:role==='ice'||role==='scale',render_mode:'default'});}
    const textureByRole=Object.fromEntries(used.map((role,i)=>[role,textures[i].uuid]));
    const plan={name:'sapphirus_'+spec.asset,model_identifier:'entropy_candidates:sapphirus/'+spec.asset,model_format:'free',format_version:'5.0',target_size:spec.target_size,texture_width:32,texture_height:32,axis:spec.axis,pivot:spec.pivot,renderer:spec.renderer,original_paths:spec.original_paths,actual_bounds:spec.bounds,textures:textures.map(({source,...t})=>t),cubes:spec.cubes.map(c=>({...c,faces:Object.fromEntries(Object.entries(c.faces).map(([f,v])=>[f,{...v,texture:used.indexOf(c.material)}]))})),groups:used.map(role=>({name:role,origin:spec.pivot,children:spec.cubes.filter(c=>c.material===role).map(c=>c.name)}))};
    const groups=plan.groups.map((g,i)=>({name:g.name,origin:g.origin,color:i,uuid:uuid(spec.asset+'/group/'+g.name)}));
    const elements=spec.cubes.map(({material,...c})=>({...c,type:'cube',box_uv:false,rescale:false,autouv:0,color:used.indexOf(material),faces:Object.fromEntries(Object.entries(c.faces).map(([f,v])=>[f,{...v,texture:textureByRole[material]}]))}));
    const model={meta:{format_version:'5.0',model_format:'free',box_uv:false},name:plan.name,model_identifier:plan.model_identifier,visible_box:[1,1,0],resolution:{width:32,height:32},elements,groups,outliner:groups.map((g,i)=>({uuid:g.uuid,isOpen:true,children:spec.cubes.filter(c=>c.material===used[i]).map(c=>c.uuid)})),textures};
    await fs.writeFile(path.join(folder,'plan.json'),JSON.stringify(plan,null,2)+'\n');await fs.writeFile(path.join(folder,'model.bbmodel'),JSON.stringify(model,null,2)+'\n');
    await fs.writeFile(path.join(folder,'notes.md'),`# Sapphirus · ${spec.label}\n\n以批准的 Sapphirus 深钴蓝皮肤、南海设定图和桐屿像素名片为设计证据。${descriptions[spec.asset]}\n\n- 目标预算：${spec.target_size.blockbench_units.join(' × ')} Blockbench units；16 units = 1 block。实际旋转范围 ${spec.bounds.from.join(', ')} → ${spec.bounds.to.join(', ')}。\n- ${spec.cube_count} 个可编辑 cuboid；主轴 ${spec.axis}；pivot [${spec.pivot.join(', ')}]；先 X 后 Y 后 Z 旋转。\n- 独立材料：${used.join('、')}，全部 32²，UUID 面绑定、相对文件路径与嵌入 PNG 同时保存。冰体主岛 u8..24、暗侧 u0..8；紫芯/刃脊使用中央亮岛；鳞面按模型范围取样，旋转晶面独立排纹；不保证跨旋转面的严格连续或无拉伸。核心、刃脊与刻痕分别进入对应材质主岛，避免依赖没有进入面 UV 的装饰标记。\n- 保留 renderer 元数据 ${JSON.stringify(spec.renderer)}，未烘入额外缩放。薄晶片可以小于旧厚度预算。\n- 背面采用同族切面，深度与背侧为从平面参考合理推断；只供候选挑选。未运行 Blockbench GUI、Minecraft、Gradle、测试或验证器；未导出 runtime JSON/Java，未改 src。实体 Java 几何/atlas 在选定后需重新布局，不能套旧 Java UV。\n- ${spec.asset==='entropy_chaos_icicle'?'投射物仍共用普通 24 单位层；chaos renderer 已乘 0.82 与 28/24，对接实体时必须取消候选尺寸内已包含的对应变换，避免双重缩放。':'保持现有 fixed / renderer / 龙龄缩放；候选仅调整几何与美术。'}\n`);
  }
  await fs.writeFile(path.join(root,'manifest.json'),JSON.stringify({...geometry,models:models.map(({cubes,...m})=>m),preview_status:'Candidate assets created; no Blockbench GUI/game acceptance.'},null,2)+'\n');
  console.log('Wrote five Blockbench projects, cube plans and notes using authored shared materials.');
}
