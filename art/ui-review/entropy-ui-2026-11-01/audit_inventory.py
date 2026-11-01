from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
from io import BytesIO
import zipfile, hashlib, json, datetime, collections, math

SOURCE = Path('C:/Users/Administrator/Desktop/Assets/Entropy Ice Dragon')
OUT = Path(__file__).parent
OUT.mkdir(parents=True, exist_ok=True)
records, archives, images, dedupe = [], [], {}, {}
def classify(name):
    if name.startswith('Buff图标/'): return 'buff_icon'
    if name.startswith('Ui大礼包/'): return 'skill_icon_out_of_scope'
    if '成长条' in Path(name).name: return 'growth_bar'
    if '魔力块' in name: return 'mana_out_of_scope'
    if Path(name).name == '法条.png': return 'casting_bar'
    if Path(name).name == '灵魂容器.png': return 'soul_container'
    if Path(name).name.startswith('抉择'): return 'selection_portrait_atlas'
    if '改.png' in name or any(x in Path(name).name for x in ['一级','二级','三级','四级']): return 'growth_stage_head'
    return 'unclassified'
def add(data, name, kind, container=None, mtime=None, raw_name=None):
    rid = f'S{len(records)+1:03d}'
    sha = hashlib.sha256(data).hexdigest()
    r = dict(id=rid, source_kind=kind, path=name, container=container, raw_zip_name=raw_name, byte_size=len(data), sha256=sha, source_mtime=mtime)
    try:
        im = Image.open(BytesIO(data)); rgba=im.convert('RGBA'); alpha=rgba.getchannel('A'); hist=alpha.histogram()
        pixelsha=hashlib.sha256(str(rgba.size).encode()+rgba.tobytes()).hexdigest()
        logical_name=f'{Path(container).stem}/{name}' if container else name
        r.update(format=im.format, mode=im.mode, width=im.width,height=im.height, category=classify(logical_name), pixel_sha256=pixelsha, alpha_min=alpha.getextrema()[0],alpha_max=alpha.getextrema()[1],transparent_pixels=hist[0],partial_alpha_pixels=sum(hist[1:255]),opaque_pixels=hist[255],content_bbox=alpha.getbbox(), frame_count=getattr(im,'n_frames',1))
        r['same_bytes_as'] = dedupe.get(sha)
        if sha not in dedupe: dedupe[sha]=rid; images[rid]=rgba.copy()
    except Exception as exc: r['image_error']=str(exc)
    records.append(r)

for p in sorted(SOURCE.rglob('*'), key=lambda p:p.relative_to(SOURCE).as_posix()):
    if not p.is_file(): continue
    rel=p.relative_to(SOURCE).as_posix(); data=p.read_bytes(); mtime=datetime.datetime.fromtimestamp(p.stat().st_mtime, datetime.timezone.utc).isoformat()
    if p.suffix.lower()=='.zip':
        z=dict(path=rel,byte_size=len(data),sha256=hashlib.sha256(data).hexdigest(),mtime=mtime,entries=[])
        with zipfile.ZipFile(BytesIO(data)) as archive:
            for entry in archive.infolist():
                raw=entry.filename; name=raw
                if not (entry.flag_bits & 0x800):
                    try: name=raw.encode('cp437').decode('gbk')
                    except UnicodeError: pass
                z['entries'].append(dict(name=name,raw_name=raw,is_directory=entry.is_dir(),size=entry.file_size,crc=entry.CRC,date_time=entry.date_time))
                if not entry.is_dir():
                    add(archive.read(entry),name,'zip_entry',rel,entry.date_time,raw)
                    z['entries'][-1]['source_id']=records[-1]['id']
        archives.append(z)
    else: add(data,rel,'file',mtime=mtime)

font=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',14)
small=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',12)
unique=[r for r in records if r['id'] in images]
sheets=[]
for prefix, group in [('requested',[r for r in unique if r['category'] not in ('skill_icon_out_of_scope','mana_out_of_scope')]),('mana-out-of-scope',[r for r in unique if r['category']=='mana_out_of_scope']),('skills-out-of-scope',[r for r in unique if r['category']=='skill_icon_out_of_scope'])]:
    for page in range(math.ceil(len(group)/30)):
        batch=group[page*30:(page+1)*30]; cw,ch,cols=260,190,5
        sheet=Image.new('RGB',(cw*cols,ch*math.ceil(len(batch)/cols)+48),(28,31,39)); draw=ImageDraw.Draw(sheet)
        draw.text((12,12),f'{prefix} / page {page+1} / nearest-neighbor previews; source IDs below',font=font,fill='white')
        for i,r in enumerate(batch):
            x=(i%cols)*cw;y=(i//cols)*ch+48
            draw.rectangle((x+4,y+4,x+cw-4,y+ch-4),outline=(80,85,95))
            # Checkerboard reveals transparent pixels. Only the audit preview is resized.
            for yy in range(y+9,y+139,10):
                for xx in range(x+9,x+cw-9,10):
                    shade=75 if ((xx-x)//10+(yy-y)//10)%2 else 100
                    draw.rectangle((xx,yy,min(xx+9,x+cw-10),min(yy+9,y+138)),fill=(shade,shade,shade))
            im=images[r['id']]; scale=min(6,240/im.width,124/im.height)
            thumb=im.resize((max(1,round(im.width*scale)),max(1,round(im.height*scale))),Image.Resampling.NEAREST)
            sheet.paste(thumb,(x+(cw-thumb.width)//2,y+10+(124-thumb.height)//2),thumb)
            draw.text((x+10,y+141),f"{r['id']}  {r['width']}x{r['height']}  {r['mode']}",font=small,fill='white')
            label=Path(r['path']).name
            draw.text((x+10,y+162),label,font=small,fill='white')
        name=f'contact-{prefix}-{page+1:02d}.png'; sheet.save(OUT/name)
        sheets.append(dict(file=name,source_ids=[r['id'] for r in batch]))

for r in unique:
    if r['category'] != 'selection_portrait_atlas': continue
    im=images[r['id']]
    preview=Image.new('RGB',(max(430,im.width*4+32),im.height*4+70),(28,31,39))
    pd=ImageDraw.Draw(preview)
    pd.text((12,10),f"{r['id']}  {r['path']}  {im.width}x{im.height}  x4",font=font,fill='white')
    pd.text((12,33),'Full atlas, uncut / nearest-neighbor preview',font=small,fill='white')
    preview.paste(im.resize((im.width*4,im.height*4),Image.Resampling.NEAREST),(12,58))
    name='contact-selection-portrait-full.png'; preview.save(OUT/name)
    sheets.append(dict(file=name,source_ids=[r['id']]))

groups=collections.defaultdict(list)
pixels=collections.defaultdict(list)
for r in records:
    groups[r['sha256']].append(r['id'])
    if 'pixel_sha256' in r: pixels[r['pixel_sha256']].append(r['id'])
result=dict(source_root=str(SOURCE),audit_utc=datetime.datetime.now(datetime.timezone.utc).isoformat(),scope='Read-only inventory; preview sheets only; no source assets changed.',archive_count=len(archives),source_record_count=len(records),unique_byte_images=len(images),archives=archives,records=records,byte_duplicate_groups=[g for g in groups.values() if len(g)>1],pixel_duplicate_groups=[g for g in pixels.values() if len(g)>1],contact_sheets=sheets)
result['visual_review'] = dict(method=f'All {len(images)} unique images visually inspected on nearest-neighbor contact sheets on 2026-11-01; casting frame and newly supplied portrait atlas also opened directly.',selection_portrait='The newly supplied 抉择…….png is a 49x294 opaque RGBA vertical portrait atlas; image includes colored and grayscale dragon artwork. Internal frame/UV layout needs project-side confirmation.',notes={'buff_icon':'15 small cyan/blue/purple status symbols; name-to-effect matching still requires project-side inspection.','growth_stage_head':'Four 22x22 blue dragon heads with white outline and increasing cyan ice aura; stages 1 and 2 look close but differ in pixels.','casting_bar':'197x46 grayscale/black ornate horizontal frame with a central crest, dragon profiles and narrow lower track. No separate colored fill image supplied.','soul_container':'16x16 blue/gold dragon-head object icon.','growth_bar':'Six pieces: left/right caps in color and gray plus color and gray central segment. White exterior borders are opaque artwork, not preview artifacts.','skill_icon_out_of_scope':'98 distinct 32x32 square icons, including grayscale level-zero and colored upgrade variants; kept out of requested replacement scope.','mana_out_of_scope':'10 small mana blocks: purple/blue/blue-white in three sizes plus one depleted 5x5 block; kept out of scope.'})
(OUT/'inventory.json').write_text(json.dumps(result,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
aliases=collections.defaultdict(list)
for r in records: aliases[r['sha256']].append(r)
loose_count=sum(r['source_kind']=='file' for r in records)
requested_count=sum(r['category'] not in ('skill_icon_out_of_scope','mana_out_of_scope') for r in unique)
md=['# 熵冰龙 UI 源图审计','',f"- 源目录：`{SOURCE}`",f"- 读取时间（UTC）：`{result['audit_utc']}`",'- 只读源目录；仅在本审计目录写入清单、脚本和预览联系表。未修改生产资源。','- 本目录是一次读取快照；源目录在协作期间可能变化，最终导入前应重新核对路径、mtime 和 SHA-256。','','## 结论','',f'- 源目录包含 {loose_count} 个散装 PNG 和 {len(archives)} 个 ZIP；ZIP 内共 {len(records)-loose_count} 个 PNG，无目录条目或其他文件。合计 {len(records)} 个 PNG 来源记录。',f'- 按文件字节 SHA-256 去重后为 {len(images)} 张图；按尺寸与 RGBA 像素去重同为 {len(pixels)} 张图。','- 3 个 ZIP 的所有条目都已有完全相同的散装解压文件。','- `Ui大礼包/自然熵变.png` 与 `Ui大礼包/自然熵变 1级.png` 为完全相同文件；各自 ZIP 版本也一致。',f'- 已逐张查看联系表覆盖的全部 {len(images)} 张不同图像，另直接查看了 `法条.png` 和新增的 `抉择…….png`。后者为 49×294 的全不透明 RGBA 竖向立绘图集，包含彩色及灰色龙图；具体帧高和 UV 映射应在项目侧核对。',f'- 当前范围内有：1 张选择立绘图集、4 张成长阶段头、1 张灵魂容器、1 张施法条框、15 张 Buff、6 张成长条组件，共 {requested_count} 张不同图。技能图标 98 张和魔力块 10 张只盘点，不纳入替换。','','## 范围内视觉说明','','| 类别 | 数量 | 尺寸 | 观察与限制 |','|---|---:|---|---|','| 选择立绘图集 | 1 | 49×294 | 全不透明 RGBA，含彩色与灰色龙图及星点底色；需结合项目 UV 确认布局 |','| 成长头 | 4 | 22×22 | 白色描边的蓝色龙头；按一二三四级增加冰光。一级与二级视觉接近但哈希不同 |','| 灵魂容器 | 1 | 16×16 | 蓝色与金色龙头物品图标 |','| 施法条 | 1 | 197×46 | 灰黑龙纹横框，中央徽记和下方轨道；未提供独立彩色填充图 |','| Buff | 15 | 16×16 | 青蓝紫像素状态符号；项目侧仍须核对效果注册名 |','| 成长条 | 6 | 两端9×14；中段7×16 | 彩色及灰色左右端、中段各一；白色外轮廓是原图不透明像素 |','','## ZIP 清单','','| 压缩包 | 条目数 | SHA-256 |','|---|---:|---|']
for z in archives: md.append(f"| {z['path']} | {len(z['entries'])} | `{z['sha256']}` |")
md += ['','完整 ZIP 条目、原始 ZIP 文件名、编码修正名、CRC、时间与来源 ID 均见 `inventory.json` 的 `archives`。ZIP 以非 UTF-8 标记存储的中文名按 CP437→GBK 还原，不修改原包。','','## 联系表与来源 ID','','联系表仅作最近邻放大展示，透明背景使用棋盘格；没有更改任何源图像素。所有联系表中的来源 ID 均可在 JSON 的 `records` 中查询。','']
for s in sheets: md += [f"### {s['file']}",'',f"![]({s['file']})",'',', '.join(s['source_ids']),'']
md += ['## 全部不同图像','','下表以首次读到的来源作为代表（排序使 ZIP 可能先于散装图）。`别名数` 包括代表自身。所有来源的完整 SHA-256、mtime、尺寸、RGBA 模式、透明/半透明/不透明像素计数及非透明包围盒均记录在 JSON；此表不省略任何不同图像。','','| ID | 分类 | 代表来源 | 尺寸 | α范围 | 半透明像素 | 别名数 | SHA-256 |','|---|---|---|---|---|---:|---|']
for r in unique:
    location=(r['container']+' :: ' if r['container'] else '')+r['path']
    md.append(f"| {r['id']} | {r['category']} | {location} | {r['width']}×{r['height']} {r['mode']} | {r['alpha_min']}–{r['alpha_max']} | {r['partial_alpha_pixels']} | {len(aliases[r['sha256']])} | `{r['sha256']}` |")
md += ['','## 来源与重复映射','','| 来源 ID | 类型 | 路径/ZIP 条目 | 相同字节代表 |','|---|---|---|---|']
for r in records:
    location=(r['container']+' :: ' if r['container'] else '')+r['path']
    md.append(f"| {r['id']} | {r['source_kind']} | {location} | {r['same_bytes_as'] or '自身'} |")
md += ['','## 后续 IntelliJ IDEA 验证','','此清单只证明文件、像素和人工视觉分类，不证明游戏内绑定或渲染正确。集成后应由主任务给出精确界面检查清单，并在 IntelliJ IDEA 中完成用户授权的构建/启动验证。此子任务没有运行构建、测试、Java 或 Minecraft。','']
(OUT/'inventory.md').write_text('\n'.join(md),encoding='utf-8')
print(json.dumps(dict(records=len(records),unique=len(images),category_counts=dict(collections.Counter(r.get('category') for r in unique)),sheets=sheets,archives=[dict(name=z['path'],entries=len(z['entries'])) for z in archives]),ensure_ascii=False))
