// Sample the authored solid planes on a coarse reference-sized crystal lattice.
// Solid occupancy is a union; each cell owns exactly one material assignment.
const at=(p,x,y)=>Array.isArray(p)?p[0]+p[1]*x+p[2]*y:p;
function inside(poly,x,y){let result=false;for(let i=0,j=poly.length-1;i<poly.length;j=i++){
 const a=poly[i],b=poly[j];
 if((a[1]>y)!==(b[1]>y)&&x<(b[0]-a[0])*(y-a[1])/(b[1]-a[1])+a[0])result=!result;
}return result}
const settings={
 frost:{span:[4.4,24,4.4],grid:[11,48,7]},
 chaos:{span:[3.608,28,3.608],grid:[11,56,7]},
 order:{span:[8,18.5,8],grid:[17,37,11]},
 shard:{span:[3.1112,11,1.43],grid:[13,33,5]},
 scale:{span:[16.5,21.5,2.7],grid:[23,31,5]},
};
export function voxelizePlanes(parts,family){
 const {span,grid}=settings[family]||settings.scale,pitch=span.map((n,i)=>n/grid[i]),base=span.map(n=>-n/2);
 const cells=new Map(),styles=[];
 parts.forEach((part,index)=>{
  const role={front:part.front||'body',wall:part.wall||'dark',back:part.back||'body',name:part.name};styles.push(role);
  for(let y=0;y<grid[1];y++)for(let x=0;x<grid[0];x++){
   const xx=base[0]+(x+.5)*pitch[0],yy=base[1]+(y+.5)*pitch[1];
   if(!inside(part.polygon,xx,yy))continue;
   const lo=at(part.bottom,xx,yy),hi=at(part.top,xx,yy);
   const a=Math.max(0,Math.floor((lo-base[2]+1e-8)/pitch[2])),b=Math.min(grid[2]-1,Math.ceil((hi-base[2]-1e-8)/pitch[2])-1);
   for(let z=a;z<=b;z++){
    const key=`${x},${y},${z}`,old=cells.get(key);
    // A later underlay must not repaint a higher exposed crystal plane.
    if(!old||hi>=old.height-1e-7)cells.set(key,{style:index,height:hi});
   }
  }
 });
 // Subdivide only the final two axial rows so the coarse crystal body ends in
 // an actual needle, not a square rod. These boxes attach at the same cut face.
 const scaleModel=!settings[family],adjacentY=scaleModel?2:grid[1]-3;
 const adjacent=[...cells.keys()].map(k=>k.split(',').map(Number)).filter(p=>p[1]===adjacentY);
 const tips=[];
 if(adjacent.length){
  const min=[0,2].map(axis=>Math.min(...adjacent.map(p=>p[axis]))),max=[0,2].map(axis=>Math.max(...adjacent.map(p=>p[axis]))+1);
  const center=[0,2].map((axis,i)=>base[axis]+(min[i]+max[i])*pitch[axis]/2),extent=[0,2].map((axis,i)=>(max[i]-min[i])*pitch[axis]);
  for(const key of cells.keys()){const y=Number(key.split(',')[1]);if(scaleModel?y<2:y>=grid[1]-2)cells.delete(key)}
  const length=2*pitch[1],cut=scaleModel?base[1]+length:base[1]+span[1]-length;
  for(let i=0;i<4;i++){
   const factor=[.92,.64,.36,.10][i],w=Math.max(.045,extent[0]*factor),d=Math.max(.045,extent[1]*factor);
   const y0=scaleModel?cut-(i+1)*length/4:cut+i*length/4;
   tips.push({from:[center[0]-w/2,y0,center[1]-d/2],to:[center[0]+w/2,y0+length/4,center[1]+d/2],style:{name:'final_needle_taper',front:family==='aurora'?'tip':'edge',wall:'plate',back:'body'}});
  }
 }
 const left=new Map(cells),boxes=[];
 const coords=[...cells.keys()].map(k=>k.split(',').map(Number)).sort((a,b)=>a[2]-b[2]||a[1]-b[1]||a[0]-b[0]);
 for(const [x,y,z] of coords){
  const cell=left.get(`${x},${y},${z}`);if(!cell)continue;
  const style=cell.style,match=(xx,yy,zz)=>left.get(`${xx},${yy},${zz}`)?.style===style;
  let X=x+1,Y=y+1,Z=z+1;
  while(match(X,y,z))X++;
  const row=(yy,zz)=>{for(let xx=x;xx<X;xx++)if(!match(xx,yy,zz))return false;return true};
  while(row(Y,z))Y++;
  outer:while(true){for(let yy=y;yy<Y;yy++)if(!row(yy,Z))break outer;Z++}
  for(let xx=x;xx<X;xx++)for(let yy=y;yy<Y;yy++)for(let zz=z;zz<Z;zz++)left.delete(`${xx},${yy},${zz}`);
  boxes.push({from:[x,y,z].map((n,i)=>base[i]+n*pitch[i]),to:[X,Y,Z].map((n,i)=>base[i]+n*pitch[i]),style:styles[style]});
 }
 boxes.push(...tips);
 return {boxes,pitch,span,grid,cells:cells.size};
}
