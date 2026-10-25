// Read-only model/resource inspection plus review artifacts. No project test/build task.
import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import {fileURLToPath} from 'node:url';
import {readGeometry,cross,sub,dot} from './geometry.mjs';
import {models,panelFrame,rasterRuntime} from './render-models.mjs';
import {decodePNG,encodePNG} from '../release-0.20.16/source/runtime/preview-core.mjs';
const here=path.dirname(fileURLToPath(import.meta.url)),repo=path.resolve(here,'../../..');
const read=p=>JSON.parse(fs.readFileSync(p,'utf8').replace(/^\uFEFF/,'')),sha=b=>crypto.createHash('sha256').update(b).digest('hex');
const report={date:'2026-10-23',models:[],runtime_file_hashes:true,unrelated_files_unchanged:true,limitations:['No Blockbench GUI available through the connected tools.','No Gradle/build/test/game operation executed.','Offline raster views do not simulate Minecraft lighting or dragon age scaling.']};
const staging=process.argv.includes('--stage');
const manifest=read(path.join(here,staging?'stage-manifest.json':'manifest.json')),baseline=read(path.join(here,'baseline.json'));
manifest.written_files||=[];
// Once this revision has been applied, staged checks must preserve that applied
// runtime state rather than incorrectly requiring the pre-revision runtime again.
const appliedPath=path.join(here,'manifest.json');
const applied=staging&&fs.existsSync(appliedPath)?read(appliedPath):manifest;
for(const f of applied.written_files||[]){
  if(sha(fs.readFileSync(path.join(repo,f.path)))!==f.after_sha256)throw Error(`Runtime hash differs: ${f.path}`);
  if(sha(fs.readFileSync(path.join(here,'before',f.path)))!==f.before_sha256)throw Error(`Backup hash differs: ${f.path}`);
}
const changed=new Set((applied.written_files||[]).map(f=>f.path));
const externalPath=path.join(here,'external-workspace-changes.json');
const external=new Map(fs.existsSync(externalPath)?read(externalPath).files.map(f=>[f.path,f]):[]);
report.external_workspace_changes=[];
for(const [rel,hash] of Object.entries(baseline.files)){
  if(changed.has(rel))continue;
  const p=path.join(repo,rel);
  if(!fs.existsSync(p)||sha(fs.readFileSync(p))!==hash){
    const noted=external.get(rel),actual=fs.existsSync(p)?sha(fs.readFileSync(p)):null;
    if(!noted||noted.observed_sha256!==actual)throw Error(`Unreviewed external change: ${rel}`);
    report.unrelated_files_unchanged=false;
    report.external_workspace_changes.push({path:rel,observed_sha256:actual,preserved:true});
  }
}
const position=p=>p.map(n=>n.toFixed(7)).join(',');
for(const m of models){
  const bb=read(path.join(here,m.model_path)),geom=readGeometry(bb);
  const ids=new Set();
  for(const e of bb.elements){if(ids.has(e.uuid))throw Error('Duplicate element UUID');ids.add(e.uuid)}
  const meshes=[];
  for(const e of bb.elements.filter(e=>e.type==='mesh')){
    const edges=new Map();let volume=0;
    for(const f of Object.values(e.faces)){
      const points=f.vertices.map(v=>e.vertices[v]);
      for(let i=1;i<points.length-1;i++)volume+=dot(points[0],cross(points[i],points[i+1]))/6;
      for(let i=0;i<points.length;i++){
        const a=position(points[i]),b=position(points[(i+1)%points.length]),key=[a,b].sort().join('|');
        if(!edges.has(key))edges.set(key,[]);edges.get(key).push(a<b?1:-1);
      }
    }
    const invalid=[...edges.entries()].filter(([,v])=>v.length!==2||v.reduce((a,b)=>a+b,0)!==0);
    if(invalid.length)throw Error(`${m.asset}/${e.name}: nonmanifold or inconsistent directed edges (${invalid.length})`);
    if(Math.abs(volume)<1e-7)throw Error(`${m.asset}/${e.name}: mesh has no solid volume`);
    meshes.push({name:e.name,closed:true,volume:Math.abs(volume)});
  }
  for(const t of bb.textures){
    const embedded=Buffer.from(t.source.split(',')[1],'base64'),external=fs.readFileSync(path.resolve(here,path.dirname(m.model_path),t.relative_path||t.path));
    if(!embedded.equals(external))throw Error(`${m.asset}: embedded/external texture mismatch`);
    const native=decodePNG(t.source),tile=m.material_tiles[t.uuid],atlas=m.texture;
    if(!tile)throw Error('Missing atlas tile');
    for(let y=0;y<native.height;y++)for(let x=0;x<native.width;x++){
      const a=(y*native.width+x)*4,b=((tile.y+y)*atlas.width+tile.x+x)*4;
      for(let c=0;c<4;c++)if(native.data[a+c]!==atlas.data[b+c])throw Error('Atlas does not preserve native pixel');
    }
  }
  const particle=decodePNG('data:image/png;base64,'+fs.readFileSync(path.join(repo,m.runtime.particle)).toString('base64'));
  if(particle.translucent)throw Error('Particle includes transparent padding');
  if(m.geometry.faces.length!==geom.faces.length)throw Error('Exported face count differs');
  for(let i=0;i<geom.faces.length;i++){
    const a=geom.faces[i],b=m.geometry.faces[i],tile=m.material_tiles[a.texture];
    if(a.p.length!==b.p.length)throw Error('Exported polygon differs');
    for(let j=0;j<a.p.length;j++){
      if(a.p[j].some((n,k)=>Math.abs(n+m.runtime.coordinate_offset-b.p[j][k])>2e-7))throw Error('Export vertex mismatch');
      if(a.vertexUV[j].some((n,k)=>Math.abs(n+(k?tile.y:tile.x)-b.vertexUV[j][k])>1e-6))throw Error('Export UV mismatch');
    }
  }
  const views=m.asset.includes('scale')?[{yaw:0,pitch:0},{yaw:90,pitch:0},{yaw:180,pitch:0}]:m.asset.includes('missile')?[{yaw:0,pitch:0},{yaw:10,pitch:0},{yaw:90,pitch:0}]:[{yaw:0,pitch:90},{yaw:10,pitch:80},{yaw:0,pitch:0}];
  const common=panelFrame(m.geometry,128,128,m.view),coverage=views.map(v=>rasterRuntime(m.geometry,m.texture,128,128,common,v).mask.reduce((a,b)=>a+b,0));
  if(coverage.some(n=>n===0))throw Error(`${m.asset}: empty critical view`);
  report.models.push({asset:m.asset,dimensions:m.dimensions,faces:m.runtime.faces,meshes,critical_view_coverage:coverage,native_pixels_preserved:true});
}
// Compare scale tonal layout using the same project-specific metric used for prior candidates.
const scales=models.filter(m=>m.asset.includes('scale')),views=[{yaw:0,pitch:0},{yaw:180,pitch:0},{yaw:90,pitch:0},{yaw:-90,pitch:0},{yaw:-24,pitch:19},{yaw:156,pitch:-19}];
const linear=Array.from({length:256},(_,n)=>{const s=n/255;return s<=.04045?s/12.92:((s+.055)/1.055)**2.4});
const lightness=(data,i)=>{const y=.2126*linear[data[i]]+.7152*linear[data[i+1]]+.0722*linear[data[i+2]];return y>216/24389?116*Math.cbrt(y)-16:(24389/27)*y};
const band=l=>l<35?0:l<65?1:2;
const pictures=scales.map(m=>views.map(v=>rasterRuntime(m.geometry,m.texture,256,256,panelFrame(scales[0].geometry,256,256,v),v,[59,67,81],{lighting:false})));
const pairs=[];
for(let a=0;a<scales.length;a++)for(let b=a+1;b<scales.length;b++){
  let total=0,difference=0,brighter=0,darker=0;
  for(let v=0;v<views.length;v++){
    const aa=pictures[a][v],bb=pictures[b][v];
    for(let i=0;i<aa.mask.length;i++){
      if(aa.mask[i]!==bb.mask[i])throw Error('Scale shape coverage differs');
      if(!aa.mask[i])continue;total++;
      const l1=lightness(aa.data,i*4),l2=lightness(bb.data,i*4);
      if(band(l1)!==band(l2)&&Math.abs(l1-l2)>=15){difference++;if(l2>l1)brighter++;else darker++}
    }
  }
  pairs.push({a:scales[a].asset,b:scales[b].asset,percent:Math.round(difference/total*10000)/100,brighter_percent:Math.round(brighter/total*10000)/100,darker_percent:Math.round(darker/total*10000)/100});
}
report.scale_palette={metric:'Visible same-position surface pixels crossing L*35/65 bands with |delta L*|>=15; six views, no lighting. A project-specific tonal-layout proxy, not a universal aesthetic score.',threshold:20,pairs,minimum:Math.min(...pairs.map(p=>p.percent))};
report.scale_palette.meets_threshold=report.scale_palette.minimum>=20;
fs.writeFileSync(path.join(here,staging?'stage-inspection.json':'inspection.json'),JSON.stringify(report,null,2)+'\n');
console.log(JSON.stringify({models:models.length,runtime_files:manifest.written_files.length,unrelated_hashes_checked:Object.keys(baseline.files).length-changed.size,palette_minimum:report.scale_palette.minimum,palette_meets_threshold:report.scale_palette.meets_threshold,closed_meshes:report.models.reduce((s,m)=>s+m.meshes.length,0)}));
