// Design-document diagrams only. Does not create or export game models.
import fs from 'node:fs';
import path from 'node:path';
import {fileURLToPath} from 'node:url';
import {execFileSync} from 'node:child_process';

const root=path.dirname(fileURLToPath(import.meta.url));
const W=1600,H=1420,ops=[];
const esc=s=>String(s).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const rect=(x,y,w,h,color)=>ops.push({kind:'rect',x,y,w,h,color});
const text=(value,x,y,size=22,color='#263d4c')=>ops.push({kind:'text',value,x,y,size,color});
const references=[
  ['MC 滴水石尖','eid-vanilla-reference-20261022','pointed_dripstone_up_tip.png'],
  ['MC 紫水晶簇','eid-vanilla-reference-20261022','amethyst_cluster.png'],
  ['MC 浮冰','eid-vanilla-reference-20261022','packed_ice.png'],
  ['MC 蓝冰','eid-vanilla-reference-20261022','blue_ice.png'],
  ['DS 长柄尖刃','eid-ds-shape-reference-20261022','hunter_partisan_diamond_icon.png'],
  ['DS 双石英','eid-ds-shape-reference-20261022','double_quartz.png'],
];
rect(0,0,W,H,'#edf0ee');
text('结构重构提案 · 原版资源参考与轮廓示意',36,24,36);
text('下方是设计图，不是已经完成的模型；不代表游戏内效果。',38,78,22,'#506675');
text('01  实际资源：少量主体结构，清楚的像素轮廓',38,124,25);
references.forEach(([label,folder,name],i)=>{
  const destination=path.join(root,'references',name);
  if(!fs.existsSync(destination)){
    fs.mkdirSync(path.dirname(destination),{recursive:true});
    fs.copyFileSync(path.join(process.env.TEMP,folder,name),destination);
  }
  const x=38+i*258;
  rect(x,170,234,210,'#35424b');
  ops.push({kind:'image',x:x+45,y:185,w:144,h:144,data:fs.readFileSync(destination).toString('base64')});
  text(label,x+12,345,20,'#e4eced');
});
text('02  拟议轮廓：主尖清楚，删除晶体套层与宝石支架',38,414,25);
const cards=[
  {title:'熵冰锥',sub:'单根长刺 · 一处主尖',p:['#455d77','#7097ad','#9dbfcf','#d2dfe3'],w:12,h:48,scale:9,x:38,
    span:y=>y===0?[6,6]:y<4?[5,6]:y<9?[5,7]:y<15?[4,7]:y<21?[4,8]:y<28?[3,8]:y<38?[3,9]:y<44?[2,9]:y<47?[3,8]:[4,7],
    notes:['连续实心主轴＋少量尖端面片','去掉外围薄壳、晶条和透明窗','上半段连续收窄至单像素尖']},
  {title:'熵乱冰锥',sub:'更长的偏轴尖 · 一处缺口',p:['#28384f','#414e6c','#665d81','#a7b3c9'],w:10,h:56,scale:7.75,x:430,
    span:y=>y===0?[6,6]:y<5?[5,6]:y<11?[5,7]:y<19?[4,7]:y<27?[4,8]:y<34?[3,8]:y<39?[4,7]:y<48?[2,7]:y<53?[1,6]:[2,5],
    notes:['与普通冰锥共用建模语言','用偏轴和破口表达无序','深蓝灰主体，紫色局部出现']},
  {title:'熵序冰弹',sub:'穿刺矛头 · 前尖后短',p:['#2f465d','#4b728d','#789cad','#bdcfd5'],w:18,h:36,scale:11,x:822,
    span:y=>y===0?[9,9]:y<3?[8,9]:y<6?[8,10]:y<9?[7,10]:y<12?[6,11]:y<15?[5,12]:y<18?[4,13]:y<22?[3,14]:y<24?[2,15]:y<27?[5,12]:y<31?[7,10]:[8,9],
    notes:['连续实心弹体＋短尖端刃面','去掉笼状外壳与悬空晶核','碎片直接沿用弹头的断刃语言']},
  {title:'熵冰鳞',sub:'整体鳞甲 · 单一折脊',p:['#304a5d','#476c80','#6c8e9d','#a2b6ba'],w:16,h:21,scale:15,x:1214,
    span:y=>y===0?[5,10]:y===1?[3,12]:y<5?[2,13]:y<9?[1,14]:y<12?[2,13]:y<14?[3,12]:y<16?[4,11]:y<18?[5,10]:y<20?[6,9]:[7,8],
    notes:['有厚度的主片体＋中央折脊','去掉宝石、托架和金属包边','四款共用形体，主色分区区分']},
];
for(const card of cards){
  const {x,w,h,scale:s,p}=card;
  rect(x,462,348,684,'#e0e6e4');
  text(card.title,x+18,478,26);
  text(card.sub,x+18,516,19,'#506675');
  rect(x+18,556,312,456,'#36434d');
  const ox=x+18+(312-w*s)/2,oy=568+(428-h*s)/2;
  for(let y=0;y<h;y++){
    const [a,b]=card.span(y);
    for(let xx=a;xx<=b;xx++){
      let color=xx===a?p[0]:xx>(a+b)/2?p[1]:p[2];
      if(y<3)color=p[2];
      if(y===1||((y===13||y===14)&&xx===Math.ceil((a+b)/2)))color=p[3];
      if(y>h*.55&&y<h*.55+3&&xx===Math.floor((a+b)/2))color=p[0];
      if(card.title==='熵冰鳞'){
        color=xx===a||xx===b?p[0]:xx<8?p[1]:p[2];
        if((y===5||y===6)&&xx>=4&&xx<=6)color=p[2];
        if((y===12||y===13)&&xx>=9&&xx<=10)color=p[1];
      }
      rect(ox+xx*s,oy+y*s,s,s,color);
    }
  }
  card.notes.forEach((note,i)=>text(note,x+18,1031+i*31,18));
}
text('03  质感规则',38,1180,25);
text('主色＋阴影＋少量亮面；断续像素簇；统一纹素尺度；边缘不连续描白。',38,1222,23);
text('四款鳞片保留配色身份，装饰集中于有限区域。冰弹主体拟跟随环境光。',38,1262,23);
text('制作后必须补看侧面、斜视与旋转；这些二维示意图不能证明立体厚度和尖端遮挡。',38,1334,20,'#506675');

const svg=[`<svg xmlns="http://www.w3.org/2000/svg" width="${W}" height="${H}" viewBox="0 0 ${W} ${H}"><title>模型结构重构设计示意</title><g font-family="Microsoft YaHei,system-ui,sans-serif">`];
for(const op of ops){
  if(op.kind==='rect')svg.push(`<rect x="${op.x}" y="${op.y}" width="${op.w}" height="${op.h}" fill="${op.color}"/>`);
  if(op.kind==='text')svg.push(`<text x="${op.x}" y="${op.y+op.size}" font-size="${op.size}" fill="${op.color}">${esc(op.value)}</text>`);
  if(op.kind==='image')svg.push(`<image x="${op.x}" y="${op.y}" width="${op.w}" height="${op.h}" style="image-rendering:pixelated" href="data:image/png;base64,${op.data}"/>`);
}
svg.push('</g></svg>');
fs.writeFileSync(path.join(root,'structure-direction.svg'),svg.join('\n')+'\n');
const specPath=path.join(root,'diagram-data.json');
fs.writeFileSync(specPath,JSON.stringify({width:W,height:H,path:path.join(root,'structure-direction.png'),ops},null,2)+'\n');
const encodedSpecPath=Buffer.from(specPath,'utf8').toString('base64');
const ps=`
$ErrorActionPreference='Stop'
Add-Type -AssemblyName System.Drawing
$specPath=[Text.Encoding]::UTF8.GetString([Convert]::FromBase64String('${encodedSpecPath}'))
$spec=Get-Content -LiteralPath $specPath -Raw -Encoding UTF8|ConvertFrom-Json
$bmp=New-Object Drawing.Bitmap($spec.width,$spec.height)
$g=[Drawing.Graphics]::FromImage($bmp)
$g.TextRenderingHint=[Drawing.Text.TextRenderingHint]::AntiAliasGridFit
$g.InterpolationMode=[Drawing.Drawing2D.InterpolationMode]::NearestNeighbor
$g.PixelOffsetMode=[Drawing.Drawing2D.PixelOffsetMode]::Half
foreach($op in $spec.ops){
 if($op.kind -eq 'image'){
  $stream=New-Object IO.MemoryStream(,[Convert]::FromBase64String($op.data))
  $img=[Drawing.Image]::FromStream($stream)
  $dest=New-Object Drawing.Rectangle([int]$op.x,[int]$op.y,[int]$op.w,[int]$op.h)
  $g.DrawImage($img,$dest,0,0,$img.Width,$img.Height,[Drawing.GraphicsUnit]::Pixel)
  $img.Dispose();$stream.Dispose()
 }else{
  $brush=New-Object Drawing.SolidBrush([Drawing.ColorTranslator]::FromHtml($op.color))
  if($op.kind -eq 'rect'){$g.FillRectangle($brush,[single]$op.x,[single]$op.y,[single]$op.w,[single]$op.h)}
  if($op.kind -eq 'text'){
   $font=New-Object Drawing.Font('Microsoft YaHei',[single]$op.size,[Drawing.FontStyle]::Regular,[Drawing.GraphicsUnit]::Pixel)
   $g.DrawString([string]$op.value,$font,$brush,[single]$op.x,[single]$op.y);$font.Dispose()
  }
  $brush.Dispose()
 }
}
$g.Dispose();$bmp.Save($spec.path,[Drawing.Imaging.ImageFormat]::Png);$bmp.Dispose()
`;
execFileSync('powershell.exe',['-NoProfile','-NonInteractive','-EncodedCommand',Buffer.from(ps,'utf16le').toString('base64')],{windowsHide:true,stdio:'pipe'});
console.log(JSON.stringify({kind:'design-diagram',not_a_model_preview:true,files:['structure-direction.svg','structure-direction.png']}));
