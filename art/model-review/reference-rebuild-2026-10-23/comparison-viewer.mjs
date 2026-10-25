// Axis-aware reference views and independent interaction for the native OBJ preview.
export function viewPresets(model){
  if(model.axis==='+Z'||model.asset.includes('missile'))return {
    reference:{yaw:-46,pitch:30,roll:12},
    front:{yaw:0,pitch:90,roll:-45},
    back:{yaw:0,pitch:-90,roll:135},
    side:{yaw:-90,pitch:0,roll:45}
  };
  if(model.asset.includes('scale'))return {
    reference:{yaw:-30,pitch:18,roll:-18},
    front:{yaw:0,pitch:0,roll:0},
    back:{yaw:180,pitch:0,roll:0},
    side:{yaw:-90,pitch:0,roll:0}
  };
  return {
    reference:{yaw:model.asset.includes('fragment')?-20:-35,pitch:model.asset.includes('fragment')?25:40,roll:model.asset==='entropy_icicle'?131:128},
    front:{yaw:0,pitch:0,roll:135},
    back:{yaw:180,pitch:0,roll:135},
    side:{yaw:-90,pitch:0,roll:135}
  };
}

export function previewFrame(geometry,width,height,span,zoom=1){
  return {
    center:geometry.bounds.min.map((n,i)=>(n+geometry.bounds.max[i])/2),
    scale:Math.min(width*.82/Math.max(.01,span[0]),height*.84/Math.max(.01,span[1]))*zoom,
    cx:width/2,cy:height/2
  };
}

export function viewerMain(DATA){
  const names={reference:'参考视角',front:'正面',back:'背面',side:'侧面',free:'自由旋转'};
  const textures=[],cards=[],dirty=new Set();
  const states=DATA.map(m=>({preset:'reference',view:{...m.views.reference},zoom:1}));
  let background=[28,39,54],pending=false;
  const clampZoom=n=>Math.max(.6,Math.min(1.8,n));
  const angle=n=>((n+180)%360+360)%360-180;
  function schedule(index){
    if(index===undefined)DATA.forEach((_,i)=>dirty.add(i));else dirty.add(index);
    if(pending)return;
    pending=true;
    requestAnimationFrame(()=>{
      pending=false;
      for(const i of dirty){
        const card=cards[i];if(!card||!textures[i])continue;
        const m=DATA[i],state=states[i],canvas=card.canvas;
        const width=Math.round(canvas.clientWidth),height=Math.round(canvas.clientHeight);
        if(!width||!height)continue;
        const image=rasterRuntime(m.geometry,textures[i],width,height,previewFrame(m.geometry,width,height,m.frame_span,state.zoom),state.view,background);
        canvas.width=width;canvas.height=height;
        canvas.getContext('2d').putImageData(new ImageData(image.data,width,height),0,0);
        card.status.textContent='当前：'+names[state.preset]+' · '+Math.round(state.zoom*100)+'%';
        card.status.title='方位 '+Math.round(angle(state.view.yaw))+'° / 俯仰 '+Math.round(angle(state.view.pitch))+'° / 画面旋转 '+Math.round(angle(state.view.roll||0))+'°';
        card.zoom.value=state.zoom;
        for(const [key,button] of Object.entries(card.buttons))button.setAttribute('aria-pressed',String(key===state.preset));
      }
      dirty.clear();
    });
  }
  function setPreset(index,key,resetZoom=false){
    const state=states[index];state.preset=key;state.view={...DATA[index].views[key]};
    if(resetZoom)state.zoom=1;
    schedule(index);
  }
  function setZoom(index,value){states[index].zoom=clampZoom(value);schedule(index)}
  document.getElementById('reset').onclick=()=>{
    DATA.forEach((_,i)=>setPreset(i,'reference',true));
    document.getElementById('zoom').value=1;
  };
  document.getElementById('zoom').oninput=e=>DATA.forEach((_,i)=>setZoom(i,Number(e.target.value)));
  document.getElementById('background').onchange=e=>{background=e.target.value.split(',').map(Number);schedule()};
  window.addEventListener('resize',()=>schedule());

  DATA.forEach((m,index)=>{
    const article=document.createElement('article');article.className='card';
    const heading=document.createElement('h2');heading.textContent=m.label||m.asset;
    const controls=document.createElement('div');controls.className='view-controls';
    controls.setAttribute('role','group');controls.setAttribute('aria-label',(m.label||m.asset)+'的视角');
    const buttons={};
    for(const key of ['reference','front','back','side']){
      const button=document.createElement('button');button.type='button';button.textContent=names[key];
      button.setAttribute('aria-pressed',String(key==='reference'));
      button.title=key==='front'?'显示主脊与凹缝所在的装饰面':key==='reference'?'恢复该模型的参考方向与100%缩放':names[key];
      button.onclick=()=>setPreset(index,key,key==='reference');controls.append(button);buttons[key]=button;
    }
    const canvas=document.createElement('canvas');canvas.tabIndex=0;
    canvas.setAttribute('aria-label',(m.label||m.asset)+'实际导出模型；拖动旋转，方向键旋转，Home恢复参考视角');
    const readout=document.createElement('div');readout.className='view-readout';
    const status=document.createElement('output');status.textContent='当前：参考视角 · 100%';
    const zoomLabel=document.createElement('label');zoomLabel.textContent='缩放 ';
    const zoom=document.createElement('input');zoom.type='range';zoom.min='.6';zoom.max='1.8';zoom.step='.05';zoom.value='1';
    zoom.setAttribute('aria-label',(m.label||m.asset)+'缩放');zoom.oninput=e=>setZoom(index,Number(e.target.value));
    zoomLabel.append(zoom);readout.append(status,zoomLabel);
    const links=document.createElement('div');links.className='links';
    for(const [label,target] of [['可编辑模型',m.model_path],['导出材质','../../../'+m.runtime.atlas]]){
      const link=document.createElement('a');link.textContent=label;link.href=target;links.append(link);
    }
    article.append(heading,controls,canvas,readout,links);document.getElementById('gallery').append(article);
    cards.push({canvas,status,zoom,buttons});
    let drag=null;
    canvas.addEventListener('pointerdown',e=>{
      if(e.button!==0)return;
      drag={id:e.pointerId,x:e.clientX,y:e.clientY};canvas.setPointerCapture(e.pointerId);canvas.classList.add('dragging');canvas.focus({preventScroll:true});
    });
    canvas.addEventListener('pointermove',e=>{
      if(!drag||drag.id!==e.pointerId)return;
      const state=states[index],dx=e.clientX-drag.x,dy=e.clientY-drag.y;
      if(e.shiftKey)state.view.roll=angle((state.view.roll||0)+dx*.45);
      else {state.view.yaw=angle(state.view.yaw+dx*.45);state.view.pitch=angle(state.view.pitch+dy*.35)}
      state.preset='free';drag.x=e.clientX;drag.y=e.clientY;schedule(index);
    });
    const stopDrag=()=>{drag=null;canvas.classList.remove('dragging')};
    canvas.addEventListener('pointerup',stopDrag);canvas.addEventListener('pointercancel',stopDrag);canvas.addEventListener('lostpointercapture',stopDrag);
    canvas.addEventListener('wheel',e=>{e.preventDefault();setZoom(index,states[index].zoom-e.deltaY*.001)},{passive:false});
    canvas.addEventListener('keydown',e=>{
      const state=states[index],step=e.shiftKey?15:5;
      if(e.key==='Home'){e.preventDefault();setPreset(index,'reference',true);return}
      if(e.key==='+'||e.key==='='){e.preventDefault();setZoom(index,state.zoom+.1);return}
      if(e.key==='-'){e.preventDefault();setZoom(index,state.zoom-.1);return}
      if(!['ArrowLeft','ArrowRight','ArrowUp','ArrowDown'].includes(e.key))return;
      e.preventDefault();state.preset='free';
      if(e.key==='ArrowLeft'||e.key==='ArrowRight')state.view.yaw=angle(state.view.yaw+(e.key==='ArrowLeft'?-step:step));
      else state.view.pitch=angle(state.view.pitch+(e.key==='ArrowUp'?-step:step));
      schedule(index);
    });
  });
  Promise.all(DATA.map((m,index)=>new Promise((resolve,reject)=>{
    const image=new Image();
    image.onload=()=>{
      const canvas=document.createElement('canvas');canvas.width=image.naturalWidth;canvas.height=image.naturalHeight;
      const context=canvas.getContext('2d');context.drawImage(image,0,0);
      textures[index]={width:canvas.width,height:canvas.height,data:context.getImageData(0,0,canvas.width,canvas.height).data};resolve();
    };
    image.onerror=reject;image.src=m.texture_source;
  }))).then(()=>{document.getElementById('loading').remove();schedule()}).catch(()=>{
    document.getElementById('loading').textContent='材质载入失败，请使用 PNG 总览查看本次实际导出资源。';
  });
}
