import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import { pathToFileURL, fileURLToPath } from 'node:url';

const ROOT = fileURLToPath(new URL('.', import.meta.url));
const runtime = path.resolve(ROOT, '../release-0.20.16/source/runtime/preview-core.mjs');
const { encodePNG } = await import(pathToFileURL(runtime).href);
const REF = path.resolve(ROOT, '../balanced-design-2026-10-23/process/initial-concept.png');
const MODELS = path.join(ROOT, 'models');

const target = {
  entropy_icicle: [4.4, 24, 4.4], entropy_chaos_icicle: [3.608, 28, 3.608],
  entropy_order_missile: [8, 8, 18.5], entropy_order_fragment: [7.778175, 11, 7.778175],
  entropy_ice_scale: [16.5, 21.5, 2.7], entropy_ice_scale_opal: [16.5, 21.5, 2.7],
  entropy_ice_scale_astral: [16.5, 21.5, 2.7], entropy_ice_scale_aurora: [16.5, 21.5, 2.7]
};
const axis = { entropy_icicle: '+Y', entropy_chaos_icicle: '+Y', entropy_order_missile: '+Z', entropy_order_fragment: '+Y', entropy_ice_scale: '-Y', entropy_ice_scale_opal: '-Y', entropy_ice_scale_astral: '-Y', entropy_ice_scale_aurora: '-Y' };
const pivot = { entropy_icicle: [8,8,8], entropy_chaos_icicle: [8,8,8], entropy_order_missile: [0,0,0], entropy_order_fragment: [8,8,8], entropy_ice_scale: [8,8,8], entropy_ice_scale_opal: [8,8,8], entropy_ice_scale_astral: [8,8,8], entropy_ice_scale_aurora: [8,8,8] };
const labels = { entropy_icicle:'Entropy Frost Icicle', entropy_chaos_icicle:'Entropy Chaos Icicle', entropy_order_missile:'Entropy Order Missile', entropy_order_fragment:'Entropy Ice Fragment', entropy_ice_scale:'Entropy Ice Scale · Cobalt', entropy_ice_scale_opal:'Entropy Ice Scale · Opal', entropy_ice_scale_astral:'Entropy Ice Scale · Astral', entropy_ice_scale_aurora:'Entropy Ice Scale · Aurora' };
const scales = { entropy_ice_scale: 1, entropy_ice_scale_opal: 3, entropy_ice_scale_astral: 4, entropy_ice_scale_aurora: 5 };

function uid(s) { const h = crypto.createHash('sha1').update(s).digest('hex').slice(0, 32); return `${h.slice(0,8)}-${h.slice(8,12)}-${h.slice(12,16)}-${h.slice(16,20)}-${h.slice(20)}`; }
function mkdir(p) { fs.mkdirSync(p, { recursive: true }); }
function clamp(v) { return Math.max(0, Math.min(255, Math.round(v))); }
function rgb(hex) { const n = parseInt(hex.slice(1), 16); return [(n>>16)&255,(n>>8)&255,n&255]; }
function mix(a,b,t) { return a.map((v,i)=>clamp(v+(b[i]-v)*t)); }

function makePixels(name, palette, mode='body') {
  const w=32,h=32, data=new Uint8Array(w*h*4), p=palette.map(rgb);
  for(let y=0;y<h;y++) for(let x=0;x<w;x++) {
    const bx=Math.floor(x/4), by=Math.floor(y/4), asset=name.toLowerCase(); let c;
    if(mode==='body') {
      if(asset.includes('opal')) c = by<3 ? p[1] : (by>5 ? p[4] : p[0]);
      else if(asset.includes('astral')) c = by<3 ? p[0] : (by>5 ? p[4] : p[1]);
      else if(asset.includes('aurora')) c = (bx===2||bx===3||bx===4||bx===5) ? p[2] : (by>5 ? p[1] : p[0]);
      else c = by<2 ? p[0] : (by>5 ? p[1] : p[1]);
      if(((bx+by)%5===0) || (bx===1 && by===3)) c=p[2];
      if((bx===6 && by===1) || (bx===0 && by===6)) c=p[3];
    } else if(mode==='edge') {
      c = mix(p[2],p[3],(x+y)/62); if(y%7===0) c=mix(c,p[1],.38);
    } else if(mode==='seam') {
      c = mix(p[4]||p[2], p[5]||p[4]||p[2], (x%8)/7); if((x+y)%5===0)c=mix(c,p[3],.25);
    } else if(mode==='gold') {
      c = mix(p[3],p[5]||p[3], (y%8)/7); if((x+y)%9<2)c=mix(c,p[1],.32);
    } else c=p[0];
    const k=(y*w+x)*4; data[k]=c[0];data[k+1]=c[1];data[k+2]=c[2];data[k+3]=255;
  }
  return Buffer.from(encodePNG(w,h,data));
}

function material(name, file, buf, particle=false) {
  const id=uid(`${name}:${file}`);
  return { name:file, path:`materials/${file}`, relative_path:`materials/${file}`, source:`data:image/png;base64,${buf.toString('base64')}`, uuid:id, id:String(material.next++), width:32, height:32, uv_width:32, uv_height:32, mode:'bitmap', saved:true, visible:true, particle, render_mode:'default' };
}
material.next=0;

function cube(name, from, to, tex, opts={}) {
  const id=uid(`${opts.asset||''}:${name}`), f=opts.faceTex||{};
  const uv=opts.uv||[0,0,32,32];
  const faces={}; for(const side of ['north','east','south','west','up','down']) faces[side]={uv:[...uv],texture:f[side]||tex};
  return { name, type:'cube', uuid:id, from, to, origin:opts.origin||from.map((v,i)=>(v+to[i])/2), rotation:opts.rotation||[0,0,0], faces, box_uv:false, rescale:false, autouv:0 };
}

function prismY(name, rings, tex, opts={}) {
  const id=uid(`${opts.asset||''}:${name}`), c=opts.center||[8,8];
  const vertices={}, ringKeys=[]; rings.forEach((r,ri)=>{ const keys=[]; for(let i=0;i<8;i++){ const a=Math.PI*2*i/8+Math.PI/8; const k=`v${ri}_${i}`; vertices[k]=[c[0]+r.rx*Math.cos(a),r.y,c[1]+r.rz*Math.sin(a)]; keys.push(k); } ringKeys.push(keys); });
  const faces={}, ymin=rings[0].y, yrange=rings.at(-1).y-ymin||1, vy=y=>(y-ymin)/yrange*32; for(let ri=0;ri<rings.length-1;ri++) for(let i=0;i<8;i++){ const j=(i+1)%8, a=ringKeys[ri][i], b=ringKeys[ri][j], c0=ringKeys[ri+1][j], d=ringKeys[ri+1][i], k=`s${ri}_${i}`; faces[k]={vertices:[a,d,c0,b],uv:{[a]:[i*4,vy(rings[ri].y)],[d]:[i*4,vy(rings[ri+1].y)],[c0]:[i*4+4,vy(rings[ri+1].y)],[b]:[i*4+4,vy(rings[ri].y)]},texture:opts.sideTextures?.[i]||tex}; }
  const first=ringKeys[0], last=ringKeys[ringKeys.length-1], center0='cap_bottom', center1='cap_top'; vertices[center0]=[c[0],rings[0].y,c[1]]; vertices[center1]=[c[0],rings[rings.length-1].y,c[1]];
  for(let i=0;i<8;i++){ const j=(i+1)%8; faces[`b${i}`]={vertices:[center0,first[j],first[i]],uv:{[center0]:[16,16],[first[j]]:[16+i*2,16],[first[i]]:[16+i*2,30]},texture:opts.capTexture||tex}; faces[`t${i}`]={vertices:[center1,last[i],last[j]],uv:{[center1]:[16,16],[last[i]]:[16+i*2,16],[last[j]]:[16+i*2,30]},texture:opts.capTexture||tex}; }
  return {name,type:'mesh',uuid:id,origin:[0,0,0],rotation:[0,0,0],vertices,faces,selected:true};
}

function prismZ(name, rings, tex, opts={}) {
  const id=uid(`${opts.asset||''}:${name}`), vertices={}, ringKeys=[];
  rings.forEach((r,ri)=>{ const keys=[]; for(let i=0;i<8;i++){ const a=Math.PI*2*i/8+Math.PI/8; const k=`v${ri}_${i}`; vertices[k]=[r.rx*Math.cos(a),r.ry*Math.sin(a),r.z]; keys.push(k); } ringKeys.push(keys); });
  const faces={}, zmin=rings[0].z, zrange=rings.at(-1).z-zmin||1, vz=z=>((z-zmin)/zrange)*32; for(let ri=0;ri<rings.length-1;ri++) for(let i=0;i<8;i++){ const j=(i+1)%8,a=ringKeys[ri][i],b=ringKeys[ri][j],c=ringKeys[ri+1][j],d=ringKeys[ri+1][i]; faces[`s${ri}_${i}`]={vertices:[a,d,c,b],uv:{[a]:[i*4,vz(rings[ri].z)],[d]:[i*4,vz(rings[ri+1].z)],[c]:[i*4+4,vz(rings[ri+1].z)],[b]:[i*4+4,vz(rings[ri].z)]},texture:opts.sideTextures?.[i]||tex}; }
  const first=ringKeys[0],last=ringKeys.at(-1); vertices.cb=[0,0,rings[0].z];vertices.ct=[0,0,rings.at(-1).z]; for(let i=0;i<8;i++){const j=(i+1)%8;faces[`b${i}`]={vertices:['cb',first[j],first[i]],uv:{cb:[16,16],[first[j]]:[16+i*2,16],[first[i]]:[16+i*2,30]},texture:opts.capTexture||tex};faces[`t${i}`]={vertices:['ct',last[i],last[j]],uv:{ct:[16,16],[last[i]]:[16+i*2,16],[last[j]]:[16+i*2,30]},texture:opts.capTexture||tex};}
  return {name,type:'mesh',uuid:id,origin:[0,0,0],rotation:[0,0,0],vertices,faces,selected:true};
}

function scaleMesh(name, texBody, texEdge, asset) {
  const id=uid(`${asset}:${name}`), ys=[18.75,14,8,2,-2.75], widths=[2.2,8.25,7.2,4.1,.1], vertices={}, r=[];
  ys.forEach((y,i)=>{const l=8-widths[i],rr=8+widths[i],ridge=i===4?8.65:(i===0?9.55:10),keys=[`l${i}f`,`c${i}f`,`r${i}f`,`r${i}b`,`l${i}b`];vertices[keys[0]]=[l,y,8.05];vertices[keys[1]]=[8,y,ridge];vertices[keys[2]]=[rr,y,8.05];vertices[keys[3]]=[rr,y,7.3];vertices[keys[4]]=[l,y,7.3];r.push(keys);});
  const faces={}; for(let i=0;i<r.length-1;i++){
    faces[`frontL${i}`]={vertices:[r[i][0],r[i+1][0],r[i+1][1],r[i][1]],uv:{[r[i][0]]:[0,i*7],[r[i+1][0]]:[0,(i+1)*7],[r[i+1][1]]:[16,(i+1)*7],[r[i][1]]:[16,i*7]},texture:texBody};
    faces[`frontR${i}`]={vertices:[r[i][1],r[i+1][1],r[i+1][2],r[i][2]],uv:{[r[i][1]]:[16,i*7],[r[i+1][1]]:[16,(i+1)*7],[r[i+1][2]]:[32,(i+1)*7],[r[i][2]]:[32,i*7]},texture:texBody};
    for(const s of [2,3,4]){const a=r[i][s],b=r[i+1][s],c=r[i+1][(s+1)%5],d=r[i][(s+1)%5];faces[`edge${i}_${s}`]={vertices:[a,b,c,d],uv:{[a]:[0,0],[b]:[0,8],[c]:[8,8],[d]:[8,0]},texture:texEdge};}
  }
  const first=r[0],last=r.at(-1); vertices.cb=[8,18.75,8.65]; vertices.ct=[8,-2.75,8.65];
  for(let i=0;i<4;i++){faces[`root${i}`]={vertices:['cb',first[i],first[i+1]],uv:{cb:[16,16],[first[i]]:[i*8,24],[first[i+1]]:[i*8+8,24]},texture:texBody};faces[`tip${i}`]={vertices:['ct',last[i+1],last[i]],uv:{ct:[16,16],[last[i+1]]:[i*8,24],[last[i]]:[i*8+8,24]},texture:texBody};}
  return {name,type:'mesh',uuid:id,origin:[0,0,0],rotation:[0,0,0],vertices,faces,selected:true};
}

const palettes={
  frost:['#1b4d9c','#75bde9','#b5eff2','#e9fbf6','#8d4fc1','#d8b56e'], chaos:['#17205e','#263a9a','#3e5bdb','#69c5e8','#9b43c2','#d7b365'], order:['#17458f','#236fcb','#5dd9e6','#b7f3ed','#9b4cc1','#d9b568'], fragment:['#1b428b','#2a69bc','#63cfe1','#d4f4ec','#9346bd','#d3aa63'], cobalt:['#193b86','#2b65bd','#49c6df','#a5eff1','#9b4bc2','#d4ae61'], opal:['#a6c9ec','#eaf7f4','#d9ecff','#ffffff','#a65acb','#d4af65'], astral:['#16225e','#303b99','#5d71dc','#b678f2','#9c4dcb','#d8b26b'], aurora:['#07577d','#1599a6','#49d5c3','#a7f1db','#5a59bc','#d7b160']
};
function family(asset){if(asset.includes('chaos'))return'chaos';if(asset==='entropy_icicle')return'frost';if(asset==='entropy_order_missile')return'order';if(asset==='entropy_order_fragment')return'fragment';if(asset.includes('opal'))return'opal';if(asset.includes('astral'))return'astral';if(asset.includes('aurora'))return'aurora';return'cobalt';}

function buildAsset(asset) {
  const out=path.join(MODELS,asset), texDir=path.join(out,'materials'); mkdir(texDir);
  const pal=palettes[family(asset)], mats={};
  for(const [kind,mode] of [['body','body'],['edge','edge'],['seam','seam'],['gold','gold']]) { const file=`${kind}.png`, buf=makePixels(`${asset}:${kind}`,pal,mode); fs.writeFileSync(path.join(texDir,file),buf); mats[kind]=material(`${asset}:${kind}`,file,buf,kind==='body'); }
  const textures=Object.values(mats), t=Object.fromEntries(Object.entries(mats).map(([k,v])=>[k,v.uuid]));
  let elements=[], notes='';
  if(asset==='entropy_icicle') { elements=[prismY('continuous_frost_body',[{y:-4,rx:1.35,rz:1.35},{y:-1,rx:2.2,rz:2.2},{y:6,rx:2.05,rz:1.85},{y:13,rx:1.55,rz:1.35},{y:18,rx:.88,rz:.72},{y:20,rx:.08,rz:.08}],t.body,{asset}),cube('recessed_violet_seam',[7.45,0.2,9.93],[8.55,5.8,10.02],t.seam,{asset}),cube('cyan_cutting_ridge',[7.55,7.2,9.48],[8.45,12.2,9.56],t.edge,{asset}),cube('pale_gold_frost_root',[7.0,-3.8,9.82],[9.0,-2.25,9.98],t.gold,{asset})];notes='Flattened continuous ice blade with stepped shoulders, restrained gold frost root, recessed violet seam and a short cyan cutting ridge.'; }
  else if(asset==='entropy_chaos_icicle') { elements=[prismY('continuous_chaos_body',[{y:-6,rx:1.0,rz:.9},{y:-2,rx:1.804,rz:1.65},{y:6,rx:1.58,rz:1.42},{y:14,rx:1.28,rz:1.1},{y:20,rx:.72,rz:.6},{y:22,rx:.08,rz:.08}],t.body,{asset}),cube('diagonal_purple_rift',[6.55,1.2,9.55],[8.1,7.8,9.72],t.seam,{asset,rotation:[0,0,-11],origin:[7.3,4.8,9.64]}),cube('cyan_chaos_edge',[8.12,8.5,9.2],[9.55,12.4,9.36],t.edge,{asset,rotation:[0,0,8],origin:[8.8,10.5,9.28]}),cube('dark_rear_cut',[6.42,-3.3,8.3],[7.15,1.4,9.0],t.seam,{asset})];notes='Narrow folded chaos blade with stepped shoulders, one diagonal violet rift, a short cyan edge plane and limited rear cut accent.'; }
  else if(asset==='entropy_order_missile') { elements=[prismZ('solid_order_missile',[{z:-7.5,rx:1.05,ry:1.05},{z:-5,rx:3.25,ry:3.25},{z:-2.5,rx:4,ry:4},{z:3.5,rx:3.25,ry:3.25},{z:8.5,rx:1.95,ry:1.95},{z:11,rx:.08,ry:.08}],t.body,{asset}),cube('recessed_order_seam',[-.75,3.2,-1.5],[.75,3.42,4.3],t.seam,{asset}),cube('ice_cyan_foreblade',[-2.4,1.2,3.3],[2.4,3.4,7.2],t.edge,{asset}),cube('pale_gold_tail_root',[-2.45,-2.45,-7.25],[2.45,2.45,-4.7],t.gold,{asset})];notes='Solid +Z missile centered around the conventional zero pivot, with broad head, integrated cyan foreblade, recessed purple seam and restrained gold tail root.'; }
  else if(asset==='entropy_order_fragment') { elements=[prismY('solid_fragment',[{y:2.5,rx:.9,rz:.9},{y:3.8,rx:2.8,rz:2.8},{y:7.5,rx:3.8890875,rz:3.5},{y:11.5,rx:2.35,rz:2.05},{y:13.5,rx:.08,rz:.08}],t.body,{asset}),cube('fragment_violet_break', [7.4,6.1,11.45],[8.6,8.4,11.58],t.seam,{asset}),cube('fragment_cyan_edge',[6.8,8.7,10.85],[9.2,10.6,11.05],t.edge,{asset})];notes='Compact broken flattened shard centered on the conventional pivot, with a short purple break and cyan edge plane.'; }
  else { elements=[scaleMesh('broad_folded_scale',t.body,t.edge,asset),cube('embedded_violet_spine',[7.35,0.3,9.94],[8.65,15.4,10.0],t.seam,{asset}),cube('small_gold_root_mark',[3.0,14.6,9.8],[5.2,16.0,9.98],t.gold,{asset})];notes=`Broad downward-pointing folded scale. ${family(asset)} palette uses large color regions and a restrained violet center spine.`; }
  const groups=[{name:'body',origin:pivot[asset],uuid:uid(`${asset}:group:body`),children:elements.map(e=>e.uuid)}];
  const bb={meta:{format_version:'5.0',model_format:'free',box_uv:false},name:asset,model_identifier:`entropy_ice_dragon:${asset}`,visible_box:[1,1,0],resolution:{width:32,height:32},elements,groups,outliner:groups.map(g=>({uuid:g.uuid,isOpen:true,children:g.children})),textures};
  fs.writeFileSync(path.join(out,'model.bbmodel'),JSON.stringify(bb,null,2)+'\n');
  const plan={name:asset,model_identifier:`entropy_ice_dragon:${asset}`,model_format:'free',format_version:'5.0',target_size:{blockbench_units:target[asset],fit_policy:'fit entire closed volume and accents inside fixed envelope'},axis:axis[asset],pivot:pivot[asset],texture_width:32,texture_height:32,textures:textures.map(x=>({name:x.name,path:x.path,width:32,height:32})),elements,elements_note:'Mesh vertices are absolute BB units with origin [0,0,0]; face UVs use texture UUIDs.',notes};
  fs.writeFileSync(path.join(out,'plan.json'),JSON.stringify(plan,null,2)+'\n'); fs.writeFileSync(path.join(out,'notes.md'),`# ${labels[asset]}\n\n${notes}\n\n- Target: ${target[asset].join(' × ')} BB units; axis ${axis[asset]}; pivot [${pivot[asset].join(', ')}].\n- Format: generic Blockbench free model; main volume is a closed low-poly mesh prism with triangulated caps.\n- Materials: opaque native 32×32 PNGs under materials/; embedded data URIs match the external files byte-for-byte.\n- Assumptions: unseen sides mirror the broad faceted envelope; purple marks are inset/flush surface bands rather than floating gems.\n`);
  return {asset,label:labels[asset],model_path:`models/${asset}/model.bbmodel`,plan_path:`models/${asset}/plan.json`,target_size:{blockbench_units:target[asset]},axis:axis[asset],pivot:pivot[asset],custom_model_data:scales[asset]||null,functional_parts:elements.map(e=>e.name),notes};
}

mkdir(MODELS); const entries=Object.keys(target).map(buildAsset);
const refCopy=path.join(MODELS,'reference-initial-concept.png'); if(fs.existsSync(REF)&&!fs.existsSync(refCopy))fs.copyFileSync(REF,refCopy);
const hash=fs.existsSync(refCopy)?crypto.createHash('sha256').update(fs.readFileSync(refCopy)).digest('hex'):null;
fs.writeFileSync(path.join(ROOT,'source-manifest.json'),JSON.stringify({revision:'balanced-models-2026-10-23',reference:{path:'models/reference-initial-concept.png',sha256:hash},texture_policy:'Opaque native 32x32 PNG per material; embedded source and external file are equal.',models:entries},null,2)+'\n');
const report = [
  '# Editable model author report', '',
  'Generated by author-models.mjs for the approved initial concept (not the refined concept).', '',
  '- Eight generic Blockbench .bbmodel projects are emitted with matching plan.json and notes.md.',
  '- Main volumes are closed low-poly 8-sided prisms (or a folded four-sided scale mesh) with absolute vertices, mesh origin [0,0,0], no mesh rotation, UUID texture bindings, and triangulated caps.',
  '- Materials are opaque pixel PNGs at 32×32. The same bytes are written externally and embedded as data URIs. Gold is confined to frost/missile roots and small scale marks; purple bands remain flush/recessed accents.',
  '- Bounds follow PLAN target sizes and axes; scale custom model data is 1, 3, 4, 5.', '',
  'Reference copy: models/reference-initial-concept.png', `SHA-256: ${hash||'missing'}`, '',
  'The author package is source-only. Runtime resource replacement, OBJ export, previews, native reload and in-game acceptance remain pending in the parent task.', ''
].join('\n');
fs.writeFileSync(path.join(ROOT,'AUTHOR-REPORT.md'),report+'\n');
console.log(`Wrote ${entries.length} editable assets to ${MODELS}`);
