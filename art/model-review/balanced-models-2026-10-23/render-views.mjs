// Fixed-scale turntables and 64/128px readability from actual exported resources.
import fs from 'node:fs';
import path from 'node:path';
import {fileURLToPath} from 'node:url';
import {models,panelFrame,rasterRuntime} from './render-models.mjs';
import {encodePNG} from '../release-0.20.16/source/runtime/preview-core.mjs';
const here=path.dirname(fileURLToPath(import.meta.url)),out=path.join(here,'views');
fs.mkdirSync(out,{recursive:true});
const summary=[];
for(const m of models){
  const missile=m.asset.includes('missile'),scale=m.asset.includes('scale');
  const views=Array.from({length:12},(_,i)=>({spin:i*30,view:m.view}));
  if(missile)views.push({spin:0,view:{yaw:0,pitch:0}},{spin:0,view:{yaw:10,pitch:0}});
  else if(!scale)views.push({spin:0,view:{yaw:0,pitch:90}},{spin:0,view:{yaw:10,pitch:80}});
  else views.push({spin:0,view:{yaw:90,pitch:0}},{spin:0,view:{yaw:0,pitch:0}});
  const size=192,cols=7,rows=2,w=cols*size,h=rows*size,bytes=new Uint8Array(w*h*4);
  // One frame for every angle: no angle-dependent enlargement of a narrow cross-section.
  const frame=panelFrame(m.geometry,size,size,{yaw:-30,pitch:10});
  frame.scale=Math.min(frame.scale,size*.79/Math.max(...m.dimensions));
  frame.cx=size/2;frame.cy=size/2;frame.center=[8,8,8];
  views.forEach(({spin,view},i)=>{
    const a=spin*Math.PI/180,c=Math.cos(a),s=Math.sin(a);
    const rotate=(p,point)=>{const q=p.map(n=>n-(point?8:0));const r=missile?[q[0]*c-q[1]*s,q[0]*s+q[1]*c,q[2]]:[q[0]*c+q[2]*s,q[1],-q[0]*s+q[2]*c];return r.map(n=>n+(point?8:0))};
    const geom={...m.geometry,faces:m.geometry.faces.map(f=>({...f,p:f.p.map(p=>rotate(p,true)),n:rotate(f.n,false)}))};
    const image=rasterRuntime(geom,m.texture,size,size,frame,view);
    const x=i%cols*size,y=Math.floor(i/cols)*size;
    for(let yy=0;yy<size;yy++)bytes.set(image.data.subarray(yy*size*4,(yy+1)*size*4),((y+yy)*w+x)*4);
  });
  fs.writeFileSync(path.join(out,`${m.asset}-turntable.png`),encodePNG(w,h,bytes));
  for(const resolution of [64,128]){
    const image=rasterRuntime(m.geometry,m.texture,resolution,resolution,panelFrame(m.geometry,resolution,resolution,m.view),m.view);
    fs.writeFileSync(path.join(out,`${m.asset}-${resolution}px.png`),encodePNG(resolution,resolution,image.data));
  }
  summary.push({asset:m.asset,spin_axis:missile?'+Z':'+Y',views,frame,turntable:`views/${m.asset}-turntable.png`,small:[64,128].map(n=>`views/${m.asset}-${n}px.png`)});
}
fs.writeFileSync(path.join(out,'view-settings.json'),JSON.stringify({source:'runtime OBJ/atlas',lighting:'offline diffuse face shading',scaling:'fixed within each turntable',models:summary},null,2)+'\n');
console.log(JSON.stringify({turntables:models.length,readability_images:models.length*2}));
