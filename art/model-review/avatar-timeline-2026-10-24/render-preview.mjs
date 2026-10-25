// Offline source-art preview. This is not a Minecraft render or gameplay acceptance test.
import fs from 'node:fs';
import path from 'node:path';
import {fileURLToPath} from 'node:url';
import {rot,modelGeometry,camera,project,gridLines,rasterScene,decodePNG,encodePNG}
  from '../release-0.20.16/source/runtime/preview-core.mjs';

const here=path.dirname(fileURLToPath(import.meta.url));
const data={};
for(const [name,source] of Object.entries({
  core:'entropy_timeline_core/model.bbmodel',
  prong:'entropy_timeline_prong/model.bbmodel',
  crack:'entropy_avatar_crack/model.bbmodel',
  fragment:'../release-0.20.23/models/entropy_order_fragment/model.bbmodel'
})){
  const bbmodel=JSON.parse(fs.readFileSync(path.resolve(here,source),'utf8'));
  data[name]={geometry:modelGeometry({bbmodel},false),textures:bbmodel.textures};
}
const textures={};
for(const part of Object.values(data))for(const texture of part.textures)textures[texture.uuid]=decodePNG(texture.source);

function smooth(t){t=Math.max(0,Math.min(1,t));return t*t*t*(10+t*(-15+6*t));}
function spring(t){t=Math.max(0,t);return 1-Math.exp(-6*t)*(Math.cos(9*t)+2/3*Math.sin(9*t));}
// Operation lists are applied from model-local coordinates outwards, as in PoseStack.
function addPart(faces,name,operations){
  for(const face of data[name].geometry.faces){
    const transform=(point,normal=false)=>{
      let p=normal?[...point]:point.map(v=>v-8);
      for(const op of operations){
        if(op[0]==='r')p=rot(p,op.slice(1));
        if(op[0]==='s')p=p.map((v,i)=>normal?v/(op[i+1]||1):v*op[i+1]);
        if(op[0]==='t'&&!normal)p=p.map((v,i)=>v+op[i+1]*16);
      }
      if(normal){const length=Math.hypot(...p)||1;return p.map(v=>v/length);}
      return p;
    };
    faces.push({...face,p:face.p.map(p=>transform(p)),n:transform(face.n,true)});
  }
}
function crystal(faces,gap,angle,high,operations){
  addPart(faces,'core',operations);
  for(const side of [-1,1]){
    const ops=[];
    if(side<0)ops.push(['r',0,180,0]);
    ops.push(['r',0,0,-side*angle],['t',side*gap,high?side*.018:0,0],...operations);
    addPart(faces,'prong',ops);
  }
}
function imprint(faces,progress,visibility,split,squeeze,operations=[]){
  const gather=smooth((progress-.25)/.7),lock=spring(Math.max(0,progress-.78)/.22);
  for(let i=0;i<3;i++){
    const angle=i*Math.PI/2+Math.PI/4+(1-gather)*2.4;
    const radius=.23+.31*(1-gather)-.025*lock+split*.28-squeeze;
    const size=.50*visibility*smooth(progress*5);
    addPart(faces,'fragment',[
      ['s',size,size,size],['r',0,75*(1-gather)+split*(i-1)*75,0],
      ['r',0,0,(Math.PI/2-angle+(1-gather)*.65)*180/Math.PI],
      ['t',Math.sin(angle)*radius,Math.cos(angle)*radius,(i-1)*.12*(1-gather)],...operations
    ]);
  }
}
function scene(mode,value,clock=0){
  const faces=[];
  if(mode==='timeline-cast'){
    const p=value,open=spring(Math.max(0,p-.25)/.75),size=.85*1.3*smooth(p*5);
    crystal(faces,.025+.12*open,-18*open,false,[['s',size,size,size],['r',0,75*(1-smooth(p)),0]]);
  }else if(mode==='timeline-live'){
    const formation=value,phase=clock*.065+.8,open=spring(formation*1.1);
    const gap=.08+.035*open+Math.sin(phase)*.008*formation,size=.85*formation;
    crystal(faces,gap,(1-open)*35,false,[['s',size,size,size],
      ['r',0,0,Math.sin(phase)*3*formation],['r',0,70*(1-formation),0]]);
  }else if(mode.startsWith('timeline-')){
    const age=value,consume=mode==='timeline-consume',duration=consume?8:10;
    const fold=smooth(age/duration),size=.85*(1-smooth((age-2)/(duration-2)));
    let gap,angle;
    if(consume){
      const squeeze=smooth(age/1.5),fracture=smooth((age-1.5)/4.5);
      gap=.11*(1-squeeze)+fracture*.40;angle=fracture*70;
    }else{
      gap=.11*(1-fold);angle=mode==='timeline-selected'?-16*Math.sin(fold*Math.PI):-12*fold;
    }
    crystal(faces,gap,angle,false,[['s',size,size,size]]);
  }else if(mode==='avatar-cast'){
    imprint(faces,value,1,0,0);
  }else if(mode==='avatar-start'){
    const age=value,finish=smooth(age/5),visibility=1-smooth(age/8);
    imprint(faces,1,visibility,0,.06*Math.sin(finish*2*Math.PI)*Math.exp(-finish*3),
      [['t',0,0,-.35*finish]]);
  }else if(mode==='avatar-hit'){
    const age=value,press=Math.sin(Math.min(1,age/4)*Math.PI)*.11;
    const show=smooth(age/1.3)*(1-smooth((age-3)/5)),size=(.8+.5*.5)*show;
    addPart(faces,'crack',[
      ['s',size,size,size*(1-press*2)],['r',0,0,10*Math.sin(age*.7)*Math.exp(-age/2)],
      ['t',0,0,-press]
    ]);
  }else if(mode==='avatar-stack'){
    const age=value,fade=1-smooth(age/9),size=.32*fade*smooth(age/2);
    addPart(faces,'fragment',[['s',size,size,size],['r',0,180*age/9,0],['t',.25*fade,0,0]]);
  }else if(mode==='avatar-end'){
    const age=value,appear=smooth(age/2),split=smooth((age-3)/7),fade=1-smooth((age-7)/7);
    imprint(faces,1,appear*fade,split*(1+.5*.15),.06*Math.sin(Math.min(1,age/4)*Math.PI));
  }
  return {faces,bounds:{min:[-18,-18,-8],max:[18,18,8]}};
}

// A compact bitmap alphabet keeps the static sheet reproducible without font dependencies.
const font={
  A:['01110','10001','10001','11111','10001','10001','10001'],B:['11110','10001','10001','11110','10001','10001','11110'],
  C:['01111','10000','10000','10000','10000','10000','01111'],D:['11110','10001','10001','10001','10001','10001','11110'],
  E:['11111','10000','10000','11110','10000','10000','11111'],F:['11111','10000','10000','11110','10000','10000','10000'],
  G:['01111','10000','10000','10111','10001','10001','01111'],H:['10001','10001','10001','11111','10001','10001','10001'],
  I:['11111','00100','00100','00100','00100','00100','11111'],J:['00111','00010','00010','00010','10010','10010','01100'],
  K:['10001','10010','10100','11000','10100','10010','10001'],L:['10000','10000','10000','10000','10000','10000','11111'],
  M:['10001','11011','10101','10101','10001','10001','10001'],N:['10001','11001','10101','10011','10001','10001','10001'],
  O:['01110','10001','10001','10001','10001','10001','01110'],P:['11110','10001','10001','11110','10000','10000','10000'],
  Q:['01110','10001','10001','10001','10101','10010','01101'],R:['11110','10001','10001','11110','10100','10010','10001'],
  S:['01111','10000','10000','01110','00001','00001','11110'],T:['11111','00100','00100','00100','00100','00100','00100'],
  U:['10001','10001','10001','10001','10001','10001','01110'],V:['10001','10001','10001','10001','10001','01010','00100'],
  W:['10001','10001','10001','10101','10101','11011','10001'],X:['10001','10001','01010','00100','01010','10001','10001'],
  Y:['10001','10001','01010','00100','00100','00100','00100'],Z:['11111','00001','00010','00100','01000','10000','11111'],
  '0':['01110','10001','10011','10101','11001','10001','01110'],'1':['00100','01100','00100','00100','00100','00100','01110'],
  '2':['01110','10001','00001','00010','00100','01000','11111'],'3':['11110','00001','00001','01110','00001','00001','11110'],
  '4':['00010','00110','01010','10010','11111','00010','00010'],'5':['11111','10000','10000','11110','00001','00001','11110'],
  '6':['01110','10000','10000','11110','10001','10001','01110'],'7':['11111','00001','00010','00100','01000','01000','01000'],
  '8':['01110','10001','10001','01110','10001','10001','01110'],'9':['01110','10001','10001','01111','00001','00001','01110'],
  '-':['00000','00000','00000','11111','00000','00000','00000'],'/':['00001','00001','00010','00100','01000','10000','10000'],
  '.':['00000','00000','00000','00000','00000','00100','00100'],':':['00000','00100','00100','00000','00100','00100','00000'],
  '+':['00000','00100','00100','11111','00100','00100','00000'],'%':['11001','11010','00100','01000','10110','00110','00000']
};
function text(pixels,width,label,x,y,size,color){
  for(const char of label.toUpperCase()){
    const glyph=font[char];
    if(glyph)for(let row=0;row<7;row++)for(let col=0;col<5;col++)if(glyph[row][col]==='1'){
      for(let a=0;a<size;a++)for(let b=0;b<size;b++){
        const index=((y+row*size+a)*width+x+col*size+b)*4;
        pixels[index]=color[0];pixels[index+1]=color[1];pixels[index+2]=color[2];pixels[index+3]=255;
      }
    }
    x+=6*size;
  }
}
const frames=[
  ['TIMELINE / PREPARE','CAST 25%','timeline-cast',.25],
  ['TIMELINE / ASSEMBLE','CAST 70%','timeline-cast',.70],
  ['TIMELINE / BIRTH','UNFOLD + REBOUND','timeline-live',.58],
  ['TIMELINE / IDLE','SMALL FLOAT + OPEN GAP','timeline-live',1],
  ['TIMELINE / CLAMP','CONSUMED +1.5 TICK','timeline-consume',1.5],
  ['TIMELINE / FRACTURE','CONSUMED +3.6 TICK','timeline-consume',3.6],
  ['TIMELINE / CLOSE','EXPIRY OR REPLACEMENT','timeline-end',3.6],
  ['TIMELINE / SELECTED','LETHAL ESCAPE BRANCH','timeline-selected',3.6],
  ['AVATAR / GATHER','CAST 25%','avatar-cast',.25],
  ['AVATAR / ALIGN','CAST 65%','avatar-cast',.65],
  ['AVATAR / OPEN DIAMOND','CAST COMPLETE','avatar-cast',1],
  ['AVATAR / DRAW IN','SUCCESS +2 TICK','avatar-start',2],
  ['AVATAR / HIT CRACK','ABSORBED HIT +2 TICK','avatar-hit',2],
  ['AVATAR / STACK CHIP','ACTUAL STACK +2 TICK','avatar-stack',2],
  ['AVATAR / PRESS','SETTLEMENT +2.5 TICK','avatar-end',2.5],
  ['AVATAR / UNLOCK','SETTLEMENT +8 TICK','avatar-end',8]
];
const w=384,h=290,header=96,footer=48,width=w*4,height=header+h*4+footer;
const full=new Uint8Array(width*height*4);
for(let k=0;k<full.length;k+=4)full.set([11,18,31,255],k);
text(full,width,'ENTROPY ICE DRAGON / AVATAR + TIMELINE',24,18,3,[182,216,244]);
text(full,width,'OFFLINE MODEL MOTION ONLY / NO DRAGON BODY / NOT A GAME RENDER',24,53,2,[130,157,183]);
text(full,width,'ACTUAL BBMODELS + EXISTING TEXTURE / ILLUSTRATIVE CAMERA AND ENLARGEMENT',24,75,1,[118,146,173]);
for(let i=0;i<frames.length;i++){
  const [title,sub,mode,value]=frames[i],row=Math.floor(i/4),col=i%4;
  const timeline=mode.startsWith('timeline'),zoom=timeline?19:12;
  const image=rasterScene(scene(mode,value,30),textures,w,h,
    {center:[0,0,0],scale:zoom,cx:w/2,cy:h*.58},{yaw:22,pitch:8},1,{background:[17,26,43]});
  for(let y=0;y<h-3;y++)full.set(image.data.subarray(y*w*4,(y+1)*w*4),((header+row*h+y)*width+col*w)*4);
  text(full,width,title,col*w+14,header+row*h+14,2,[173,207,240]);
  text(full,width,sub,col*w+14,header+row*h+36,1,[123,156,182]);
}
text(full,width,'THE ORIGINAL SWAYING AVATAR SHELL IS PRESERVED AND IS NOT SHOWN HERE.',24,header+h*4+14,2,[150,181,207]);
fs.writeFileSync(path.join(here,'sequence.png'),encodePNG(width,height,full));

const functions=[rot,camera,project,gridLines,rasterScene,smooth,spring,addPart,crystal,imprint,scene].map(f=>f.toString()).join('\n');
const html=`<!doctype html>
<html lang="zh-CN"><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>熵冰化身 / 熵冰时线 · 独立模型离线预览</title>
<style>
:root{color-scheme:dark}*{box-sizing:border-box}body{margin:0;background:#0b121f;color:#c8dcf0;font:16px/1.65 system-ui,sans-serif}
main{max-width:1320px;margin:auto;padding:28px}h1{font-size:27px;line-height:1.35;margin:0 0 10px}p{margin:9px 0}.notice{border:1px solid #466486;background:#15253a;padding:13px 18px;border-radius:10px}
.controls{display:flex;gap:14px;align-items:center;flex-wrap:wrap;margin:22px 0}button,select{font:inherit;background:#203653;color:#e0efff;border:1px solid #557797;border-radius:6px;padding:7px 12px}input{accent-color:#79c9f4}#scrub{flex:1;min-width:200px}.stage{display:grid;grid-template-columns:1fr 1fr;gap:20px}article{background:#111a2b;border:1px solid #304760;border-radius:12px;overflow:hidden}h2{font-size:19px;padding:12px 18px;margin:0;background:#18263b}canvas{width:100%;height:auto;display:block;image-rendering:auto}.caption{min-height:80px;padding:12px 18px;color:#adc5dd}.small{font-size:14px;color:#94aec8}details{margin-top:20px;background:#111d30;padding:14px 18px;border-radius:8px}summary{cursor:pointer}li{margin:5px 0}.row{display:flex;gap:24px;flex-wrap:wrap}@media(max-width:850px){.stage{grid-template-columns:1fr}main{padding:16px}}
</style><main>
<h1>熵冰化身 / 熵冰时线：独立模型演出</h1>
<p class="notice"><strong>离线模型预览，非游戏实录。</strong>使用本次实际 Blockbench 模型与已有像素材质，展示模型本身的位移、旋转、收缩和弹性曲线。保留的化身摆动虚影、时线小龙、真实角色尺度、第一人称隐藏规则、网络同步与游戏光照均未在这里模拟。</p>
<div class="controls"><button id="play">暂停</button><label>演出 <select id="mode"><option value="cast">蓄力与生成</option><option value="consume">分支消耗 / 承伤霜裂</option><option value="end">自然收尾 / 化身结算</option><option value="escape">致命逃生分支 / 获得熵冰</option></select></label><input id="scrub" aria-label="演出时间" type="range" min="0" max="90" step=".05" value="0"><span id="time">0.00 秒</span></div>
<div class="row small"><label>镜头方位 <input id="yaw" type="range" min="-150" max="150" value="22"></label><label>播放速度 <select id="speed"><option value="1">正常</option><option value="0.4">0.4 倍</option><option value="0.15">0.15 倍</option></select></label><span>拖动进度条可逐帧检查；两窗采用各自的演示放大倍率。</span></div>
<section class="stage"><article><h2>时线 · 中央短晶与两片分叉</h2><canvas id="timeline" width="520" height="410"></canvas><div class="caption" id="timelineCaption"></div></article><article><h2>化身 · 开口晶印与瞬时霜裂</h2><canvas id="avatar" width="520" height="410"></canvas><div class="caption" id="avatarCaption"></div></article></section>
<details open><summary>预览范围与动作对应</summary><ul>
<li>蓄力演示采用 60 tick 基础时间。实际施法速度加成由客户端施法进度读取，游戏中无需等完固定预览时长。</li>
<li>时线：分叉预备展开；生成后弹性张开并轻摆；消耗时先合拢，再分离；自然到期与替换时柔和闭合；被选中的逃生分支向中轴合一。</li>
<li>化身：三枚现有碎片旋转汇聚，形成开口晶印；成功后轻压回弹并收进身体。承伤霜裂持续 8 tick，实际增加熵冰时翻出一枚小碎片；结算晶印持续 14 tick。</li>
<li>化身原本的朦胧摆动虚影完全保留。此页不绘制任何替代龙身，也不把晶印做成常驻装甲或冰核。</li>
<li>本页将动作放到独立展示中心，省略依附角色的坐标与表面朝向；它不能验证第三人称跟随、真实尺度、着色器包或多人网络表现。</li>
</ul></details></main>
<script>
const data=${JSON.stringify(data)};
${functions}
const textures={};
let playing=true,clock=0,last=performance.now(),lastDraw=0;
const modes={cast:{duration:90},consume:{duration:12},end:{duration:18},escape:{duration:14}};
const play=document.getElementById('play'),scrub=document.getElementById('scrub'),mode=document.getElementById('mode');
function presentation(t){
  if(mode.value==='cast'){
    if(t<60)return [['timeline-cast',t/60,'三片晶体从侧向转正，分叉逐渐张开。'],['avatar-cast',t/60,'碎片旋转汇聚，厚度方向逐渐对齐为开口晶印。']];
    return [['timeline-live',smooth(Math.min(1,(t-60)/10)),'新分支晶体：展开、越过目标位置，再轻微回弹。'],['avatar-start',Math.min(8,t-60),'成功确认：晶印轻压回弹，再缩小并收入身体。']];
  }
  if(mode.value==='consume')return [['timeline-consume',Math.min(8,t),'分支实际消耗后先夹紧，随后两片分叉分离并缩小。'],['avatar-hit',Math.min(8,t),'吸收一次真实攻击：霜裂向内轻压、恢复后消失。']];
  if(mode.value==='end')return [['timeline-end',Math.min(10,t),'自然结束或替换：分叉向内折合，短晶随整体缩小。'],['avatar-end',Math.min(14,t),'结算：晶印重现、轻压，三碎片解锁分离并消失。']];
  return [['timeline-selected',Math.min(10,t),'致命逃生选中的分支：分叉向轴线合拢，有细微过冲。'],['avatar-stack',Math.min(9,t),'实际增加一层熵冰时：仅一枚小碎片翻转并收回。']];
}
function draw(){
  const items=presentation(clock),yaw=+document.getElementById('yaw').value;
  for(let i=0;i<2;i++){
    const id=i?'avatar':'timeline',[kind,value,caption]=items[i],canvas=document.getElementById(id);
    const image=rasterScene(scene(kind,value,clock),textures,canvas.width,canvas.height,
      {center:[0,0,0],scale:i?17:27,cx:canvas.width/2,cy:canvas.height*.5},{yaw,pitch:8},1,{background:[17,26,43]});
    canvas.getContext('2d').putImageData(new ImageData(image.data,canvas.width,canvas.height),0,0);
    document.getElementById(id+'Caption').textContent=caption;
  }
  scrub.value=clock;document.getElementById('time').textContent=(clock/20).toFixed(2)+' 秒';
}
play.onclick=()=>{playing=!playing;play.textContent=playing?'暂停':'播放'};
scrub.oninput=()=>{playing=false;play.textContent='播放';clock=+scrub.value;draw()};
mode.onchange=()=>{clock=0;scrub.max=modes[mode.value].duration;draw()};
document.getElementById('yaw').oninput=draw;
async function init(){
  for(const part of Object.values(data))for(const texture of part.textures){
    if(textures[texture.uuid])continue;
    const image=new Image();image.src=texture.source;await image.decode();
    const c=document.createElement('canvas');c.width=image.width;c.height=image.height;
    const ctx=c.getContext('2d');ctx.drawImage(image,0,0);
    const pixels=ctx.getImageData(0,0,c.width,c.height).data;
    textures[texture.uuid]={width:c.width,height:c.height,data:pixels,translucent:pixels.some((v,i)=>i%4===3&&v!==255)};
  }
  draw();requestAnimationFrame(tick);
}
function tick(now){
  if(playing)clock=(clock+(now-last)/50*(+document.getElementById('speed').value))%modes[mode.value].duration;
  last=now;if(now-lastDraw>32){draw();lastDraw=now}requestAnimationFrame(tick);
}
init();
</script></html>`;
fs.writeFileSync(path.join(here,'preview.html'),html,'utf8');
console.log('Wrote sequence.png and self-contained preview.html from four actual source models.');
