// Read-only independent OBJ parser and resource-binding inspection for staged artwork.
import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import {fileURLToPath} from 'node:url';
import {readGeometry,cross,sub,dot} from './geometry.mjs';

const here=path.dirname(fileURLToPath(import.meta.url)),repo=path.resolve(here,'../../..');
const prefix='art/model-review/reference-refinement-2026-10-23/stage/';
const json=p=>JSON.parse(fs.readFileSync(p,'utf8'));
const hash=b=>crypto.createHash('sha256').update(b).digest('hex');
const check=(condition,message)=>{if(!condition)throw Error(message)};

export function inspectStagedExport(){
  const manifest=json(path.join(here,'stage-manifest.json'));
  return manifest.models.map(m=>{
    const source=fs.readFileSync(path.join(here,m.model_path)),bb=JSON.parse(source.toString('utf8')),geometry=readGeometry(bb);
    check(hash(source)===m.editable_sha256,`${m.asset}: staged source hash is stale`);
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
    check(vertices.length===polygons.length*4&&uvs.length===vertices.length&&normals.length===vertices.length,`${m.asset}: unexpected unused or missing OBJ data`);
    check(libraries.length===1&&libraries[0]===path.basename(m.runtime.mtl),`${m.asset}: wrong OBJ material library`);
    check(materials.every(value=>value==='artwork'),`${m.asset}: wrong OBJ material`);
    let positionError=0,uvError=0,normalError=0;
    polygons.forEach((polygon,i)=>{
      const face=geometry.faces[i],tile=m.material_tiles[face.texture];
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
      check(dot(cross(sub(points[1],points[0]),sub(points[3],points[0])),face.n)>0,`${m.asset}: OBJ winding is reversed`);
    });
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
    return {asset:m.asset,editable_sha256:hash(source),staged_obj_sha256:hash(obj),staged_mtl_sha256:hash(mtl),native_material_count:bb.textures.length,faces:polygons.length,dimensions,target_dimensions:m.target_size.blockbench_units,within_dimension_budget:true,maximum_obj_position_error_blocks:positionError,maximum_obj_uv_error_normalized:uvError,maximum_obj_normal_error:normalError,outward_winding:true,mtl_reference_unchanged:true,mtl_bytes_unchanged:mtl.equals(productionMtl),json_resources:jsonResources};
  });
}

if(typeof process!=='undefined'&&process.argv[1]&&path.resolve(process.argv[1])===fileURLToPath(import.meta.url))console.log(JSON.stringify(inspectStagedExport(),null,2));
