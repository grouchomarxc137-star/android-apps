package com.lovissimi.widgets;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.*;
import java.util.*;

/** Durable local-first list cache. Legacy local IDs remain bound to their existing widgets. */
final class LoviData {
 static final long DAY=86400000L;
 private static JSONObject cached;
 static volatile long revision;
 static String id(String prefix){return prefix+"_"+UUID.randomUUID().toString().replace("-","");}
 static JSONObject obj(Object... pairs){JSONObject j=new JSONObject();try{for(int i=0;i<pairs.length;i+=2)j.put((String)pairs[i],pairs[i+1]);return j;}catch(JSONException e){throw new IllegalArgumentException(e);}}
 static JSONObject copy(JSONObject j){try{return new JSONObject(j.toString());}catch(Exception e){throw new IllegalStateException(e);}}
 static JSONArray array(JSONObject j,String key){JSONArray a=j.optJSONArray(key);return a==null?new JSONArray():a;}
 static ArrayList<JSONObject> objects(JSONArray a){ArrayList<JSONObject> out=new ArrayList<>();for(int i=0;i<a.length();i++){JSONObject j=a.optJSONObject(i);if(j!=null)out.add(j);}return out;}
 static JSONArray arrayOf(Collection<JSONObject> list){JSONArray a=new JSONArray();for(JSONObject i:list)a.put(i);return a;}
 static JSONObject find(JSONArray a,String id){for(JSONObject i:objects(a))if(i.optString("id").equals(id))return i;return null;}
 static boolean validId(String id,String prefix){return id!=null&&id.matches(prefix+"_[0-9a-f]{32}");}
 static boolean profile(String p){return "principessa".equals(p)||"principe".equals(p);}
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("lovi_workspace_v2",0);}
 static void put(JSONObject j,String k,Object v){try{j.put(k,v);}catch(JSONException e){throw new IllegalArgumentException(e);}}
 static synchronized JSONObject root(Context c){
  if(cached!=null)return cached;
  String saved=prefs(c).getString("workspace",null);
  if(saved!=null)try{return cached=new JSONObject(saved);}catch(JSONException e){throw new IllegalStateException("Local lists could not be read");}
  return migrate(c);
 }
 static synchronized void commit(Context c,JSONObject r){
  if(!prefs(c).edit().putString("workspace",r.toString()).commit())throw new IllegalStateException("Could not save your lists on this phone");
  cached=r;revision++;
 }
 static JSONObject legacyItem(String text,long done){
  return obj("id",id("i"),"text",text,"important",false,"dueAt",0,"reminders",new JSONArray(),"assignee","","repeat","none","completedAt",done);
 }
 static JSONObject migrate(Context c){
  SharedPreferences legacy=c.getSharedPreferences("lovi_lists",0);
  ArrayList<String> ids=new ArrayList<>();
  if(!legacy.getBoolean("deleted_groceries",false))ids.add("groceries");
  if(!legacy.getBoolean("deleted_todo",false))ids.add("todo");
  try{JSONArray a=new JSONArray(legacy.getString("ids","[]"));for(int i=0;i<a.length();i++){String s=a.optString(i);if(validId(s,"custom")&&!ids.contains(s))ids.add(s);}}catch(Exception ignored){}
  JSONArray lists=new JSONArray();JSONObject mapping=new JSONObject();long now=System.currentTimeMillis();
  for(String local:ids){
   String cloud=validId(local,"custom")?local:id("custom");
   put(mapping,cloud,local);
   JSONArray items=new JSONArray();SharedPreferences old=c.getSharedPreferences(local,0);
   try{JSONArray a=new JSONArray(old.getString("items","[]"));for(int i=0;i<a.length();i++){String s=a.optString(i);if(!s.trim().isEmpty())items.put(legacyItem(s,0));}}catch(Exception e){throw new IllegalStateException("Could not migrate list",e);}
   // Older versions did not store completion times. Give their history one final undo day.
   try{JSONArray a=new JSONArray(old.getString("history","[]"));for(int i=0;i<a.length();i++){String s=a.optString(i);if(!s.trim().isEmpty())items.put(legacyItem(s,now-i));}}catch(Exception e){throw new IllegalStateException("Could not migrate history",e);}
   String fallback=local.equals("todo")?"To do":local.equals("groceries")?"Groceries":"My list";
   String name=Style.prefs(c,local).getString("name",fallback);
   lists.put(obj("id",cloud,"name",name,"owner","local","shared",false,"items",items));
  }
  JSONObject r=obj("base",lists,"pending",new JSONArray(),"failed",new JSONArray(),"mapping",mapping,"account","","token","","version","","status","On this phone","needsAuth",false);
  commit(c,r);
  // Only after the new copy is durable; the previous preferences no longer drive widgets.
  for(String local:ids)c.getSharedPreferences(local,0).edit().remove("items").remove("history").commit();
  return r;
 }
 static String actor(JSONObject r){String a=r.optString("account");return profile(a)?a:"local";}
 static String local(JSONObject r,String cloud){JSONObject map=r.optJSONObject("mapping");return map==null?cloud:map.optString(cloud,cloud);}
 static String cloud(JSONObject r,String local){JSONObject map=r.optJSONObject("mapping");if(map!=null){Iterator<String> k=map.keys();while(k.hasNext()){String id=k.next();if(map.optString(id).equals(local))return id;}}return local;}
 static boolean access(JSONObject l,String actor){return actor.equals(l.optString("owner"))||l.optBoolean("shared");}
 static boolean purge(JSONArray lists,long now){
  boolean changed=false;for(JSONObject l:objects(lists)){ArrayList<JSONObject> items=objects(array(l,"items"));int before=items.size();items.removeIf(i->i.optLong("completedAt")>0&&i.optLong("completedAt")<=now-DAY);if(before!=items.size()){put(l,"items",arrayOf(items));changed=true;}}return changed;
 }
 static JSONArray visible(JSONObject r){
  JSONArray lists;
  try{lists=new JSONArray(array(r,"base").toString());}catch(Exception e){throw new IllegalStateException(e);}
  String actor=actor(r);long now=System.currentTimeMillis();
  // Failed imports remain recoverable on this device instead of disappearing.
  for(JSONObject op:objects(array(r,"failed")))try{apply(lists,op,actor,now);}catch(Exception ignored){}
  for(JSONObject op:objects(array(r,"pending")))try{apply(lists,op,actor,now);}catch(Exception ignored){}
  purge(lists,now);ArrayList<JSONObject> out=objects(lists);out.removeIf(l->!access(l,actor));return arrayOf(out);
 }
 static synchronized JSONObject snapshot(Context c){
  JSONObject r=root(c);return obj("actor",actor(r),"linked",profile(actor(r)),"lists",visible(r),"status",r.optString("status","On this phone"),"pending",array(r,"pending").length(),"needsAuth",r.optBoolean("needsAuth"));
 }
 static synchronized ArrayList<String> all(Context c){
  JSONObject r=root(c);ArrayList<String> list=new ArrayList<>();for(JSONObject l:objects(visible(r)))list.add(local(r,l.optString("id")));return list;
 }
 static synchronized JSONObject list(Context c,String localId){if(localId==null)return null;JSONObject r=root(c);return find(visible(r),cloud(r,localId));}
 static synchronized String name(Context c,String localId,String fallback){JSONObject l=list(c,localId);return l==null?fallback:l.optString("name",fallback);}
 static synchronized ArrayList<JSONObject> items(Context c,String list,boolean completed){
  JSONObject l=list(c,list);ArrayList<JSONObject> result=l==null?new ArrayList<>():objects(array(l,"items"));result.removeIf(i->(i.optLong("completedAt")>0)!=completed);if(completed)result.sort((a,b)->Long.compare(b.optLong("completedAt"),a.optLong("completedAt")));return result;
 }
 static JSONObject operation(String kind,String listId,String itemId,JSONObject data){return obj("id",id("o"),"kind",kind,"listId",listId,"itemId",itemId,"at",System.currentTimeMillis(),"data",data);}
 static synchronized JSONObject mutate(Context c,JSONObject op){
  JSONObject r=copy(root(c));String actor=actor(r);
  JSONArray lists=visible(r);
  // Rejected imports can be exported/recovered in settings, but cannot silently create orphaned cloud edits.
  for(JSONObject f:objects(array(r,"failed")))if(f.optString("listId").equals(op.optString("listId")))throw new IllegalArgumentException("This import was not synced. Your original list is retained.");
  apply(lists,op,actor,System.currentTimeMillis());
  if(profile(actor)){
   JSONArray p=array(r,"pending");if(p.length()>=3000)throw new IllegalStateException("Too many offline edits. Connect before editing again.");
   p.put(op);put(r,"pending",p);put(r,"status","Sync pending");
  }else put(r,"base",lists);
  commit(c,r);return snapshot(c);
 }
 static synchronized String create(Context c,String name){String cloud=id("custom");mutate(c,operation("list.create",cloud,"",obj("name",name)));return cloud;}
 static synchronized void rename(Context c,String list,String name){JSONObject r=root(c);mutate(c,operation("list.patch",cloud(r,list),"",obj("name",name)));}
 static synchronized void delete(Context c,String list){JSONObject r=root(c);mutate(c,operation("list.delete",cloud(r,list),"",obj()));}
 static synchronized void add(Context c,String list,String text){JSONObject r=root(c);mutate(c,operation("item.add",cloud(r,list),id("i"),obj("text",text)));}
 static synchronized boolean complete(Context c,String list,String itemId,String text){
  JSONObject r=root(c);JSONObject l=find(visible(r),cloud(r,list));if(l==null)return false;
  JSONObject item=null;
  for(JSONObject i:objects(array(l,"items")))if(i.optLong("completedAt")==0&&((itemId!=null&&!itemId.isEmpty()&&itemId.equals(i.optString("id")))||((itemId==null||itemId.isEmpty())&&Objects.equals(text,i.optString("text"))))){item=i;break;}
  if(item==null)return false;mutate(c,operation("item.complete",l.optString("id"),item.optString("id"),obj()));return true;
 }
 static synchronized void resolve(Context c,String list,String itemId,boolean restore){JSONObject r=root(c);mutate(c,operation(restore?"item.restore":"item.delete",cloud(r,list),itemId,obj()));}
 static synchronized void patchItem(Context c,String cloud,String item,JSONObject data){mutate(c,operation("item.patch",cloud,item,data));}
 static synchronized JSONObject request(Context c){JSONObject r=root(c);JSONArray batch=new JSONArray();JSONArray p=array(r,"pending");for(int i=0;i<Math.min(80,p.length());i++)batch.put(p.optJSONObject(i));return obj("version",r.optString("version"),"ops",batch);}
 static synchronized String encryptedToken(Context c){return root(c).optString("token");}
 static synchronized String account(Context c){return root(c).optString("account");}
 static synchronized void status(Context c,String status,boolean auth){JSONObject r=copy(root(c));if(status.equals(r.optString("status"))&&auth==r.optBoolean("needsAuth"))return;put(r,"status",status);put(r,"needsAuth",auth);commit(c,r);}
 static synchronized void link(Context c,String actor,String encrypted){
  if(!profile(actor))throw new IllegalArgumentException("Invalid profile");JSONObject r=copy(root(c));String existing=r.optString("account");
  if(!existing.isEmpty()&&!existing.equals(actor))throw new IllegalArgumentException("Reconnect using the original profile");
  if(existing.isEmpty()){
   JSONArray lists=visible(r);if(lists.length()>100)throw new IllegalArgumentException("Too many local lists to import");
   JSONArray pending=new JSONArray();
   for(JSONObject l:objects(lists)){
    if(l.optString("name").length()>80||array(l,"items").length()>500)throw new IllegalArgumentException("Shorten oversized lists before connecting");
    for(JSONObject i:objects(array(l,"items")))if(i.optString("text").length()>300)throw new IllegalArgumentException("Shorten items longer than 300 characters before connecting");
    put(l,"owner",actor);put(l,"shared",false);for(JSONObject i:objects(array(l,"items")))for(JSONObject rem:objects(array(i,"reminders")))put(rem,"to",actor);
    pending.put(operation("list.import",l.optString("id"),"",l));
   }
   put(r,"base",new JSONArray());put(r,"pending",pending);put(r,"account",actor);put(r,"version","");
  }
  put(r,"token",encrypted);put(r,"status","Sync pending");put(r,"needsAuth",false);commit(c,r);
 }
 static synchronized boolean accept(Context c,JSONObject result){
  JSONObject r=copy(root(c));if(!actor(r).equals(result.optString("actor")))throw new IllegalStateException("Invalid sync profile");
  String before=visible(r).toString();Set<String> ack=new HashSet<>();JSONArray a=array(result,"acked");for(int i=0;i<a.length();i++)ack.add(a.optString(i));
  Set<String> failedIds=new HashSet<>();ArrayList<JSONObject> errors=objects(array(result,"errors"));for(JSONObject e:errors)failedIds.add(e.optString("id"));
  JSONArray pending=new JSONArray(),failed=array(r,"failed");
  for(JSONObject op:objects(array(r,"pending"))){String id=op.optString("id");if(!ack.contains(id))pending.put(op);else if(failedIds.contains(id)&&op.optString("kind").equals("list.import"))failed.put(op);}
  if(result.has("lists")){JSONArray b=result.optJSONArray("lists");if(b==null)throw new IllegalStateException("Invalid sync state");put(r,"base",b);}
  put(r,"pending",pending);put(r,"failed",failed);put(r,"version",result.optString("version"));put(r,"needsAuth",false);
  put(r,"status",!errors.isEmpty()?"Sync issue: "+errors.get(0).optString("message"):failed.length()>0?"Import needs attention":pending.length()>0?"Sync pending":"Synced");
  boolean changed=!before.equals(visible(r).toString());commit(c,r);return changed;
 }
 static synchronized boolean prune(Context c){
  JSONObject r=copy(root(c));boolean changed=purge(array(r,"base"),System.currentTimeMillis());
  for(String key:new String[]{"pending","failed"})for(JSONObject op:objects(array(r,key)))if(op.optString("kind").equals("list.import")){JSONObject d=op.optJSONObject("data");if(d!=null){JSONArray one=new JSONArray().put(d);changed=purge(one,System.currentTimeMillis())||changed;}}
  if(changed)commit(c,r);return changed;
 }
 static String cleanText(String s,int max){String t=s.trim();if(t.isEmpty()||t.length()>max)throw new IllegalArgumentException("Enter a valid name or item");return t;}
 static JSONObject item(JSONObject data,JSONObject l,String actor,long done){
  String id=data.optString("id");if(!validId(id,"i"))throw new IllegalArgumentException("Invalid item");
  JSONObject i=obj("id",id,"text",cleanText(data.optString("text"),300),"important",false,"dueAt",0,"reminders",new JSONArray(),"assignee","","repeat","none","completedAt",done);meta(i,data,l,actor);return i;
 }
 static void meta(JSONObject i,JSONObject d,JSONObject l,String actor){
  if(d.has("text"))put(i,"text",cleanText(d.optString("text"),300));
  if(d.has("important"))put(i,"important",d.optBoolean("important"));
  if(d.has("dueAt"))put(i,"dueAt",Math.max(0,d.optLong("dueAt")));
  if(d.has("assignee"))put(i,"assignee",l.optBoolean("shared")&&profile(d.optString("assignee"))?d.optString("assignee"):"");
  if(d.has("repeat"))put(i,"repeat",Arrays.asList("daily","weekly").contains(d.optString("repeat"))?d.optString("repeat"):"none");
  if(d.has("reminders")){JSONArray rems=array(d,"reminders");if(rems.length()>5)throw new IllegalArgumentException("Up to five reminders");JSONArray out=new JSONArray();Set<String> seen=new HashSet<>();for(JSONObject r:objects(rems)){String id=r.optString("id"),to=r.optString("to");long at=r.optLong("at");if(!validId(id,"i")||!seen.add(id)||at<=0)throw new IllegalArgumentException("Choose a reminder time");out.put(obj("id",id,"at",at,"to",l.optBoolean("shared")&&(profile(to)||to.equals("both"))?to:actor));}put(i,"reminders",out);}
 }
 static void replace(JSONArray array,List<JSONObject> values){while(array.length()>0)array.remove(array.length()-1);for(JSONObject x:values)array.put(x);}
 static void apply(JSONArray lists,JSONObject op,String actor,long now){
  String kind=op.optString("kind"),listId=op.optString("listId"),itemId=op.optString("itemId");JSONObject d=op.optJSONObject("data");if(d==null)d=obj();
  if(!validId(op.optString("id"),"o")||!validId(listId,"custom"))throw new IllegalArgumentException("Invalid change");
  JSONObject l=find(lists,listId);
  if(kind.equals("list.create")||kind.equals("list.import")){
   if(l!=null){if(!actor.equals(l.optString("owner")))throw new IllegalArgumentException("List unavailable");return;}
   l=obj("id",listId,"name",cleanText(d.optString("name"),80),"owner",actor,"shared",false,"items",new JSONArray());
   if(kind.equals("list.import")){JSONArray items=new JSONArray();for(JSONObject i:objects(array(d,"items")))items.put(item(i,l,actor,Math.min(now,i.optLong("completedAt"))));put(l,"items",items);}
   lists.put(l);return;
  }
  if(l==null||!access(l,actor))throw new IllegalArgumentException("List unavailable");
  if(kind.equals("list.patch")){
   if(!actor.equals(l.optString("owner")))throw new IllegalArgumentException("Only the owner can change list settings");
   if(d.has("name"))put(l,"name",cleanText(d.optString("name"),80));
   if(d.has("shared")){boolean shared=profile(actor)&&d.optBoolean("shared");put(l,"shared",shared);if(!shared)for(JSONObject i:objects(array(l,"items"))){put(i,"assignee","");for(JSONObject rem:objects(array(i,"reminders")))put(rem,"to",actor);}}
   return;
  }
  if(kind.equals("list.delete")){if(!actor.equals(l.optString("owner")))throw new IllegalArgumentException("Only the owner can delete a list");ArrayList<JSONObject> values=objects(lists);values.remove(l);replace(lists,values);return;}
  JSONArray items=array(l,"items");
  if(kind.equals("item.add")){if(find(items,itemId)!=null)return;if(items.length()>=500)throw new IllegalArgumentException("List is full");JSONObject data=copy(d);put(data,"id",itemId);items.put(item(data,l,actor,0));return;}
  if(kind.equals("item.reorder")){JSONArray ids=array(d,"ids");ArrayList<JSONObject> all=objects(items),ordered=new ArrayList<>();Set<String> used=new HashSet<>();for(int n=0;n<ids.length();n++){String id=ids.optString(n);JSONObject i=find(items,id);if(i!=null&&i.optLong("completedAt")==0&&used.add(id))ordered.add(i);}for(JSONObject i:all)if(i.optLong("completedAt")==0&&used.add(i.optString("id")))ordered.add(i);for(JSONObject i:all)if(i.optLong("completedAt")>0)ordered.add(i);put(l,"items",arrayOf(ordered));return;}
  if(kind.equals("item.move")){
   String targetId=d.optString("targetId");if(!validId(targetId,"custom")||targetId.equals(listId))throw new IllegalArgumentException("Choose another list");
   JSONObject target=find(lists,targetId);if(target==null||!access(target,actor))throw new IllegalArgumentException("Destination list unavailable");
   JSONArray destination=array(target,"items");JSONObject moving=find(items,itemId);
   if(moving==null){if(find(destination,itemId)!=null)return;throw new IllegalArgumentException("Item is no longer available");}
   if(moving.optLong("completedAt")>0)throw new IllegalArgumentException("Restore before moving");
   if(destination.length()>=500||find(destination,itemId)!=null)throw new IllegalArgumentException("Destination is full or already contains this item");
   JSONObject next=copy(moving);put(next,"assignee","");next.remove("generatedFrom");
   if(!target.optBoolean("shared"))for(JSONObject r:objects(array(next,"reminders")))put(r,"to",actor);
   ArrayList<JSONObject> source=objects(items);source.remove(moving);put(l,"items",arrayOf(source));destination.put(next);return;
  }
  JSONObject i=find(items,itemId);
  if(i==null){if(kind.equals("item.delete")||kind.equals("item.complete"))return;throw new IllegalArgumentException("Item is no longer available");}
  if(kind.equals("item.patch")){if(i.optLong("completedAt")>0)throw new IllegalArgumentException("Restore before editing");meta(i,d,l,actor);i.remove("generatedFrom");return;}
  if(kind.equals("item.complete")){
   if(i.optLong("completedAt")>0)return;long at=Math.min(now,op.optLong("at",now));put(i,"completedAt",at);
   String repeat=i.optString("repeat","none");if(!repeat.equals("none")&&items.length()<500){String nextId="i_"+op.optString("id").substring(2);if(find(items,nextId)==null){
    JSONObject next=copy(i);put(next,"id",nextId);put(next,"completedAt",0);put(next,"generatedFrom",i.optString("id"));
    long due=i.optLong("dueAt"),base=due,step=repeat.equals("daily")?DAY:7*DAY;JSONArray reminders=array(next,"reminders");if(base==0&&reminders.length()>0)base=reminders.optJSONObject(0).optLong("at");if(base==0)base=at;
    long shift=step*Math.max(1,Math.floorDiv(at-base,step)+1);if(due>0)put(next,"dueAt",due+shift);for(JSONObject rem:objects(reminders))put(rem,"at",rem.optLong("at")+shift);items.put(next);
   }}return;
  }
  if(kind.equals("item.restore")){if(i.optLong("completedAt")==0)return;if(i.optLong("completedAt")<=now-DAY)throw new IllegalArgumentException("The undo period has ended");ArrayList<JSONObject> values=objects(items);values.removeIf(x->x.optString("generatedFrom").equals(itemId)&&x.optLong("completedAt")==0);put(i,"completedAt",0);put(l,"items",arrayOf(values));return;}
  if(kind.equals("item.delete")){ArrayList<JSONObject> values=objects(items);values.remove(i);put(l,"items",arrayOf(values));return;}
  throw new IllegalArgumentException("Unknown change");
 }
}
