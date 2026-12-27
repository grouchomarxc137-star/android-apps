import test from 'node:test';import assert from 'node:assert/strict';import {mkdtempSync,rmSync} from 'node:fs';import {tmpdir} from 'node:os';import {join} from 'node:path';import {spawn} from 'node:child_process';import {createHash} from 'node:crypto';import {apply,purge,uuid,DAY} from '../public/model.mjs';
test('list privacy, order, importance, reminders, repeat and 24-hour undo',()=>{
 const lists=[],actor='principessa',partner='principe',listId=uuid('custom'),one=uuid('i'),two=uuid('i');
 const op=(kind,itemId,data={},at=Date.now())=>({id:uuid('o'),kind,listId,itemId,data,at});
 apply(lists,op('list.create','',{name:'Synthetic'}),actor);
 assert.throws(()=>apply(lists,op('item.add',one,{text:'Private'}),partner),/unavailable/);
 apply(lists,op('list.patch','',{shared:true}),actor);
 apply(lists,op('item.add',one,{text:'First',important:true,dueAt:Date.now()+DAY,repeat:'daily',reminders:[{id:uuid('i'),at:Date.now()+DAY,to:'both'}]}),partner);
 apply(lists,op('item.add',two,{text:'Second'}),partner);
 apply(lists,op('item.reorder','',{ids:[two,one]}),actor);
 assert.deepEqual(lists[0].items.map(i=>i.id),[two,one]);
 const now=Date.now();apply(lists,op('item.complete',one,{},now),actor,now);assert.equal(lists[0].items.length,3);
 apply(lists,op('item.restore',one),actor,now+1000);assert.equal(lists[0].items.length,2);
 apply(lists,op('item.complete',two,{},now),actor,now);assert.equal(purge(lists,now+DAY-1),false);assert.equal(purge(lists,now+DAY),true);assert.ok(!lists[0].items.some(i=>i.id===two));
 assert.throws(()=>apply(lists,op('list.patch','',{shared:false}),partner),/owner/);
 apply(lists,op('list.patch','',{shared:false}),actor);assert.equal(lists[0].items[0].reminders[0].to,actor);
});
test('HTTP sync refuses unauthenticated access, isolates profiles and deduplicates operations',async t=>{
 const dir=mkdtempSync(join(tmpdir(),'lovi-test-'));const hash=s=>createHash('sha256').update(s).digest('hex');
 const port=19000+Math.floor(Math.random()*20000),child=spawn(process.execPath,['server.mjs'],{cwd:new URL('..',import.meta.url),env:{...process.env,PORT:String(port),LOVI_DATA_DIR:dir,LOVI_PRINCIPESSA_HASH:hash('test-alpha'),LOVI_PRINCIPE_HASH:hash('test-beta')},stdio:['ignore','pipe','pipe']});
 t.after(async()=>{child.kill();await new Promise(r=>child.once('exit',r));rmSync(dir,{recursive:true,force:true})});
 await new Promise((resolve,reject)=>{const timer=setTimeout(()=>reject(Error('server did not start')),5000);child.stdout.on('data',d=>{if(d.toString().includes('ready')){clearTimeout(timer);resolve()}});child.on('exit',()=>{clearTimeout(timer);reject(Error('server failed'))})});
 async function call(path,body,token){const res=await fetch('http://127.0.0.1:'+port+'/api/'+path,{method:'POST',headers:{'Content-Type':'application/json',...(token?{Authorization:'Bearer '+token}:{})},body:JSON.stringify(body)});return [res.status,await res.json()]}
 assert.equal((await call('sync',{ops:[]}))[0],401);
 const [,a]=await call('login',{actor:'principessa',code:'test-alpha',native:true}),[,b]=await call('login',{actor:'principe',code:'test-beta',native:true});
 const listId=uuid('custom'),create={id:uuid('o'),kind:'list.import',listId,data:{name:'Example',shared:true,items:[{id:uuid('i'),text:'Example item'}]}};
 let [,r]=await call('sync',{ops:[create]},a.token);assert.equal(r.lists.length,1);assert.equal(r.lists[0].shared,false);
 assert.equal((await call('sync',{ops:[]},b.token))[1].lists.length,0);
 const share={id:uuid('o'),kind:'list.patch',listId,data:{shared:true}};
 [,r]=await call('sync',{ops:[share,share]},a.token);assert.equal(r.errors.length,0);
 const [,remote]=await call('sync',{ops:[]},b.token);assert.equal(remote.lists[0].items.length,1);
 const [,unchanged]=await call('sync',{ops:[],version:remote.version},b.token);assert.equal(unchanged.lists,undefined);
 const denied={id:uuid('o'),kind:'list.delete',listId};assert.equal((await call('sync',{ops:[denied]},b.token))[1].errors.length,1);
});
test('move an active item atomically and protect private lists',()=>{
 const lists=[],a='principessa',b='principe',source=uuid('custom'),dest=uuid('custom'),other=uuid('custom'),item=uuid('i');
 const op=(listId,kind,itemId='',data={})=>({id:uuid('o'),kind,listId,itemId,data,at:Date.now()});
 apply(lists,op(source,'list.create','',{name:'Shared'}),a);
 apply(lists,op(dest,'list.create','',{name:'Private'}),a);
 apply(lists,op(other,'list.create','',{name:'Partner'}),b);
 apply(lists,op(source,'list.patch','',{shared:true}),a);
 apply(lists,op(source,'item.add',item,{text:'Task',important:true,repeat:'weekly',reminders:[{id:uuid('i'),at:Date.now()+DAY,to:'both'}]}),a);
 assert.throws(()=>apply(lists,op(source,'item.move',item,{targetId:dest}),b),/Destination/);
 assert.throws(()=>apply(lists,op(source,'item.move',item,{targetId:other}),a),/Destination/);
 const move=op(source,'item.move',item,{targetId:dest});
 apply(lists,move,a);assert.equal(lists[0].items.length,0);assert.equal(lists[1].items[0].id,item);assert.equal(lists[1].items[0].repeat,'weekly');assert.equal(lists[1].items[0].reminders[0].to,a);
 assert.equal(apply(lists,move,a),false);
});
