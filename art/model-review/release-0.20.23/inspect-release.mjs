// Static release artwork inspection only; no Gradle, tests, or game launch.
import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import {fileURLToPath} from 'node:url';
import {decodePNG} from './lib/preview-core.mjs';
const here=path.dirname(fileURLToPath(import.meta.url)),repo=path.resolve(here,'../../..');
const read=p=>JSON.parse(fs.readFileSync(p,'utf8').replace(/^\uFEFF/,''));
const sha=b=>crypto.createHash('sha256').update(b).digest('hex');
const check=(v,m)=>{if(!v)throw Error(m)};
const manifest=read(path.join(here,'manifest.json'));
check(manifest.version==='0.20.23','Manifest version mismatch');
check(/^mod_version=0\.20\.23\r?$/m.test(fs.readFileSync(path.join(repo,'gradle.properties'),'utf8')),'Project version mismatch');
for(const f of manifest.current_files)check(sha(fs.readFileSync(path.join(repo,f.path)))===f.sha256,'Runtime changed: '+f.path);
let textures=0;
for(const m of manifest.models){
  const source=path.join(here,m.model_path),bytes=fs.readFileSync(source),bb=JSON.parse(bytes.toString('utf8'));
  check(sha(bytes)===m.editable_sha256,'Editable hash mismatch: '+m.asset);
  const atlasBytes=fs.readFileSync(path.join(repo,m.runtime.atlas));
  const atlas=decodePNG('data:image/png;base64,'+atlasBytes.toString('base64'));
  for(const t of bb.textures){
    const embedded=Buffer.from(t.source.split(',')[1],'base64');
    const external=fs.readFileSync(path.resolve(path.dirname(source),t.relative_path||t.path));
    check(embedded.equals(external),'Native PNG differs: '+m.asset+'/'+t.name);
    const native=decodePNG(t.source),tile=m.material_tiles[t.uuid];
    check(tile,'Missing atlas material '+m.asset+'/'+t.name);
    for(let y=0;y<native.height;y++)for(let x=0;x<native.width;x++)for(let c=0;c<4;c++){
      check(native.data[(y*native.width+x)*4+c]===atlas.data[((tile.y+y)*atlas.width+tile.x+x)*4+c],'Atlas pixel differs: '+m.asset+'/'+t.name);
    }
    textures++;
  }
  check(fs.existsSync(path.join(here,m.plan_path)),'Missing plan');
}
let links=0;
for(const file of ['README.md','preview.html','preview.svg']){
  const text=fs.readFileSync(path.join(here,file),'utf8');
  const targets=file.endsWith('.md')?[...text.matchAll(/\]\(([^)]+)\)/g)].map(m=>m[1]):[...text.matchAll(/(?:href|src)="([^"]+)"/g)].map(m=>m[1]);
  for(const target of targets){
    if(/^(?:https?:|data:|#)/.test(target))continue;
    const pathname=target.split('#')[0];
    if(pathname==='inspection.json')continue;
    check(fs.existsSync(path.resolve(here,decodeURIComponent(pathname))),'Broken release link: '+target);links++;
  }
}
const report={version:'0.20.23',date:'2026-10-24',passed:true,models:manifest.models.length,native_textures:textures,runtime_files:manifest.current_files.length,local_links:links,source_hashes_match:true,atlas_pixels_match:true,validation:'Static artwork and file inspection only; IDEA build/game acceptance pending.'};
fs.writeFileSync(path.join(here,'inspection.json'),JSON.stringify(report,null,2)+'\n');
console.log(JSON.stringify(report));
