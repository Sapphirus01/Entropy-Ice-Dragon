// Author only these two independent rigid parts. Existing artwork is read, never repainted.
import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import { fileURLToPath } from 'node:url';

const here = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(here, '../../..');
const assets = path.join(root, 'src/main/resources/assets/entropy_ice_dragon');
const uuid = text => {
  const h = crypto.createHash('sha256').update(text).digest('hex');
  return `${h.slice(0,8)}-${h.slice(8,12)}-${h.slice(12,16)}-${h.slice(16,20)}-${h.slice(20,32)}`;
};
const tiles = {body:[2,2],plate:[38,2],edge:[74,2],dark:[110,2],lower:[146,2],
  core:[182,2],gold:[218,2],pale:[2,70],tip:[38,70]};
const cubes = [];
function box(name, from, to, material) {
  cubes.push({name, from:from.map((v,i)=>v+8), to:to.map((v,i)=>v+8), material});
}
function vane() {
  for (let i=0; i<11; i++) {
    const width = [2.1,2.4,2.5,2.4,2.1,1.8,1.5,1.15,.85,.55,.26][i];
    const y = -5.5+i;
    box(`blue_blade_${i}`,[-width,y,-1.35],[width,y+1,.25], i<4?'body':'plate');
    const inset=Math.max(.14,width*.64);
    const ridge=Math.min(.28,width*.32);
    if(i>=2 && i<=4) {
      box(`left_lip_${i}`,[-inset,y,.25],[-inset*.86,y+1,.75],'plate');
      box(`right_facet_${i}`,[-ridge,y,.25],[inset,y+1,.75],'plate');
      box(`recessed_violet_${i}`,[-inset*.86,y,.25],[-ridge,y+1,.68],'core');
    } else {
      box(`raised_facet_${i}`,[-inset,y,.25],[inset,y+1,.75], 'plate');
    }
    box(`cyan_keel_${i}`,[-ridge,y,.75],[ridge,y+1,1.35], 'edge');
  }
  // Small root marks sit flush in the broad plane, not a separate floating gemstone.
  box('gold_root_left',[-1.7,-5.5,.25],[-.8,-4.65,.38],'gold');
  box('gold_root_right',[.8,-5.5,.25],[1.7,-4.65,.38],'gold');
}
function corner() {
  box('apex_body',[-1.35,-1,-1.2],[1.35,0,.3],'body');
  box('apex_face',[-1.2,-1,.3],[1.2,0,.9],'plate');
  box('apex_cyan',[-.2,-1,.9],[.2,0,1.2],'edge');
  for(let step=1; step<6; step++) {
    for(const side of [-1,1]) {
      const cx=side*(.45+step*.9), y=-step-1;
      box(`arm_${side}_${step}`,[cx-.9,y,-1.2],[cx+.9,y+1,.3],'body');
      box(`face_${side}_${step}`,[cx-.75,y,.3],[cx+.75,y+1,.9],step===4?'gold':'plate');
      const edgeX=cx+side*.55;
      box(`ice_ridge_${side}_${step}`,[edgeX-.2,y,.9],[edgeX+.2,y+1,1.2],'edge');
    }
  }
  box('purple_apex',[-.38,-.82,.91],[-.21,-.12,1.08],'core');
}
function publish(name, source, make, size, note) {
  cubes.length=0;
  make();
  const texturePath=path.join(assets,`textures/item/${source}.png`);
  const png=fs.readFileSync(texturePath);
  const textureUuid=uuid(name+'/texture');
  const elements=cubes.map((cube,index)=>{
    const [u,v]=tiles[cube.material];
    const uv=[u+4,v+8,u+20,v+40];
    const faces=Object.fromEntries(['north','east','south','west','up','down'].map(face=>[
      face,{uv,texture:textureUuid}]));
    return {...cube,type:'cube',uuid:uuid(name+'/'+index),origin:[8,8,8],rotation:[0,0,0],
      box_uv:false,rescale:false,faces};
  });
  const model={meta:{format_version:'5.0',model_format:'free',box_uv:false},name,
    model_identifier:`entropy_ice_dragon:${name}`,resolution:{width:256,height:256},
    elements,outliner:elements.map(e=>e.uuid),textures:[{uuid:textureUuid,name:`${source}.png`,
      id:'0',width:256,height:256,uv_width:256,uv_height:256,mode:'bitmap',
      source:'data:image/png;base64,'+png.toString('base64')}],animations:[]};
  const runtime={ambientocclusion:false,render_type:'minecraft:cutout',
    textures:{material:`entropy_ice_dragon:item/${source}`,particle:`entropy_ice_dragon:item/${source}_particle`},
    elements:elements.map(e=>({from:e.from,to:e.to,shade:true,faces:Object.fromEntries(
      Object.entries(e.faces).map(([face,f])=>[face,{uv:f.uv.map(n=>n/16),texture:'#material'}]))}))};
  const directory=path.join(here,name);
  fs.mkdirSync(directory,{recursive:true});
  fs.writeFileSync(path.join(directory,'model.bbmodel'),JSON.stringify(model,null,2)+'\n');
  fs.writeFileSync(path.join(directory,'plan.json'),JSON.stringify({
    name,target_size:{blockbench_units:size},pivot:[8,8,8],axis:'+Y',
    source_texture:`src/main/resources/assets/entropy_ice_dragon/textures/item/${source}.png`,
    source_sha256:crypto.createHash('sha256').update(png).digest('hex'),notes:note,cubes
  },null,2)+'\n');
  fs.writeFileSync(path.join(assets,`models/entity/${name}.json`),JSON.stringify(runtime,null,2)+'\n');
  return {name,cubes:structuredClone(cubes),texture:`item/${source}`,size};
}
const result=[
  publish('entropy_chaos_vane','entropy_order_fragment',vane,[5,11,2.7],
    'Six independently placed vanes; tip +Y, front +Z. Palette sampled from the current formal shard atlas.'),
  publish('entropy_exile_corner','entropy_ice_scale',corner,[11.7,6,2.4],
    'One open V corner; apex at pivot, arms go toward -Y. Four rotated copies make an open diamond; three planes along the mouth axis.')
];
fs.writeFileSync(path.join(here,'parts.json'),JSON.stringify(result,null,2)+'\n');
console.log(JSON.stringify(result.map(({name,cubes,size})=>({name,cuboids:cubes.length,size}))));
