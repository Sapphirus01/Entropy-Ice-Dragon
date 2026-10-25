// Select existing authored resources without rebuilding or re-encoding them.
import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import {fileURLToPath} from 'node:url';
const here=path.dirname(fileURLToPath(import.meta.url)),repo=path.resolve(here,'../../..');
const read=p=>JSON.parse(fs.readFileSync(p,'utf8').replace(/^\uFEFF/,''));
const sha=b=>crypto.createHash('sha256').update(b).digest('hex');
const hash=p=>sha(fs.readFileSync(p));
const save=(p,b)=>{fs.mkdirSync(path.dirname(p),{recursive:true});fs.writeFileSync(p,b)};
const json=(p,v)=>save(p,JSON.stringify(v,null,2)+'\n');
const check=(v,message)=>{if(!v)throw Error(message)};
const latestDir=path.resolve(here,'../reference-rebuild-2026-10-23');
const previousDir=path.resolve(here,'../reference-refinement-2026-10-23');
const latest=read(path.join(latestDir,'manifest.json')),previous=read(path.join(previousDir,'manifest.json'));
const selectedOld=new Set(['entropy_chaos_icicle','entropy_ice_scale','entropy_ice_scale_opal','entropy_ice_scale_astral','entropy_ice_scale_aurora']);
const latestFiles=new Map(latest.written_files.map(f=>[f.path,f]));
const oldFiles=new Map(previous.written_files.map(f=>[f.path,f]));
const runtimeKeys=['solid_obj','glass_obj','mtl','atlas','particle','item_json','entity_json','legacy_texture'];
const priorManifest=path.join(here,'manifest.json');
check(!fs.existsSync(priorManifest),'Selection already applied; use inspection instead of overwriting its snapshots.');
const desired=new Map(),models=[];
for(const newest of latest.models){
  const useOld=selectedOld.has(newest.asset),base=useOld?previousDir:latestDir;
  const model=(useOld?previous:latest).models.find(m=>m.asset===newest.asset);
  check(model,'Missing selected model: '+newest.asset);
  check(hash(path.join(base,model.model_path))===model.editable_sha256,'Editable changed: '+model.asset);
  const sourceRevision=path.basename(base);
  models.push({...model,model_path:`../${sourceRevision}/${model.model_path}`,plan_path:`../${sourceRevision}/${model.plan_path}`,source_revision:sourceRevision,selection:useOld?'previous':'latest'});
  for(const key of runtimeKeys){
    const relative=model.runtime[key];if(!relative)continue;
    check(relative.startsWith('src/main/resources/assets/entropy_ice_dragon/'),'Unexpected destination: '+relative);
    const current=path.join(repo,relative),currentRecord=latestFiles.get(relative);
    check(currentRecord&&hash(current)===currentRecord.after_sha256,'Runtime has newer edits: '+relative);
    const source=useOld?path.join(latestDir,'before',relative):current;
    const expected=(useOld?oldFiles:latestFiles).get(relative)?.after_sha256;
    check(expected&&hash(source)===expected,'Selected source differs from its original release: '+relative);
    desired.set(relative,{source,expected,asset:model.asset,source_revision:sourceRevision});
  }
}
// Freeze the live source tree and root files, so unrelated edits are detectable.
const baseline={};
const visit=p=>{for(const item of fs.readdirSync(p,{withFileTypes:true})){const q=path.join(p,item.name);if(item.isDirectory())visit(q);else if(item.isFile())baseline[path.relative(repo,q).replaceAll('\\','/')]=hash(q)}};
visit(path.join(repo,'src'));
for(const entry of fs.readdirSync(repo,{withFileTypes:true}))if(entry.isFile())baseline[entry.name]=hash(path.join(repo,entry.name));
json(path.join(here,'baseline.json'),{files:baseline});
const changes=[];
for(const [relative,entry] of desired){
  const current=path.join(repo,relative),before=hash(current);
  if(before===entry.expected)continue;
  const bytes=fs.readFileSync(entry.source),backup=path.join(here,'before',relative);
  check(!fs.existsSync(backup),'Refusing to overwrite snapshot: '+relative);
  save(backup,fs.readFileSync(current));save(current,bytes);
  changes.push({path:relative,asset:entry.asset,before_sha256:before,after_sha256:entry.expected,selected_source:path.relative(repo,entry.source).replaceAll('\\','/')});
}
json(priorManifest,{schema_version:1,date:'2026-10-23',revision:'selected-models',title:'熵冰龙 · 当前选定组合',selection:{previous:[...selectedOld],latest:models.filter(m=>m.selection==='latest').map(m=>m.asset)},models,written_files:changes,current_files:[...desired].map(([relative,e])=>({path:relative,sha256:e.expected,source_revision:e.source_revision})),validation:'Exact copies of previously delivered resources; no re-authoring. Game validation pending.'});
save(path.join(here,'approved-reference.png'),fs.readFileSync(path.join(latestDir,'approved-reference.png')));
console.log(JSON.stringify({selected_previous:selectedOld.size,kept_latest:models.length-selectedOld.size,changed_files:changes.length,checked_resource_files:desired.size}));
