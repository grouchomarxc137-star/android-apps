import os,tempfile,unittest
os.environ["DATA_DIR"]=tempfile.mkdtemp()
from server import sync
class Test(unittest.TestCase):
 def test_sync(self):
  r={"id":"recipe-123","kind":"recipe","deleted":False,"data":{"name":"Test"}}
  u={"op":"operation-1","base":0,"record":r}
  a=sync({"updates":[u],"cursor":0});self.assertEqual(a["results"][0]["rev"],1)
  b=sync({"updates":[u],"cursor":0});self.assertEqual(b["results"][0]["rev"],1)
  c=sync({"updates":[{"op":"operation-2","base":0,"record":r}],"cursor":0});self.assertTrue(c["results"][0]["conflict"])
  r["deleted"]=True
  d=sync({"updates":[{"op":"operation-3","base":1,"record":r}],"cursor":1});self.assertTrue(d["rows"][0]["record"]["deleted"])
  self.assertEqual(sync({"cursor":2})["rows"],[])
if __name__=="__main__":unittest.main()
