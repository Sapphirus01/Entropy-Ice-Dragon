// Offline material comparison only. Uses the release OBJ corner-UV rasterizer.
// Both sides share the current, unchanged OBJ geometry and the same camera.
import fs from 'node:fs';
import path from 'node:path';
import {fileURLToPath} from 'node:url';
import {createHash} from 'node:crypto';
import {execFileSync} from 'node:child_process';
import {camera,project,frameFor,decodePNG,encodePNG} from '../release-0.20.16/source/runtime/preview-core.mjs';

const root=path.dirname(fileURLToPath(import.meta.url));
const repo=path.resolve(root,'../../..');
const beforeRoot=path.join(root,'before');
const manifest=JSON.parse(fs.readFileSync(path.join(repo,'art/model-review/release-0.20.16/manifest.json'),'utf8'));
const beforeManifest=JSON.parse(fs.readFileSync(path.join(beforeRoot,'manifest.json'),'utf8'));
const esc=value=>String(value).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const sha256=bytes=>createHash('sha256').update(bytes).digest('hex');
const background=[59,67,81];

// These four functions preserve render-release.mjs's actual per-corner UV mapping.
function readOBJ(relative,atlasWidth,atlasHeight){
  if(!relative)return [];
  const vertices=[],uvs=[],normals=[],faces=[];
  let group='mesh';
  const resolve=(list,i)=>list[i<0?list.length+i:i-1];
  for(const line of fs.readFileSync(path.join(repo,relative),'utf8').split(/\r?\n/)){
    const [tag,...values]=line.trim().split(/\s+/);
    if(tag==='v')vertices.push(values.slice(0,3).map(v=>Number(v)*16));
    // Exported JSON uses flip_v:false; vt already carries top-down atlas UV.
    if(tag==='vt')uvs.push([Number(values[0])*atlasWidth,Number(values[1])*atlasHeight]);
    if(tag==='vn')normals.push(values.slice(0,3).map(Number));
    if(tag==='g'||tag==='o')group=values.join(' ');
    if(tag==='f'){
      const indexes=values.map(value=>value.split('/').map(Number));
      const p=indexes.map(v=>resolve(vertices,v[0])),uv=indexes.map(v=>resolve(uvs,v[1]));
      let n=indexes[0][2]?resolve(normals,indexes[0][2]):null;
      if(!n){const a=p[1].map((v,i)=>v-p[0][i]),b=p[2].map((v,i)=>v-p[0][i]);n=[a[1]*b[2]-a[2]*b[1],a[2]*b[0]-a[0]*b[2],a[0]*b[1]-a[1]*b[0]];const length=Math.hypot(...n);n=n.map(v=>v/length);}
      faces.push({p,n,vertexUV:uv,name:group,texture:'atlas'});
    }
  }
  return faces;
}
function geometryBounds(faces){
  const bounds={min:[Infinity,Infinity,Infinity],max:[-Infinity,-Infinity,-Infinity]};
  for(const face of faces)for(const p of face.p)for(let i=0;i<3;i++){bounds.min[i]=Math.min(bounds.min[i],p[i]);bounds.max[i]=Math.max(bounds.max[i],p[i]);}
  return {faces,bounds};
}
function panelFrame(geom,width,height,view,zoom=1){
  const frame=frameFor([geom],width,height,1),min=[Infinity,Infinity],max=[-Infinity,-Infinity];
  for(const f of geom.faces)for(const p of f.p){const q=camera(p.map((v,i)=>v-frame.center[i]),view);for(let i=0;i<2;i++){min[i]=Math.min(min[i],q[i]);max[i]=Math.max(max[i],q[i]);}}
  frame.scale=Math.min(width*.77/Math.max(.01,max[0]-min[0]),height*.83/Math.max(.01,max[1]-min[1]))*zoom;
  frame.cx=width/2-(min[0]+max[0])/2*frame.scale;frame.cy=height/2+(min[1]+max[1])/2*frame.scale;
  return frame;
}
function rasterRuntime(geom,texture,width,height,frame,view,background=[59,67,81]){
  const data=new Uint8ClampedArray(width*height*4),depth=new Float32Array(width*height);depth.fill(-Infinity);
  for(let i=0;i<data.length;i+=4)data.set([...background,255],i);
  const faces=geom.faces.map(f=>{const normal=camera(f.n,view);return {...f,normal,screen:f.p.map(p=>project(p,frame,view))};}).filter(f=>f.normal[2]>.00001);
  function drawFace(face,transparent){
    const v=face.screen.map((p,i)=>[...p,...face.vertexUV[i]]);
    const shade=.83+.17*Math.max(0,face.normal[0]*-.3+face.normal[1]*.72+face.normal[2]*.65);
    for(let i=1;i<v.length-1;i++)triangle(v[0],v[i],v[i+1],shade,transparent);
  }
  function triangle(a,b,c,shade,transparent){
    const edge=(p,q,x,y)=>(q[0]-p[0])*(y-p[1])-(q[1]-p[1])*(x-p[0]);
    const topLeft=(p,q)=>q[1]<p[1]||(q[1]===p[1]&&q[0]>p[0]);
    let area=edge(a,b,c[0],c[1]);if(Math.abs(area)<1e-8)return;if(area<0){[b,c]=[c,b];area=-area;}
    const x0=Math.max(0,Math.floor(Math.min(a[0],b[0],c[0]))),x1=Math.min(width-1,Math.ceil(Math.max(a[0],b[0],c[0])));
    const y0=Math.max(0,Math.floor(Math.min(a[1],b[1],c[1]))),y1=Math.min(height-1,Math.ceil(Math.max(a[1],b[1],c[1])));
    const tl0=topLeft(b,c),tl1=topLeft(c,a),tl2=topLeft(a,b);
    for(let y=y0;y<=y1;y++)for(let x=x0;x<=x1;x++){
      const e0=edge(b,c,x+.5,y+.5),e1=edge(c,a,x+.5,y+.5),e2=edge(a,b,x+.5,y+.5);
      if(e0<0||e1<0||e2<0||(e0===0&&!tl0)||(e1===0&&!tl1)||(e2===0&&!tl2))continue;
      const q0=e0/area,q1=e1/area,q2=e2/area,j=y*width+x,z=a[2]*q0+b[2]*q1+c[2]*q2;
      if(z<depth[j]-.00001)continue;
      const u=Math.max(0,Math.min(texture.width-1,Math.floor(a[3]*q0+b[3]*q1+c[3]*q2)));
      const v=Math.max(0,Math.min(texture.height-1,Math.floor(a[4]*q0+b[4]*q1+c[4]*q2)));
      const t=(v*texture.width+u)*4,alpha=texture.data[t+3];
      if(!alpha||(transparent?alpha===255:alpha!==255))continue;
      const opacity=alpha/255,k=j*4;
      for(let channel=0;channel<3;channel++)data[k+channel]=Math.round(texture.data[t+channel]*shade*opacity+data[k+channel]*(1-opacity));
      if(!transparent)depth[j]=z;
    }
  }
  faces.forEach(f=>drawFace(f,false));
  const average=f=>f.screen.reduce((s,p)=>s+p[2],0)/f.screen.length;
  faces.sort((a,b)=>average(a)-average(b)).forEach(f=>drawFace(f,true));
  return {width,height,data};
}

if(manifest.models.length!==8||beforeManifest.models.length!==8)throw Error('The comparison requires the eight selected release models.');
const models=manifest.models.map((model,index)=>{
  const previous=beforeManifest.models[index];
  if(previous.asset!==model.asset||previous.runtime.atlas!==model.runtime.atlas)throw Error(`Before/after manifest mismatch: ${model.asset}`);
  const beforeBytes=fs.readFileSync(path.join(beforeRoot,previous.runtime.atlas));
  const afterBytes=fs.readFileSync(path.join(repo,model.runtime.atlas));
  const decode=bytes=>decodePNG('data:image/png;base64,'+bytes.toString('base64'));
  const before=decode(beforeBytes),after=decode(afterBytes);
  if(before.width!==after.width||before.height!==after.height)throw Error(`Atlas dimensions changed: ${model.asset}`);
  if(Buffer.from(before.data).equals(Buffer.from(after.data)))throw Error(`Atlas pixels are still identical; finish the material update first: ${model.asset}`);
  const geometry=geometryBounds([
    ...readOBJ(model.runtime.solid_obj,before.width,before.height),
    ...readOBJ(model.runtime.glass_obj,before.width,before.height)
  ]);
  const scale=model.asset.includes('scale'),missile=model.asset.includes('missile');
  const view=missile?{yaw:-38,pitch:-20}:scale?{yaw:-12,pitch:8}:{yaw:-24,pitch:19};
  return {
    asset:model.asset,label:previous.label||model.asset,geometry,view,before,after,
    atlas:model.runtime.atlas,before_sha256:sha256(beforeBytes),after_sha256:sha256(afterBytes)
  };
});

const W=1520,rowHeight=422,startY=180,H=startY+models.length*rowHeight+66;
const bitmap=new Uint8Array(W*H*4),labels=[],cards=[];
for(let i=0;i<bitmap.length;i+=4)bitmap.set([240,243,246,255],i);
const svg=[`<svg xmlns="http://www.w3.org/2000/svg" width="${W}" height="${H}" viewBox="0 0 ${W} ${H}"><title>材质轻度调整前后对照：离线材质预览</title><rect width="100%" height="100%" fill="#f0f3f6"/><g font-family="Microsoft YaHei,sans-serif">`];
function label(text,x,y,size=21,color='#233449'){
  labels.push({text,x,y,size,color});
  svg.push(`<text x="${x}" y="${y+size}" font-size="${size}" fill="${color}">${esc(text)}</text>`);
}
function fillRect(x,y,width,height,color){
  const rgba=[...color,255];
  for(let yy=y;yy<y+height;yy++)for(let xx=x;xx<x+width;xx++)bitmap.set(rgba,(yy*W+xx)*4);
  svg.push(`<rect x="${x}" y="${y}" width="${width}" height="${height}" fill="rgb(${color.join(',')})"/>`);
}
function placeImage(image,x,y){
  for(let yy=0;yy<image.height;yy++)bitmap.set(image.data.subarray(yy*image.width*4,(yy+1)*image.width*4),((y+yy)*W+x)*4);
  const source='data:image/png;base64,'+encodePNG(image.width,image.height,image.data).toString('base64');
  svg.push(`<image x="${x}" y="${y}" width="${image.width}" height="${image.height}" href="${source}"/>`);
  return source;
}
label('材质轻度调整 · 前后对照',32,18,34);
label('离线材质预览 · 实际 OBJ 顶点 / UV / PNG · 尚未经游戏内验收',34,66,21,'#55677b');
label('每一对使用同一几何、镜头、缩放、背景和光照；右侧附 128 px 缩小观看图。',34,102,19,'#55677b');
label('修改前',34,145,23);
label('修改后 · 轻度降饱和 / 简化花纹',774,145,23);

models.forEach((model,index)=>{
  const rowY=startY+index*rowHeight;
  const mainWidth=556,mainHeight=330,thumbSize=128;
  const mainFrame=panelFrame(model.geometry,mainWidth,mainHeight,model.view);
  const thumbFrame=panelFrame(model.geometry,thumbSize,thumbSize,model.view);
  label(`${String(index+1).padStart(2,'0')}  ${model.label}`,34,rowY+5,24);
  const sides=['before','after'].map((side,column)=>{
    const x=32+column*740,y=rowY+45;
    fillRect(x,y,716,mainHeight,background);
    const main=rasterRuntime(model.geometry,model[side],mainWidth,mainHeight,mainFrame,model.view,background);
    const thumb=rasterRuntime(model.geometry,model[side],thumbSize,thumbSize,thumbFrame,model.view,background);
    const mainSource=placeImage(main,x,y),thumbSource=placeImage(thumb,x+572,y+105);
    label('缩小观看',x+578,y+48,18,'#d8e0e9');
    label('128 px',x+594,y+74,16,'#aebdce');
    return {mainSource,thumbSource};
  });
  cards.push({model,sides});
  label(model.asset,34,rowY+383,16,'#627386');
});
label('预览仅比较材质。透明排序、游戏光照与龙龄缩放仍需在 IntelliJ IDEA 启动的游戏中确认。',34,H-52,19,'#55677b');
svg.push('</g></svg>');
fs.writeFileSync(path.join(root,'comparison.svg'),svg.join(''),'utf8');
fs.writeFileSync(path.join(root,'comparison.png'),encodePNG(W,H,bitmap));

// Match the existing preview's Windows text overlay so Chinese labels also appear in PNG.
const labelData=Buffer.from(JSON.stringify({file:path.join(root,'comparison.png'),labels}),'utf8').toString('base64');
const overlay=`$ErrorActionPreference='Stop';Add-Type -AssemblyName System.Drawing;$spec=[Text.Encoding]::UTF8.GetString([Convert]::FromBase64String('${labelData}'))|ConvertFrom-Json;$stream=New-Object IO.MemoryStream(,[IO.File]::ReadAllBytes($spec.file));$original=[Drawing.Image]::FromStream($stream);$bmp=New-Object Drawing.Bitmap($original);$original.Dispose();$stream.Dispose();$g=[Drawing.Graphics]::FromImage($bmp);$g.TextRenderingHint=[Drawing.Text.TextRenderingHint]::AntiAliasGridFit;foreach($row in $spec.labels){$brush=New-Object Drawing.SolidBrush([Drawing.ColorTranslator]::FromHtml($row.color));$font=New-Object Drawing.Font('Microsoft YaHei',[single]$row.size,[Drawing.FontStyle]::Regular,[Drawing.GraphicsUnit]::Pixel);$g.DrawString([string]$row.text,$font,$brush,[single]$row.x,[single]$row.y);$font.Dispose();$brush.Dispose()};$g.Dispose();$bmp.Save($spec.file,[Drawing.Imaging.ImageFormat]::Png);$bmp.Dispose()`;
execFileSync('powershell.exe',['-NoProfile','-NonInteractive','-ExecutionPolicy','Bypass','-EncodedCommand',Buffer.from(overlay,'utf16le').toString('base64')],{windowsHide:true,stdio:'pipe'});

const html=`<!doctype html>
<html lang="zh-CN"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>材质轻度调整前后对照 · 离线材质预览</title>
<style>
*{box-sizing:border-box}body{margin:0;background:#f0f3f6;color:#233449;font:16px/1.65 "Microsoft YaHei",sans-serif}
main{max-width:1568px;margin:auto;padding:28px}h1{font-size:32px;margin:0 0 6px}h2{font-size:23px;margin:0 0 14px}
p{margin:6px 0;color:#55677b}a{color:#17659b}nav{display:flex;gap:22px;margin:18px 0 28px}
section{padding:22px 0;border-top:1px solid #c5cfd9}.pair{display:grid;grid-template-columns:1fr 1fr;gap:24px}
figure{margin:0;min-width:0}figcaption{font-size:19px;font-weight:600;margin-bottom:8px}
.panel{display:grid;grid-template-columns:minmax(0,1fr) 144px;align-items:center;background:#3b4351;min-height:330px}
.main{display:block;width:100%;height:auto}.small{text-align:center;color:#d8e0e9;font-size:14px}.small img{display:block;width:128px;height:128px;margin:8px auto}.small span{display:block;color:#aebdce}
code{font-size:13px;overflow-wrap:anywhere}details{margin-top:14px;color:#627386;font-size:13px}footer{margin:26px 0 8px}
@media(max-width:900px){main{padding:18px}.panel{grid-template-columns:1fr}.small{padding-bottom:16px}.pair{gap:14px}h1{font-size:27px}}
@media(max-width:560px){.pair{grid-template-columns:1fr}.panel{grid-template-columns:minmax(0,1fr) 128px;min-height:240px}.small img{width:112px;height:112px}.small{padding:0;font-size:12px}h2{font-size:20px}}
</style></head><body><main>
<h1>材质轻度调整 · 前后对照</h1>
<p>离线材质预览 · 实际 OBJ 顶点 / UV / PNG · 尚未经游戏内验收</p>
<p>每一对使用同一几何、镜头、缩放、背景和光照。大图检查材质分面，128 px 图检查缩小观看时的轮廓与花纹。</p>
<nav><a href="comparison.png">完整 PNG 对照</a><a href="comparison.svg">完整 SVG 对照</a></nav>
${cards.map(({model,sides},index)=>`<section><h2>${String(index+1).padStart(2,'0')} ${esc(model.label)}</h2><div class="pair">
${sides.map((side,column)=>`<figure><figcaption>${column?'修改后 · 轻度降饱和 / 简化花纹':'修改前'}</figcaption><div class="panel"><img class="main" src="${side.mainSource}" alt="${esc(model.label)}${column?'修改后':'修改前'}实际 OBJ 材质"><div class="small">缩小观看<span>128 px</span><img src="${side.thumbSource}" alt="同一材质的缩小预览" width="128" height="128"></div></div></figure>`).join('')}
</div><details><summary>材质来源与校验值</summary><p><code>${esc(model.atlas)}</code></p><p>修改前：本目录 before 快照<br>SHA-256 <code>${model.before_sha256}</code></p><p>修改后：生成预览时的正式资源<br>SHA-256 <code>${model.after_sha256}</code></p></details></section>`).join('\n')}
<footer><p>此文件内嵌全部对照图片，可离线打开。预览只比较材质；透明排序、游戏光照与龙龄缩放仍需在 IntelliJ IDEA 启动的游戏中确认。</p></footer>
</main></body></html>`;
fs.writeFileSync(path.join(root,'comparison.html'),html,'utf8');
console.log(JSON.stringify({
  source:'unchanged runtime OBJ and per-corner UV; before snapshot vs current runtime atlas',
  models:models.length,dimensions:[W,H],output:['comparison.png','comparison.svg','comparison.html'],
  atlases:models.map(({asset,before_sha256,after_sha256})=>({asset,before_sha256,after_sha256}))
},null,2));
