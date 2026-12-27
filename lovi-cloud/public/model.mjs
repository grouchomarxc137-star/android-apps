// Canonical list operations are shared by the browser and the server.
// A stable operation ID makes retries safe after temporary disconnections.
export const DAY=86400000;
export const profiles=['principessa','principe'];
export const uuid=(prefix='i')=>prefix+'_'+crypto.randomUUID().replaceAll('-','');
export const validId=(s,p)=>typeof s==='string'&&new RegExp('^'+p+'_[0-9a-f]{32}$').test(s);
export const canRead=(list,actor)=>list.owner===actor||list.shared===true;
const fail=message=>{throw new Error(message)};
function text(v,max){if(typeof v!=='string'||!v.trim()||v.trim().length>max)fail('Invalid name or item');return v.trim()}
function time(v){if(v===null||v===undefined||v===0)return 0;if(!Number.isSafeInteger(v)||v<0||v>4102444800000)fail('Invalid time');return v}
function metadata(data,list,actor){
 const patch={};
 if('text'in data)patch.text=text(data.text,300);
 if('important'in data)patch.important=data.important===true;
 if('dueAt'in data)patch.dueAt=time(data.dueAt);
 if('assignee'in data)patch.assignee=list.shared&&profiles.includes(data.assignee)?data.assignee:'';
 if('repeat'in data)patch.repeat=['daily','weekly'].includes(data.repeat)?data.repeat:'none';
 if('reminders'in data){
  if(!Array.isArray(data.reminders)||data.reminders.length>5)fail('Choose up to five reminders');
  const seen=new Set();
  patch.reminders=data.reminders.map(r=>{
   if(!r||!validId(r.id,'i')||seen.has(r.id)||!time(r.at))fail('Invalid reminder');
   seen.add(r.id);const to=list.shared&&['both',...profiles].includes(r.to)?r.to:actor;
   return {id:r.id,at:r.at,to};
  });
 }
 return patch;
}
function itemFrom(data,list,actor,completedAt=0){
 if(!validId(data.id,'i'))fail('Invalid item ID');
 return {id:data.id,text:text(data.text,300),important:false,dueAt:0,reminders:[],assignee:'',repeat:'none',completedAt,...metadata(data,list,actor)};
}
export function purge(lists,now=Date.now()){
 let changed=false;
 for(const l of lists){const n=l.items.length;l.items=l.items.filter(i=>!i.completedAt||i.completedAt>now-DAY);changed||=l.items.length!==n}
 return changed;
}
export function visible(lists,actor){return lists.filter(l=>canRead(l,actor))}
export function apply(lists,op,actor,now=Date.now()){
 if(!profiles.includes(actor)&&actor!=='local')fail('Sign in first');
 if(!op||!validId(op.id,'o')||!validId(op.listId,'custom')||typeof op.kind!=='string')fail('Invalid change');
 const d=op.data&&typeof op.data==='object'?op.data:{};
 let l=lists.find(x=>x.id===op.listId);
 if(op.kind==='list.create'||op.kind==='list.import'){
  // Import is opt-in and always private. Replaying a successful creation never overwrites it.
  if(l){if(l.owner!==actor)fail('List unavailable');return false}
  if(lists.filter(x=>x.owner===actor).length>=100)fail('List limit reached');
  l={id:op.listId,name:text(d.name,80),owner:actor,shared:false,items:[]};
  if(op.kind==='list.import'){
   if(!Array.isArray(d.items)||d.items.length>500)fail('Too many imported items');
   const seen=new Set();
   l.items=d.items.map(i=>{if(seen.has(i.id))fail('Duplicate item ID');seen.add(i.id);const completed=Math.min(now,time(i.completedAt));return itemFrom(i,l,actor,completed)}).filter(i=>!i.completedAt||i.completedAt>now-DAY);
  }
  lists.push(l);return true;
 }
 if(!l||!canRead(l,actor))fail('List unavailable');
 if(op.kind==='list.patch'){
  if(l.owner!==actor)fail('Only the owner can change list settings');
  if('name'in d)l.name=text(d.name,80);
  if('shared'in d){l.shared=d.shared===true;if(!l.shared)for(const i of l.items){i.assignee='';i.reminders=i.reminders.map(r=>({...r,to:actor}))}}
  return true;
 }
 if(op.kind==='list.delete'){
  if(l.owner!==actor)fail('Only the owner can delete a list');
  lists.splice(lists.indexOf(l),1);return true;
 }
 if(op.kind==='item.add'){
  if(!validId(op.itemId,'i'))fail('Invalid item ID');
  if(l.items.some(i=>i.id===op.itemId))return false;
  if(l.items.length>=500)fail('List is full');
  l.items.push(itemFrom({...d,id:op.itemId},l,actor));return true;
 }
 if(op.kind==='item.reorder'){
  if(!Array.isArray(d.ids)||d.ids.length>500||d.ids.some(id=>!validId(id,'i'))||new Set(d.ids).size!==d.ids.length)fail('Invalid order');
  const active=l.items.filter(i=>!i.completedAt),byId=new Map(active.map(i=>[i.id,i]));
  const order=d.ids.map(id=>byId.get(id)).filter(Boolean);
  const used=new Set(order.map(i=>i.id));
  l.items=[...order,...active.filter(i=>!used.has(i.id)),...l.items.filter(i=>i.completedAt)];return true;
 }
 if(op.kind==='item.move'){
  if(!validId(d.targetId,'custom')||d.targetId===l.id)fail('Choose another list');
  const target=lists.find(x=>x.id===d.targetId);
  if(!target||!canRead(target,actor))fail('Destination list unavailable');
  const item=l.items.find(x=>x.id===op.itemId);
  if(!item){if(target.items.some(x=>x.id===op.itemId))return false;fail('Item is no longer available')}
  if(item.completedAt)fail('Restore the item before moving');
  if(target.items.length>=500||target.items.some(x=>x.id===item.id))fail('Destination is full or already contains this item');
  const next=structuredClone(item);next.assignee='';delete next.generatedFrom;
  if(!target.shared)next.reminders=next.reminders.map(r=>({...r,to:actor}));
  l.items=l.items.filter(x=>x.id!==item.id);target.items.push(next);return true;
 }
 const i=l.items.find(x=>x.id===op.itemId);
 if(!i){if(op.kind==='item.delete'||op.kind==='item.complete')return false;fail('Item is no longer available')}
 if(op.kind==='item.patch'){
  if(i.completedAt)fail('Restore the item before editing');
  Object.assign(i,metadata(d,l,actor));delete i.generatedFrom;return true;
 }
 if(op.kind==='item.complete'){
  if(i.completedAt)return false;
  i.completedAt=Math.min(now,Number.isSafeInteger(op.at)&&op.at>0?op.at:now);
  if(i.repeat!=='none'&&l.items.length<500){
   const nextId='i_'+op.id.slice(2);
   if(!l.items.some(x=>x.id===nextId)){
    const step=i.repeat==='daily'?DAY:7*DAY,base=i.dueAt||i.reminders[0]?.at||i.completedAt;
    const shift=step*Math.max(1,Math.floor((i.completedAt-base)/step)+1);
    l.items.push({...i,id:nextId,completedAt:0,generatedFrom:i.id,dueAt:i.dueAt?i.dueAt+shift:0,reminders:i.reminders.map(r=>({...r,at:r.at+shift}))});
   }
  }
  return true;
 }
 if(op.kind==='item.restore'){
  if(!i.completedAt)return false;
  if(i.completedAt<=now-DAY)fail('The 24-hour undo period has ended');
  l.items=l.items.filter(x=>x.generatedFrom!==i.id||x.completedAt);
  i.completedAt=0;return true;
 }
 if(op.kind==='item.delete'){l.items=l.items.filter(x=>x.id!==i.id);return true}
 fail('Unknown change');
}
