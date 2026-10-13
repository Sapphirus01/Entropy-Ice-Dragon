// Actual fragment model/texture contact sheet, for artwork inspection only.
import fs from 'node:fs';
import path from 'node:path';
import {fileURLToPath} from 'node:url';
import {modelGeometry,camera,frameFor,decodePNG,rasterScene,encodePNG} from './source/runtime/preview-core.mjs';
const root=path.dirname(fileURLToPath(import.meta.url));
const bbmodel=JSON.parse(fs.readFileSync(path.join(root,'entropy_order_fragment/model.bbmodel'),'utf8'));
const geom=modelGeometry({bbmodel},false);
const textures=Object.fromEntries(bbmodel.textures.map(t=>[t.uuid,decodePNG(t.source)]));
const width=960,height=640,panelWidth=320;
const pixels=new Uint8Array(width*height*4);
const views=[{yaw:-24,pitch:19},{yaw:0,pitch:0},{yaw:180,pitch:0}];
for(let i=0;i<views.length;i++){
  const view=views[i],frame=frameFor([geom],panelWidth,height,1),low=[Infinity,Infinity],high=[-Infinity,-Infinity];
  for(const face of geom.faces)for(const point of face.p){const q=camera(point.map((v,k)=>v-frame.center[k]),view);for(let k=0;k<2;k++){low[k]=Math.min(low[k],q[k]);high[k]=Math.max(high[k],q[k]);}}
  frame.scale=Math.min(panelWidth*.76/(high[0]-low[0]),height*.82/(high[1]-low[1]));
  frame.cx=panelWidth/2-(low[0]+high[0])/2*frame.scale;
  frame.cy=height/2+(low[1]+high[1])/2*frame.scale;
  const image=rasterScene(geom,textures,panelWidth,height,frame,view,1,{background:[59,67,81]});
  for(let y=0;y<height;y++)pixels.set(image.data.subarray(y*panelWidth*4,(y+1)*panelWidth*4),(y*width+i*panelWidth)*4);
}
fs.writeFileSync(path.join(root,'entropy_order_fragment/preview.png'),encodePNG(width,height,pixels));
console.log('Fragment preview: left oblique / center front / right back.');
