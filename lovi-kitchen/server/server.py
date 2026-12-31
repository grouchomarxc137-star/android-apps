"""Small single-household sync API. No external dependencies."""
import os, json, sqlite3, hashlib, hmac, re, time, threading
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
DATA=Path(os.environ.get("DATA_DIR","/data"))
DATA.mkdir(parents=True,exist_ok=True)
DB=DATA/"kitchen.sqlite"
TOKEN_HASH=os.environ.get("KITCHEN_TOKEN_SHA256","")
MAX_BODY=3_000_000
MAX_RECORD=350_000
MAX_ROWS=2000
MAX_STORAGE=90_000_000
lock=threading.Lock()
def conn():
    c=sqlite3.connect(DB,timeout=10)
    c.execute("PRAGMA journal_mode=WAL")
    c.execute("PRAGMA busy_timeout=10000")
    return c
with conn() as c:
    c.executescript("""CREATE TABLE IF NOT EXISTS items(id TEXT PRIMARY KEY, rev INTEGER NOT NULL, payload TEXT NOT NULL);
    CREATE TABLE IF NOT EXISTS meta(k TEXT PRIMARY KEY, v INTEGER NOT NULL);
    INSERT OR IGNORE INTO meta VALUES('rev',0);
    CREATE TABLE IF NOT EXISTS ops(op TEXT PRIMARY KEY, result TEXT NOT NULL, created INTEGER NOT NULL);""")
def sync(body):
    updates=body.get("updates",[])
    cursor=body.get("cursor",0)
    if type(cursor) is not int or cursor<0 or type(updates) is not list or len(updates)>50: raise ValueError("Malformed sync")
    results=[]
    with lock, conn() as c:
        rev=c.execute("SELECT v FROM meta WHERE k='rev'").fetchone()[0]
        size,count=c.execute("SELECT COALESCE(SUM(length(payload)),0),count(*) FROM items").fetchone()
        for u in updates:
            op=u.get("op",""); record=u.get("record",{}); base=u.get("base",-1); ident=record.get("id","")
            if not isinstance(op,str) or not re.fullmatch(r"[a-zA-Z0-9_-]{8,100}",op) or not isinstance(ident,str) or not re.fullmatch(r"[a-zA-Z0-9_-]{8,100}",ident) or type(base) is not int or record.get("kind") not in {"recipe","plan","pantry","history","vote","session","collection"} or type(record.get("deleted",False)) is not bool: raise ValueError("Bad record")
            payload=json.dumps(record,ensure_ascii=False,separators=(",",":"))
            if len(payload.encode())>MAX_RECORD: raise ValueError("Recipe is too large; reduce photo size.")
            oldop=c.execute("SELECT result FROM ops WHERE op=?",(op,)).fetchone()
            if oldop: results.append(json.loads(oldop[0])); continue
            old=c.execute("SELECT rev,payload,length(payload) FROM items WHERE id=?",(ident,)).fetchone()
            actual=old[0] if old else 0
            if base!=actual:
                res={"op":op,"id":ident,"conflict":True,"rev":actual,"record":json.loads(old[1]) if old else None}
            elif (not old and count>=MAX_ROWS) or size-(old[2] if old else 0)+len(payload)>MAX_STORAGE:
                raise ValueError("Kitchen storage limit reached; export a backup and remove old photos.")
            else:
                rev+=1
                c.execute("INSERT INTO items VALUES(?,?,?) ON CONFLICT(id) DO UPDATE SET rev=excluded.rev,payload=excluded.payload",(ident,rev,payload))
                size+=len(payload)-(old[2] if old else 0)
                count+=not bool(old)
                res={"op":op,"id":ident,"rev":rev,"conflict":False}
            c.execute("INSERT INTO ops VALUES(?,?,?)",(op,json.dumps(res,separators=(",",":")),int(time.time())))
            results.append(res)
        c.execute("UPDATE meta SET v=? WHERE k='rev'",(rev,))
        c.execute("DELETE FROM ops WHERE created<?",(int(time.time())-30*86400,))
        # Chunk the delta to prevent a large cookbook causing RAM spikes on a tiny service.
        rows=[]; total=0; nextcur=min(cursor,rev)
        if cursor>rev: nextcur=0
        for seq,payload in c.execute("SELECT rev,payload FROM items WHERE rev>? ORDER BY rev LIMIT 100",(nextcur,)):
            if rows and total+len(payload)>2_000_000: break
            rows.append({"rev":seq,"record":json.loads(payload)}); total+=len(payload);nextcur=seq
        return {"results":results,"rows":rows,"cursor":nextcur,"more":nextcur<rev}
class Handler(BaseHTTPRequestHandler):
    server_version="LoviKitchen"
    def log_message(self,fmt,*args): pass
    def reply(self,status,data):
        raw=json.dumps(data,ensure_ascii=False,separators=(",",":")).encode()
        self.send_response(status);self.send_header("Content-Type","application/json; charset=utf-8");self.send_header("Content-Length",str(len(raw)));self.send_header("Cache-Control","no-store");self.end_headers();self.wfile.write(raw)
    def do_GET(self):
        if self.path=="/health": self.reply(200,{"ok":True,"version":"1.0.0"})
        else: self.reply(404,{"error":"Not found"})
    def do_POST(self):
        if self.path!="/sync": self.reply(404,{"error":"Not found"});return
        supplied=self.headers.get("Authorization","").removeprefix("Bearer ")
        if not TOKEN_HASH or len(supplied)>128 or not hmac.compare_digest(hashlib.sha256(supplied.encode()).hexdigest(),TOKEN_HASH): self.reply(401,{"error":"Invalid kitchen code"});return
        try:
            n=int(self.headers.get("Content-Length","0"))
            if not 0<n<=MAX_BODY: self.reply(413,{"error":"Request too large"});return
            self.connection.settimeout(15)
            body=json.loads(self.rfile.read(n))
            if not isinstance(body,dict): raise ValueError("Invalid request")
            self.reply(200,sync(body))
        except (ValueError,TypeError,AttributeError,KeyError) as e: self.reply(400,{"error":str(e)[:160]})
        except (BrokenPipeError,ConnectionResetError): pass
        except Exception as e:
            print("Sync error:",type(e).__name__,flush=True)
            self.reply(500,{"error":"Temporary sync issue"})
class Server(ThreadingHTTPServer):
    daemon_threads=True
    request_queue_size=8
    # Prevent an excessive number of simultaneous clients.
    slots=threading.BoundedSemaphore(6)
    def process_request(self,request,address):
        if not self.slots.acquire(False): self.shutdown_request(request);return
        try: super().process_request(request,address)
        except: self.slots.release();raise
    def process_request_thread(self,*args):
        try: super().process_request_thread(*args)
        finally: self.slots.release()
if __name__=="__main__":
    print("Kitchen sync listening",flush=True)
    Server(("0.0.0.0",int(os.environ.get("PORT","8080"))),Handler).serve_forever()
