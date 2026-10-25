// File/hash inspection only. No game, build or project tests.
import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import {fileURLToPath} from 'node:url';
const here=path.dirname(fileURLToPath(import.meta.url)),repo=path.resolve(here,'../../..');
const read=p=>JSON.parse(fs.readFileSync(p,'utf8').replace(/^\uFEFF/,''));
const hash=p=>crypto.createHash('sha256').update(fs.readFileSync(p)).digest('hex');
const check=(v,message)=>{if(!v)throw Error(message)};
const manifest=read(path.join(here,'manifest.json')),baseline=read(path.join(here,'baseline.json'));
const changed=new Set(manifest.written_files.map(f=>f.path));
for(const file of manifest.current_files)check(hash(path.join(repo,file.path))===file.sha256,'Runtime differs: '+file.path);
for(const file of manifest.written_files){
  check(hash(path.join(here,'before',file.path))===file.before_sha256,'Snapshot differs: '+file.path);
  check(hash(path.join(repo,file.selected_source))===file.after_sha256,'Selected original differs: '+file.path);
}
for(const model of manifest.models)check(hash(path.resolve(here,model.model_path))===model.editable_sha256,'Editable differs: '+model.asset);
let unchanged=0;
for(const [relative,expected] of Object.entries(baseline.files))if(!changed.has(relative)){check(hash(path.join(repo,relative))===expected,'Unrelated file changed: '+relative);unchanged++}
const currentManifest=read(path.resolve(here,'../reference-rebuild-2026-10-23/manifest.json'));
const latest=new Map(currentManifest.written_files.map(f=>[f.path,f.after_sha256]));
for(const file of manifest.current_files.filter(f=>f.source_revision==='reference-rebuild-2026-10-23'))check(file.sha256===latest.get(file.path),'Newest selection changed: '+file.path);
const report={date:'2026-10-23',passed:true,restored_models:manifest.selection.previous,kept_latest_models:manifest.selection.latest,changed_files:changed.size,verified_runtime_files:manifest.current_files.length,unchanged_baseline_files:unchanged,editable_sources_match:true,backup_hashes_match:true,java_and_version_unchanged:true,validation:'Exact byte/hash inspection; IDEA/game validation not performed.'};
fs.writeFileSync(path.join(here,'inspection.json'),JSON.stringify(report,null,2)+'\n');
console.log(JSON.stringify(report));
