// Read-only independent OBJ parser and resource-binding inspection for staged artwork.
import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import {fileURLToPath} from 'node:url';
import {readGeometry,cross,sub,dot} from './geometry.mjs';

const here=path.dirname(fileURLToPath(import.meta.url)),repo=path.resolve(here,'../../..');
const prefix='art/model-review/reference-rebuild-2026-10-23/stage/';
const json=p=>JSON.parse(fs.readFileSync(p,'utf8'));
const hash=b=>crypto.createHash('sha256').update(b).digest('hex');
const check=(condition,message)=>{if(!condition)throw Error(message)};

export function inspectNativeMeshSolids(bb){
  return (bb.elements||[]).filter(e=>e.type==='mesh').map(element=>{
    const label=`${bb.model_identifier||bb.name}/${element.name}`;
    const entries=Object.entries(element.vertices||{});
    check(entries.length>=4,`${label}: too few solid vertices`);
    for(const [key,point] of entries)check(point.length===3&&point.every(Number.isFinite),`${label}/${key}: nonfinite native vertex`);
    const low=[0,1,2].map(axis=>Math.min(...entries.map(([,p])=>p[axis])));
    const high=[0,1,2].map(axis=>Math.max(...entries.map(([,p])=>p[axis])));
    const center=low.map((n,i)=>(n+high[i])/2),span=Math.max(...high.map((n,i)=>n-low[i]));
    const lengthTolerance=Math.max(1,span)*1e-9,areaTolerance=Math.max(1,span*span)*1e-12;
    const planeTolerance=Math.max(1,span)*1e-8,volumeTolerance=Math.max(1,span**3)*1e-12;
    const position=point=>JSON.stringify(point.map(n=>Object.is(n,-0)?0:n));
    const edges=new Map(),usedVertices=new Set(),faces=[];
    let volume=0,triangles=0,quads=0,minimumTriangleArea=Infinity,maximumPlaneError=0;
    for(const [name,face] of Object.entries(element.faces||{})){
      if(face.texture===null||face.texture===false||face.enabled===false)continue;
      const keys=face.vertices;
      check(Array.isArray(keys)&&(keys.length===3||keys.length===4),`${label}/${name}: expected triangle or quad`);
      const points=keys.map(key=>{
        const point=element.vertices[key];
        check(point!==undefined,`${label}/${name}: missing vertex ${key}`);
        check(face.uv?.[key]?.length===2&&face.uv[key].every(Number.isFinite),`${label}/${name}: missing or nonfinite UV for ${key}`);
        return point;
      });
      const positions=points.map(position);
      check(new Set(positions).size===points.length,`${label}/${name}: repeated face corner`);
      const firstCross=cross(sub(points[1],points[0]),sub(points[2],points[0])),firstArea=Math.hypot(...firstCross);
      check(firstArea>areaTolerance,`${label}/${name}: degenerate first triangle`);
      const normal=firstCross.map(n=>n/firstArea),faceIndex=faces.length;
      if(points.length===4){
        const planeError=Math.abs(dot(sub(points[3],points[0]),normal));
        maximumPlaneError=Math.max(maximumPlaneError,planeError);
        check(planeError<=planeTolerance,`${label}/${name}: non-planar quad (${planeError})`);
        for(let i=0;i<4;i++)check(dot(cross(sub(points[(i+1)%4],points[i]),sub(points[(i+2)%4],points[(i+1)%4])),normal)>areaTolerance,`${label}/${name}: nonconvex or degenerate quad corner`);
        quads++;
      }else triangles++;
      for(let i=1;i<points.length-1;i++){
        const triangleCross=cross(sub(points[i],points[0]),sub(points[i+1],points[0]));
        const area=Math.hypot(...triangleCross)/2;
        check(area*2>areaTolerance&&dot(triangleCross,normal)>areaTolerance,`${label}/${name}: degenerate or reversed face triangle`);
        minimumTriangleArea=Math.min(minimumTriangleArea,area);
        volume+=dot(sub(points[0],center),cross(sub(points[i],center),sub(points[i+1],center)))/6;
      }
      for(let i=0;i<points.length;i++){
        const a=positions[i],b=positions[(i+1)%points.length];
        check(Math.hypot(...sub(points[i],points[(i+1)%points.length]))>lengthTolerance,`${label}/${name}: zero-length edge`);
        const edgeKey=a<b?a+'|'+b:b+'|'+a;
        if(!edges.has(edgeKey))edges.set(edgeKey,[]);
        edges.get(edgeKey).push({face:faceIndex,direction:a<b?1:-1});
        usedVertices.add(a);
      }
      faces.push(name);
    }
    check(faces.length>=4,`${label}: too few faces for a closed solid`);
    const neighbors=faces.map(()=>[]);
    for(const [edge,uses] of edges){
      check(uses.length===2&&uses[0].direction+uses[1].direction===0,`${label}: open, nonmanifold or inconsistently directed edge ${edge}`);
      neighbors[uses[0].face].push(uses[1].face);neighbors[uses[1].face].push(uses[0].face);
    }
    const reached=new Set([0]),queue=[0];
    for(let cursor=0;cursor<queue.length;cursor++)for(const next of neighbors[queue[cursor]])if(!reached.has(next)){reached.add(next);queue.push(next)}
    check(reached.size===faces.length,`${label}: one named part contains disconnected surface shells`);
    check(volume>volumeTolerance,`${label}: native mesh must have positive signed volume (${volume})`);
    return {name:element.name,uuid:element.uuid,vertices:usedVertices.size,faces:faces.length,triangles,quads,closed_edge_pairs:edges.size,single_closed_shell:true,edge_directions_balanced:true,signed_volume_bb_units:volume,minimum_triangle_area_bb_units:minimumTriangleArea,maximum_quad_plane_error_bb_units:maximumPlaneError,degenerate_faces:0,nonplanar_quads:0};
  });
}

export function inspectStagedExport(){
  const manifest=json(path.join(here,'stage-manifest.json'));
  return manifest.models.map(m=>{
    const source=fs.readFileSync(path.join(here,m.model_path)),bb=JSON.parse(source.toString('utf8'));
    check(hash(source)===m.editable_sha256,`${m.asset}: staged source hash is stale`);
    const meshSolids=inspectNativeMeshSolids(bb),geometry=readGeometry(bb);
    const vertices=[],uvs=[],normals=[],polygons=[],libraries=[],materials=[];
    let material=null;
    const obj=fs.readFileSync(path.join(repo,m.runtime.solid_obj));
    for(const line of obj.toString('utf8').split(/\r?\n/)){
      const [kind,...values]=line.trim().split(/\s+/);
      if(kind==='v')vertices.push(values.map(Number));
      if(kind==='vt')uvs.push(values.map(Number));
      if(kind==='vn')normals.push(values.map(Number));
      if(kind==='mtllib')libraries.push(...values);
      if(kind==='usemtl'){material=values[0];materials.push(material)}
      if(kind==='f')polygons.push({material,indices:values.map(value=>value.split('/').map(Number))});
    }
    check(polygons.length===geometry.faces.length&&polygons.length===m.runtime.faces,`${m.asset}: polygon count differs`);
    const cornerCount=polygons.reduce((sum,polygon)=>sum+polygon.indices.length,0);
    check(vertices.length===cornerCount&&uvs.length===vertices.length&&normals.length===vertices.length,`${m.asset}: unexpected unused or missing OBJ data`);
    check(libraries.length===1&&libraries[0]===path.basename(m.runtime.mtl),`${m.asset}: wrong OBJ material library`);
    check(materials.every(value=>value==='artwork'),`${m.asset}: wrong OBJ material`);
    let positionError=0,uvError=0,normalError=0;
    polygons.forEach((polygon,i)=>{
      const face=geometry.faces[i],tile=m.material_tiles[face.texture];
      check(polygon.indices.length===3||polygon.indices.length===4,`${m.asset}: polygon ${i} is not a triangle or quad`);
      check(polygon.material==='artwork'&&polygon.indices.length===face.p.length,`${m.asset}: invalid polygon ${i}`);
      const points=[];
      polygon.indices.forEach(([vi,ti,ni],j)=>{
        check([vi,ti,ni].every(n=>Number.isInteger(n)&&n>0),`${m.asset}: invalid OBJ index`);
        const p=vertices[vi-1],uv=uvs[ti-1],normal=normals[ni-1];
        check(p?.length===3&&uv?.length===2&&normal?.length===3,`${m.asset}: missing referenced OBJ data`);
        check([...p,...uv,...normal].every(Number.isFinite),`${m.asset}: nonfinite OBJ data`);
        points.push(p);
        positionError=Math.max(positionError,...p.map((n,k)=>Math.abs(n-(face.p[j][k]+m.runtime.coordinate_offset)/16)));
        uvError=Math.max(uvError,...uv.map((n,k)=>Math.abs(n-(face.vertexUV[j][k]+(k?tile.y:tile.x))/m.runtime.atlas_size)));
        normalError=Math.max(normalError,...normal.map((n,k)=>Math.abs(n-face.n[k])));
      });
      check(dot(cross(sub(points[1],points[0]),sub(points[2],points[0])),face.n)>0,`${m.asset}: OBJ winding is reversed`);
    });
    const triangles=polygons.filter(polygon=>polygon.indices.length===3).length,quads=polygons.length-triangles;
    check(triangles===m.runtime.triangles&&quads===m.runtime.quads,`${m.asset}: triangle/quad counts differ from manifest`);
    check(positionError<=5.1e-10&&uvError<=5.1e-10&&normalError<=5.1e-10,`${m.asset}: OBJ differs from source geometry or UVs`);
    const dimensions=geometry.bounds.max.map((n,i)=>n-geometry.bounds.min[i]);
    check(dimensions.every((n,i)=>n<=m.target_size.blockbench_units[i]+1e-6&&Math.abs(n-m.dimensions[i])<1e-7),`${m.asset}: dimensions exceed budget or differ from manifest`);
    const mtl=fs.readFileSync(path.join(repo,m.runtime.mtl)),mtlText=mtl.toString('utf8');
    const map=mtlText.match(/^map_Kd\s+(.+)$/m)?.[1]?.trim(),materialName=mtlText.match(/^newmtl\s+(.+)$/m)?.[1]?.trim();
    check(map===`entropy_ice_dragon:item/${m.asset}`&&materialName==='artwork',`${m.asset}: MTL binding differs`);
    const productionMtl=fs.readFileSync(path.join(repo,m.runtime.mtl.slice(prefix.length)));
    const productionMtlText=productionMtl.toString('utf8');
    check(productionMtlText.match(/^map_Kd\s+(.+)$/m)?.[1]?.trim()===map,`${m.asset}: MTL atlas reference changed from production`);
    const jsonResources=[];
    for(const resource of [m.runtime.item_json,m.runtime.entity_json].filter(Boolean)){
      check(resource.startsWith(prefix),`${m.asset}: resource is not staged`);
      const bytes=fs.readFileSync(path.join(repo,resource)),staged=JSON.parse(bytes.toString('utf8'));
      const original=json(path.join(repo,resource.slice(prefix.length))),child=staged.children?.solid;
      check(child?.model===`entropy_ice_dragon:models/mesh/${m.asset}_solid.obj`&&child?.loader==='neoforge:obj',`${m.asset}: JSON model binding differs`);
      check(child.model===original.children?.solid?.model&&child.textures?.particle===original.children?.solid?.textures?.particle,`${m.asset}: JSON resource references changed`);
      check(JSON.stringify(staged.overrides)===JSON.stringify(original.overrides)&&JSON.stringify(staged.display)===JSON.stringify(original.display),`${m.asset}: appearance routes or display transforms changed`);
      jsonResources.push({path:resource,sha256:hash(bytes),references_unchanged:true,entire_json_unchanged:JSON.stringify(staged)===JSON.stringify(original)});
    }
    const atlas=fs.readFileSync(path.join(repo,m.runtime.atlas));
    check(atlas.readUInt32BE(16)===m.runtime.atlas_size&&atlas.readUInt32BE(20)===m.runtime.atlas_size&&hash(atlas)===m.atlas_sha256,`${m.asset}: atlas differs`);
    return {asset:m.asset,editable_sha256:hash(source),staged_obj_sha256:hash(obj),staged_mtl_sha256:hash(mtl),native_material_count:bb.textures.length,construction:meshSolids.length?'assembly of intersecting named closed mesh parts; intersections retained, no boolean union':'native cubes',native_mesh_parts:meshSolids.length,native_cube_count:bb.elements.filter(e=>!e.type||e.type==='cube').length,mesh_solids:meshSolids,combined_union_boundary_inspected:false,inter_part_connectivity_inspected:false,self_intersections_inspected:false,faces:polygons.length,triangles,quads,triangle_equivalent:triangles+2*quads,obj_corners:cornerCount,dimensions,target_dimensions:m.target_size.blockbench_units,within_dimension_budget:true,maximum_obj_position_error_blocks:positionError,maximum_obj_uv_error_normalized:uvError,maximum_obj_normal_error:normalError,outward_winding:true,winding_scope:meshSolids.length?'each individual closed mesh part':'exported cube faces',mtl_reference_unchanged:true,mtl_bytes_unchanged:mtl.equals(productionMtl),json_resources:jsonResources};
  });
}

if(typeof process!=='undefined'&&process.argv[1]&&path.resolve(process.argv[1])===fileURLToPath(import.meta.url))console.log(JSON.stringify(inspectStagedExport(),null,2));
