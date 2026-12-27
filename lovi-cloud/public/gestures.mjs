// Pointer-driven list reorder, anchored swipe actions, and modal drag-to-dismiss.
export function installGestures({getState,onReorder,onComplete,onEdit,onClose,onHaptic,onGestureEnd}){
 let drag=null,swipe=null,pull=null,suppress=0;
 const active=()=>!!(drag||swipe?.moving||pull?.moving);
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
  if(e.button!==0||drag||swipe||pull)return;
  const handle=e.target.closest('[data-handle]');
  if(handle){const row=handle.closest('.task'),box=row?.parentElement;if(!row||!box?.matches('[data-reorder]'))return;
   const r=row.getBoundingClientRect();drag={box,row,list:row.dataset.listid,id:row.dataset.task,pointer:e.pointerId,start:e.clientY,last:e.clientY,offset:e.clientY-r.top,moving:false,original:rows(box).map(r=>r.dataset.task)};
   box.setPointerCapture(e.pointerId);e.preventDefault();return;
  }
  const header=e.target.closest('.sheet-drag-zone');
  if(header&&!e.target.closest('button,input,select')){const sheet=header.closest('dialog');if(sheet){pull={sheet,pointer:e.pointerId,start:e.clientY,startX:e.clientX,dy:0,moving:false,at:performance.now()};header.setPointerCapture(e.pointerId);e.preventDefault();return;}}
  const front=e.target.closest('.task-front');if(front&&!e.target.closest('.tick,.star,.handle,.row-remove')){const row=front.closest('.task');if(!row)return;swipe={row,front,pointer:e.pointerId,x:e.clientX,y:e.clientY,dx:0,start:row.classList.contains('revealed')?-92:0,moving:false};}
 });
 document.addEventListener('pointermove',e=>{
  if(drag?.pointer===e.pointerId){moveDrag(e.clientY);e.preventDefault();return}
  if(pull?.pointer===e.pointerId){const dy=e.clientY-pull.start;if(dy>6)pull.moving=true;pull.dy=Math.max(0,dy);if(pull.moving){pull.sheet.style.transition='none';pull.sheet.style.transform='translateY('+pull.dy+'px)';e.preventDefault()}return}
  if(!swipe||swipe.pointer!==e.pointerId)return;const dx=e.clientX-swipe.x,dy=e.clientY-swipe.y;
  if(!swipe.moving){if(Math.abs(dy)>12&&Math.abs(dy)>Math.abs(dx)){swipe=null;return}if(Math.abs(dx)<9||Math.abs(dx)<Math.abs(dy)*1.25)return;swipe.moving=true;swipe.row.setPointerCapture(e.pointerId);document.querySelectorAll('.task.revealed').forEach(r=>{if(r!==swipe.row)r.classList.remove('revealed')});}
  swipe.dx=dx;swipe.front.style.transition='none';swipe.front.style.transform='translateX('+Math.min(48,Math.max(-130,swipe.start+dx))+'px)';e.preventDefault();
 },{passive:false});
 function end(e,cancel=false){
  if(drag?.pointer===e.pointerId){endDrag(cancel);return}
  if(pull?.pointer===e.pointerId){const p=pull;pull=null;const close=!cancel&&p.moving&&(p.dy>82||(p.dy>30&&p.dy/(performance.now()-p.at)>.45));p.sheet.style.transition='';p.sheet.style.transform='';if(close){clickGuard();onHaptic();onClose();}gestureEnd();return}
  if(!swipe||swipe.pointer!==e.pointerId)return;const s=swipe;swipe=null;if(!s.moving){gestureEnd();return}
  s.front.style.transition='';s.front.style.transform='';clickGuard();
  if(!cancel&&s.start===0&&s.dx>70&&!s.row.classList.contains('done')){onHaptic();onComplete(s.row.dataset.listid,s.row.dataset.task)}
  else{const open=!cancel&&s.start+s.dx<-42;s.row.classList.toggle('revealed',open);if(open)onHaptic();}
  gestureEnd();
 }
 document.addEventListener('pointerup',e=>end(e));document.addEventListener('pointercancel',e=>end(e,true));
 // Tap elsewhere closes revealed swipe actions without deleting anything.
 document.addEventListener('pointerdown',e=>{if(!e.target.closest('.task'))document.querySelectorAll('.task.revealed').forEach(r=>r.classList.remove('revealed'))});
 return {active};
}
