// Pointer-driven list reorder, anchored swipe actions, and modal drag-to-dismiss.
export function installGestures({getState,onReorder,onComplete,onEdit,onClose,onHaptic,onGestureEnd}){
 let drag=null,swipe=null,pull=null,suppress=0,held=null,press=null;
 const stopHold=s=>{if(s?.timer)clearTimeout(s.timer);};
 const active=()=>!!(drag||swipe||pull?.moving||held!==null||press!==null);
 const rows=box=>Array.from(box.children).filter(r=>r.matches('.task[data-task]'));
 function gestureEnd(){onGestureEnd?.()}
 function clickGuard(){suppress=performance.now()+350}
 document.addEventListener('click',e=>{if(performance.now()<suppress){e.preventDefault();e.stopImmediatePropagation();}},true);
 function animateReorder(box,node,before){
  const first=new Map(rows(box).filter(r=>r!==node).map(r=>[r,r.getBoundingClientRect().top]));
  box.insertBefore(node,before);
  for(const [r,old] of first){const dy=old-r.getBoundingClientRect().top;if(Math.abs(dy)>1){r.getAnimations().forEach(a=>a.cancel());r.animate([{transform:'translateY('+dy+'px)'},{transform:'translateY(0)'}],{duration:180,easing:'cubic-bezier(.2,.8,.2,1)'});}}
 }
 function moveDrag(y){if(!drag)return;const d=drag;d.last=y;
  if(!d.moving&&Math.abs(y-d.start)<5)return;
  if(!d.moving){
   d.moving=true;d.row.classList.add('drag-placeholder');const b=d.row.getBoundingClientRect();
   const clone=d.row.cloneNode(true);clone.removeAttribute('data-task');clone.removeAttribute('data-listid');clone.classList.remove('drag-placeholder','revealed');clone.classList.add('drag-float');clone.setAttribute('aria-hidden','true');
   // A modal lives in the top layer; its floating drag preview must stay there.
   (d.box.closest('dialog')||document.body).append(clone);clone.style.width=b.width+'px';clone.style.left=b.left+'px';clone.style.top=b.top+'px';d.clone=clone;onHaptic();
  }
  d.clone.style.top=(y-d.offset)+'px';const others=rows(d.box).filter(r=>r!==d.row);
  const target=others.find(r=>y<r.getBoundingClientRect().top+r.offsetHeight/2)||null;
  if(target!==d.row.nextElementSibling&&!(target===null&&d.row===d.box.lastElementChild)){animateReorder(d.box,d.row,target);onHaptic();}
 }
 function endDrag(cancel){if(!drag)return;const d=drag;drag=null;d.clone?.remove();d.row.classList.remove('drag-placeholder');if(!d.moving){if(!cancel)onEdit(d.list,d.id);gestureEnd();return;}
  clickGuard();if(cancel){for(const id of d.original){const r=rows(d.box).find(x=>x.dataset.task===id);if(r)d.box.append(r);}}
  else{const ids=rows(d.box).map(r=>r.dataset.task);if(ids.join()!==d.original.join())onReorder(d.list,ids);}
  gestureEnd();
 }
 document.addEventListener('pointerdown',e=>{
  if(e.button!==0||drag||swipe||pull||held!==null||press)return;
  const handle=e.target.closest('[data-handle]');
  if(handle){const row=handle.closest('.task'),box=row?.parentElement;if(!row||!box?.matches('[data-reorder]'))return;
   const r=row.getBoundingClientRect();drag={box,row,list:row.dataset.listid,id:row.dataset.task,pointer:e.pointerId,start:e.clientY,last:e.clientY,offset:e.clientY-r.top,moving:false,original:rows(box).map(r=>r.dataset.task)};
   box.setPointerCapture(e.pointerId);e.preventDefault();return;
  }
  const header=e.target.closest('.sheet-drag-zone');
  if(header&&!e.target.closest('button,input,select')){const sheet=header.closest('dialog');if(sheet){pull={sheet,pointer:e.pointerId,start:e.clientY,startX:e.clientX,dy:0,moving:false,at:performance.now()};header.setPointerCapture(e.pointerId);e.preventDefault();return;}}
  const front=e.target.closest('.task-front');if(front&&!e.target.closest('.tick,.star,.handle,.row-remove')){const row=front.closest('.task');if(!row)return;swipe={row,front,pointer:e.pointerId,x:e.clientX,y:e.clientY,dx:0,start:row.classList.contains('revealed')?-92:0,moving:false};
   const s=swipe;s.timer=setTimeout(()=>{if(swipe!==s||s.moving)return;swipe=null;held=s.pointer;},480);return;
  }
  // Suppress purposeless hold-to-select/tap on ordinary surfaces, not text fields.
  if(!e.target.closest('input,textarea,select,[contenteditable=true]')){
   const p={pointer:e.pointerId,x:e.clientX,y:e.clientY};press=p;
   p.timer=setTimeout(()=>{if(press===p){press=null;held=p.pointer;}},480);
  }
 });
 document.addEventListener('pointermove',e=>{
  if(press?.pointer===e.pointerId&&Math.hypot(e.clientX-press.x,e.clientY-press.y)>10){stopHold(press);press=null;gestureEnd();}
  if(drag?.pointer===e.pointerId){moveDrag(e.clientY);e.preventDefault();return}
  if(pull?.pointer===e.pointerId){const dy=e.clientY-pull.start;if(dy>6)pull.moving=true;pull.dy=Math.max(0,dy);if(pull.moving){pull.sheet.style.transition='none';pull.sheet.style.transform='translateY('+pull.dy+'px)';e.preventDefault()}return}
  if(!swipe||swipe.pointer!==e.pointerId)return;const dx=e.clientX-swipe.x,dy=e.clientY-swipe.y;
  if(!swipe.moving){if(Math.abs(dx)>7||Math.abs(dy)>7)stopHold(swipe);if(Math.abs(dy)>12&&Math.abs(dy)>Math.abs(dx)){swipe=null;gestureEnd();return}if(Math.abs(dx)<9||Math.abs(dx)<Math.abs(dy)*1.25)return;if(dx>0&&swipe.start===0){held=e.pointerId;swipe=null;gestureEnd();return;}swipe.moving=true;swipe.row.setPointerCapture(e.pointerId);document.querySelectorAll('.task.revealed').forEach(r=>{if(r!==swipe.row)r.classList.remove('revealed')});}
  swipe.dx=dx;swipe.front.style.transition='none';swipe.front.style.transform='translateX('+Math.min(0,Math.max(-110,swipe.start+dx))+'px)';e.preventDefault();
 },{passive:false});
 function end(e,cancel=false){
  if(press?.pointer===e.pointerId){stopHold(press);press=null;gestureEnd();return;}
  if(held===e.pointerId){held=null;clickGuard();gestureEnd();return;}
  if(drag?.pointer===e.pointerId){endDrag(cancel);return}
  if(pull?.pointer===e.pointerId){const p=pull;pull=null;const close=!cancel&&p.moving&&(p.dy>82||(p.dy>30&&p.dy/(performance.now()-p.at)>.45));p.sheet.style.transition='';p.sheet.style.transform='';if(close){clickGuard();onHaptic();onClose();}gestureEnd();return}
  if(!swipe||swipe.pointer!==e.pointerId)return;const s=swipe;stopHold(s);swipe=null;if(!s.moving){gestureEnd();return}
  s.front.style.transition='';s.front.style.transform='';clickGuard();
  const open=cancel?s.start<0:s.start+s.dx<-42;s.row.classList.toggle('revealed',open);if(open)onHaptic();
  gestureEnd();
 }
 document.addEventListener('pointerup',e=>end(e));document.addEventListener('pointercancel',e=>end(e,true));
 document.addEventListener('contextmenu',e=>{if(!e.target.closest('input,textarea,[contenteditable=true]'))e.preventDefault()});
 // Tap elsewhere closes revealed swipe actions without deleting anything.
 document.addEventListener('pointerdown',e=>{if(!e.target.closest('.task'))document.querySelectorAll('.task.revealed').forEach(r=>r.classList.remove('revealed'))});
 return {active};
}
