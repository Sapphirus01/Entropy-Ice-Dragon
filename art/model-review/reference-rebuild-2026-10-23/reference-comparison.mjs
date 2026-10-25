// Analysis-only pairs: unchanged reference pixels and the actual exported OBJ/atlas.
import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import {fileURLToPath} from 'node:url';
import {execFileSync} from 'node:child_process';
import {decodePNG,encodePNG} from '../release-0.20.16/source/runtime/preview-core.mjs';

const root=path.dirname(fileURLToPath(import.meta.url));
const repo=path.resolve(root,'../../..');
const staged=process.argv.includes('--stage');
const manifestFile=path.join(root,staged?'stage-manifest.json':'manifest.json');
if(!fs.existsSync(manifestFile))throw Error(`Export resources first; missing ${manifestFile}`);
// This module also refreshes the ordinary preview from the same exported resources.
const {models,panelFrame,rasterRuntime}=await import('./render-models.mjs');
const hash=bytes=>crypto.createHash('sha256').update(bytes).digest('hex');
const sourceBytes=fs.readFileSync(path.join(root,'approved-reference.png'));
const reference=decodePNG('data:image/png;base64,'+sourceBytes.toString('base64'));
const sourceHash=hash(sourceBytes);
const refs=path.join(root,'refs');
fs.mkdirSync(refs,{recursive:true});
const specs=[
  {asset:'entropy_icicle',name:'01 FROST',crop:[28,112,363,387],exclude:[[28,112,300,142],[327,224,371,379]]},
  {asset:'entropy_chaos_icicle',name:'02 CHAOS',crop:[410,112,739,386],exclude:[[410,112,640,142],[706,203,753,379]]},
  {asset:'entropy_order_missile',name:'03 ORDER',crop:[785,150,1061,380],exclude:[]},
  {asset:'entropy_order_fragment',name:'04 SHARD',crop:[1171,140,1429,387],exclude:[]},
  {asset:'entropy_ice_scale',name:'05 COBALT',crop:[56,545,300,841],exclude:[]},
  {asset:'entropy_ice_scale_opal',name:'06 OPAL',crop:[440,545,688,841],exclude:[]},
  {asset:'entropy_ice_scale_astral',name:'07 ASTRAL',crop:[824,545,1072,841],exclude:[[1069,564,1140,831]]},
  {asset:'entropy_ice_scale_aurora',name:'08 AURORA',crop:[1198,545,1456,841],exclude:[[1447,564,1520,831]]}
];
const background=[28,39,54];
const pageBackground=[23,32,45];
const panelWidth=454,panelHeight=330;
const esc=s=>String(s).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));

function image(width,height,color){
  const data=new Uint8Array(width*height*4);
  for(let i=0;i<data.length;i+=4)data.set([...color,255],i);
  return {width,height,data};
}
function cropImage(source,[left,top,right,bottom]){
  const result=image(right-left,bottom-top,background);
  for(let y=0;y<result.height;y++){
    const start=((top+y)*source.width+left)*4;
    result.data.set(source.data.subarray(start,start+result.width*4),y*result.width*4);
  }
  return result;
}
function excluded(spec,x,y){
  return spec.exclude.some(([left,top,right,bottom])=>x>=left&&x<right&&y>=top&&y<bottom);
}
function approximateBounds(crop,spec){
  // The largest colored component supplies framing only, never a similarity score.
  const {width,height,data}=crop,mask=new Uint8Array(width*height);
  for(let y=0;y<height;y++)for(let x=0;x<width;x++){
    const p=y*width+x,k=p*4,channels=[data[k],data[k+1],data[k+2]];
    if(!excluded(spec,x+spec.crop[0],y+spec.crop[1])&&Math.max(...channels)>70&&Math.max(...channels)-Math.min(...channels)>20)mask[p]=1;
  }
  const queue=new Int32Array(mask.length),seen=new Uint8Array(mask.length);
  let largest=null;
  for(let start=0;start<mask.length;start++){
    if(!mask[start]||seen[start])continue;
    let first=0,last=1,left=width,top=height,right=0,bottom=0;
    queue[0]=start;seen[start]=1;
    while(first<last){
      const p=queue[first++],x=p%width,y=Math.floor(p/width);
      left=Math.min(left,x);top=Math.min(top,y);right=Math.max(right,x+1);bottom=Math.max(bottom,y+1);
      for(let dy=-1;dy<=1;dy++)for(let dx=-1;dx<=1;dx++){
        const xx=x+dx,yy=y+dy;
        if(xx<0||yy<0||xx>=width||yy>=height)continue;
        const next=yy*width+xx;
        if(mask[next]&&!seen[next]){seen[next]=1;queue[last++]=next;}
      }
    }
    if(!largest||last>largest.pixels)largest={pixels:last,bounds:[left,top,right,bottom]};
  }
  if(!largest||largest.pixels<100)throw Error(`Reference framing mask failed: ${spec.asset}`);
  return largest;
}
function referencePanel(crop,spec,bounds){
  const [left,top,right,bottom]=bounds;
  const scale=Math.min(panelWidth*.77/(right-left),panelHeight*.83/(bottom-top));
  const translate=[panelWidth/2-(left+right)*scale/2,panelHeight/2-(top+bottom)*scale/2];
  const result=image(panelWidth,panelHeight,background);
  for(let y=0;y<panelHeight;y++)for(let x=0;x<panelWidth;x++){
    const sx=Math.floor((x+.5-translate[0])/scale),sy=Math.floor((y+.5-translate[1])/scale);
    if(sx<0||sy<0||sx>=crop.width||sy>=crop.height||excluded(spec,sx+spec.crop[0],sy+spec.crop[1]))continue;
    const from=(sy*crop.width+sx)*4,to=(y*panelWidth+x)*4;
    result.data.set(crop.data.subarray(from,from+4),to);
  }
  return {image:result,transform:{scale,translate,rotation_degrees:0,nonuniform_scale:false,sampling:'nearest-neighbour'}};
}
function paste(target,source,x,y){
  for(let row=0;row<source.height;row++)target.data.set(source.data.subarray(row*source.width*4,(row+1)*source.width*4),((y+row)*target.width+x)*4);
}
function pngData(im){return 'data:image/png;base64,'+encodePNG(im.width,im.height,im.data).toString('base64');}

const board=image(2000,1900,pageBackground),labels=[],records=[],cards=[];
function label(text,x,y,size=20,color='#bad7f5'){labels.push({text,x,y,size,color});}
label('唯一参考 / 实际导出资源',32,20,34);
label('固定参考对照：相同面板与留白规则，仅等比缩放和平移；参考插画与模型灯光不同。',34,72,20,'#9bb0c7');
label(staged?'右侧：暂存 OBJ + PNG 图集，尚未作为正式资源应用。':'右侧：正式 OBJ + PNG 图集的离线渲染，尚未进行游戏验收。',34,104,18,'#9bb0c7');
for(let i=0;i<specs.length;i++){
  const spec=specs[i],model=models.find(m=>m.asset===spec.asset);
  if(!model)throw Error(`Missing exported model ${spec.asset}`);
  const crop=cropImage(reference,spec.crop),raw=encodePNG(crop.width,crop.height,crop.data);
  fs.writeFileSync(path.join(refs,spec.asset+'.png'),raw);
  const approximate=approximateBounds(crop,spec);
  const ref=referencePanel(crop,spec,approximate.bounds);
  const frame=panelFrame(model.geometry,panelWidth,panelHeight,model.view);
  const current=rasterRuntime(model.geometry,model.texture,panelWidth,panelHeight,frame,model.view,background);
  const x=32+(i%2)*982,y=146+Math.floor(i/2)*420;
  label(spec.name+'  /  '+spec.asset,x,y,21);
  label('REFERENCE · 原图局部',x+10,y+36,17,'#9bb0c7');
  label(staged?'EXPORTED · 暂存模型':'EXPORTED · 当前模型',x+478,y+36,17,'#9bb0c7');
  paste(board,ref.image,x,y+65);paste(board,current,x+476,y+65);
  const referenceData=pngData(ref.image),currentData=pngData(current);
  const runtimeFiles=Object.fromEntries(Object.entries(model.runtime).filter(([key,value])=>['solid_obj','glass_obj','atlas'].includes(key)&&typeof value==='string').map(([key,value])=>[key,{path:value,sha256:hash(fs.readFileSync(path.join(repo,value)))}]));
  records.push({asset:spec.asset,reference_crop:spec.crop,raw_crop:'refs/'+spec.asset+'.png',raw_crop_sha256:hash(raw),excluded_annotation_rectangles:spec.exclude,approximate_reference_bounds:approximate.bounds,reference_transform:ref.transform,panel_size:[panelWidth,panelHeight],inner_fit_fraction:[.77,.83],actual_camera:model.view,actual_frame:frame,runtime:runtimeFiles});
  cards.push(`<article><h2>${esc(spec.name)}</h2><p class="asset">${esc(spec.asset)}</p><div class="pair"><figure><figcaption>REFERENCE · 原图局部</figcaption><img src="${referenceData}" width="${panelWidth}" height="${panelHeight}" alt="${esc(spec.name)} approved reference crop"></figure><figure><figcaption>EXPORTED · ${staged?'暂存模型':'当前模型'}</figcaption><img src="${currentData}" width="${panelWidth}" height="${panelHeight}" alt="${esc(spec.name)} actual exported OBJ and atlas render"></figure></div><p class="camera">模型视角 yaw ${model.view.yaw}° / pitch ${model.view.pitch}° / roll ${model.view.roll||0}°</p></article>`);
}
label('左侧保留原物件像素，只在面板中遮去标题/灰色侧影插图；原始裁切与坐标保存在 refs/ 和 provenance.json。',34,1832,18,'#9bb0c7');
label('每件分别取景，画面大小不表示游戏中的相对尺寸。不提供相似度评分；深度与不可见面依据原尺寸推定。',34,1860,18,'#9bb0c7');
const pngFile=path.join(root,'reference-comparison.png');
fs.writeFileSync(pngFile,encodePNG(board.width,board.height,board.data));
const labelData=Buffer.from(JSON.stringify({file:pngFile,labels}),'utf8').toString('base64');
const overlay=`$ErrorActionPreference='Stop';Add-Type -AssemblyName System.Drawing;$spec=[Text.Encoding]::UTF8.GetString([Convert]::FromBase64String('${labelData}'))|ConvertFrom-Json;$stream=New-Object IO.MemoryStream(,[IO.File]::ReadAllBytes($spec.file));$original=[Drawing.Image]::FromStream($stream);$bmp=New-Object Drawing.Bitmap($original);$original.Dispose();$stream.Dispose();$g=[Drawing.Graphics]::FromImage($bmp);$g.TextRenderingHint=[Drawing.Text.TextRenderingHint]::AntiAliasGridFit;foreach($row in $spec.labels){$brush=New-Object Drawing.SolidBrush([Drawing.ColorTranslator]::FromHtml($row.color));$font=New-Object Drawing.Font('Microsoft YaHei',[single]$row.size,[Drawing.FontStyle]::Regular,[Drawing.GraphicsUnit]::Pixel);$g.DrawString([string]$row.text,$font,$brush,[single]$row.x,[single]$row.y);$font.Dispose();$brush.Dispose()};$g.Dispose();$bmp.Save($spec.file,[Drawing.Imaging.ImageFormat]::Png);$bmp.Dispose()`;
execFileSync('powershell.exe',['-NoProfile','-NonInteractive','-ExecutionPolicy','Bypass','-EncodedCommand',Buffer.from(overlay,'utf16le').toString('base64')],{windowsHide:true,stdio:'pipe'});
const provenance={reference_source:'approved-reference.png',reference_source_sha256:sourceHash,reference_size:[reference.width,reference.height],resource_stage:staged?'staged':'applied',method:'Paired panels with the same inner fit fractions. Reference pixels are cropped and uniformly scaled/translated with nearest-neighbour sampling. Fixed annotation rectangles are omitted only from the analysis panels. No artwork recoloring, deformation, perspective fitting, texture projection, or similarity scoring.',framing_mask:'Approximate largest 8-connected colored component: maximum RGB > 70 and max(RGB)-min(RGB) > 20 after fixed annotation exclusions. Used only to estimate the 2D framing bounds; not shown as a silhouette and not used for a fidelity score.',lighting:'Reference illustration lighting differs from the offline OBJ directional lighting. Reference depth and unseen surfaces are not known.',records};
fs.writeFileSync(path.join(refs,'provenance.json'),JSON.stringify(provenance,null,2)+'\n');
const html=`<!doctype html><html lang="zh-CN"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>唯一参考 / 实际导出资源</title><style>
*{box-sizing:border-box}body{margin:0;background:#17202d;color:#bad7f5;font:16px/1.65 "Microsoft YaHei",sans-serif}main{max-width:2000px;margin:auto;padding:30px}h1{margin:0 0 10px;font-size:32px}p{margin:6px 0;color:#9bb0c7}a{color:#9cddff}.links{display:flex;flex-wrap:wrap;gap:22px;margin:18px 0}.gallery{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:24px}article{background:#1c2736;border:1px solid #42566e;border-radius:5px;padding:17px}h2{font-size:23px;line-height:1.2;margin:0 0 5px}.asset{font-size:14px;margin-bottom:14px}.pair{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:18px}figure{margin:0}figcaption{font-size:14px;color:#a7c1d8;padding:0 5px 8px}img{width:100%;height:auto;display:block;image-rendering:pixelated}.camera{font-size:13px;margin-top:12px}details{margin:24px 0;padding:15px;border:1px solid #42566e}summary{cursor:pointer;color:#c6def2}code{font-size:13px}footer{margin:24px 0}@media(max-width:1250px){.gallery{grid-template-columns:1fr}}@media(max-width:600px){main{padding:16px}h1{font-size:26px}article{padding:12px}.pair{gap:8px}figcaption{font-size:11px}.asset{font-size:12px}.camera{font-size:12px}}
</style></head><body><main><h1>唯一参考 / 实际导出资源</h1><p>固定参考对照：相同面板与留白规则，仅等比缩放和平移；参考插画与模型灯光不同。</p><p>${staged?'右侧是暂存 OBJ 与 PNG 图集，尚未作为正式资源应用。':'右侧是正式 OBJ 与 PNG 图集的离线渲染，尚未进行游戏验收。'}</p><nav class="links"><a href="approved-reference.png">完整参考图</a><a href="reference-comparison.png">对照 PNG</a><a href="preview.html">旋转实际模型</a><a href="refs/provenance.json">裁切与取景记录</a></nav><div class="gallery">${cards.join('')}</div><details><summary>对照方法与边界</summary><p>参考画面仅使用 approved-reference.png 的原像素。八张原始裁切保存在 refs/；为了避免标题文字与灰色侧影插图干扰观看，在分析面板中遮去的固定矩形已逐一记录。</p><p>近似颜色连通区域仅用于确定参考物件的取景框。参考和实际模型分别等比适配相同的 77% 面板宽度 / 83% 面板高度边界，没有非等比缩放、二维变形、透视匹配或参考图投影贴图。</p><p>没有提供相似度分数或轮廓叠加。单张概念参考不能确定完整深度与不可见面；这些部分受原批准尺寸约束。各模型独立取景，面板大小不表示游戏中的相对尺寸。</p></details><footer><p>这些图片用于检查造型、分面与色区；游戏中的资源加载、朝向、缩放和灯光需要在 IntelliJ IDEA 启动客户端后确认。</p></footer></main></body></html>`;
fs.writeFileSync(path.join(root,'reference-comparison.html'),html,'utf8');
console.log(JSON.stringify({comparison:'reference-comparison.png',html:'reference-comparison.html',provenance:'refs/provenance.json',pairs:records.length,stage:provenance.resource_stage}));
