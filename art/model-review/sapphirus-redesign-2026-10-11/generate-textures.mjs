/**
 * Sapphirus candidate materials, authored at 32 x 32 native pixels.
 * Run with Node.js: node generate-textures.mjs
 * No dependencies, randomness, resampling, gradients, or AI image generation.
 * Source references are read-only visual references, never copied or modified.
 */
import { mkdirSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { deflateSync } from 'node:zlib';

const root = dirname(fileURLToPath(import.meta.url));
const out = join(root, 'materials');
mkdirSync(out, { recursive: true });

const palette = {
  abyss: '#00194e', deep: '#00225f', cobalt: '#002a88', mid: '#004192',
  blue: '#0056ac', azure: '#0062c4', facet: '#087fd2', teal: '#0b99c8',
  cyan: '#1cb9de', ice: '#49cdea', light: '#72def6', glint: '#b6efff',
  purpleDark: '#371163', violet: '#6530a7', magenta: '#b744d1',
  goldDark: '#97601f', gold: '#f9bc42', goldLight: '#ffe692',
};
const rgb = (hex, alpha = 255) => [...hex.replace('#','').match(/../g).map(v => parseInt(v,16)), alpha];
class Pixels {
  constructor(width=32,height=32,color=palette.cobalt) {
    this.width=width; this.height=height; this.data=Buffer.alloc(width*height*4);
    this.rect(0,0,width,height,color);
  }
  set(x,y,color,alpha=255) {
    x=Math.round(x); y=Math.round(y);
    if(x<0||y<0||x>=this.width||y>=this.height) return;
    const c=Array.isArray(color)?color:rgb(color,alpha);
    const p=(y*this.width+x)*4;
    for(let i=0;i<4;i++) this.data[p+i]=c[i];
  }
  rect(x,y,w,h,color,alpha=255) {
    for(let j=y;j<y+h;j++) for(let i=x;i<x+w;i++) this.set(i,j,color,alpha);
  }
  poly(points,color,alpha=255) {
    const minY=Math.floor(Math.min(...points.map(p=>p[1]))), maxY=Math.ceil(Math.max(...points.map(p=>p[1])));
    for(let y=minY;y<=maxY;y++) {
      const scan=y+0.5, xs=[];
      for(let i=0;i<points.length;i++) {
        const a=points[i],b=points[(i+1)%points.length];
        if((a[1]<=scan&&b[1]>scan)||(b[1]<=scan&&a[1]>scan)) xs.push(a[0]+(scan-a[1])*(b[0]-a[0])/(b[1]-a[1]));
      }
      xs.sort((a,b)=>a-b);
      for(let i=0;i<xs.length;i+=2) for(let x=Math.ceil(xs[i]-0.5);x<xs[i+1]-0.5;x++) this.set(x,y,color,alpha);
    }
  }
  line(points,color,alpha=255) {
    for(let i=1;i<points.length;i++) {
      let [x0,y0]=points[i-1], [x1,y1]=points[i];
      const dx=Math.abs(x1-x0),dy=-Math.abs(y1-y0),sx=x0<x1?1:-1,sy=y0<y1?1:-1;
      let e=dx+dy;
      while(true) {this.set(x0,y0,color,alpha);if(x0===x1&&y0===y1) break;const e2=2*e;if(e2>=dy){e+=dy;x0+=sx;}if(e2<=dx){e+=dx;y0+=sy;}}
    }
  }
}

const ice = new Pixels(32,32,palette.cobalt);
// Interlocking crystal planes: restrained upper-left light, heavier lower-right shadow.
for(const [c,p] of [
  ['deep',[[0,0],[8,0],[5,12],[0,17]]],
  ['mid',[[8,0],[18,0],[15,8],[7,14],[4,11]]],
  ['azure',[[13,0],[17,0],[13,8],[9,12],[7,11]]],
  ['blue',[[18,0],[29,0],[22,9],[14,11],[15,7]]],
  ['deep',[[29,0],[32,0],[32,14],[25,18],[22,10]]],
  ['mid',[[0,17],[5,13],[13,14],[8,23],[0,26]]],
  ['blue',[[8,13],[15,9],[19,13],[14,20],[6,25],[8,19]]],
  ['azure',[[12,13],[15,11],[18,13],[14,17],[10,18]]],
  ['facet',[[15,10],[18,10],[19,12],[17,14],[16,12],[12,15]]],
  ['mid',[[20,11],[25,13],[25,22],[20,27],[15,22]]],
  ['cobalt',[[20,13],[23,14],[23,19],[20,24],[18,21]]],
  ['blue',[[25,17],[32,13],[32,23],[25,28],[22,25]]],
  ['abyss',[[0,27],[8,24],[11,29],[9,32],[0,32]]],
  ['mid',[[9,25],[15,21],[19,27],[17,32],[9,32],[12,28]]],
  ['azure',[[11,25],[15,23],[16,25],[14,28],[11,29]]],
  ['deep',[[19,27],[23,24],[27,28],[24,32],[17,32]]],
  ['cobalt',[[28,25],[32,23],[32,32],[24,32]]],
]) ice.poly(p,palette[c]);
// Deliberate facet borders and short fracture branches. No continuous white stripe.
ice.line([[6,2],[6,5],[4,7]],palette.blue);
ice.line([[10,3],[10,5],[8,7]],palette.facet);
ice.line([[13,8],[11,10],[9,11]],palette.teal);
ice.line([[17,2],[20,2],[22,0]],palette.azure);
ice.line([[23,7],[20,9],[18,9]],palette.abyss);
ice.line([[24,8],[21,10]],palette.azure);
ice.line([[12,15],[14,14],[15,14]],palette.cyan);
ice.line([[10,19],[8,20],[7,23]],palette.deep);
ice.line([[15,20],[17,21],[18,24]],palette.abyss);
ice.line([[16,20],[18,21]],palette.facet);
ice.line([[21,16],[21,18],[20,19]],palette.blue);
ice.line([[26,20],[28,18],[30,18]],palette.facet);
ice.line([[14,28],[12,30],[12,31]],palette.teal);
ice.line([[25,29],[27,27],[30,26]],palette.mid);
ice.rect(12,14,1,1,palette.light);
ice.rect(10,26,2,1,palette.facet);
ice.rect(1,21,2,2,palette.blue);
ice.rect(29,6,1,3,palette.cobalt);

const edge = new Pixels(32,32,palette.mid);
for(const [c,p] of [
  ['deep',[[0,0],[5,0],[5,11],[0,17]]],
  ['cobalt',[[5,0],[10,0],[6,14],[0,20],[0,17],[5,10]]],
  ['azure',[[10,0],[18,0],[11,12],[7,20],[3,26],[0,26],[6,14]]],
  ['teal',[[18,0],[27,0],[21,10],[16,12],[11,22],[7,27],[3,26],[9,16]]],
  ['cyan',[[13,9],[21,6],[23,10],[21,18],[16,24],[9,25],[11,17]]],
  ['ice',[[13,10],[19,9],[17,14],[11,21],[10,23],[11,17]]],
  ['light',[[13,11],[17,10],[15,13],[12,15]]],
  ['teal',[[19,12],[23,10],[24,16],[21,20],[16,24],[17,19]]],
  ['azure',[[25,0],[32,0],[32,12],[26,20],[22,20],[25,13]]],
  ['blue',[[26,20],[32,12],[32,26],[27,28],[23,32],[17,32],[22,25]]],
  ['cyan',[[8,26],[14,23],[18,24],[14,28],[6,32],[0,32],[3,28]]],
  ['ice',[[8,27],[11,26],[9,29],[5,31],[2,31],[4,29]]],
  ['cobalt',[[28,29],[32,26],[32,32],[24,32]]],
]) edge.poly(p,palette[c]);
edge.line([[12,8],[16,5],[18,5]],palette.ice);
edge.line([[12,17],[14,15],[16,15]],palette.glint);
edge.line([[16,16],[18,16],[19,14]],palette.light);
edge.line([[18,22],[20,20],[21,17]],palette.mid);
edge.line([[5,22],[6,21],[7,19]],palette.teal);
edge.line([[27,12],[29,9],[29,7]],palette.facet);
edge.line([[20,28],[22,26],[24,26]],palette.teal);
edge.rect(13,12,1,1,palette.glint);
edge.rect(9,28,1,1,palette.light);

const purple = {
  black:'#240b46', deep:'#371163', shadow:'#50217b', indigo:'#563093',
  base:'#7134aa', violet:'#8a3ac0', orchid:'#a34ed4', magenta:'#ba54df',
  bright:'#d56aeb', pink:'#e987f4', glint:'#f6b9fa', blue:'#4153a7',
  cyan:'#36a7d1', ice:'#72def6',
};
const core = new Pixels(32,32,purple.deep);
for(const [c,p] of [
  ['shadow',[[0,0],[12,0],[7,9],[0,15]]],
  ['indigo',[[12,0],[23,0],[17,8],[8,13],[7,9]]],
  ['black',[[24,0],[32,0],[32,17],[23,23],[25,10]]],
  ['base',[[0,19],[9,13],[16,23],[10,32],[0,32]]],
  ['shadow',[[22,22],[32,17],[32,32],[13,32]]],
  ['indigo',[[8,9],[15,6],[24,10],[26,17],[19,25],[11,24],[6,17]]],
  ['blue',[[8,9],[15,6],[20,8],[15,9],[9,14],[7,17],[6,17]]],
  ['violet',[[15,9],[22,10],[24,16],[19,22],[12,22],[9,17],[9,14]]],
  ['orchid',[[15,9],[19,10],[16,15],[10,17],[10,14]]],
  ['bright',[[15,10],[18,10],[16,13],[12,15],[10,15]]],
  ['magenta',[[17,14],[22,12],[23,16],[19,21],[15,20]]],
  ['pink',[[16,14],[20,13],[19,16],[16,18],[13,17]]],
  ['shadow',[[11,18],[15,20],[19,22],[12,22],[9,18]]],
  ['base',[[20,17],[23,16],[20,21],[18,23],[15,20]]],
  ['orchid',[[1,27],[6,24],[9,26],[6,29],[1,30]]],
]) core.poly(p,purple[c]);
core.line([[10,12],[12,10],[14,9]],purple.cyan);
core.line([[11,12],[13,11]],purple.ice);
core.line([[13,15],[15,14],[17,14]],purple.glint);
core.line([[18,19],[20,17],[21,17]],purple.bright);
core.line([[11,18],[13,19],[14,19]],purple.indigo);
core.line([[2,9],[4,7],[5,7]],purple.indigo);
core.line([[26,25],[27,22],[29,21]],purple.indigo);
core.line([[17,27],[14,29],[13,31]],purple.base);

const scale = new Pixels(32,32,palette.abyss);
// Staggered shields: a dark V seam, asymmetrical blue facets and a lit left rim.
for(let row=-1;row<5;row++) {
  const y=row*7, offset=(row&1)?-4:0;
  for(let col=-1;col<5;col++) {
    const x=offset+col*8;
    scale.poly([[x,y+2],[x+4,y],[x+8,y+2],[x+8,y+5],[x+4,y+8],[x,y+5]],palette.deep);
    scale.poly([[x+1,y+2],[x+4,y+1],[x+7,y+2],[x+7,y+5],[x+4,y+7],[x+1,y+4]],palette.mid);
    scale.poly([[x+1,y+2],[x+4,y+1],[x+4,y+4],[x+2,y+5],[x+1,y+4]],palette.blue);
    scale.poly([[x+4,y+2],[x+7,y+2],[x+7,y+5],[x+4,y+7],[x+4,y+4]],palette.cobalt);
    scale.line([[x+1,y+2],[x+3,y+1],[x+4,y+1]],palette.azure);
    scale.line([[x+2,y+4],[x+4,y+6]],palette.blue);
    if((row+col)%3===0) scale.line([[x+2,y+2],[x+3,y+2]],palette.facet);
    if((row-col)%4===0) scale.rect(x+1,y+3,1,1,palette.teal);
  }
}
// Time-cut marks are short and offset, never a single white central bar.
scale.line([[14,10],[15,12],[17,13]],palette.purpleDark);
scale.line([[15,10],[16,12]],palette.violet);
scale.rect(16,11,1,1,palette.magenta);
scale.line([[18,19],[16,20],[15,22]],palette.purpleDark);
scale.line([[18,18],[16,19]],palette.violet);
scale.rect(17,18,1,1,palette.magenta);
// Small reference-derived gold nicks: limited to the scale material.
scale.line([[5,4],[6,5]],palette.goldDark);
scale.rect(5,3,1,2,palette.gold);
scale.line([[25,24],[26,25]],palette.goldDark);
scale.rect(25,23,1,2,palette.gold);

const goldColors = ['#61401d','#80501b','#97601f','#b77b22','#d5982d','#efab31','#f9bc42','#ffd560','#ffe692','#fff1bc'];
const gold = new Pixels(32,32,goldColors[3]);
for(const [i,p] of [
  [1,[[0,0],[7,0],[3,16],[0,21]]], [4,[[7,0],[17,0],[12,11],[5,20],[3,16]]],
  [6,[[17,0],[26,0],[20,10],[13,20],[7,30],[2,32],[5,20],[12,11]]],
  [7,[[16,8],[22,5],[19,12],[14,18],[10,26],[7,27],[12,17]]],
  [8,[[15,12],[18,9],[17,13],[13,19],[11,20]]],
  [2,[[26,0],[32,0],[32,16],[23,28],[18,32],[11,32],[19,20]]],
  [0,[[25,27],[32,17],[32,32],[19,32]]],
  [4,[[0,26],[4,23],[4,27],[1,30],[0,30]]],
]) gold.poly(p,goldColors[i]);
gold.line([[12,16],[14,13],[16,12]],goldColors[9]);
gold.line([[19,20],[21,17],[22,16]],goldColors[5]);
gold.line([[6,7],[8,5],[8,3]],goldColors[5]);
gold.line([[9,27],[7,29],[5,30]],goldColors[8]);

const glass = new Pixels(32,32,[0,42,136,120]);
glass.poly([[0,0],[18,0],[12,11],[0,23]],rgb('#0062c4',124));
glass.poly([[18,0],[32,0],[32,15],[23,17],[12,11]],rgb('#1cb9de',144));
glass.poly([[12,11],[23,17],[14,27],[0,32],[0,23]],rgb('#087fd2',128));
glass.poly([[23,17],[32,15],[32,32],[14,32],[14,27]],rgb('#004192',128));
// Main UV [8,8,24,24] has only one short seam; the purple lens stays legible beneath it.
glass.line([[9,14],[10,12],[12,10],[14,9]],rgb('#49cdea',160));
glass.line([[11,12],[12,11]],rgb('#72def6',208));
glass.line([[20,20],[22,18]],rgb('#1cb9de',152));

const materials={ice,edge,core,scale,gold,glass};
const crcTable=Array.from({length:256},(_,n)=>{for(let k=0;k<8;k++) n=(n&1)?0xedb88320^(n>>>1):n>>>1;return n>>>0;});
function crc32(bytes) {let c=0xffffffff;for(const v of bytes)c=crcTable[(c^v)&255]^(c>>>8);return (c^0xffffffff)>>>0;}
function chunk(type, data) {const t=Buffer.from(type),b=Buffer.alloc(data.length+12);b.writeUInt32BE(data.length);t.copy(b,4);data.copy(b,8);b.writeUInt32BE(crc32(Buffer.concat([t,data])),data.length+8);return b;}
function png(p) {
  const ihdr=Buffer.alloc(13);ihdr.writeUInt32BE(p.width);ihdr.writeUInt32BE(p.height,4);ihdr[8]=8;ihdr[9]=6;
  const raw=Buffer.alloc((p.width*4+1)*p.height);
  for(let y=0;y<p.height;y++)p.data.copy(raw,y*(p.width*4+1)+1,y*p.width*4,(y+1)*p.width*4);
  return Buffer.concat([Buffer.from([137,80,78,71,13,10,26,10]),chunk('IHDR',ihdr),chunk('IDAT',deflateSync(raw,{level:9})),chunk('IEND',Buffer.alloc(0))]);
}
for(const [name,p] of Object.entries(materials)) writeFileSync(join(out,`${name}.png`),png(p));

// A lossless nearest-neighbour contact sheet drawn with a small original bitmap alphabet.
const font={
  A:['01110','10001','10001','11111','10001','10001','10001'], B:['11110','10001','10001','11110','10001','10001','11110'],
  C:['01111','10000','10000','10000','10000','10000','01111'], D:['11110','10001','10001','10001','10001','10001','11110'],
  E:['11111','10000','10000','11110','10000','10000','11111'], F:['11111','10000','10000','11110','10000','10000','10000'],
  G:['01111','10000','10000','10111','10001','10001','01111'], H:['10001','10001','10001','11111','10001','10001','10001'],
  I:['11111','00100','00100','00100','00100','00100','11111'], L:['10000','10000','10000','10000','10000','10000','11111'],
  M:['10001','11011','10101','10101','10001','10001','10001'], N:['10001','11001','10101','10011','10001','10001','10001'],
  O:['01110','10001','10001','10001','10001','10001','01110'], P:['11110','10001','10001','11110','10000','10000','10000'],
  Q:['01110','10001','10001','10001','10101','10010','01101'],
  R:['11110','10001','10001','11110','10100','10010','10001'], S:['01111','10000','10000','01110','00001','00001','11110'],
  T:['11111','00100','00100','00100','00100','00100','00100'], U:['10001','10001','10001','10001','10001','10001','01110'],
  V:['10001','10001','10001','10001','10001','01010','00100'], X:['10001','10001','01010','00100','01010','10001','10001'],
  Y:['10001','10001','01010','00100','00100','00100','00100'], '0':['01110','10001','10011','10101','11001','10001','01110'],
  '1':['00100','01100','00100','00100','00100','00100','01110'], '2':['01110','10001','00001','00010','00100','01000','11111'],
  '3':['11110','00001','00001','01110','00001','00001','11110'], '4':['10010','10010','10010','11111','00010','00010','00010'],
  '5':['11111','10000','10000','11110','00001','00001','11110'], '6':['01111','10000','10000','11110','10001','10001','01110'],
  '7':['11111','00001','00010','00100','01000','01000','01000'], '8':['01110','10001','10001','01110','10001','10001','01110'],
  '9':['01110','10001','10001','01111','00001','00001','11110'], '-':['00000','00000','00000','11111','00000','00000','00000'],
};
function label(p,text,x,y,size=2,color='#cedbed') {for(const ch of text.toUpperCase()){const glyph=font[ch];if(glyph)for(let j=0;j<7;j++)for(let i=0;i<5;i++)if(glyph[j][i]==='1')p.rect(x+i*size,y+j*size,size,size,color);x+=6*size;}}
function blit(dst,src,ox,oy,zoom=1,sx=0,sy=0,sw=src.width,sh=src.height) {
  for(let y=0;y<sh;y++)for(let x=0;x<sw;x++){
    const at=((y+sy)*src.width+x+sx)*4; const c=[...src.data.subarray(at,at+4)];
    if(c[3]<255){const bg=(((x>>2)+(y>>2))&1)?[48,58,75]:[32,41,57];const a=c[3]/255;for(let j=0;j<3;j++)c[j]=Math.round(c[j]*a+bg[j]*(1-a));c[3]=255;}
    dst.rect(ox+x*zoom,oy+y*zoom,zoom,zoom,c);
  }
}
const sheet=new Pixels(1200,700,'#101828');
label(sheet,'SAPPHIRUS - NATIVE 32 X 32 PIXEL MATERIALS',24,22,3,'#d8e8ff');
label(sheet,'COBALT BODY  CYAN EDGES  AMETHYST CORE',24,57,2,'#7bbddc');
const layout=[['ice','COBALT ICE'],['edge','ICE EDGE'],['core','AMETHYST CORE'],['scale','OVERLAP SCALES'],['gold','SCALE GOLD'],['glass','LENS GLASS']];
for(let n=0;n<layout.length;n++){
  const [name,title]=layout[n],x=24+(n%3)*392,y=106+Math.floor(n/3)*292,p=materials[name];
  label(sheet,title,x,y,2,'#cce5fc');
  blit(sheet,p,x,y+26,6);
  label(sheet,'UV DETAIL',x+214,y+28,2,'#809bb7');
  const uv=name==='ice'?[8,8,16,16]:name==='scale'?[8,8,16,16]:[8,8,16,16];
  blit(sheet,p,x+214,y+54,8,...uv);
  label(sheet,'1 X',x+214,y+195,1,'#809bb7');
  blit(sheet,p,x+242,y+191,1);
  label(sheet,name==='glass'?'LOCAL ALPHA 120-208':'OPAQUE 255',x,y+233,2,'#809bb7');
}
writeFileSync(join(out,'texture-sheet.png'),png(sheet));

const roles={
  ice:{purpose:'Opaque cobalt ice planes; primary material for at least 70 percent of most silhouettes.',main_uv:[8,0,24,32],side_uv:[0,0,8,32]},
  edge:{purpose:'Sharper cyan facet accents; highlights are small pixel clusters, not glow.',main_uv:[8,8,24,24],side_uv:[0,8,8,24]},
  core:{purpose:'Opaque amethyst lens with upper-left reflection and dark carved facets.',main_uv:[8,8,24,24],side_uv:[0,8,8,24]},
  scale:{purpose:'Overlapping V scales with two short time-cut marks and minimal gold nicks.',main_uv:[0,0,32,32],side_uv:[8,0,24,32]},
  gold:{purpose:'Only for the scale candidate small edge caps. Do not apply to crystal models.',main_uv:[8,8,24,24],side_uv:[0,8,8,24]},
  glass:{purpose:'Only one thin cyan pane in front of a lens, or a few projectile shell panels. Keep main ice opaque.',main_uv:[8,8,24,24],side_uv:[0,8,8,24]},
};
const manifest={
  schema:'sapphirus-pixel-materials/1', source:'generate-textures.mjs',size:[32,32],format:'PNG RGBA8, non-interlaced',sampling:'nearest',
  rules:['All features are authored directly on the 32x32 pixel grid.','Fixed polygons and stepped lines; no noise, blur, smooth gradients, or emission.','Use actual per-face UV crops. Never sample an averaged texture color.','Unrotated scale bands use position-based UV crops; rotated facets have independent UVs and may stretch or break pattern continuity.','Gold belongs only to the scale candidate.'],
  reference_paths:[
    'C:/Users/Administrator/Desktop/Assets/Dragon Survival/Sapphirus.zip',
    'D:/longtu/凌翼/南海老师的美味设定图/改二/1D932C6E966B3F865BBC79205291A0D7.png',
    'D:/longtu/凌翼/礼物/桐屿送的精致像素（名片）.png',
  ],
  materials:Object.entries(materials).map(([name,p])=>{
    const unique=new Set(),alphas=new Set();for(let n=0;n<p.data.length;n+=4){unique.add([...p.data.subarray(n,n+4)].join(','));alphas.add(p.data[n+3]);}
    return {name,path:`materials/${name}.png`,...roles[name],rgba_colors:unique.size,alpha_values:[...alphas].sort((a,b)=>a-b)};
  }),
  contact_sheet:'materials/texture-sheet.png',
};
writeFileSync(join(root,'textures-manifest.json'),JSON.stringify(manifest,null,2)+'\n');
console.log(`Authored ${Object.keys(materials).length} pixel textures and texture-sheet.png in ${out}`);
