// Render the exported runtime OBJ geometry and atlas pixels, not the BBmodel source.
// This creates artwork previews only; it does not launch Minecraft or validate a build.
import fs from 'node:fs';
import path from 'node:path';
import {fileURLToPath} from 'node:url';
import {execFileSync} from 'node:child_process';
import {frameFor,decodePNG,encodePNG} from '../release-0.20.16/source/runtime/preview-core.mjs';
function camera(p,view){const yaw=view.yaw*Math.PI/180,pitch=view.pitch*Math.PI/180,roll=(view.roll||0)*Math.PI/180,x=p[0]*Math.cos(yaw)+p[2]*Math.sin(yaw),z=-p[0]*Math.sin(yaw)+p[2]*Math.cos(yaw),y=p[1]*Math.cos(pitch)-z*Math.sin(pitch);return [x*Math.cos(roll)-y*Math.sin(roll),x*Math.sin(roll)+y*Math.cos(roll),p[1]*Math.sin(pitch)+z*Math.cos(pitch)]}
function project(p,frame,view){const q=camera(p.map((v,i)=>v-frame.center[i]),view);return [frame.cx+q[0]*frame.scale,frame.cy-q[1]*frame.scale,q[2]]}

const root=path.dirname(fileURLToPath(import.meta.url));
const repo=path.resolve(root,'../../..');
const manifest=JSON.parse(fs.readFileSync(path.join(root,process.argv.includes('--stage')?'stage-manifest.json':'manifest.json'),'utf8'));
const esc=value=>String(value).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const title='熵冰龙 · 图1方块晶片重构';
const previewStatus=process.argv.includes('--stage')?'候选导出资源预览，尚未替换正式资源':'导出资源静态预览，尚未游戏验收';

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
const models=manifest.models.map(m=>{
  const bytes=fs.readFileSync(path.join(repo,m.runtime.atlas)),source='data:image/png;base64,'+bytes.toString('base64');
  const texture=decodePNG(source),geometry=geometryBounds([...readOBJ(m.runtime.solid_obj,texture.width,texture.height),...readOBJ(m.runtime.glass_obj,texture.width,texture.height)]);
  const scale=m.asset.includes('scale'),missile=m.asset.includes('missile');
  return {...m,geometry,texture,texture_source:source,view:missile?{yaw:-46,pitch:30,roll:0}:scale?{yaw:-35,pitch:18,roll:-20}:{yaw:-28,pitch:20,roll:135}};
});

function panelFrame(geom,width,height,view,zoom=1){
  const frame=frameFor([geom],width,height,1),min=[Infinity,Infinity],max=[-Infinity,-Infinity];
  for(const f of geom.faces)for(const p of f.p){const q=camera(p.map((v,i)=>v-frame.center[i]),view);for(let i=0;i<2;i++){min[i]=Math.min(min[i],q[i]);max[i]=Math.max(max[i],q[i]);}}
  frame.scale=Math.min(width*.77/Math.max(.01,max[0]-min[0]),height*.83/Math.max(.01,max[1]-min[1]))*zoom;
  frame.cx=width/2-(min[0]+max[0])/2*frame.scale;frame.cy=height/2+(min[1]+max[1])/2*frame.scale;
  return frame;
}

// UVs are interpolated from each exported OBJ corner, including rotated and
// mirrored face mappings. Atlas pixels are nearest-neighbour sampled.
function rasterRuntime(geom,texture,width,height,frame,view,background=[28,39,54],options={}){
  const data=new Uint8ClampedArray(width*height*4),depth=new Float32Array(width*height),mask=new Uint8Array(width*height);depth.fill(-Infinity);
  for(let i=0;i<data.length;i+=4)data.set([...background,255],i);
  const faces=geom.faces.map(f=>{const normal=camera(f.n,view);return {...f,normal,screen:f.p.map(p=>project(p,frame,view))};}).filter(f=>f.normal[2]>.00001);
  function drawFace(face,transparent){
    const v=face.screen.map((p,i)=>[...p,...face.vertexUV[i]]);
    const shade=options.lighting===false?1:.62+.38*Math.max(0,face.normal[0]*-.3+face.normal[1]*.72+face.normal[2]*.65);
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
      mask[j]=1;if(!transparent)depth[j]=z;
    }
  }
  faces.forEach(f=>drawFace(f,false));
  const average=f=>f.screen.reduce((s,p)=>s+p[2],0)/f.screen.length;
  faces.sort((a,b)=>average(a)-average(b)).forEach(f=>drawFace(f,true));
  return {width,height,data,mask};
}

const W=2000,H=1540,bitmap=new Uint8Array(W*H*4),labels=[];
for(let i=0;i<bitmap.length;i+=4)bitmap.set([23,32,45,255],i);
const svg=[`<svg xmlns="http://www.w3.org/2000/svg" width="${W}" height="${H}"><title>${esc(title)}</title><rect width="100%" height="100%" fill="#17202d"/><g font-family="Microsoft YaHei,system-ui,sans-serif">`];
function label(text,x,y,size=21,color='#bad7f5'){if(color==='#55677b')color='#8fa6bd';labels.push({text,x,y,size,color});svg.push(`<text x="${x}" y="${y+size}" font-size="${size}" fill="${color}">${esc(text)}</text>`);}
label(title,32,20,36);
label(previewStatus,34,70,23,'#55677b');
label('实际 OBJ 顶点与 UV + 导出 PNG 材质；各模型独立取景，未模拟龙龄缩放。',34,108,18,'#55677b');
models.forEach((m,index)=>{
  const column=index%4,row=Math.floor(index/4),x=32+column*492,y=162+row*635,w=460,h=390;
  label(m.label||m.asset,x+4,y,23);
  const image=rasterRuntime(m.geometry,m.texture,w,h,panelFrame(m.geometry,w,h,m.view),m.view);
  for(let yy=0;yy<h;yy++)bitmap.set(image.data.subarray(yy*w*4,(yy+1)*w*4),((y+42+yy)*W+x)*4);
  const encoded=encodePNG(w,h,image.data).toString('base64');
  svg.push(`<image x="${x}" y="${y+42}" width="${w}" height="${h}" href="data:image/png;base64,${encoded}"/>`);
  const views=m.asset.includes('scale')?[{yaw:0,pitch:0},{yaw:70,pitch:0},{yaw:180,pitch:0}]:m.asset.includes('missile')?[{yaw:-90,pitch:0},{yaw:0,pitch:0},{yaw:10,pitch:0}]:[{yaw:0,pitch:0,roll:90},{yaw:0,pitch:90},{yaw:10,pitch:80}];
  views.forEach((v,j)=>{const tw=146,th=126,tx=x+j*154,ty=y+444,im=rasterRuntime(m.geometry,m.texture,tw,th,panelFrame(m.geometry,tw,th,v),v);for(let yy=0;yy<th;yy++)bitmap.set(im.data.subarray(yy*tw*4,(yy+1)*tw*4),((ty+yy)*W+tx)*4);svg.push(`<image x="${tx}" y="${ty}" width="${tw}" height="${th}" href="data:image/png;base64,${encodePNG(tw,th,im.data).toString('base64')}"/>`)});
  label(m.asset.includes('scale')?'正面 / 侧面 / 背面':'侧面 / 正轴向 / 近轴向',x+4,y+579,17,'#55677b');
});
label('四款鳞片保持原有随机方式 · 造型以本次选定附图为依据 · 游戏内光照待确认',34,1470,21,'#55677b');
svg.push('</g></svg>');
fs.writeFileSync(path.join(root,'preview.svg'),svg.join(''),'utf8');
fs.writeFileSync(path.join(root,'preview.png'),encodePNG(W,H,bitmap));
const labelData=Buffer.from(JSON.stringify({file:path.join(root,'preview.png'),labels}),'utf8').toString('base64');
const overlay=`$ErrorActionPreference='Stop';Add-Type -AssemblyName System.Drawing;$spec=[Text.Encoding]::UTF8.GetString([Convert]::FromBase64String('${labelData}'))|ConvertFrom-Json;$stream=New-Object IO.MemoryStream(,[IO.File]::ReadAllBytes($spec.file));$original=[Drawing.Image]::FromStream($stream);$bmp=New-Object Drawing.Bitmap($original);$original.Dispose();$stream.Dispose();$g=[Drawing.Graphics]::FromImage($bmp);$g.TextRenderingHint=[Drawing.Text.TextRenderingHint]::AntiAliasGridFit;foreach($row in $spec.labels){$brush=New-Object Drawing.SolidBrush([Drawing.ColorTranslator]::FromHtml($row.color));$font=New-Object Drawing.Font('Microsoft YaHei',[single]$row.size,[Drawing.FontStyle]::Regular,[Drawing.GraphicsUnit]::Pixel);$g.DrawString([string]$row.text,$font,$brush,[single]$row.x,[single]$row.y);$font.Dispose();$brush.Dispose()};$g.Dispose();$bmp.Save($spec.file,[Drawing.Imaging.ImageFormat]::Png);$bmp.Dispose()`;
execFileSync('powershell.exe',['-NoProfile','-NonInteractive','-ExecutionPolicy','Bypass','-EncodedCommand',Buffer.from(overlay,'utf16le').toString('base64')],{windowsHide:true,stdio:'pipe'});

const DATA=models.map(({texture,...m})=>m);
const html=`<!doctype html><html lang="zh-CN"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>${esc(title)}</title><style>
*{box-sizing:border-box}body{margin:0;background:#17202d;color:#bad7f5;font:15px/1.65 "Microsoft YaHei",system-ui,sans-serif}main{max-width:2000px;margin:auto;padding:28px}h1{margin:0 0 6px;font-size:30px}h2{font-size:20px;margin:10px 14px}p{margin:6px 0;color:#8fa6bd}a{color:#83c7fa}.controls{display:flex;gap:14px;align-items:center;flex-wrap:wrap;margin:20px 0;padding:14px;background:#253449;position:sticky;top:0;z-index:1}button,input{font:inherit}.gallery{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:18px}.card{border:1px solid #455c76;border-radius:7px;overflow:hidden;background:#1c2736}canvas{display:block;width:100%;height:430px;touch-action:none;cursor:grab}.links{padding:10px 14px;display:flex;flex-wrap:wrap;gap:12px}.notice{margin:18px 0}@media(max-width:1050px){.gallery{grid-template-columns:repeat(2,minmax(0,1fr))}}@media(max-width:540px){.gallery{grid-template-columns:1fr}}
</style></head><body><main><h1>${esc(title)}</h1><p>导出资源静态预览，尚未游戏验收</p><p>读取正式 OBJ 顶点、逐顶点 UV 与 PNG 材质。拖动可同步旋转，滚轮可缩放。</p><div class="controls"><button id="reset">重置视角</button><button id="front">正面</button><button id="back">背面</button><label>缩放 <input id="zoom" type="range" min="0.6" max="1.6" step="0.05" value="1"></label><label>背景 <select id="background"><option value="28,39,54">深灰</option><option value="205,215,225">浅灰</option></select></label><a href="preview.png">PNG 总览</a><a href="preview.svg">SVG 总览</a></div><p id="loading">正在载入内嵌的正式材质…</p><div class="gallery" id="gallery"></div><p class="notice">四款熵冰鳞每次施放随机选取，同次技能保持同款。各模型独立取景；透明排序、游戏光照与龙龄缩放需在游戏中确认。</p></main><script>
const DATA=${JSON.stringify(DATA).replace(/</g,'\\u003c')};
${[camera,project,frameFor,panelFrame,rasterRuntime].map(f=>f.toString()).join('\n')}
const state={yaw:0,pitch:0,zoom:1,fixed:null,background:[28,39,54]},textures={};let pending=false;
function schedule(){if(pending)return;pending=true;requestAnimationFrame(()=>{pending=false;render()})}
function render(){document.querySelectorAll('canvas').forEach((canvas,index)=>{const m=DATA[index],base=state.fixed||m.view,view={yaw:base.yaw+state.yaw,pitch:Math.max(-85,Math.min(85,base.pitch+state.pitch)),roll:base.roll||0},w=Math.round(canvas.clientWidth),h=Math.round(canvas.clientHeight);if(!w||!h)return;const output=rasterRuntime(m.geometry,textures[index],w,h,panelFrame(m.geometry,w,h,view,state.zoom),view,state.background);canvas.width=w;canvas.height=h;canvas.getContext('2d').putImageData(new ImageData(output.data,w,h),0,0)})}
function reset(fixed){Object.assign(state,{yaw:0,pitch:0,zoom:1,fixed});document.getElementById('zoom').value=1;schedule()}
document.getElementById('reset').onclick=()=>reset(null);document.getElementById('front').onclick=()=>reset({yaw:0,pitch:0});document.getElementById('back').onclick=()=>reset({yaw:180,pitch:0});document.getElementById('zoom').oninput=e=>{state.zoom=Number(e.target.value);schedule()};document.getElementById('background').onchange=e=>{state.background=e.target.value.split(',').map(Number);schedule()};window.addEventListener('resize',schedule);
Promise.all(DATA.map((m,index)=>new Promise((resolve,reject)=>{const img=new Image();img.onload=()=>{const c=document.createElement('canvas');c.width=img.naturalWidth;c.height=img.naturalHeight;const ctx=c.getContext('2d');ctx.drawImage(img,0,0);textures[index]={width:c.width,height:c.height,data:ctx.getImageData(0,0,c.width,c.height).data};resolve()};img.onerror=reject;img.src=m.texture_source}))).then(()=>{document.getElementById('loading').remove();DATA.forEach(m=>{const article=document.createElement('article');article.className='card';const heading=document.createElement('h2');heading.textContent=m.label||m.asset;const canvas=document.createElement('canvas');const links=document.createElement('div');links.className='links';for(const [text,target] of [['可编辑模型',m.model_path],['正式材质','../../../'+m.runtime.atlas]]){const a=document.createElement('a');a.textContent=text;a.href=target;links.appendChild(a)}article.append(heading,canvas,links);document.getElementById('gallery').appendChild(article);let last=null;canvas.addEventListener('pointerdown',e=>{last=[e.clientX,e.clientY];canvas.setPointerCapture(e.pointerId)});canvas.addEventListener('pointermove',e=>{if(!last)return;state.yaw+=(e.clientX-last[0])*.45;state.pitch=Math.max(-70,Math.min(70,state.pitch+(e.clientY-last[1])*.3));last=[e.clientX,e.clientY];schedule()});canvas.addEventListener('pointerup',()=>last=null);canvas.addEventListener('pointercancel',()=>last=null);canvas.addEventListener('wheel',e=>{e.preventDefault();state.zoom=Math.max(.6,Math.min(1.6,state.zoom-e.deltaY*.001));document.getElementById('zoom').value=state.zoom;schedule()},{passive:false})});schedule()}).catch(()=>document.getElementById('loading').textContent='材质载入失败，请查看 PNG 总览。');
</script></body></html>`;
fs.writeFileSync(path.join(root,'preview.html'),html,'utf8');
console.log(JSON.stringify({source:'runtime OBJ and atlas',models:models.length,output:['preview.png','preview.svg','preview.html']}));

export {models,readOBJ,geometryBounds,panelFrame,rasterRuntime,camera,project};
