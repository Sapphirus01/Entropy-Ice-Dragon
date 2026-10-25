// Read-only freshness and backup inspection for the delivered artwork.
import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import {fileURLToPath} from 'node:url';
const here=path.dirname(fileURLToPath(import.meta.url)),repo=path.resolve(here,'../../..');
const read=p=>JSON.parse(fs.readFileSync(p,'utf8').replace(/^\uFEFF/,''));
const sha=p=>crypto.createHash('sha256').update(fs.readFileSync(p)).digest('hex');
const check=(v,message)=>{if(!v)throw Error(message)};
const manifest=read(path.join(here,'manifest.json'));
const reports=['staged-export-inspection.json','cuboid-surface-inspection.json','blockbench-schema-check.json'].map(file=>({file,data:read(path.join(here,file))}));
const prefix='art/model-review/reference-rebuild-2026-10-23/stage/';
for(const record of manifest.written_files){
  check(sha(path.join(repo,record.path))===record.after_sha256,'Runtime drift: '+record.path);
  check(sha(path.join(repo,prefix,record.path))===record.after_sha256,'Stage mismatch: '+record.path);
  check(sha(path.join(here,'before',record.path))===record.before_sha256,'Backup mismatch: '+record.path);
}
for(const model of manifest.models){
  const sourceHash=sha(path.join(here,model.model_path));
  check(sourceHash===model.editable_sha256,'Editable differs: '+model.asset);
  for(const report of reports){
    const row=report.data.models.find(item=>item.asset===model.asset||item.path===model.model_path);
    check(row,'Missing model in '+report.file+': '+model.asset);
    check((row.editable_sha256||row.source_sha256||row.sha256)===sourceHash,'Stale source report: '+report.file+'/'+model.asset);
    if(row.staged_obj_sha256)check(row.staged_obj_sha256===sha(path.join(repo,model.runtime.solid_obj)),'Stale exported report: '+model.asset);
  }
}
const provenance=read(path.join(here,'refs/provenance.json'));
check(provenance.resource_stage==='applied','Comparison is not from production resources');
check(provenance.reference_source_sha256===sha(path.join(here,'approved-reference.png')),'Reference changed');
const external=read(path.join(here,'external-workspace-changes.json'));
for(const file of external.files)check(sha(path.join(repo,file.path))===file.observed_sha256,'Parallel file changed after review: '+file.path);
check(fs.readFileSync(path.join(repo,'gradle.properties'),'utf8').includes('mod_version=0.20.22'),'Version changed externally');
const report={date:'2026-10-23',passed:true,models:manifest.models.length,destination_files:manifest.written_files.length,changed_files:manifest.written_files.filter(f=>f.before_sha256!==f.after_sha256).length,stage_equals_production:true,backups_preserved:true,reports_match_current_sources:true,comparison_reads_production:true,recorded_external_changes_preserved:external.files.length,limitations:['Static artwork/files only; no build, game, Blockbench GUI or browser acceptance.','Reference reconstruction remains approximate; no fidelity percentage.']};
fs.writeFileSync(path.join(here,'delivery-inspection.json'),JSON.stringify(report,null,2)+'\n');
console.log(JSON.stringify(report));
