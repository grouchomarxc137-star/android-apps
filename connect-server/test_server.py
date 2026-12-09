import os,tempfile,unittest
temp=tempfile.TemporaryDirectory()
os.environ["LOVI_DB"]=temp.name+"/test.sqlite"
os.environ["LOVI_SETUP_KEY"]="test-only-setup-secret-123456789"
os.environ.pop("FIREBASE_CLIENT_JSON",None)
os.environ.pop("FIREBASE_SERVICE_ACCOUNT_JSON",None)
from server import route,Error
class RelayTest(unittest.TestCase):
 def test_pair_and_revoke(self):
  with self.assertRaises(Error):route("/create",{"role":"Principessa","code":"wrong"},"")
  a=route("/create",{"role":"Principessa","code":os.environ["LOVI_SETUP_KEY"]},"")
  with self.assertRaises(Error):route("/join",{"role":"Principessa","code":a["invite"]},"")
  b=route("/join",{"role":"Príncipe","code":a["invite"]},"")
  with self.assertRaises(Error):route("/join",{"role":"Príncipe","code":a["invite"]},"")
  ta,tb=a["token"],b["token"]
  with self.assertRaises(Error):route("/send",{"kind":"ring","body":""},ta)
  route("/consent",{"key":"allow_ring","value":True},tb)
  self.assertFalse(route("/send",{"kind":"ring","body":""},ta)["push"])
  with self.assertRaises(Error):route("/send",{"kind":"ring","body":""},ta)
  route("/send",{"kind":"drop","body":"hello"},ta)
  st=route("/state",{"battery":76},tb)
  self.assertTrue(st["paired"])
  self.assertTrue(any(x["body"]=="hello" and not x["outgoing"] for x in st["messages"]))
  self.assertEqual(route("/state",{"battery":50},ta)["partnerBattery"],76)
  route("/consent",{"key":"allow_nudge","value":False},tb)
  with self.assertRaises(Error):route("/send",{"kind":"love"},ta)
  with self.assertRaises(Error):route("/state",{},"invalid")
  route("/disconnect",{},tb)
  with self.assertRaises(Error):route("/state",{},ta)
  with self.assertRaises(Error):route("/state",{},tb)
if __name__=="__main__":unittest.main()
