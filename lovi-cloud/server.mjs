import http from 'node:http';
import {DatabaseSync} from 'node:sqlite';
import {createHash,randomBytes,timingSafeEqual} from 'node:crypto';
import {readFileSync,mkdirSync,existsSync} from 'node:fs';
import {join,dirname} from 'node:path';
import {fileURLToPath} from 'node:url';
import {apply,purge,visible,profiles,validId,DAY} from './public/model.mjs';

const root=dirname(fileURLToPath(import.meta.url));
const dir=process.env.LOVI_DATA_DIR;
const hashes={principessa:process.env.LOVI_PRINCIPESSA_HASH,principe:process.env.LOVI_PRINCIPE_HASH};
if(!dir||!profiles.every(p=>/^[a-f0-9]{64}$/.test(hashes[p]||'')))throw new Error('Persistent data and private account configuration required');
if(process.env.RAILWAY_ENVIRONMENT&& !existsSync(join(dir,'..')))throw new Error('Data location unavailable');
mkdirSync(dir,{recursive:true,mode:0o700});
const db=new DatabaseSync(join(dir,'lovi.sqlite'));
db.exec(`PRAGMA journal_mode=WAL; PRAGMA synchronous=FULL; PRAGMA secure_delete=ON; PRAGMA busy_timeout=5000;
CREATE TABLE IF NOT EXISTS state (id INTEGER PRIMARY KEY CHECK(id=1), body TEXT NOT NULL);
INSERT OR IGNORE INTO state VALUES(1,'[]');
CREATE TABLE IF NOT EXISTS sessions (digest TEXT PRIMARY KEY, actor TEXT NOT NULL, expires INTEGER NOT NULL);
CREATE TABLE IF NOT EXISTS sign_in_codes (actor TEXT PRIMARY KEY, digest TEXT NOT NULL, expires INTEGER NOT NULL);
CREATE TABLE IF NOT EXISTS applied (actor TEXT NOT NULL, id TEXT NOT NULL, error TEXT, at INTEGER NOT NULL, PRIMARY KEY(actor,id));`);
const digest=value=>createHash('sha256').update(value).digest('hex');
const state=()=>JSON.parse(db.prepare('SELECT body FROM state WHERE id=1').get().body);
const save=lists=>db.prepare('UPDATE state SET body=? WHERE id=1').run(JSON.stringify(lists));
const txn=fn=>{db.exec('BEGIN IMMEDIATE');try{const result=fn();db.exec('COMMIT');return result}catch(e){db.exec('ROLLBACK');throw e}};
function clean(){
 const changed=txn(()=>{const lists=state(),changed=purge(lists);if(changed)save(lists);db.prepare('DELETE FROM sessions WHERE expires<?').run(Date.now());db.prepare('DELETE FROM sign_in_codes WHERE expires<?').run(Date.now());db.prepare('DELETE FROM applied WHERE at<?').run(Date.now()-90*DAY);return changed});
 if(changed)db.exec('PRAGMA wal_checkpoint(TRUNCATE)');
}
clean();setInterval(()=>{try{clean()}catch{console.error('Cleanup failed')}},60000).unref();
const files={
 '/':['index.html','text/html; charset=utf-8'], '/index.html':['index.html','text/html; charset=utf-8'],
 '/gestures.mjs':['gestures.mjs','text/javascript; charset=utf-8'], '/appearance.mjs':['appearance.mjs','text/javascript; charset=utf-8'], '/app.mjs':['app.mjs','text/javascript; charset=utf-8'], '/model.mjs':['model.mjs','text/javascript; charset=utf-8'],
 '/style.css':['style.css','text/css; charset=utf-8'], '/manifest.webmanifest':['manifest.webmanifest','application/manifest+json'],
 '/icon.svg':['icon.svg','image/svg+xml'], '/sw.js':['sw.js','text/javascript; charset=utf-8']
};
const assets=new Map(Object.entries(files).map(([url,[file,type]])=>[url,{body:readFileSync(join(root,'public',file)),type}]));
const json=(res,status,data)=>{res.writeHead(status,{'Content-Type':'application/json; charset=utf-8','Cache-Control':'no-store'});res.end(JSON.stringify(data))};
function token(req){
 const bearer=req.headers.authorization;
 if(typeof bearer==='string'&&/^Bearer [A-Za-z0-9_-]{43}$/.test(bearer))return bearer.slice(7);
 const match=(req.headers.cookie||'').match(/(?:^|;\s*)__Host-lovi=([A-Za-z0-9_-]{43})(?:;|$)/);return match?.[1]||'';
}
function user(req){
 const value=token(req);if(!value)return null;return db.prepare('SELECT actor FROM sessions WHERE digest=? AND expires>?').get(digest(value),Date.now())?.actor||null;
}
function originAllowed(req){
 if(req.headers.authorization)return true;
 const origin=req.headers.origin;if(!origin)return true;
 try{return new URL(origin).host===req.headers.host&&new URL(origin).protocol==='https:'}catch{return false}
}
async function body(req){
 if(!String(req.headers['content-type']||'').startsWith('application/json'))throw Object.assign(new Error('JSON required'),{status:415});
 let n=0,parts=[];for await(const part of req){n+=part.length;if(n>1024*1024)throw Object.assign(new Error('Request too large'),{status:413});parts.push(part)}
 try{return JSON.parse(Buffer.concat(parts).toString('utf8'))}catch{throw Object.assign(new Error('Invalid request'),{status:400})}
}
let failures=0,windowStart=Date.now();
function rateLimited(){if(Date.now()-windowStart>600000){failures=0;windowStart=Date.now()}return failures>=100}
const server=http.createServer(async(req,res)=>{
 res.setHeader('X-Content-Type-Options','nosniff');res.setHeader('Referrer-Policy','no-referrer');res.setHeader('X-Frame-Options','DENY');
 res.setHeader('Content-Security-Policy',"default-src 'self'; script-src 'self'; style-src 'self'; img-src 'self' data:; connect-src 'self'; object-src 'none'; base-uri 'none'; frame-ancestors 'none'; form-action 'self'");
 try{
  const path=new URL(req.url,'http://localhost').pathname;
  if(req.method==='GET'&&path==='/health')return json(res,200,{ok:true,version:'2.2.3'});
  if(req.method==='GET'&&assets.has(path)){const a=assets.get(path);res.writeHead(200,{'Content-Type':a.type,'Cache-Control':'no-cache','Content-Length':a.body.length});return res.end(a.body)}
  if(req.method!=='POST'||!path.startsWith('/api/'))return json(res,404,{ok:false,error:'Not found'});
  if(!originAllowed(req))return json(res,403,{ok:false,error:'Invalid origin'});
  const data=await body(req);
  if(path==='/api/login'){
   if(rateLimited())return json(res,429,{ok:false,error:'Please try again in a few minutes'});
   const actor=data?.actor,code=data?.code;
   let temporary=false;
   const good=profiles.includes(actor)&&typeof code==='string'&&code.length<=256&&timingSafeEqual(Buffer.from(digest(code),'hex'),Buffer.from(hashes[actor],'hex'));
   if(!good&&profiles.includes(actor)&&typeof code==='string'&&/^LV-[A-Za-z0-9_-]{24}$/.test(code)){
    // Consume a short-lived sign-in code atomically. It never replaces the original profile code.
    temporary=txn(()=>{const row=db.prepare('SELECT digest,expires FROM sign_in_codes WHERE actor=?').get(actor);if(!row||row.expires<=Date.now()||!timingSafeEqual(Buffer.from(digest(code),'hex'),Buffer.from(row.digest,'hex')))return false;db.prepare('DELETE FROM sign_in_codes WHERE actor=?').run(actor);return true;});
   }
   if(!good&&!temporary){failures++;return json(res,401,{ok:false,error:'Incorrect profile or access code'})}
   const value=randomBytes(32).toString('base64url'),expires=Date.now()+90*DAY;
   db.prepare('INSERT INTO sessions VALUES(?,?,?)').run(digest(value),actor,expires);
   const result={ok:true,actor,temporary};
   if(data.native===true)result.token=value;
   else res.setHeader('Set-Cookie','__Host-lovi='+value+'; Path=/; HttpOnly; Secure; SameSite=Strict; Max-Age=7776000');
   return json(res,200,result);
  }
  const actor=user(req);
  if(!actor)return json(res,401,{ok:false,error:'Sign in to Lovi'});
  if(path==='/api/access-code'){
   // An authenticated profile can pair another device, never another profile.
   // Only the hash is stored; each code works once and expires in ten minutes.
   const code='LV-'+randomBytes(18).toString('base64url'),expires=Date.now()+600000;
   db.prepare('INSERT INTO sign_in_codes(actor,digest,expires) VALUES(?,?,?) ON CONFLICT(actor) DO UPDATE SET digest=excluded.digest,expires=excluded.expires').run(actor,digest(code),expires);
   return json(res,200,{ok:true,actor,code,expires});
  }
  if(path==='/api/logout'){
   db.prepare('DELETE FROM sessions WHERE digest=?').run(digest(token(req)));
   res.setHeader('Set-Cookie','__Host-lovi=; Path=/; HttpOnly; Secure; SameSite=Strict; Max-Age=0');return json(res,200,{ok:true});
  }
  if(path!=='/api/sync')return json(res,404,{ok:false,error:'Not found'});
  if(!Array.isArray(data.ops)||data.ops.length>80)return json(res,400,{ok:false,error:'Too many changes'});
  const result=txn(()=>{
   let lists=state(),changed=purge(lists),acked=[],errors=[];
   for(const op of data.ops){
    if(!op||!validId(op.id,'o')){errors.push({id:'invalid',message:'Invalid change'});continue}
    const previous=db.prepare('SELECT error FROM applied WHERE actor=? AND id=?').get(actor,op.id);
    if(previous){acked.push(op.id);if(previous.error)errors.push({id:op.id,message:previous.error});continue}
    let error=null;
    try{const copy=structuredClone(lists);if(apply(copy,op,actor)){lists=copy;changed=true}}catch(e){error=e.message;errors.push({id:op.id,message:error})}
    db.prepare('INSERT INTO applied VALUES(?,?,?,?)').run(actor,op.id,error,Date.now());acked.push(op.id);
   }
   changed=purge(lists)||changed;if(changed)save(lists);
   const accessible=visible(lists,actor),version=digest(JSON.stringify(accessible));const result={ok:true,actor,version,acked,errors};
   if(data.version!==version||data.ops.length)result.lists=accessible;
   return result;
  });
  return json(res,200,result);
 }catch(e){if(!res.headersSent)json(res,e.status||500,{ok:false,error:e.status?e.message:'Service temporarily unavailable'});if(!e.status)console.error('Request failed',e.name)}
});
server.requestTimeout=15000;server.headersTimeout=10000;server.keepAliveTimeout=5000;
server.listen(Number(process.env.PORT)||8080,'0.0.0.0',()=>console.log('Lovi Lists ready'));
