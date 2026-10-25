// Read native Blockbench cubes and closed meshes without changing the editable source.
import {modelGeometry,rot,decodePNG} from '../release-0.20.16/source/runtime/preview-core.mjs';
import {cuboidSurface} from './cuboid-surface.mjs';

export const sub=(a,b)=>a.map((n,i)=>n-b[i]);
export const cross=(a,b)=>[a[1]*b[2]-a[2]*b[1],a[2]*b[0]-a[0]*b[2],a[0]*b[1]-a[1]*b[0]];
export const dot=(a,b)=>a.reduce((s,n,i)=>s+n*b[i],0);
export function normal(points){const c=cross(sub(points[1],points[0]),sub(points[2],points[0]));const l=Math.hypot(...c);if(l<1e-9)throw Error('Degenerate face');return c.map(n=>n/l)}

export function readGeometry(bb){
  const faces=[],textures=bb.textures||[],groups=new Map((bb.groups||[]).map(g=>[g.uuid,g])),ancestors={};
  function walk(nodes,chain=[]){for(const n of nodes||[]){if(typeof n==='string')ancestors[n]=chain;else walk(n.children,[...chain,{...groups.get(n.uuid),...n}])}}
  walk(bb.outliner);
  const texKey=ref=>{const t=typeof ref==='number'?textures[ref]:textures.find(t=>t.uuid===ref||t.id===ref);if(!t)throw Error(`Unbound texture ${ref}`);return t.uuid||textures.indexOf(t)};
  const opaque=new Set(textures.filter(t=>{try{return t.source?.startsWith('data:')&&!decodePNG(t.source).translucent}catch{return false}}).map(t=>t.uuid||textures.indexOf(t)));
  const unrotated=e=>(e.rotation||[]).every(n=>n===0);
  const axisCubes=[],fallback=[];
  for(const e of bb.elements||[]){
    const chain=ancestors[e.uuid]||[];
    if(e.type&&e.type!=='cube'||e.visibility===false||chain.some(g=>g.visibility===false))continue;
    const complete=['north','south','east','west','up','down'].every(k=>{
      const f=e.faces?.[k];
      if(!f||f.texture===undefined||f.texture===null||f.texture===false||f.enabled===false)return false;
      try{return opaque.has(texKey(f.texture))}catch{return false}
    });
    const min=e.from.map(n=>n-(e.inflate||0)),max=e.to.map(n=>n+(e.inflate||0));
    const eligible=complete&&unrotated(e)&&chain.every(unrotated)&&min.every((n,i)=>Number.isFinite(n)&&Number.isFinite(max[i])&&max[i]-n>1e-8);
    if(eligible)axisCubes.push({element:e,min,max,faces:[]});else fallback.push(e);
  }
  function convert(f){
    const a=f.uvRotation*Math.PI/180,uv=f.uv;
    let vertexUV=f.p.map((_,i)=>{const u=[0,1,1,0][i]-.5,v=[0,0,1,1][i]-.5;return [uv[0]+(u*Math.cos(a)-v*Math.sin(a)+.5)*(uv[2]-uv[0]),uv[1]+(u*Math.sin(a)+v*Math.cos(a)+.5)*(uv[3]-uv[1])]});
    let points=f.p;
    if(dot(normal(points),f.n)<0){points=[points[0],points[3],points[2],points[1]];vertexUV=[vertexUV[0],vertexUV[3],vertexUV[2],vertexUV[1]]}
    return {p:points,n:f.n,vertexUV,texture:f.texture,name:f.name};
  }
  for(const f of modelGeometry({bbmodel:{...bb,elements:fallback}},false).faces)faces.push(convert(f));
  for(const cube of axisCubes)cube.faces=modelGeometry({bbmodel:{...bb,elements:[cube.element]}},false).faces.map(convert);
  const exterior=cuboidSurface(axisCubes);
  faces.push(...exterior.faces);
  const meshStats=[];
  for(const e of bb.elements||[]){
    if(e.type!=='mesh'||e.visibility===false)continue;
    const chain=ancestors[e.uuid]||[];
    if(chain.some(g=>g.visibility===false))continue;
    const transform=v=>{let p=rot(v,e.rotation).map((n,i)=>n+(e.origin?.[i]||0));for(const g of [...chain].reverse())p=rot(p,g.rotation,g.origin||[0,0,0]);return p};
    const elementFaces=[];let volume=0;
    for(const [key,f] of Object.entries(e.faces||{})){
      if(f.texture===null||f.texture===false||f.enabled===false)continue;
      const keys=f.vertices;
      if(!keys||keys.length<3||keys.length>4)throw Error(`${e.name}/${key}: expected triangle or convex quad`);
      let p=keys.map(k=>{if(!e.vertices[k])throw Error(`Missing vertex ${k}`);return transform(e.vertices[k])});
      const uv=keys.map(k=>{if(!f.uv[k])throw Error(`Missing vertex UV ${k}`);return f.uv[k]});
      const n=normal(p);
      if(keys.length===4){
        if(Math.abs(dot(sub(p[3],p[0]),n))>1e-5)throw Error(`${e.name}/${key}: non-planar quad`);
        for(let i=0;i<4;i++)if(dot(cross(sub(p[(i+1)%4],p[i]),sub(p[(i+2)%4],p[(i+1)%4])),n)<-1e-6)throw Error(`${e.name}/${key}: nonconvex quad`);
      }
      for(let i=1;i<p.length-1;i++)volume+=dot(p[0],cross(p[i],p[i+1]))/6;
      elementFaces.push({p,n,vertexUV:uv,texture:texKey(f.texture),name:`${e.name}/${key}`});
    }
    if(volume<0)for(const f of elementFaces){f.p.reverse();f.vertexUV.reverse();f.n=f.n.map(n=>-n)}
    meshStats.push({name:e.name,faces:elementFaces.length,signed_volume:volume,reversed:volume<0});
    faces.push(...elementFaces);
  }
  const bounds={min:[Infinity,Infinity,Infinity],max:[-Infinity,-Infinity,-Infinity]};
  for(const f of faces)for(const p of f.p)for(let i=0;i<3;i++){if(!Number.isFinite(p[i]))throw Error('Nonfinite vertex');bounds.min[i]=Math.min(bounds.min[i],p[i]);bounds.max[i]=Math.max(bounds.max[i],p[i])}
  if(!faces.length)throw Error('Empty model');
  return {faces,bounds,meshStats,cuboidStats:exterior.stats};
}
