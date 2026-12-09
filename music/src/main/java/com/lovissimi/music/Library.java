package com.lovissimi.music;
import android.content.*;import android.database.Cursor;import android.graphics.*;import android.media.MediaMetadataRetriever;import android.net.Uri;import android.provider.*;import org.json.*;import java.io.*;import java.util.*;
final class Library {
 final Context c; final android.content.SharedPreferences prefs; final ArrayList<Track> songs=new ArrayList<>(); final LinkedHashSet<String> liked=new LinkedHashSet<>(); final LinkedHashMap<String,ArrayList<String>> lists=new LinkedHashMap<>(); final LinkedHashMap<String,Integer> plays=new LinkedHashMap<>();
 Library(Context c){this.c=c.getApplicationContext();prefs=this.c.getSharedPreferences("music",0);try{JSONArray a=new JSONArray(prefs.getString("songs","[]"));for(int i=0;i<a.length();i++)songs.add(Track.from(a.getJSONObject(i)));JSONArray f=new JSONArray(prefs.getString("liked","[]"));for(int i=0;i<f.length();i++)liked.add(f.getString(i));JSONObject p=new JSONObject(prefs.getString("lists","{}"));Iterator<String> k=p.keys();while(k.hasNext()){String name=k.next();JSONArray ids=p.getJSONArray(name);ArrayList<String> v=new ArrayList<>();for(int i=0;i<ids.length();i++)v.add(ids.getString(i));lists.put(name,v);}JSONObject h=new JSONObject(prefs.getString("plays","{}"));k=h.keys();while(k.hasNext()){String id=k.next();plays.put(id,h.optInt(id));}}catch(Exception ignored){}}
 void save(){JSONArray a=new JSONArray();for(Track t:songs)a.put(t.json());JSONObject p=new JSONObject(),h=new JSONObject();try{for(String name:lists.keySet())p.put(name,new JSONArray(lists.get(name)));for(String id:plays.keySet())h.put(id,plays.get(id));}catch(Exception e){throw new IllegalStateException(e);}prefs.edit().putString("songs",a.toString()).putString("liked",new JSONArray(liked).toString()).putString("lists",p.toString()).putString("plays",h.toString()).apply();}
 Track find(String id){for(Track t:songs)if(t.id.equals(id))return t;return null;}
 List<Track> fromIds(Collection<String> ids){ArrayList<Track> out=new ArrayList<>();for(String id:ids){Track t=find(id);if(t!=null)out.add(t);}return out;}
 void add(List<Track> imported){Set<String> ids=new HashSet<>();for(Track t:songs)ids.add(t.id);for(Track t:imported)if(ids.add(t.id))songs.add(t);save();}
 void remove(Track t){songs.remove(t);liked.remove(t.id);plays.remove(t.id);for(ArrayList<String> list:lists.values())list.remove(t.id);save();}
 void like(Track t){if(!liked.remove(t.id))liked.add(t.id);save();}
 void played(String id){if(find(id)!=null){plays.put(id,plays.getOrDefault(id,0)+1);save();}}
 List<Track> mix(){ArrayList<Track> out=new ArrayList<>(songs);Map<String,Integer> affinity=new HashMap<>();for(Track t:songs){int w=(liked.contains(t.id)?5:0)+Math.min(5,plays.getOrDefault(t.id,0));if(w>0)affinity.put(t.artist,affinity.getOrDefault(t.artist,0)+w);}Collections.shuffle(out);out.sort((a,b)->Integer.compare(affinity.getOrDefault(b.artist,0)-plays.getOrDefault(b.id,0),affinity.getOrDefault(a.artist,0)-plays.getOrDefault(a.id,0)));return out;}
 static String fallback(String a,String b){return a==null||a.trim().isEmpty()?b:a;}
 Track read(Uri u)throws Exception{
  String name="Untitled",title=null,artist=null,album=null,art="";long duration=0;
  try(Cursor q=c.getContentResolver().query(u,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){if(q!=null&&q.moveToFirst())name=fallback(q.getString(0),name);}catch(Exception ignored){}
  String id=UUID.nameUUIDFromBytes(u.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();
  MediaMetadataRetriever m=new MediaMetadataRetriever();
  try{m.setDataSource(c,u);title=m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE);artist=m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST);album=m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM);try{duration=Long.parseLong(m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION));}catch(Exception ignored){}
   byte[] image=m.getEmbeddedPicture();if(image!=null&&image.length<25000000){BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(image,0,image.length,o);int factor=1;while(Math.max(o.outWidth,o.outHeight)/factor>500)factor*=2;o.inJustDecodeBounds=false;o.inSampleSize=factor;Bitmap b=BitmapFactory.decodeByteArray(image,0,image.length,o);if(b!=null){File f=new File(c.getFilesDir(),id+".jpg");try(FileOutputStream out=new FileOutputStream(f)){b.compress(Bitmap.CompressFormat.JPEG,87,out);art=f.getAbsolutePath();}finally{b.recycle();}}}
  }finally{try{m.release();}catch(Exception ignored){}}
  return new Track(id,u.toString(),fallback(title,name.replaceFirst("\\.[^.]+$","")),fallback(artist,"Unknown artist"),fallback(album,"Unknown album"),art,duration);
 }
 List<Uri> folder(Uri tree)throws Exception{
  ArrayList<Uri> out=new ArrayList<>();ArrayDeque<String> pending=new ArrayDeque<>();Set<String> seen=new HashSet<>();pending.add(DocumentsContract.getTreeDocumentId(tree));while(!pending.isEmpty()){String parent=pending.removeFirst();if(!seen.add(parent))continue;Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(tree,parent);
   try(Cursor q=c.getContentResolver().query(children,new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID,DocumentsContract.Document.COLUMN_MIME_TYPE,DocumentsContract.Document.COLUMN_DISPLAY_NAME},null,null,null)){if(q==null)continue;while(q.moveToNext()){String id=q.getString(0),mime=q.getString(1),name=q.getString(2);if(DocumentsContract.Document.MIME_TYPE_DIR.equals(mime))pending.add(id);else if((mime!=null&&mime.startsWith("audio/"))||(name!=null&&name.toLowerCase(Locale.ROOT).matches(".*\\.(mp3|flac|m4a|aac|ogg|opus|wav|aiff|alac|wma)$")))out.add(DocumentsContract.buildDocumentUriUsingTree(tree,id));}}
  }return out;
 }
}
