import fs from 'node:fs';
import path from 'node:path';
import {fileURLToPath} from 'node:url';
import {rot,modelGeometry,camera,project,gridLines,rasterScene,decodePNG,encodePNG}
  from '../release-0.20.16/source/runtime/preview-core.mjs';
const here=path.dirname(fileURLToPath(import.meta.url));
const data={};
for(const name of ['entropy_chaos_vane','entropy_exile_corner']){
  const bbmodel=JSON.parse(fs.readFileSync(path.join(here,name,'model.bbmodel'),'utf8'));
  data[name]={geometry:modelGeometry({bbmodel},false),textures:bbmodel.textures};
}
function smooth(t){t=Math.max(0,Math.min(1,t));return t*t*t*(10+t*(-15+6*t));}
function spring(t){t=Math.max(0,t);return 1-Math.exp(-6*t)*(Math.cos(9*t)+2/3*Math.sin(9*t));}
function scene(exile,age,retirement,time){
  const name=exile?'entropy_exile_corner':'entropy_chaos_vane',original=data[name].geometry;
  const faces=[];
  function add(scale,angles,offset){
    for(const face of original.faces){
      const transform=(point,normal=false)=>{
        let p=normal?point:point.map(v=>(v-8)*scale);
        for(const a of angles)p=rot(p,a);
        return normal?p:p.map((v,i)=>v+offset[i]*16);
      };
      faces.push({...face,p:face.p.map(p=>transform(p)),n:transform(face.n,true)});
    }
  }
  if(!exile){
    const born=smooth(age/6),retire=smooth(retirement/7),visibility=born*(1-retire);
    for(let i=0;i<6;i++){
      const row=Math.floor(i/3),phase=(i%3)*Math.PI*2/3+row*Math.PI/3;
      const deploy=spring(Math.max(0,age-row*1.1)/6);
      const radius=(.32+.20*deploy+row*.07+Math.sin(time*.20+row*Math.PI)*.012*born)*(1-retire*.22);
      const z=.08+row*.29+deploy*.12-retire*.22;
      add(.67*visibility,[[0,84*(1-deploy)+retire*86,0],[22-10*deploy,0,0],[0,0,-phase*180/Math.PI]],
        [Math.sin(phase)*radius,Math.cos(phase)*radius,z]);
    }
  }else{
    for(let f=0;f<3;f++){
      const align=smooth((age-f*4)/14),separate=spring(Math.max(0,age-11-f*2)/15);
      const fold=smooth((retirement-(2-f)*1.3)/7),visible=smooth(age/5)*(1-smooth((retirement-4)/7));
      const wave=Math.sin(time*.22-f*.9)*.016*smooth((age-28)/6)*(1-fold);
      const radius=(.35+f*.15)*(.68+.32*separate)*(1-fold*.15)+wave;
      const z=.08+(.20+f*.40)*separate*(1-fold);
      const angle=(f-1)*27*(1-align)+fold*(f-1)*12;
      for(let c=0;c<4;c++){
        // Transform the local V, then its radial translation, then the frame orientation.
        const points={faces:[]};
        for(const face of original.faces){
          function transform(p,normal=false){
            let q=normal?p:p.map(v=>(v-8)*radius*1.04*visible);
            q=rot(q,[fold*82,0,0]);if(!normal)q[1]+=radius*16;
            q=rot(q,[0,0,-c*90]);q=rot(q,[0,(1-align)*(f-1)*13,0]);q=rot(q,[0,0,angle]);
            if(!normal)q[2]+=z*16;return q;
          }
          faces.push({...face,p:face.p.map(p=>transform(p)),n:transform(face.n,true)});
        }
      }
    }
  }
  return {faces,bounds:{min:[-17,-17,-4],max:[17,17,24]}};
}
const textures={};
for(const part of Object.values(data))for(const texture of part.textures)textures[texture.uuid]=decodePNG(texture.source);
const w=360,h=310,full=new Uint8Array(w*4*h*2*4);
for(let row=0;row<2;row++)for(let col=0;col<4;col++){
  const age=(row?[4,14,34,45]:[1,4,24,24])[col],end=col===3?(row?6:3):0;
  const frame={center:[0,0,8],scale:7.0,cx:w/2,cy:h/2};
  const image=rasterScene(scene(Boolean(row),age,end,age),textures,w,h,frame,{yaw:28,pitch:10},1,{background:[16,23,39]});
  for(let y=0;y<h;y++)full.set(image.data.subarray(y*w*4,(y+1)*w*4),((row*h+y)*w*4+col*w)*4);
}
fs.writeFileSync(path.join(here,'sequence.png'),encodePNG(w*4,h*2,full));
const js=[rot,camera,project,gridLines,rasterScene,smooth,spring,scene].map(f=>f.toString()).join('\n');
const html=`<!doctype html><html lang="zh"><meta charset="utf-8"><title>吐息模型离线演出预览</title>
<style>body{background:#101727;color:#c6daf2;font:16px system-ui;margin:24px}canvas{width:min(46vw,600px);background:#101727;border:1px solid #30465f}label{margin-right:20px}input{width:40vw}small{display:block;max-width:900px;line-height:1.6}button{padding:6px 16px}h1{font-size:24px}</style>
<h1>熵乱导流晶片 / 熵逐菱形框</h1><small>实际新模型与正式材质的离线位置演示。左：六片导流片；右：三层×四个角段。仅演示独立模型，不含游戏龙体、粒子、透视镜头、网络延迟或真实游戏光照。</small>
<p><button id="play">暂停</button> <input id="time" type="range" min="0" max="101" step=".1" value="0"> <span id="readout"></span></p>
<canvas id="chaos" width="480" height="380"></canvas> <canvas id="exile" width="480" height="380"></canvas>
<p>0–30 tick：蓄力与展开；30–90 tick：引导；90–101 tick：收尾。熵乱实际施法仍为2 tick，导流片在开喷初段完成展开。</p>
<script>const data=${JSON.stringify(data)};${js}
const textures={};let playing=true,clock=0,last=performance.now(),lastDraw=0;
async function init(){for(const p of Object.values(data)){for(const t of p.textures){let img=new Image();img.src=t.source;await img.decode();let c=document.createElement('canvas');c.width=img.width;c.height=img.height;let ctx=c.getContext('2d');ctx.drawImage(img,0,0);textures[t.uuid]={width:c.width,height:c.height,data:ctx.getImageData(0,0,c.width,c.height).data,translucent:false}}}
requestAnimationFrame(tick)}
document.getElementById('play').onclick=()=>{playing=!playing;document.getElementById('play').textContent=playing?'暂停':'播放'};
document.getElementById('time').oninput=e=>{playing=false;clock=+e.target.value;document.getElementById('play').textContent='播放';draw()};
function draw(){const t=clock,age=Math.min(t,90),end=Math.max(0,t-90);
for(const [id,exile] of [['chaos',false],['exile',true]]){let c=document.getElementById(id),im=rasterScene(scene(exile,age,end,t),textures,c.width,c.height,{center:[0,0,8],scale:9,cx:c.width/2,cy:c.height/2},{yaw:28,pitch:10},1,{background:[16,23,39]});c.getContext('2d').putImageData(new ImageData(im.data,c.width,c.height),0,0)}
document.getElementById('time').value=t;document.getElementById('readout').textContent=(t/20).toFixed(2)+' 秒';}
function tick(now){if(playing)clock=(clock+(now-last)/50)%101;last=now;if(now-lastDraw>50){draw();lastDraw=now}requestAnimationFrame(tick)}init();</script></html>`;
fs.writeFileSync(path.join(here,'preview.html'),html);
console.log('Wrote offline sequence.png and self-contained preview.html');
