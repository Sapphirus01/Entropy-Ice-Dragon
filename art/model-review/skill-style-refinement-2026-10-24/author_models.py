"""Refine approved supplemental parts using unchanged formal texture atlases.

This is artwork authoring, not Minecraft datagen. Only the five named model JSONs
are published. Historical assets and the eight reference models are read-only.
"""
from pathlib import Path
import base64
import hashlib
import json
import math
import shutil
import uuid

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
ASSETS = ROOT / 'src/main/resources/assets/entropy_ice_dragon'
ROLES = ['body', 'plate', 'edge', 'dark', 'lower', 'core', 'gold', 'pale', 'tip', 'transition']
TILES = {role: (2 + (i % 7) * 36, 2 + (i // 7) * 68) for i, role in enumerate(ROLES)}
DENSITY = 1.148


def sha(data):
    return hashlib.sha256(data).hexdigest()


def save_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')


def part(name, polygon, bottom, top, front='body', wall='dark', back='body'):
    return dict(name=name, polygon=polygon, bottom=bottom, top=top,
                front=front, wall=wall, back=back)


def mirror(poly):
    return [(-x, y) for x, y in reversed(poly)]


def vane():
    outline = [(-1.7,-5.5),(-2.5,-4.4),(-2.5,-2.5),(-1.8,.3),(-.6,3.6),
               (.1,5.5),(.7,3.5),(1.4,.6),(2.2,-1.8),(2.5,-3.9),(.8,-5.0),(.3,-4.4)]
    return [
        part('swept_crystal_blank', outline, [-1.0,0,.07], [.20,0,-.035], wall='lower'),
        part('long_port_roof', [(-2.3,-3.8),(-1.7,-4.8),(-.4,-3.4),(-.12,4.7),
                               (-.65,3.1),(-1.5,.2)], [.12,0,-.03], [.91,.17,-.07], 'plate'),
        part('short_starboard_roof', [(.1,-4.4),(1.8,-3.7),(2.25,-2.1),(1.2,.5),
                                     (.35,3.1),(.0,.2)], [.14,0,-.03], [.80,-.18,-.06], 'body', 'lower'),
        part('short_recess_bed', [(-.23,-3.6),(.50,-3.5),(.60,-1.2),(.08,-.4),(-.22,-1.1)],
             .18,.42,'dark','dark','lower'),
        part('violet_inset', [(-.09,-3.2),(.34,-3.1),(.38,-1.45),(.12,-.85),(-.08,-1.5)],
             .4,.56,'core','transition','lower'),
        part('icy_swept_keel', [(-.7,-4.25),(-.38,-4.45),(.1,4.9),(.02,5.5),
                               (-.28,3.8),(-.6,.25)], [.56,0,-.04], [1.1,0,-.14], 'edge','plate','body'),
        part('rear_root_bevel', [(-2.1,-4.4),(-1.2,-5.3),(.2,-4.5),(1.5,-4.6),(2.2,-3.4),
                                 (.4,-2.8),(-1.4,-3.2)], -1.35,-.77,'lower','dark','lower'),
        part('small_root_binding', [(-1.3,-4.7),(-.82,-5.0),(-.63,-4.35),(-1.08,-4.05)], .25,.51,'gold','lower'),
    ]


def corner():
    p = []
    for side in [-1, 1]:
        transform = lambda poly: poly if side > 0 else mirror(poly)
        p += [
            part(f'arm_{side}_cut_blank', transform([(0,0),(1.35,-.8),(5.85,-5.55),
                 (5.4,-6),(4.22,-5.45),(-.05,-2.05),(-.65,-1.0)]),
                 [-1.18,0,-.11], [.28,0,.02], 'body','dark','lower'),
            part(f'arm_{side}_roof', transform([(.15,-.3),(1.1,-1.0),(5.5,-5.5),
                 (4.40,-5.30),(.16,-1.85),(-.25,-1.05)]), [.25,0,.02], [1.05,0,.11], 'plate','body','body'),
            part(f'arm_{side}_outer_ice', transform([(.5,-.35),(1.3,-.9),(4.7,-4.5),
                 (4.5,-4.7),(.9,-1.1),(.25,-.7)]), [.6,0,.09],[1.2,0,.14], 'edge','plate','body'),
            part(f'arm_{side}_tip_cut', transform([(4.9,-5.1),(5.65,-5.65),(5.37,-5.92),
                 (4.75,-5.3)]), -.18,.34, 'edge','plate','body'),
            part(f'arm_{side}_gold_joint', transform([(2.20,-3.10),(2.46,-3.36),(3.12,-2.84),
                 (2.85,-2.58)]), .34,.96,'gold','lower','body'),
        ]
    p += [part('apex_dark_recess',[(-.44,-1.1),(0,-1.72),(.44,-1.1),(0,-.40)], .29,1.03,'dark'),
          part('apex_violet_inset',[(-.25,-1.02),(0,-1.40),(.25,-1.02),(0,-.64)], 1.0,1.13,'core','transition')]
    return p


def core():
    return [
        part('short_diamond_blank',[(-.35,-3.7),(-1.5,-2.3),(-2,-.65),(-1.8,1.35),
             (-.72,3.2),(0,4.5),(.66,3.5),(1.68,1.3),(2,-.5),(1.05,-2.6),(.22,-3.7)],
             [-.94,0,.08],[.35,0,-.04],'body','dark','lower'),
        part('left_raised_roof',[(-.22,-2.9),(-1.6,-1.8),(-1.78,-.4),(-1.37,1.7),
             (-.45,3.3),(-.14,1.0),(-.28,-.3)], [.32,0,-.04],[1.34,.25,-.10],'plate','body'),
        part('right_offset_roof',[(.30,-2.5),(1.55,-1.4),(1.77,-.3),(1.4,1.45),
             (.52,3.0),(.18,1.05),(.36,-.45)], [.34,0,-.04],[1.20,-.20,-.09],'body','dark'),
        part('short_inner_socket',[(-.30,-2.05),(.46,-1.85),(.52,-.38),(.12,.55),(-.24,-.12)],
             .34,.70,'dark','dark'),
        part('violet_spindle',[(-.10,-1.8),(.24,-1.6),(.30,-.42),(.1,.10),(-.08,-.35)],
             .69,1.00,'core','transition','lower'),
        part('upper_blue_keel',[(-.5,.1),(-.7,1.25),(-.26,3.6),(0,4.5),(.14,3.0),(.06,.25)],
             [.60,0,-.06],[1.52,0,-.22],'edge','plate','body'),
        part('lower_long_bevel',[(-.75,-3.1),(-1.75,-1.1),(-1.48,1.25),(-.2,3.6),
             (.9,1.7),(1.7,-.5),(.65,-2.9)], [-1.25,0,.08],[-.65,0,.04],'body','dark','lower'),
        part('root_gold_socket',[(-.58,-3.5),(.45,-3.5),(.65,-2.94),(.12,-2.72),(-.58,-3.0)],
             -.55,.56,'gold','lower','body'),
    ]


def prong():
    return [
        part('swept_side_blank',[(0,-3.5),(1.4,-3.45),(2.55,-1.6),(2.7,.0),(2.3,2.5),
             (2.13,3.5),(1.75,2.7),(1.5,1.0),(.72,-.8),(.12,-1.8)],
             [-.91,0,.09],[.91,0,-.09],'body','dark','body'),
        part('outer_broad_roof',[(.6,-2.9),(1.24,-3.1),(2.30,-1.45),(2.4,.1),
             (2.15,2.7),(1.85,1.25),(1.25,-.45)], [.70,0,-.08],[1.35,-.13,-.12], 'plate','body','plate'),
        part('inner_cutting_lip',[(.08,-2.9),(.36,-2.8),(.88,-1.0),(1.66,.95),
             (2.13,3.5),(1.75,2.7),(1.40,1.1),(.70,-.7)],
             [-1.28,0,.15],[1.28,0,-.15],'edge','plate','edge'),
        part('root_recess',[(.38,-2.6),(.84,-2.5),(1.19,-1.25),(.93,-1.0),(.55,-1.7)],
             -1.05,1.05,'dark','dark','dark'),
        part('short_violet_cleft',[(.52,-2.38),(.70,-2.28),(.98,-1.40),(.83,-1.3),(.62,-1.8)],
             -1.12,1.12,'core','transition','core'),
        part('back_outer_bevel',[(.7,-3.0),(1.4,-2.8),(2.43,-1.3),(2.38,.7),(2.02,2.9),
             (1.70,.8),(1.1,-.7)],[-1.30,0,.12],[-.78,0,.07],'body','lower','plate'),
    ]


def ribbon(end, root_width, tip_width):
    x,y = end
    length=math.hypot(x,y)
    nx,ny=-y/length,x/length
    return [(nx*root_width/2,ny*root_width/2),
            (x+nx*tip_width/2,y+ny*tip_width/2),
            (x-nx*tip_width/2,y-ny*tip_width/2),
            (-nx*root_width/2,-ny*root_width/2)]


def crack():
    parts=[]
    for i,end in enumerate([(3.28,4.30),(-2.60,3.1),(2.9,-3.25),(-2.40,-2.5),(.1,3.4)]):
        parts.append(part(f'connected_fracture_{i}',ribbon(end,1.50,.32),-.4,.23,'plate','dark','body'))
        x,y=end; length=math.hypot(x,y); nx,ny=-y/length,x/length
        # A single thin cut follows the branch, rather than a vertical stripe on every step.
        poly=[(a+nx*.20,b+ny*.20) for a,b in ribbon((x*.91,y*.91),.25,.08)]
        parts.append(part(f'one_sided_icy_lip_{i}',poly,.20,.39,'edge','body','body'))
    parts += [part('central_dark_cleft',[(-.65,0),(-.20,-.65),(.50,-.20),(.60,.5),(-.10,.85)],
                   .22,.49,'dark','dark'),
              part('buried_violet_knot',[(-.27,.05),(-.05,-.30),(.29,-.04),(.24,.38),(-.1,.53)],
                   .47,.68,'core','transition')]
    return parts


def inside(poly,x,y):
    result=False
    for a,b in zip(poly,poly[-1:]+poly[:-1]):
        if (a[1]>y)!=(b[1]>y) and x<(b[0]-a[0])*(y-a[1])/(b[1]-a[1])+a[0]:
            result=not result
    return result


def height(value,x,y):
    return value[0]+value[1]*x+value[2]*y if isinstance(value,list) else value


def voxelize(parts,lo,hi,grid):
    pitch=[(hi[i]-lo[i])/grid[i] for i in range(3)]
    cells={}
    for index,p in enumerate(parts):
        for y in range(grid[1]):
            yy=lo[1]+(y+.5)*pitch[1]
            for x in range(grid[0]):
                xx=lo[0]+(x+.5)*pitch[0]
                if not inside(p['polygon'],xx,yy): continue
                bottom,top=height(p['bottom'],xx,yy),height(p['top'],xx,yy)
                z0=max(0,math.floor((bottom-lo[2]+1e-8)/pitch[2]))
                z1=min(grid[2]-1,math.ceil((top-lo[2]-1e-8)/pitch[2])-1)
                for z in range(z0,z1+1):
                    old=cells.get((x,y,z))
                    if old is None or top>=old[1]-1e-8: cells[x,y,z]=(index,top)
    remaining=dict(cells); boxes=[]
    for x,y,z in sorted(cells,key=lambda c:(c[2],c[1],c[0])):
        cell=remaining.get((x,y,z))
        if cell is None: continue
        style=cell[0]
        match=lambda xx,yy,zz: remaining.get((xx,yy,zz),(-1,0))[0]==style
        X,Y,Z=x+1,y+1,z+1
        while match(X,y,z): X+=1
        while all(match(xx,Y,z) for xx in range(x,X)): Y+=1
        while all(match(xx,yy,Z) for xx in range(x,X) for yy in range(y,Y)): Z+=1
        for xx in range(x,X):
            for yy in range(y,Y):
                for zz in range(z,Z): del remaining[xx,yy,zz]
        visible={
            'west':any((x-1,yy,zz) not in cells for yy in range(y,Y) for zz in range(z,Z)),
            'east':any((X,yy,zz) not in cells for yy in range(y,Y) for zz in range(z,Z)),
            'down':any((xx,y-1,zz) not in cells for xx in range(x,X) for zz in range(z,Z)),
            'up':any((xx,Y,zz) not in cells for xx in range(x,X) for zz in range(z,Z)),
            'north':any((xx,yy,z-1) not in cells for xx in range(x,X) for yy in range(y,Y)),
            'south':any((xx,yy,Z) not in cells for xx in range(x,X) for yy in range(y,Y)),
        }
        if not any(visible.values()): continue
        boxes.append({'from':[lo[i]+v*pitch[i] for i,v in enumerate((x,y,z))],
                      'to':[lo[i]+v*pitch[i] for i,v in enumerate((X,Y,Z))],
                      'style':parts[style], 'visible':visible})
    return boxes,pitch,len(cells)


SPECS=[
    ('entropy_chaos_vane','entropy_chaos_icicle',vane,[-2.5,-5.5,-1.35],[2.5,5.5,1.35],[19,33,7],'skill-animations-2026-10-23'),
    ('entropy_exile_corner','entropy_ice_scale',corner,[-5.85,-6,-1.2],[5.85,0,1.2],[39,23,7],'skill-animations-2026-10-23'),
    ('entropy_timeline_core','entropy_order_missile',core,[-2,-3.7,-1.25],[2,4.5,1.78],[17,29,7],'avatar-timeline-2026-10-24'),
    ('entropy_timeline_prong','entropy_order_fragment',prong,[0,-3.5,-1.37],[2.7,3.5,1.37],[13,25,7],'avatar-timeline-2026-10-24'),
    ('entropy_avatar_crack','entropy_order_fragment',crack,[-2.825,-3.5,-.4],[3.5,4.5,.68],[31,39,5],'avatar-timeline-2026-10-24'),
]


def author(spec):
    name,texture_name,make,lo,hi,grid,old_folder=spec
    parts=make(); boxes,pitch,cells=voxelize(parts,lo,hi,grid)
    texture=ASSETS/f'textures/item/{texture_name}.png'
    texture_bytes=texture.read_bytes()
    texture_uuid=str(uuid.uuid5(uuid.NAMESPACE_URL,name+'/formal-atlas'))
    elements=[]; runtime=[]; face_roles={}
    for i,box in enumerate(boxes):
        x0,y0,z0=box['from'];x1,y1,z1=box['to'];s=DENSITY
        native_uv={'south':[16+x0*s,32-y1*s,16+x1*s,32-y0*s],
                   'north':[16+x1*s,32-y1*s,16+x0*s,32-y0*s],
                   'east':[16+z1*s,32-y1*s,16+z0*s,32-y0*s],
                   'west':[16+z0*s,32-y1*s,16+z1*s,32-y0*s],
                   'up':[16+x0*s,32+z0*s,16+x1*s,32+z1*s],
                   'down':[16+x0*s,32+z1*s,16+x1*s,32+z0*s]}
        role=box['style'];faces={};rf={}
        for face,uv in native_uv.items():
            if not box['visible'][face]: continue
            material=role['front'] if face=='south' else role['back'] if face=='north' else role['wall']
            u,v=TILES[material]
            atlas=[uv[0]+u,uv[1]+v,uv[2]+u,uv[3]+v]
            faces[face]={'uv':atlas,'texture':texture_uuid}
            rf[face]={'uv':[q/16 for q in atlas],'texture':'#material'}
            face_roles[material]=face_roles.get(material,0)+1
        start=[v+8 for v in box['from']];end=[v+8 for v in box['to']]
        elements.append({'name':role['name']+'_'+str(i),'type':'cube',
                         'uuid':str(uuid.uuid5(uuid.NAMESPACE_URL,name+'/'+str(i))),
                         'from':start,'to':end,'origin':[8,8,8],'rotation':[0,0,0],
                         'box_uv':False,'rescale':False,'faces':faces})
        runtime.append({'from':start,'to':end,'shade':True,'faces':rf})
    bb={'meta':{'format_version':'5.0','model_format':'free','box_uv':False},'name':name,
        'resolution':{'width':256,'height':256},'elements':elements,
        'outliner':[e['uuid'] for e in elements],'animations':[],
        'textures':[{'uuid':texture_uuid,'id':'0','name':texture.name,'width':256,'height':256,
                     'uv_width':256,'uv_height':256,'mode':'bitmap',
                     'source':'data:image/png;base64,'+base64.b64encode(texture_bytes).decode()}]}
    resource={'ambientocclusion':False,'render_type':'minecraft:cutout',
              'textures':{'material':f'entropy_ice_dragon:item/{texture_name}',
                          'particle':f'entropy_ice_dragon:item/{texture_name}_particle'},'elements':runtime}
    target=ASSETS/f'models/entity/{name}.json'
    old=HERE/'before'/name
    if not (old/'runtime.json').exists():
        old.mkdir(parents=True,exist_ok=True)
        shutil.copyfile(target,old/'runtime.json')
        shutil.copyfile(HERE.parent/old_folder/name/'model.bbmodel',old/'model.bbmodel')
    plan={'name':name,'target_size':{'blockbench_units':[hi[i]-lo[i] for i in range(3)],
                                   'fit_policy':'retain prior component bounds'},
          'pivot':[8,8,8],'axis':'+Y','front':'+Z','texture_source':str(texture.relative_to(ROOT)),
          'texture_sha256':sha(texture_bytes),'uv_pixels_per_bb_unit':DENSITY,
          'parts':parts,'lattice':{'grid':grid,'pitch':pitch,'occupied_cells':cells},'cubes':elements}
    save_json(HERE/name/'plan.json',plan);save_json(HERE/name/'model.bbmodel',bb)
    save_json(target,resource)
    return {'name':name,'texture':texture_name,'cuboids':len(elements),
            'exterior_face_bindings':sum(face_roles.values()),'face_roles':face_roles,
            'runtime':str(target.relative_to(ROOT)).replace('\\','/'),
            'runtime_sha256':sha(target.read_bytes()),'source_sha256':sha((HERE/name/'model.bbmodel').read_bytes()),
            'plan_sha256':sha((HERE/name/'plan.json').read_bytes()),
            'texture_sha256':sha(texture_bytes),'uv_pixels_per_bb_unit':DENSITY}


if __name__=='__main__':
    # Protect a user's later edits if this authoring script is run again.
    previous_path=HERE/'manifest.json'
    if previous_path.exists():
        previous=json.loads(previous_path.read_text(encoding='utf-8'))
        for m in previous['models']:
            if sha((ROOT/m['runtime']).read_bytes())!=m['runtime_sha256']:
                raise RuntimeError('Runtime changed outside this authoring revision: '+m['runtime'])
            if sha((HERE/m['name']/'model.bbmodel').read_bytes())!=m['source_sha256']:
                raise RuntimeError('Editable model changed outside this authoring revision: '+m['name'])
            if 'plan_sha256' in m and sha((HERE/m['name']/'plan.json').read_bytes())!=m['plan_sha256']:
                raise RuntimeError('Plan changed outside this authoring revision: '+m['name'])
        for relative,digest in previous['protected_formal_resources'].items():
            if sha((ROOT/relative).read_bytes())!=digest:
                raise RuntimeError('Formal reference resource changed; inspect before reauthoring: '+relative)
    formal=json.loads((HERE.parent/'release-0.20.23/manifest.json').read_text(encoding='utf-8'))
    protected={f['path']:sha((ROOT/f['path']).read_bytes()) for f in formal['current_files']}
    results=[author(s) for s in SPECS]
    save_json(HERE/'manifest.json',{'date':'2026-10-24','models':results,
                                  'protected_formal_resources':protected,'textures_modified':False,
                                  'validation':'Static artwork only; IDEA/game acceptance pending.'})
    print(json.dumps([{'name':r['name'],'cuboids':r['cuboids'],'face_bindings':r['exterior_face_bindings']} for r in results]))
