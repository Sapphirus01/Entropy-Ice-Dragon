// Remove covered cube surfaces without changing the editable Blockbench cuboids.
const EPS=1e-9;

function subtract(rect,cover){
  const x0=Math.max(rect[0],cover[0]),y0=Math.max(rect[1],cover[1]);
  const x1=Math.min(rect[2],cover[2]),y1=Math.min(rect[3],cover[3]);
  if(x1-x0<=EPS||y1-y0<=EPS)return [rect];
  const pieces=[];
  if(x0-rect[0]>EPS)pieces.push([rect[0],rect[1],x0,rect[3]]);
  if(rect[2]-x1>EPS)pieces.push([x1,rect[1],rect[2],rect[3]]);
  if(y0-rect[1]>EPS)pieces.push([x0,rect[1],x1,y0]);
  if(rect[3]-y1>EPS)pieces.push([x0,y1,x1,rect[3]]);
  return pieces;
}

function mapping(face,u,v){
  const p=face.p,a=p[1][u]-p[0][u],b=p[1][v]-p[0][v];
  const c=p[3][u]-p[0][u],d=p[3][v]-p[0][v],det=a*d-b*c;
  return [0,1].map(k=>{
    const e=face.vertexUV[1][k]-face.vertexUV[0][k],f=face.vertexUV[3][k]-face.vertexUV[0][k];
    const du=(e*d-f*b)/det,dv=(a*f-c*e)/det;
    return [du,dv,face.vertexUV[0][k]-du*p[0][u]-dv*p[0][v]];
  });
}

function mergeRectangles(pieces){
  // Exact numeric affine keys deliberately reject even slightly different UV maps.
  const groups=new Map();
  for(const piece of pieces){
    const key=JSON.stringify([piece.axis,piece.plane,piece.sign,piece.face.texture,piece.affine]);
    if(!groups.has(key))groups.set(key,[]);
    groups.get(key).push(piece);
  }
  const output=[];
  for(let group of groups.values()){
    let changed=true;
    while(changed){
      changed=false;
      for(const direction of [0,1]){
        const other=1-direction,bands=new Map();
        for(const piece of group){
          const key=JSON.stringify([piece.rect[other],piece.rect[other+2]]);
          if(!bands.has(key))bands.set(key,[]);
          bands.get(key).push(piece);
        }
        group=[];
        for(const band of bands.values()){
          band.sort((a,b)=>a.rect[direction]-b.rect[direction]);
          let previous=null;
          for(const piece of band){
            if(previous&&previous.rect[direction+2]===piece.rect[direction]){
              previous.rect[direction+2]=piece.rect[direction+2];
              changed=true;
            }else{
              previous={...piece,rect:[...piece.rect]};
              group.push(previous);
            }
          }
        }
      }
    }
    output.push(...group);
  }
  return output;
}

export function cuboidSurface(cubes){
  const pieces=[];
  let inputFaces=0,hiddenFaces=0,partialFaces=0;
  for(let index=0;index<cubes.length;index++){
    const cube=cubes[index];
    for(const face of cube.faces){
      inputFaces++;
      const axis=face.n.findIndex(n=>Math.abs(n)>1-EPS),sign=face.n[axis]>0?1:-1;
      const u=(axis+1)%3,v=(axis+2)%3,plane=face.p[0][axis];
      const rect=[Math.min(...face.p.map(p=>p[u])),Math.min(...face.p.map(p=>p[v])),Math.max(...face.p.map(p=>p[u])),Math.max(...face.p.map(p=>p[v]))];
      let remaining=[rect];
      for(let j=0;j<cubes.length&&remaining.length;j++){
        if(j===index)continue;
        const other=cubes[j];
        const coversOutward=sign>0?other.min[axis]<=plane+EPS&&other.max[axis]>plane+EPS:other.max[axis]>=plane-EPS&&other.min[axis]<plane-EPS;
        // The earliest cube owns coincident external faces when solids overlap.
        const coincident=j<index&&(sign>0?Math.abs(other.max[axis]-plane)<=EPS&&other.min[axis]<plane-EPS:Math.abs(other.min[axis]-plane)<=EPS&&other.max[axis]>plane+EPS);
        if(!coversOutward&&!coincident)continue;
        const cover=[other.min[u],other.min[v],other.max[u],other.max[v]];
        remaining=remaining.flatMap(r=>subtract(r,cover));
      }
      if(!remaining.length){hiddenFaces++;continue}
      if(remaining.length!==1||remaining[0].some((n,i)=>n!==rect[i]))partialFaces++;
      const affine=mapping(face,u,v);
      for(const part of remaining)pieces.push({face,axis,sign,plane,u,v,rect:part,affine,sourceRect:rect});
    }
  }
  const merged=mergeRectangles(pieces);
  const faces=merged.map(({face,u,v,rect,sourceRect,affine})=>{
    const p=face.p.map(point=>{
      const q=[...point];
      q[u]=Math.abs(point[u]-sourceRect[0])<=EPS?rect[0]:rect[2];
      q[v]=Math.abs(point[v]-sourceRect[1])<=EPS?rect[1]:rect[3];
      return q;
    });
    const vertexUV=p.map(point=>affine.map(([du,dv,offset])=>du*point[u]+dv*point[v]+offset));
    return {...face,p,vertexUV};
  });
  return {faces,stats:{cubes:cubes.length,input_faces:inputFaces,fully_hidden_faces:hiddenFaces,partially_covered_faces:partialFaces,clipped_rectangles:pieces.length,merged_exterior_faces:faces.length}};
}
