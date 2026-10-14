/**
 * Standalone, deterministic candidate asset authoring script.
 * Node built-ins only; creates no runtime exports and runs no validators/tests.
 * Edit the cube definitions/palettes below, then run in an ordinary Node session
 * only when regenerating these isolated art candidates is intended.
 */
import fs from 'node:fs/promises';
import path from 'node:path';
import zlib from 'node:zlib';
import crypto from 'node:crypto';
import { fileURLToPath } from 'node:url';

const output = path.dirname(fileURLToPath(import.meta.url));
const faces = ['north', 'east', 'south', 'west', 'up', 'down'];
const round = value => Math.round(value * 1000000) / 1000000;
const uid = key => {
  const h = crypto.createHash('sha256').update('entropy-vanilla-candidates-2026-10-08:' + key).digest('hex');
  return `${h.slice(0,8)}-${h.slice(8,12)}-4${h.slice(13,16)}-a${h.slice(17,20)}-${h.slice(20,32)}`;
};
const variants = [
  { id:'a-blue-ice', label:'A · 蓝冰', name:'Blue ice', description:'最接近原版蓝冰：完整棱晶、低对比冰纹、少量离散高光。', palette:{base:'#88b0ca',side:'#779bb7',light:'#b9d2df',dark:'#6d8da6',purple:'#8e82a9'} },
  { id:'b-frost-scale', label:'B · 霜鳞', name:'Frost scale', description:'较厚的冰与冷白霜层：肩部更钝、鳞片更像薄甲片，霜只占少数面。', palette:{base:'#abc7d5',side:'#91aec3',light:'#d4e2e7',dark:'#7f9bab',purple:'#968daa'} },
  { id:'c-rift-ice', label:'C · 裂隙', name:'Rift ice', description:'保留有序蓝白主体；高熵冰锥用少量错位与蓝紫裂面表达不稳定。', palette:{base:'#86a4bd',side:'#728ba6',light:'#b9cfdc',dark:'#617d96',purple:'#9485a8'} },
];
const assets = {
  entropy_icicle: {label:'熵冰锥', size:[4.4,24,4.4], axis:'+Y', pivot:[8,8,8], renderer:{extra_scale:1.44,owner_scale:'icicleModelScale(owner)',item_fixed_scale:1.15,item_fixed_rotation:[90,0,0]}, original_paths:['src/main/resources/assets/entropy_ice_dragon/models/item/entropy_icicle.json','src/main/resources/assets/entropy_ice_dragon/textures/item/entropy_icicle.png','src/main/java/by/sapphirus/entropy_ice_dragon/entity/client/EntropyIcicleModel.java']},
  entropy_chaos_icicle: {label:'熵乱冰锥', size:[3.608,28,3.608], axis:'+Y', pivot:[8,8,8], renderer:{extra_scale:1.44,owner_scale:'icicleModelScale(owner)',item_fixed_scale:1.15,item_fixed_rotation:[90,0,0],shared_entity_width_scale:0.82,shared_entity_length_scale:28/24}, original_paths:['src/main/resources/assets/entropy_ice_dragon/models/item/entropy_chaos_icicle.json','src/main/resources/assets/entropy_ice_dragon/textures/item/entropy_chaos_icicle.png','src/main/java/by/sapphirus/entropy_ice_dragon/entity/client/EntropyIcicleModel.java']},
  entropy_order_missile: {label:'熵序冰弹', size:[8,8,18.5], axis:'+Z', pivot:[0,0,0], renderer:{extra_scale:1.7,owner_scale:'modelRelativeTo(owner, SCALE_AT_GROWTH_50)',crystal_tint:'0xE6FFFFFF'}, original_paths:['src/main/java/by/sapphirus/entropy_ice_dragon/entity/client/EntropyOrderMissileModel.java','src/main/resources/assets/entropy_ice_dragon/textures/entity/entropy_order_missile/entropy_order_missile.png']},
  entropy_order_fragment: {label:'熵序碎片', size:[7.778175,11,7.778175], axis:'+Y', pivot:[8,8,8], renderer:{extra_scale:1.05,owner_scale:'modelRelativeTo(owner, SCALE_AT_GROWTH_50)',item_fixed_scale:1.15,item_fixed_rotation:[90,0,0]}, original_paths:['src/main/resources/assets/entropy_ice_dragon/models/item/entropy_order_fragment.json','src/main/resources/assets/entropy_ice_dragon/textures/item/entropy_order_fragment.png']},
  entropy_ice_scale: {label:'熵冰鳞', size:[16.5,21.5,2.7], axis:'+Y', front:'+Z', pivot:[8,8,8], renderer:{extra_scale:1,owner_scale:'lowGrowthModelRelativeTo(owner, SCALE_AT_GROWTH_70)',item_fixed_scale:1.35,item_fixed_rotation:[0,180,0]}, original_paths:['src/main/resources/assets/entropy_ice_dragon/models/item/entropy_ice_scale.json','src/main/resources/assets/entropy_ice_dragon/textures/item/entropy_ice_scale.png']},
};
const cube = (name,from,to,material='ice',rotation=[0,0,0],origin) => ({name,from:from.map(round),to:to.map(round),origin:origin || from.map((v,i)=>round((v+to[i])/2)),rotation,material});
const tier = (name,y0,y1,width,depth=width,material='ice',angle=0,dx=0,dz=0) => cube(name,[8+dx-width/2,y0,8+dz-depth/2],[8+dx+width/2,y1,8+dz+depth/2],material,[0,angle,0],[8+dx,(y0+y1)/2,8+dz]);
const rotatedWidth = width => width/Math.SQRT2;
const designs = {
  'a-blue-ice': {
    entropy_icicle:[tier('heel',-4,-1,rotatedWidth(2.6),undefined,'ice',45),tier('crystal_body',-1,8,rotatedWidth(4.4),undefined,'ice',45),tier('upper_facet',8,14,rotatedWidth(3.1),undefined,'ice',45),tier('point',14,18,rotatedWidth(1.7),undefined,'ice',45),tier('tip',18,20,rotatedWidth(.6),undefined,'ice',45)],
    entropy_chaos_icicle:[tier('heel',-6,-2,rotatedWidth(2.4),undefined,'ice',45),tier('high_entropy_body',-2,7,rotatedWidth(3.608),undefined,'ice',45),tier('fractured_facet',7,14,rotatedWidth(2.7),undefined,'ice',45,.12),tier('point',14,19,rotatedWidth(1.55),undefined,'ice',45,.25),tier('tip',19,22,rotatedWidth(.6),undefined,'ice',45,.32),cube('short_split_face',[8.8,-.5,7.3],[9.55,3.5,8.4],'fracture')],
    entropy_order_fragment:[tier('broken_heel',2.5,4.5,3.2,undefined,'ice',45),tier('fragment_body',4.5,9.5,5.5,undefined,'ice',45),tier('broken_point',9.5,12,3.4,undefined,'ice',45,.15),tier('tip',12,13.5,1.3,undefined,'ice',45,.2),cube('small_break_face',[9,5.2,6.8],[10.4,7.2,8.1],'frost')],
    entropy_ice_scale:[cube('scale_tip',[6,-2.75,7.2],[10,1,8.8]),cube('lower_plate',[3.5,1,7.2],[12.5,6,8.8]),cube('wide_plate',[-.25,6,7.2],[16.25,12.5,8.8]),cube('upper_plate',[1.5,12.5,7.2],[14.5,16.5,8.8]),cube('shoulder',[4,16.5,7.2],[12,18.75,8.8]),cube('single_ice_midrib',[7.25,-.5,6.65],[8.75,17.3,9.35],'ridge')],
  },
  'b-frost-scale': {
    entropy_icicle:[tier('heel',-4,-.5,2.5),tier('thick_ice_body',-.5,8,4.4),tier('frost_shoulder',8,12,3.4,undefined,'frost'),tier('point',12,17,2.1),tier('tip',17,20,.7),cube('near_frost_face',[6.5,.2,5.9],[9.5,5.8,6.4],'frost'),cube('far_frost_face',[6.5,.2,9.6],[9.5,5.8,10.1],'frost')],
    entropy_chaos_icicle:[tier('heel',-6,-2.5,2.3),tier('thick_chaos_body',-2.5,7,3.608),tier('split_shoulder',7,13,2.8,undefined,'ice',0,.18),tier('point',13,19,1.65,undefined,'ice',0,.4),tier('tip',19,22,.6,undefined,'ice',0,.5),cube('frost_remainder',[6.4,-.8,6.4],[7.2,4.8,7.2],'frost'),cube('short_purple_break',[8.55,7.4,7.3],[9.45,10.6,8.4],'fracture')],
    entropy_order_fragment:[tier('heel',2.5,4.5,3.4,undefined,'ice',45,-.2),tier('chunky_fragment',4.5,9.2,5.5,undefined,'ice',45),tier('frost_cap',9.2,11.6,3.8,undefined,'frost',0,.25),tier('short_point',11.6,13.5,1.9,undefined,'ice',0,.4),cube('front_frost',[6.2,6,4.4],[8.8,8.8,5.15],'frost')],
    entropy_ice_scale:[cube('scale_tip',[5.5,-2.75,7.15],[10.5,.75,8.85]),cube('lower_plate',[2.75,.75,7.15],[13.25,6.25,8.85]),cube('wide_plate',[-.25,6.25,7.15],[16.25,12.75,8.85]),cube('upper_plate',[.75,12.75,7.15],[15.25,16.5,8.85]),cube('shoulder',[3,16.5,7.15],[13,18.75,8.85],'frost'),cube('single_ice_midrib',[7.05,-.4,6.65],[8.95,17.25,9.35],'ridge'),cube('small_frost_plate',[2.5,12.9,8.85],[5.6,15.3,9.15],'frost')],
  },
  'c-rift-ice': {
    entropy_icicle:[tier('heel',-4,0,2.1),tier('ordered_long_facet',0,9,1.8,4.4),tier('ordered_cross_facet',0,9,4.4,1.8),tier('upper_facet',9,14,2.8),tier('point',14,18,1.6),tier('tip',18,20,.6)],
    entropy_chaos_icicle:[tier('heel',-6,-2,2),tier('split_long_facet',-2,6.8,1.55,3.608),tier('split_cross_facet',-2,6.8,3.608,1.55),tier('displaced_upper_ice',7,13.8,2.6,undefined,'ice',0,.25,-.15),tier('displaced_point',14,19,1.55,undefined,'ice',0,.5,-.28),tier('tip',19,22,.55,undefined,'ice',0,.65,-.3),cube('single_exposed_rift',[8.5,7.1,7.25],[9.45,10.2,7.65],'fracture')],
    entropy_order_fragment:[tier('heel',2.5,4.7,2.8),tier('broken_long_facet',4.7,9.2,3,7.778175),tier('broken_cross_facet',4.7,9.2,7.778175,3),tier('upper_shard',9.2,12,3.6,undefined,'ice',0,.45),tier('tip',12,13.5,1.3,undefined,'ice',0,.6),cube('small_white_break',[5.1,6.5,6.4],[6.1,8,8.1],'frost')],
    entropy_ice_scale:[cube('scale_tip',[6.4,-2.75,7.2],[9.6,.5,8.8]),cube('lower_plate',[4.2,.5,7.2],[11.8,4.5,8.8]),cube('lower_shoulder',[1.5,4.5,7.2],[14.5,9.5,8.8]),cube('wide_plate',[-.25,9.5,7.2],[16.25,13.5,8.8]),cube('upper_plate',[1.3,13.5,7.2],[14.7,17,8.8]),cube('shoulder',[4,17,7.2],[12,18.75,8.8]),cube('single_ice_midrib',[7.3,-.2,6.65],[8.7,17.3,9.35],'ridge')],
  },
};

function missile(variant) {
  const snow = [cube('snowflake_horizontal',[-1.8,-.24,1.2],[1.8,.24,1.68],'snow'),cube('snowflake_vertical',[-.24,-1.8,1.2],[.24,1.8,1.68],'snow'),cube('snowflake_depth',[-.24,-.24,-.3],[.24,.24,3.3],'snow')];
  if (variant==='a-blue-ice') return [
    cube('ice_core',[-Math.SQRT2*2,-Math.SQRT2*2,-1],[Math.SQRT2*2,Math.SQRT2*2,6],'clear',[0,0,45],[0,0,0]),
    cube('tail',[-1.4,-1.4,-7.5],[1.4,1.4,-1],'clear',[0,0,45],[0,0,0]),
    cube('front_facet',[-1.65,-1.65,6],[1.65,1.65,9],'clear',[0,0,45],[0,0,0]),
    cube('nose',[-.55,-.55,9],[.55,.55,11],'clear',[0,0,45],[0,0,0]),
    ...snow,cube('left_gathering_shard',[-3.7,-2.1,-4.6],[-2.9,-.9,-2.2],'frost'),cube('right_gathering_shard',[2.9,.9,-4.6],[3.7,2.1,-2.2],'frost')];
  if (variant==='b-frost-scale') return [
    cube('broad_clear_core',[-4,-4,-1],[4,4,5.5],'clear'),
    cube('short_tail',[-1.6,-1.6,-7.5],[1.6,1.6,-1],'clear'),
    cube('front_facet',[-2.3,-2.3,5.5],[2.3,2.3,8.5],'clear'),
    cube('nose',[-.75,-.75,8.5],[.75,.75,11],'clear'),
    ...snow,cube('near_frost_shard',[-3.5,-3.5,-4.6],[-2.3,-2.3,-2.6],'frost'),cube('far_frost_shard',[2.3,2.3,-4.6],[3.5,3.5,-2.6],'frost')];
  return [
    cube('ordered_long_facet',[-1.7,-4,-1],[1.7,4,6],'clear'),
    cube('ordered_cross_facet',[-4,-1.7,-1],[4,1.7,6],'clear'),
    cube('tail',[-1.2,-1.2,-7.5],[1.2,1.2,-1],'clear'),
    cube('front_facet',[-1.6,-1.6,6],[1.6,1.6,9],'clear'),
    cube('nose',[-.55,-.55,9],[.55,.55,11],'clear'),
    ...snow,cube('left_gathering_shard',[-3.5,-2,-4.7],[-2.7,-.8,-2.5],'frost'),cube('right_gathering_shard',[2.7,.8,-4.7],[3.5,2,-2.5],'frost')];
}

const crcTable = Array.from({length:256},(_,n)=>{let c=n;for(let k=0;k<8;k++)c=(c&1)?0xedb88320^(c>>>1):c>>>1;return c>>>0;});
const crc32 = buf => {let c=0xffffffff;for(const b of buf)c=crcTable[(c^b)&255]^(c>>>8);return(c^0xffffffff)>>>0;};
function chunk(type,data) {const name=Buffer.from(type);const head=Buffer.alloc(4);head.writeUInt32BE(data.length);const tail=Buffer.alloc(4);tail.writeUInt32BE(crc32(Buffer.concat([name,data])));return Buffer.concat([head,name,data,tail]);}
function png(width,height,pixels) {const h=Buffer.alloc(13);h.writeUInt32BE(width);h.writeUInt32BE(height,4);h[8]=8;h[9]=6;const raw=Buffer.alloc((width*4+1)*height);for(let y=0;y<height;y++){raw[y*(width*4+1)]=0;Buffer.from(pixels.slice(y*width*4,(y+1)*width*4)).copy(raw,y*(width*4+1)+1);}return Buffer.concat([Buffer.from([137,80,78,71,13,10,26,10]),chunk('IHDR',h),chunk('IDAT',zlib.deflateSync(raw,{level:9})),chunk('IEND',Buffer.alloc(0))]);}
const rgb = hex => [parseInt(hex.slice(1,3),16),parseInt(hex.slice(3,5),16),parseInt(hex.slice(5,7),16)];
function texture(variant,asset) {
  const palette = {...variant.palette};
  const chaos=asset==='entropy_chaos_icicle';
  if(chaos){palette.base=variant.id==='b-frost-scale'?'#96a5bc':'#7e96b5';palette.side=variant.id==='b-frost-scale'?'#828fa9':'#6e819f';palette.light=variant.id==='b-frost-scale'?'#bfcedb':'#aabdd0';palette.dark='#62718e';}
  const p=new Uint8Array(32*32*4);
  const alpha=asset==='entropy_order_missile'?104:232;
  const paint=(x,y,color,a=alpha)=>{const at=(y*32+x)*4;p.set([...rgb(color),a],at);};
  // One front/back area, one side area, one narrow frost/ridge strip.
  // All marks below are explicit pixel coordinates: no RNG, noise, gradients or antialiasing.
  for(let y=0;y<32;y++)for(let x=0;x<32;x++)paint(x,y,x<16?palette.base:x<24?palette.side:palette.light,x>=24?226:alpha);
  const marks=[[[3,3],[4,3],[4,4]],[[10,6],[11,6]],[[5,10],[5,11],[6,11]],[[12,13],[12,14]],[[2,17],[3,17]],[[8,20],[9,20],[9,21]],[[13,25],[14,25]],[[5,28],[5,29]],[[18,5],[19,5]],[[20,12],[20,13]],[[17,21],[18,21]],[[21,28],[22,28]]];
  marks.forEach((mark,i)=>mark.forEach(([x,y])=>paint(x,y,i%3===1?palette.dark:palette.light,asset==='entropy_order_missile'?148:232)));
  // A few short branch marks, deliberately placed away from most face centers.
  [[7,5],[8,5],[8,6],[11,18],[11,19],[12,19]].forEach(([x,y])=>paint(x,y,palette.dark,asset==='entropy_order_missile'?135:232));
  if(chaos){[[6,8],[7,8],[7,9],[10,22],[11,22],[11,23],[17,16],[18,16]].forEach(([x,y])=>paint(x,y,palette.purple,232));for(let y=0;y<8;y++)for(let x=28;x<32;x++)paint(x,y,palette.purple,232);}
  // Frost/ridge uses the same cold palette; no bright border around the object.
  [[25,5],[26,5],[27,14],[27,15],[25,23],[26,23]].forEach(([x,y])=>paint(x,y,palette.base,226));
  return {bytes:png(32,32,p),palette,alpha,marks};
}
function snowTexture(){const p=new Uint8Array(16*16*4);for(let y=0;y<16;y++)for(let x=0;x<16;x++)p.set([215,232,238,255],(y*16+x)*4);return png(16,16,p);}

function uvMap(c,asset) {
  if(c.material==='snow')return Object.fromEntries(faces.map(f=>[f,{uv:[0,0,1,1],texture:1}]));
  const material=c.material;
  if(material==='frost'||material==='ridge'||material==='fracture'){
    const area=material==='fracture'?[28,0,32,8]:[24,8,28,24];
    return Object.fromEntries(faces.map(f=>[f,{uv:area,texture:0}]));
  }
  if(asset==='entropy_ice_scale'){
    const u0=round((c.from[0]+.25)*16/16.5),u1=round((c.to[0]+.25)*16/16.5);
    const v0=round((18.75-c.to[1])*24/21.5),v1=round((18.75-c.from[1])*24/21.5);
    return {north:{uv:[u1,v0,u0,v1],texture:0},south:{uv:[u0,v0,u1,v1],texture:0},east:{uv:[16,v0,18,v1],texture:0},west:{uv:[18,v0,20,v1],texture:0},up:{uv:[16,24,24,26],texture:0},down:{uv:[16,26,24,28],texture:0}};
  }
  const spec=assets[asset],main=spec.axis==='+Z'?2:1;
  const min=main===2?-7.5:asset==='entropy_chaos_icicle'?-6:asset==='entropy_order_fragment'?2.5:-4;
  const max=min+spec.size[main];
  const v0=round(max-c.to[main]),v1=round(max-c.from[main]);
  const [dx,dy,dz]=c.from.map((v,i)=>round(c.to[i]-v));
  const frontWidth=dx,sideWidth=main===1?dz:dy;
  const front=[round(8-frontWidth/2),v0,round(8+frontWidth/2),v1];
  const side=[round(20-sideWidth/2),v0,round(20+sideWidth/2),v1];
  const cap=[round(8-dx/2),24,round(8+dx/2),round(24+(main===1?dz:dy))];
  const map=Object.fromEntries(faces.map(f=>[f,{uv:front,texture:0}]));
  for(const f of ['east','west'])map[f]={uv:side,texture:0};
  if(main===1){map.up={uv:cap,texture:0};map.down={uv:cap,texture:0};}
  else{map.up={uv:front,texture:0};map.down={uv:front,texture:0};map.north={uv:cap,texture:0};map.south={uv:cap,texture:0};}
  return map;
}
function rotatedPoint(p,c){let a=p.map((v,i)=>v-c.origin[i]);for(let axis=0;axis<3;axis++){const t=c.rotation[axis]*Math.PI/180,co=Math.cos(t),si=Math.sin(t);if(axis===0)a=[a[0],a[1]*co-a[2]*si,a[1]*si+a[2]*co];if(axis===1)a=[a[0]*co+a[2]*si,a[1],-a[0]*si+a[2]*co];if(axis===2)a=[a[0]*co-a[1]*si,a[0]*si+a[1]*co,a[2]];}return a.map((v,i)=>v+c.origin[i]);}
function bounds(cubes){const points=cubes.flatMap(c=>Array.from({length:8},(_,i)=>rotatedPoint([c[i&1?'to':'from'][0],c[i&2?'to':'from'][1],c[i&4?'to':'from'][2]],c)));const from=[0,1,2].map(i=>round(Math.min(...points.map(p=>p[i]))));const to=[0,1,2].map(i=>round(Math.max(...points.map(p=>p[i]))));return{from,to,size:from.map((v,i)=>round(to[i]-v))};}

const manifest = {schema_version:1,created:'2026-10-08',title:'熵冰龙原版风格模型候选',source:'Native cuboids and authored discrete pixels; no generated concept bitmap, noise or runtime exports.',preview_status:'Candidate files only; Blockbench GUI, Minecraft runtime and gameplay acceptance have not been run.',variants:variants.map(({palette,...v})=>v),models:[]};
for(const variant of variants){
  designs[variant.id].entropy_order_missile=missile(variant.id);
  for(const asset of Object.keys(assets)){
    const info=assets[asset],folder=path.join(output,variant.id,asset),relative=`${variant.id}/${asset}`;
    await fs.mkdir(path.join(folder,'textures'),{recursive:true});
    const tex=texture(variant,asset),iceUid=uid(relative+'/ice');
    const textures=[{name:'ice.png',path:'textures/ice.png',relative_path:'textures/ice.png',source:'data:image/png;base64,'+tex.bytes.toString('base64'),width:32,height:32,uv_width:32,uv_height:32,id:'0',uuid:iceUid,mode:'bitmap',render_mode:'default',visible:true,saved:true,particle:true}];
    await fs.writeFile(path.join(folder,'textures','ice.png'),tex.bytes);
    if(asset==='entropy_order_missile'){const snow=snowTexture();await fs.writeFile(path.join(folder,'textures','snow.png'),snow);textures.push({name:'snow.png',path:'textures/snow.png',relative_path:'textures/snow.png',source:'data:image/png;base64,'+snow.toString('base64'),width:16,height:16,uv_width:16,uv_height:16,id:'1',uuid:uid(relative+'/snow'),mode:'bitmap',render_mode:'default',visible:true,saved:true,particle:false});}
    const cubes=designs[variant.id][asset].map(c=>({...c,faces:uvMap(c,asset),uuid:uid(relative+'/'+c.name)}));
    const target_size={blockbench_units:info.size,minecraft_blocks:info.size.map(v=>round(v/16)),fit_policy:'Keep the complete rotated geometry inside the present model budget. Renderer scales are metadata, never baked into cubes.'};
    const plan={name:`${variant.id}_${asset}`,model_identifier:`entropy_candidates:${variant.id}/${asset}`,model_format:'free',format_version:'5.0',target_size,texture_width:32,texture_height:32,axis:info.axis,pivot:info.pivot,renderer:info.renderer,original_paths:info.original_paths,palette:tex.palette,textures:textures.map(({source,...t})=>t),cubes,groups:[{name:info.label,origin:info.pivot,children:cubes.filter(c=>c.material!=='snow').map(c=>c.name)},...(asset==='entropy_order_missile'?[{name:'内嵌雪花',origin:[0,0,1.44],children:cubes.filter(c=>c.material==='snow').map(c=>c.name)}]:[])]};
    const groups=plan.groups.map((g,i)=>({name:g.name,origin:g.origin,color:i,uuid:uid(relative+'/group/'+g.name)}));
    const elements=cubes.map(({material,...c})=>({...c,type:'cube',box_uv:false,autouv:0,color:material==='snow'?3:material==='fracture'?5:0,allow_mirror_modeling:true,rescale:false,locked:false,faces:Object.fromEntries(Object.entries(c.faces).map(([f,face])=>[f,{...face,texture:textures[face.texture].uuid}]))}));
    const model={meta:{format_version:'5.0',model_format:'free',box_uv:false},name:plan.name,model_identifier:plan.model_identifier,visible_box:[1,1,0],resolution:{width:32,height:32},elements,groups,outliner:groups.map((g,i)=>({uuid:g.uuid,isOpen:true,children:plan.groups[i].children.map(n=>uid(relative+'/'+n))})),textures};
    const actual=bounds(cubes);
    await fs.writeFile(path.join(folder,'plan.json'),JSON.stringify(plan,null,2)+'\n');
    await fs.writeFile(path.join(folder,'model.bbmodel'),JSON.stringify(model,null,2)+'\n');
    await fs.writeFile(path.join(folder,'notes.md'),`# ${variant.label} · ${info.label}\n\n${variant.description}\n\n- 目标尺寸：${info.size.join(' × ')} Blockbench units（16 units = 1 block）；旋转后实际范围 ${actual.from.join(', ')} → ${actual.to.join(', ')}，尺寸 ${actual.size.join(' × ')}。\n- 坐标：主轴 ${info.axis}；基准 pivot [${info.pivot.join(', ')}]${info.front?'；鳞片正面 '+info.front:''}。所有方块有正厚度，背面与侧面完整。\n- 构成：${cubes.length} 个可编辑 cuboid。低熵主体对称；错位只用于熵乱冰锥，碎片的小不规则来自断面。普通六面尖晶与熵乱八面尖晶以 Minecraft 阶梯棱面近似，未用高面数网格。\n- 纹理：独立 32 × 32 PNG，最多 ${Object.keys(tex.palette).length} 个克制颜色；固定坐标的 1–2 像素冰裂与离散高光，最近邻像素。${asset==='entropy_order_missile'?'冰核 alpha=104/255，内嵌的小三轴雪花使用独立16 × 16浅白纹理，周围只有两块蓝白碎片。':asset==='entropy_ice_scale'?'同一薄片轮廓加一根低浮雕冰脊；没有珠宝包边、多层扇片或荧光符文。':'冰面 alpha=232/255，侧面颜色略深；不使用噪点或贴图渐变。'}\n- 本体尺寸没有烘入额外 renderer scale；现有缩放 ${JSON.stringify(info.renderer)}。\n- 候选不接入 src；后续选择后需分别对接 ${info.original_paths.join('、')}。${asset==='entropy_icicle'||asset==='entropy_chaos_icicle'?'投射物实体轴为 +Z；item 是 +Y。实体共用 normal 层且 chaos renderer 另乘 0.82 与 28/24；转换时不能再次叠加候选 chaos 尺寸。':''}\n- UV 是近 1 像素/Blockbench unit 的面窗口，32²只作少量冰面的工作 atlas，不把长薄面塞进整张图。实体 Java 导出时应重新安排统一 atlas，不能直接套当前 Java 模型旧 UV。\n- 工作文件是 generic/free 格式 .bbmodel；打开后可编辑所有方块与 UV，PNG 同时存在文件路径与嵌入 source。未执行 Blockbench GUI 检查、导出、Gradle、测试或 Minecraft 运行。\n- 像素源与几何源：../../generate-candidates.mjs。\n`);
    manifest.models.push({variant:variant.id,asset,label:info.label,model_path:relative+'/model.bbmodel',plan_path:relative+'/plan.json',texture_paths:textures.map(t=>relative+'/'+t.path),cube_count:cubes.length,bounds:actual,target_size,axis:info.axis,pivot:info.pivot,renderer:info.renderer,original_paths:info.original_paths,palette:tex.palette});
  }
}
await fs.writeFile(path.join(output,'manifest.json'),JSON.stringify(manifest,null,2)+'\n');
await fs.writeFile(path.join(output,'README.md'),'# 熵冰龙 · 原版风格模型候选\n\n三套候选各含五个实际、可编辑的三维模型：熵冰锥、熵乱冰锥、熵序冰弹、熵序碎片、熵冰鳞。A 蓝冰侧重完整棱晶；B 霜鳞侧重钝肩、霜面与薄甲；C 裂隙侧重有序的交叉棱面与高熵的少量错位。\n\n候选沿用当前本体尺寸和坐标轴；没有把物品 fixed / renderer 的缩放再烘入几何。15 个 .bbmodel 各配 cube plan、独立像素 PNG、说明。纹理都是脚本中明确像素坐标生成，无噪点与概念图。\n\n在 Blockbench 打开任一 model.bbmodel 即可旋转、检查背面和编辑；纹理同时内嵌与保存在 textures 子目录。manifest.json 提供范围、尺寸、颜色、现有资源映射和 renderer 缩放。generate-candidates.mjs 是可复现的源文件，仅使用 Node 内置模块。\n\n本次版本推送与文档归档记录见 [delivery.md](delivery.md)。\n\n本目录是待挑选的美术工作文件。未替换运行资源，未执行 Blockbench GUI、Gradle、测试或 Minecraft 验证；选定后应在 IntelliJ IDEA 启动游戏，检查物品栏、手持、轨道旋转、飞行方向、半透明排序和不同龙龄的缩放。\n');
await fs.appendFile(path.join(output,'README.md'), "\n## 浏览与挑选\n\n打开 [三维旋转预览](preview.html) 或 [静态候选总览](preview.svg)，版本推送与归档见 [交付记录](delivery.md)。\n\n| 资源 | A 蓝冰 | B 霜鳞 | C 裂隙 |\n|---|---|---|---|\n| 熵冰锥 | [打开模型](a-blue-ice/entropy_icicle/model.bbmodel) | [打开模型](b-frost-scale/entropy_icicle/model.bbmodel) | [打开模型](c-rift-ice/entropy_icicle/model.bbmodel) |\n| 熵乱冰锥 | [打开模型](a-blue-ice/entropy_chaos_icicle/model.bbmodel) | [打开模型](b-frost-scale/entropy_chaos_icicle/model.bbmodel) | [打开模型](c-rift-ice/entropy_chaos_icicle/model.bbmodel) |\n| 熵序冰弹 | [打开模型](a-blue-ice/entropy_order_missile/model.bbmodel) | [打开模型](b-frost-scale/entropy_order_missile/model.bbmodel) | [打开模型](c-rift-ice/entropy_order_missile/model.bbmodel) |\n| 熵序碎片 | [打开模型](a-blue-ice/entropy_order_fragment/model.bbmodel) | [打开模型](b-frost-scale/entropy_order_fragment/model.bbmodel) | [打开模型](c-rift-ice/entropy_order_fragment/model.bbmodel) |\n| 熵冰鳞 | [打开模型](a-blue-ice/entropy_ice_scale/model.bbmodel) | [打开模型](b-frost-scale/entropy_ice_scale/model.bbmodel) | [打开模型](c-rift-ice/entropy_ice_scale/model.bbmodel) |\n");
console.log(`Wrote ${manifest.models.length} editable candidate models to ${output}`);
