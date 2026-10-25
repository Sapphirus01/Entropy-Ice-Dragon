// Read-only artwork inspection: independent occupied-cell surface and native UV audit.
import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import {fileURLToPath} from 'node:url';
import {readGeometry,cross,sub,dot} from './geometry.mjs';
import {modelGeometry} from '../release-0.20.16/source/runtime/preview-core.mjs';

const here=path.dirname(fileURLToPath(import.meta.url));
const rounded=n=>Number(n.toFixed(10));
const key=(axis,plane,u,v,sign)=>[axis,plane,u,v,sign].join(',');
const faceName=[['west','east'],['down','up'],['north','south']];
function uvAt(face,point){
  const a=sub(face.p[1],face.p[0]),b=sub(face.p[3],face.p[0]),offset=sub(point,face.p[0]);
  const s=dot(offset,a)/dot(a,a),t=dot(offset,b)/dot(b,b);
  if(face.vertexUV)return [0,1].map(k=>face.vertexUV[0][k]+s*(face.vertexUV[1][k]-face.vertexUV[0][k])+t*(face.vertexUV[3][k]-face.vertexUV[0][k]));
  const angle=face.uvRotation*Math.PI/180,c=Math.cos(angle),sn=Math.sin(angle),uv=face.uv;
  return [uv[0]+((s-.5)*c-(t-.5)*sn+.5)*(uv[2]-uv[0]),uv[1]+((s-.5)*sn+(t-.5)*c+.5)*(uv[3]-uv[1])];
}

export function inspectCuboidSurface(bb){
  const cubes=bb.elements;
  if(cubes.some(e=>e.type!=='cube'||e.visibility===false||(e.rotation||[]).some(n=>n!==0))||(bb.groups||[]).some(g=>(g.rotation||[]).some(n=>n!==0)||g.visibility===false))throw Error('This inspection requires fully visible, unrotated cube artwork');
  const coordinates=[0,1,2].map(axis=>[...new Set(cubes.flatMap(e=>[rounded(e.from[axis]-(e.inflate||0)),rounded(e.to[axis]+(e.inflate||0))]))].sort((a,b)=>a-b));
  const indices=coordinates.map(values=>new Map(values.map((n,i)=>[n,i])));
  const locate=(axis,value)=>{
    const index=indices[axis].get(rounded(value));
    if(index===undefined)throw Error(`Surface has a coordinate outside cube boundaries: ${axis}/${value}`);
    return index;
  };
  const sizes=coordinates.map(values=>values.length-1),stride=[sizes[1]*sizes[2],sizes[2],1];
  const owner=new Int32Array(sizes[0]*sizes[1]*sizes[2]).fill(-1);
  let overlapCells=0;
  cubes.forEach((e,cube)=>{
    const low=e.from.map((n,i)=>locate(i,n-(e.inflate||0))),high=e.to.map((n,i)=>locate(i,n+(e.inflate||0)));
    for(let x=low[0];x<high[0];x++)for(let y=low[1];y<high[1];y++)for(let z=low[2];z<high[2];z++){
      const index=x*stride[0]+y*stride[1]+z;
      if(owner[index]>=0)overlapCells++;else owner[index]=cube;
    }
  });
  const seen=new Uint8Array(owner.length),componentCells=[];
  for(let start=0;start<owner.length;start++){
    if(owner[start]<0||seen[start])continue;
    const queue=[start];seen[start]=1;
    for(let cursor=0;cursor<queue.length;cursor++){
      const index=queue[cursor],cell=[Math.floor(index/stride[0]),Math.floor(index/stride[1])%sizes[1],index%sizes[2]];
      for(let axis=0;axis<3;axis++)for(const sign of [-1,1]){
        if(cell[axis]+sign<0||cell[axis]+sign>=sizes[axis])continue;
        const next=index+sign*stride[axis];
        if(owner[next]>=0&&!seen[next]){seen[next]=1;queue.push(next)}
      }
    }
    componentCells.push(queue.length);
  }
  if(componentCells.length!==1)throw Error(`Artwork has ${componentCells.length} disconnected solid components (${componentCells.join(',')} occupied cells)`);
  const expected=new Map();let unionVolume=0;
  for(let x=0;x<sizes[0];x++)for(let y=0;y<sizes[1];y++)for(let z=0;z<sizes[2];z++){
    const cell=[x,y,z],index=x*stride[0]+y*stride[1]+z;
    if(owner[index]<0)continue;
    unionVolume+=cell.reduce((volume,n,i)=>volume*(coordinates[i][n+1]-coordinates[i][n]),1);
    for(let axis=0;axis<3;axis++)for(const sign of [-1,1]){
      const next=cell[axis]+sign;
      if(next>=0&&next<sizes[axis]&&owner[index+sign*stride[axis]]>=0)continue;
      const u=(axis+1)%3,v=(axis+2)%3,plane=cell[axis]+(sign>0?1:0);
      expected.set(key(axis,plane,cell[u],cell[v],sign),{owner:owner[index],axis,plane,u,v,iu:cell[u],iv:cell[v],sign});
    }
  }
  const geometry=readGeometry(bb),native=new Map(modelGeometry({bbmodel:bb},false).faces.map(f=>[f.name,f]));
  const coverage=new Map();let maximumUVError=0,surfaceArea=0,volume=0;
  for(const f of geometry.faces){
    const axis=f.n.findIndex(n=>Math.abs(n)>1-1e-9),sign=f.n[axis]>0?1:-1,u=(axis+1)%3,v=(axis+2)%3;
    if(axis<0||f.p.length!==4)throw Error('Expected an axis-aligned external quad');
    if(dot(cross(sub(f.p[1],f.p[0]),sub(f.p[3],f.p[0])),f.n)<=0)throw Error('External quad winding opposes its outward normal');
    const plane=locate(axis,f.p[0][axis]),lowU=locate(u,Math.min(...f.p.map(p=>p[u]))),highU=locate(u,Math.max(...f.p.map(p=>p[u])));
    const lowV=locate(v,Math.min(...f.p.map(p=>p[v]))),highV=locate(v,Math.max(...f.p.map(p=>p[v])));
    for(let iu=lowU;iu<highU;iu++)for(let iv=lowV;iv<highV;iv++){
      const tileKey=key(axis,plane,iu,iv,sign),tile=expected.get(tileKey);
      if(!tile)throw Error(`Internal or extra output tile: ${tileKey}`);
      coverage.set(tileKey,(coverage.get(tileKey)||0)+1);
      const source=native.get(cubes[tile.owner].name+'/'+faceName[axis][sign>0?1:0]);
      if(!source||source.texture!==f.texture)throw Error(`Native material changed on ${tileKey}`);
      for(const du of [0,1])for(const dv of [0,1]){
        const point=[0,0,0];point[axis]=coordinates[axis][plane];point[u]=coordinates[u][iu+du];point[v]=coordinates[v][iv+dv];
        const actual=uvAt(f,point),original=uvAt(source,point);
        maximumUVError=Math.max(maximumUVError,...actual.map((n,i)=>Math.abs(n-original[i])));
      }
    }
    surfaceArea+=Math.hypot(...cross(sub(f.p[1],f.p[0]),sub(f.p[3],f.p[0])));
    for(let i=1;i<f.p.length-1;i++)volume+=dot(f.p[0],cross(f.p[i],f.p[i+1]))/6;
  }
  const missing=[...expected.keys()].filter(k=>!coverage.has(k)),duplicate=[...coverage.values()].filter(n=>n!==1);
  const expectedArea=[...expected.values()].reduce((sum,t)=>sum+(coordinates[t.u][t.iu+1]-coordinates[t.u][t.iu])*(coordinates[t.v][t.iv+1]-coordinates[t.v][t.iv]),0);
  if(missing.length||duplicate.length||maximumUVError>1e-7||Math.abs(surfaceArea-expectedArea)>1e-7||Math.abs(volume-unionVolume)>1e-7)throw Error(JSON.stringify({missing:missing.length,duplicate:duplicate.length,maximumUVError,surfaceArea,expectedArea,volume,unionVolume}));
  return {...geometry.cuboidStats,occupancy_grid:sizes,overlap_cells:overlapCells,connected_solid_components:componentCells.length,occupied_atomic_cells:componentCells[0],external_atomic_tiles:expected.size,missing_tiles:missing.length,duplicate_tiles:duplicate.length,maximum_uv_error:maximumUVError,surface_area:surfaceArea,occupancy_surface_area:expectedArea,signed_volume:volume,occupancy_volume:unionVolume};
}

export function inspectAllCuboidArtwork(){
  return fs.readdirSync(path.join(here,'models')).map(asset=>{
    const bytes=fs.readFileSync(path.join(here,'models',asset,'model.bbmodel'));
    return {asset,editable_sha256:crypto.createHash('sha256').update(bytes).digest('hex'),...inspectCuboidSurface(JSON.parse(bytes.toString('utf8')))};
  });
}

if(typeof process!=='undefined'&&process.argv[1]&&path.resolve(process.argv[1])===fileURLToPath(import.meta.url))console.log(JSON.stringify(inspectAllCuboidArtwork(),null,2));
