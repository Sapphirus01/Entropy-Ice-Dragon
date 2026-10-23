// Compare the previous runtime snapshot with this revision at identical framing.
// Run after export-runtime.mjs has created manifest.json and before/ backups.
import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import {fileURLToPath} from 'node:url';
import {execFileSync} from 'node:child_process';
import {decodePNG,encodePNG} from '../release-0.20.16/source/runtime/preview-core.mjs';

const root=path.dirname(fileURLToPath(import.meta.url));
const repo=path.resolve(root,'../../..');
const previousRoot=path.resolve(root,'../voxel-match-2026-10-23');
const backupRoot=path.join(root,'before');
const sha=bytes=>crypto.createHash('sha256').update(bytes).digest('hex');
const readJSON=file=>JSON.parse(fs.readFileSync(file,'utf8'));
const esc=value=>String(value).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const uri=bytes=>'data:image/png;base64,'+bytes.toString('base64');
const text={
  title:'\u71b5\u51b0\u9f99 \u00b7 \u540c\u89c6\u89d2\u7248\u672c\u5bf9\u7167',
  before:'\u4e0a\u4e00\u7248',
  current:'\u5f53\u524d\u7248',
  conditions:'\u540c\u89c6\u89d2 \u00b7 \u540c\u500d\u7387 \u00b7 \u540c\u5149\u7167',
  explanation:'\u540c\u4e00\u884c\u5171\u7528\u76f8\u673a\u4e0e\u53d6\u666f\u6846\uff1b\u4e0d\u540c\u884c\u5206\u522b\u53d6\u666f\u3002',
  source:'\u5de6\uff1a\u672c\u6b21\u66ff\u6362\u524d\u5907\u4efd\u3002\u53f3\uff1a\u5f53\u524d\u5bfc\u51fa\u8d44\u6e90\u3002',
  flat:'Chaos \u6750\u8d28\u989c\u8272\u5bf9\u7167\uff08\u5173\u95ed\u65b9\u5411\u9634\u5f71\uff09',
  flatNote:'\u65e0\u9634\u5f71\u5c0f\u56fe\u4ec5\u7528\u4e8e\u6bd4\u8f83\u6750\u8d28\u989c\u8272\uff0c\u4e0d\u4ee3\u8868\u6e38\u620f\u5185\u6548\u679c\u3002',
  footer:'\u5b9e\u9645 OBJ \u4e0e PNG \u6750\u8d28\u9759\u6001\u6e32\u67d3\uff1b\u5c1a\u672a\u8fdb\u884c\u6e38\u620f\u9a8c\u6536\u3002',
  open:'\u6253\u5f00\u5927\u56fe',
  overview:'\u5f53\u524d\u7248\u4ea4\u4e92\u9884\u89c8',
  reference:'\u6307\u5b9a\u53c2\u8003\u56fe'
};

if(process.argv.includes('--stage'))throw Error('Comparison requires the applied manifest and its immutable before/ snapshot.');
if(!fs.existsSync(path.join(root,'manifest.json'))||!fs.existsSync(backupRoot)){
  throw Error('Apply this revision first; manifest.json and before/ are required.');
}
const previous=readJSON(path.join(previousRoot,'manifest.json'));
const current=readJSON(path.join(root,'manifest.json'));
if(current.models.length!==8||previous.models.length!==8)throw Error('Expected eight models in both revisions.');
const previousByAsset=new Map(previous.models.map(m=>[m.asset,m]));
const previousWrites=new Map(previous.written_files.map(f=>[f.path,f.after_sha256]));
const currentWrites=new Map(current.written_files.map(f=>[f.path,f.after_sha256]));

function inside(base,relative){
  const absolute=path.resolve(base,relative);
  const rel=path.relative(base,absolute);
  if(path.isAbsolute(relative)||path.isAbsolute(rel)||rel==='..'||rel.startsWith('..'+path.sep)){
    throw Error('Resource path leaves its permitted source: '+relative);
  }
  return absolute;
}

// Check provenance before importing the current renderer, whose module writes
// only this revision's preview files as an intentional side effect.
const sources=current.models.map(model=>{
  const old=previousByAsset.get(model.asset);
  if(!old)throw Error('Previous asset missing: '+model.asset);
  const hashes={previous:{},current:{}};
  for(const [version,record,base,expected] of [
    ['previous',old,backupRoot,previousWrites],
    ['current',model,repo,currentWrites]
  ]){
    for(const key of ['solid_obj','glass_obj','atlas']){
      const relative=record.runtime[key];
      if(!relative)continue;
      const file=inside(base,relative),actual=sha(fs.readFileSync(file));
      if(actual!==expected.get(relative))throw Error(`${version} source does not match its manifest: ${relative}`);
      hashes[version][key]=actual;
    }
  }
  return {old,model,hashes};
});

const {models,readOBJ,geometryBounds,panelFrame,rasterRuntime}=await import('./render-models.mjs');
const currentByAsset=new Map(models.map(m=>[m.asset,m]));
const background=[28,39,54];
const panelWidth=664,panelHeight=340;
const pairs=sources.map(({old,model,hashes})=>{
  const now=currentByAsset.get(model.asset);
  if(!now)throw Error('Current renderer asset missing: '+model.asset);
  const bytes=fs.readFileSync(inside(backupRoot,old.runtime.atlas));
  const texture=decodePNG(uri(bytes));
  const backupRelative=relative=>relative?path.relative(repo,inside(backupRoot,relative)):null;
  const geometry=geometryBounds([
    ...readOBJ(backupRelative(old.runtime.solid_obj),texture.width,texture.height),
    ...readOBJ(backupRelative(old.runtime.glass_obj),texture.width,texture.height)
  ]);
  const view={...now.views.reference};
  const combined=geometryBounds([...geometry.faces,...now.geometry.faces]);
  const frame=panelFrame(combined,panelWidth,panelHeight,view);
  const render=(g,t,width,height,commonFrame,lighting=true)=>{
    const result=rasterRuntime(g,t,width,height,commonFrame,view,background,{lighting});
    return {result,png:encodePNG(width,height,result.data)};
  };
  const pair={asset:model.asset,label:now.label,view,frame,hashes,
    before:render(geometry,texture,panelWidth,panelHeight,frame),
    current:render(now.geometry,now.texture,panelWidth,panelHeight,frame)};
  if(model.asset==='entropy_chaos_icicle'){
    const flatFrame=panelFrame(combined,panelWidth,210,view);
    pair.flat={frame:flatFrame,
      before:render(geometry,texture,panelWidth,210,flatFrame,false),
      current:render(now.geometry,now.texture,panelWidth,210,flatFrame,false)};
  }
  return pair;
});

const W=1440,rowHeight=406,chaosExtra=286,H=216+pairs.length*rowHeight+chaosExtra+62;
const bitmap=new Uint8Array(W*H*4),labels=[];
for(let i=0;i<bitmap.length;i+=4)bitmap.set([23,32,45,255],i);
const svg=[`<svg xmlns="http://www.w3.org/2000/svg" width="${W}" height="${H}"><title>${esc(text.title)}</title><rect width="100%" height="100%" fill="#17202d"/><g font-family="Microsoft YaHei,system-ui,sans-serif">`];
function label(value,x,y,size=22,color='#bad7f5'){
  labels.push({text:value,x,y,size,color});
  svg.push(`<text x="${x}" y="${y+size}" font-size="${size}" fill="${color}">${esc(value)}</text>`);
}
function image(rendered,x,y){
  const {width,height,data}=rendered.result;
  for(let row=0;row<height;row++)bitmap.set(data.subarray(row*width*4,(row+1)*width*4),((y+row)*W+x)*4);
  svg.push(`<image x="${x}" y="${y}" width="${width}" height="${height}" href="${uri(rendered.png)}"/>`);
}
label(text.title,40,22,34);
label(text.conditions,42,72,24);
label(text.explanation,42,112,19,'#9bb0c7');
label(text.source,42,143,18,'#9bb0c7');
label(text.before+' / voxel-match',42,181,21);
label(text.current+' / reference-refinement',734,181,21,'#c5e9df');
let y=216;
for(const [index,pair] of pairs.entries()){
  label(`${String(index+1).padStart(2,'0')}  ${pair.label}`,42,y+8,24);
  image(pair.before,40,y+47);
  image(pair.current,736,y+47);
  y+=rowHeight;
  if(pair.flat){
    label(text.flat,42,y+3,19,'#bca8ee');
    image(pair.flat.before,40,y+34);
    image(pair.flat.current,736,y+34);
    label(text.flatNote,42,y+250,16,'#9bb0c7');
    y+=chaosExtra;
  }
}
label(text.footer,42,y+10,19,'#9bb0c7');
svg.push('</g></svg>');
fs.writeFileSync(path.join(root,'comparison.svg'),svg.join(''),'utf8');
fs.writeFileSync(path.join(root,'comparison.png'),encodePNG(W,H,bitmap));

const labelData=Buffer.from(JSON.stringify({file:path.join(root,'comparison.png'),labels}),'utf8').toString('base64');
const overlay=`$ErrorActionPreference='Stop';Add-Type -AssemblyName System.Drawing;$spec=[Text.Encoding]::UTF8.GetString([Convert]::FromBase64String('${labelData}'))|ConvertFrom-Json;$stream=New-Object IO.MemoryStream(,[IO.File]::ReadAllBytes($spec.file));$original=[Drawing.Image]::FromStream($stream);$bmp=New-Object Drawing.Bitmap($original);$original.Dispose();$stream.Dispose();$g=[Drawing.Graphics]::FromImage($bmp);$g.TextRenderingHint=[Drawing.Text.TextRenderingHint]::AntiAliasGridFit;foreach($row in $spec.labels){$brush=New-Object Drawing.SolidBrush([Drawing.ColorTranslator]::FromHtml($row.color));$font=New-Object Drawing.Font('Microsoft YaHei',[single]$row.size,[Drawing.FontStyle]::Regular,[Drawing.GraphicsUnit]::Pixel);$g.DrawString([string]$row.text,$font,$brush,[single]$row.x,[single]$row.y);$font.Dispose();$brush.Dispose()};$g.Dispose();$bmp.Save($spec.file,[Drawing.Imaging.ImageFormat]::Png);$bmp.Dispose()`;
execFileSync('powershell.exe',['-NoProfile','-NonInteractive','-ExecutionPolicy','Bypass','-EncodedCommand',Buffer.from(overlay,'utf16le').toString('base64')],{windowsHide:true,stdio:'pipe'});

function figure(rendered,caption,asset){
  return `<figure><figcaption>${esc(caption)}</figcaption><img src="${uri(rendered.png)}" width="${rendered.result.width}" height="${rendered.result.height}" alt="${esc(asset+' - '+caption)}" loading="lazy"></figure>`;
}
const cards=pairs.map((pair,index)=>`<section id="${esc(pair.asset)}" class="${pair.flat?'chaos':''}"><h2><span>${String(index+1).padStart(2,'0')}</span> ${esc(pair.label)}</h2><div class="pair">${figure(pair.before,text.before,pair.label)}${figure(pair.current,text.current,pair.label)}</div>${pair.flat?`<details open><summary>${esc(text.flat)}</summary><div class="pair flat">${figure(pair.flat.before,text.before,pair.label)}${figure(pair.flat.current,text.current,pair.label)}</div><p>${esc(text.flatNote)}</p></details>`:''}</section>`).join('\n');
const html=`<!doctype html><html lang="zh-CN"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>${esc(text.title)}</title><style>
*{box-sizing:border-box}body{margin:0;background:#17202d;color:#bad7f5;font:16px/1.6 "Microsoft YaHei",sans-serif}main{max-width:1440px;margin:auto;padding:30px 28px}h1{margin:0;font-size:32px;line-height:1.35}header p{margin:9px 0;color:#a7bdd1}.conditions{font-size:20px;color:#d2e6f5}nav{display:flex;gap:20px;flex-wrap:wrap;margin:20px 0}a{color:#9ad5ff}a:focus-visible,summary:focus-visible{outline:2px solid #ecd59b;outline-offset:3px}section{margin:28px 0;border-top:1px solid #3d526b;padding-top:14px}h2{font-size:23px;font-weight:500;margin:0 0 12px}h2 span{color:#7ea4cc;margin-right:8px}.pair{display:grid;grid-template-columns:minmax(0,1fr) minmax(0,1fr);gap:24px}figure{margin:0;background:#1c2736}figcaption{padding:9px 14px;color:#b5c9de;border-bottom:1px solid #31455d}.pair figure:nth-child(2) figcaption{color:#c5e9df}img{display:block;width:100%;height:auto;image-rendering:auto}details{border:1px solid #61567e;margin-top:16px;padding:12px}summary{cursor:pointer;color:#d0bdf4}.flat{margin-top:12px}details p,footer{color:#9bb0c7;font-size:14px}.chaos{border-top-color:#9a7cd5}footer{margin:30px 0 12px}@media(max-width:680px){main{padding:20px 12px}h1{font-size:25px}h2{font-size:19px}.pair{gap:8px}figcaption{padding:7px;font-size:13px}nav{gap:12px;font-size:14px}details{padding:8px}.conditions{font-size:17px}}
</style></head><body><main><header><h1>${esc(text.title)}</h1><p class="conditions">${esc(text.conditions)}</p><p>${esc(text.explanation)} ${esc(text.source)}</p><nav><a href="comparison.png">${esc(text.open)} PNG</a><a href="comparison.svg">SVG</a><a href="preview.html">${esc(text.overview)}</a><a href="approved-reference.png">${esc(text.reference)}</a><a href="#entropy_chaos_icicle">Chaos</a></nav></header>${cards}<footer>${esc(text.footer)}</footer></main></body></html>`;
fs.writeFileSync(path.join(root,'comparison.html'),html,'utf8');
fs.writeFileSync(path.join(root,'comparison-data.json'),JSON.stringify({
  source:'Previous runtime from this revision before/ snapshot; current runtime from manifest.json.',
  previous_manifest:path.relative(repo,path.join(previousRoot,'manifest.json')).replaceAll('\\','/'),
  current_manifest:path.relative(repo,path.join(root,'manifest.json')).replaceAll('\\','/'),
  panel_size:[panelWidth,panelHeight],background,lighting:'Shared rasterRuntime directional shading; Chaos secondary pair disables it.',
  models:pairs.map(({asset,label,view,frame,hashes,flat})=>({asset,label,view,frame,hashes,...(flat?{unlit_frame:flat.frame}:{})}))
},null,2)+'\n','utf8');
console.log(JSON.stringify({comparison_models:pairs.length,shared_pair_framing:true,previous_source:'before/',output:['comparison.png','comparison.html','comparison.svg','comparison-data.json']}));
