"""Lovi Connect private two-device relay. Run behind a TLS reverse proxy."""
import os, json, sqlite3, secrets, hashlib, hmac, time, threading
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
DB=os.getenv("LOVI_DB","/data/lovi.sqlite")
SETUP=os.getenv("LOVI_SETUP_KEY","")
if len(SETUP)<24: raise RuntimeError("LOVI_SETUP_KEY must contain at least 24 random characters")
Path(DB).parent.mkdir(parents=True,exist_ok=True)
LOCK=threading.RLock()
ROLES=("Principessa","Príncipe")
KINDS=("ring","nudge","love","drop")
def digest(s): return hashlib.sha256(s.encode()).hexdigest()
def now(): return int(time.time())
def db():
 c=sqlite3.connect(DB,timeout=10)
 c.row_factory=sqlite3.Row
 return c
with db() as c:
 c.executescript("""CREATE TABLE IF NOT EXISTS devices(role TEXT PRIMARY KEY, token TEXT UNIQUE, push TEXT DEFAULT '', battery INTEGER DEFAULT -1, seen INTEGER DEFAULT 0, allow_ring INTEGER DEFAULT 0, allow_nudge INTEGER DEFAULT 1);
 CREATE TABLE IF NOT EXISTS invitation(code TEXT, expires INTEGER);
 CREATE TABLE IF NOT EXISTS messages(id TEXT PRIMARY KEY, sender TEXT, recipient TEXT, kind TEXT, body TEXT, created INTEGER);""")
CONFIG={}
PUSH=False
try:
 if os.getenv("FIREBASE_CLIENT_JSON") and os.getenv("FIREBASE_SERVICE_ACCOUNT_JSON"):
  import firebase_admin
  from firebase_admin import credentials,messaging
  CONFIG=json.loads(os.environ["FIREBASE_CLIENT_JSON"])
  if not all(CONFIG.get(x) for x in ("appId","apiKey","projectId","senderId")): raise ValueError("Missing Firebase client configuration")
  account=json.loads(os.environ["FIREBASE_SERVICE_ACCOUNT_JSON"])
  if account["project_id"]!=CONFIG["projectId"]: raise ValueError("Firebase project mismatch")
  firebase_admin.initialize_app(credentials.Certificate(account))
  PUSH=True
except Exception:
 raise RuntimeError("Invalid Firebase configuration") from None
def issue(c,role):
 token=secrets.token_urlsafe(32)
 c.execute("INSERT INTO devices(role,token,seen) VALUES(?,?,?)",(role,digest(token),now()))
 return token
def invite(c):
 code=secrets.token_urlsafe(24)
 c.execute("DELETE FROM invitation")
 c.execute("INSERT INTO invitation VALUES(?,?)",(digest(code),now()+1800))
 return code
def push(token,kind,mid):
 if not PUSH or not token:return False
 try:
  messaging.send(messaging.Message(token=token,data={"kind":kind,"id":mid},android=messaging.AndroidConfig(priority="high",ttl=__import__("datetime").timedelta(seconds=30 if kind!="drop" else 3600),restricted_package_name="com.lovissimi.connect")))
  return True
 except Exception:return False
class Error(Exception):
 def __init__(self,status,msg):self.status=status;self.msg=msg
def require(ok,msg,status=400):
 if not ok:raise Error(status,msg)
def route(path,body,token):
 pending=None
 with LOCK,db() as c:
  c.execute("DELETE FROM messages WHERE created<?",(now()-7*86400,))
  if path in ("/create","/join"):
   role=body.get("role");code=body.get("code","")
   require(role in ROLES and isinstance(code,str) and len(code)<=256,"Invalid setup")
   n=c.execute("SELECT COUNT(*) FROM devices").fetchone()[0]
   if path=="/create":
    require(hmac.compare_digest(code.encode(),SETUP.encode()),"Invalid setup key",403)
    require(n==0,"A connection already exists",409)
    return {"token":issue(c,role),"invite":invite(c),"firebase":CONFIG}
   i=c.execute("SELECT * FROM invitation").fetchone()
   require(n==1 and i is not None and i["expires"]>=now() and hmac.compare_digest(i["code"],digest(code)),"Invalid or expired invitation",403)
   require(c.execute("SELECT 1 FROM devices WHERE role=?",(role,)).fetchone() is None,"Choose the other role")
   c.execute("DELETE FROM invitation")
   return {"token":issue(c,role),"firebase":CONFIG}
  require(isinstance(token,str) and 20<=len(token)<=256,"Pair your phones first",401)
  me=c.execute("SELECT * FROM devices WHERE token=?",(digest(token),)).fetchone()
  require(me is not None,"Pairing revoked; forget local pairing",401)
  role=me["role"]; other=next(x for x in ROLES if x!=role)
  partner=c.execute("SELECT * FROM devices WHERE role=?",(other,)).fetchone()
  if path=="/state":
   battery=body.get("battery",-1)
   if type(battery) is not int or not -1<=battery<=100:battery=-1
   c.execute("UPDATE devices SET seen=?,battery=? WHERE role=?",(now(),battery,role))
   rows=c.execute("SELECT * FROM messages WHERE sender=? OR recipient=? ORDER BY created DESC LIMIT 100",(role,role)).fetchall()
   return {"paired":partner is not None,"partner":other,"partnerBattery":partner["battery"] if partner else -1,"partnerSeen":partner["seen"] if partner else 0,"partnerPush":bool(partner and partner["push"] and PUSH),"messages":[{"id":m["id"],"kind":m["kind"],"body":m["body"],"created":m["created"],"outgoing":m["sender"]==role} for m in rows]}
  if path=="/invite":
   require(partner is None,"Already paired",409);return {"invite":invite(c)}
  if path=="/push":
   t=body.get("token","");require(PUSH and isinstance(t,str) and 20<=len(t)<=4096,"Push is not configured")
   c.execute("UPDATE devices SET push=? WHERE role=?",(t,role));return {"ok":True}
  if path=="/consent":
   key=body.get("key");v=body.get("value")
   require(key in ("allow_ring","allow_nudge") and type(v) is bool,"Invalid preference")
   c.execute("UPDATE devices SET "+key+"=? WHERE role=?",(int(v),role));return {"ok":True}
  if path=="/disconnect":
   c.execute("DELETE FROM messages");c.execute("DELETE FROM invitation");c.execute("DELETE FROM devices");return {"ok":True}
  if path=="/send":
   kind=body.get("kind");text=body.get("body","")
   require(kind in KINDS and isinstance(text,str) and len(text)<=4000,"Invalid message")
   require(partner is not None,"Partner has not paired",409)
   require(kind!="ring" or partner["allow_ring"],"Partner has not enabled rings",403)
   require(kind not in ("nudge","love") or partner["allow_nudge"],"Partner has disabled nudges",403)
   require(kind!="drop" or bool(text.strip()),"Drop is empty")
   last=c.execute("SELECT MAX(created) FROM messages WHERE sender=? AND kind=?",(role,kind)).fetchone()[0]
   require(last is None or now()-last>=(15 if kind=="ring" else 3),"Please wait before sending again",429)
   require(c.execute("SELECT COUNT(*) FROM messages WHERE sender=? AND created>?",(role,now()-3600)).fetchone()[0]<60,"Hourly sending limit reached",429)
   mid=secrets.token_hex(16)
   c.execute("INSERT INTO messages VALUES(?,?,?,?,?,?)",(mid,role,other,kind,text if kind=="drop" else "",now()))
   pending=(partner["push"],kind,mid)
  else:raise Error(404,"Unknown endpoint")
 # Network call outside transaction and lock. Recheck consent locally on receiver.
 return {"id":pending[2],"push":push(*pending)}
class Handler(BaseHTTPRequestHandler):
 def log_message(self,*args):pass
 def reply(self,status,data):
  payload=json.dumps(data,ensure_ascii=False).encode()
  self.send_response(status);self.send_header("Content-Type","application/json");self.send_header("Cache-Control","no-store");self.send_header("X-Content-Type-Options","nosniff");self.send_header("Content-Length",str(len(payload)));self.end_headers();self.wfile.write(payload)
 def do_GET(self):
  if self.path=="/health":self.reply(200,{"ok":True,"pushConfigured":PUSH})
  else:self.reply(404,{"error":"Unknown endpoint"})
 def do_POST(self):
  try:
   length=int(self.headers.get("Content-Length",0));require(0<length<=20000,"Invalid request",413)
   body=json.loads(self.rfile.read(length));require(isinstance(body,dict),"Invalid JSON")
   token=self.headers.get("Authorization","").removeprefix("Bearer ")
   self.reply(200,route(self.path,body,token))
  except Error as e:self.reply(e.status,{"error":e.msg})
  except (ValueError,TypeError):self.reply(400,{"error":"Invalid request"})
  except Exception:self.reply(500,{"error":"Server unavailable"})
if __name__=="__main__":
 ThreadingHTTPServer(("0.0.0.0",int(os.getenv("PORT","8080"))),Handler).serve_forever()
