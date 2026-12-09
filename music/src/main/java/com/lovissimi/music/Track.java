package com.lovissimi.music;
import android.net.Uri;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import org.json.JSONObject;
import java.io.File;
final class Track {
 final String id,uri,title,artist,album,art; final long duration;
 Track(String id,String uri,String title,String artist,String album,String art,long duration){this.id=id;this.uri=uri;this.title=title;this.artist=artist;this.album=album;this.art=art;this.duration=duration;}
 static Track from(JSONObject j){return new Track(j.optString("id"),j.optString("uri"),j.optString("title"),j.optString("artist"),j.optString("album"),j.optString("art"),j.optLong("duration"));}
 JSONObject json(){JSONObject j=new JSONObject();try{j.put("id",id).put("uri",uri).put("title",title).put("artist",artist).put("album",album).put("art",art).put("duration",duration);}catch(Exception e){throw new IllegalStateException(e);}return j;}
 MediaItem item(){MediaMetadata.Builder m=new MediaMetadata.Builder().setTitle(title).setArtist(artist).setAlbumTitle(album);if(!art.isEmpty())m.setArtworkUri(Uri.fromFile(new File(art)));return new MediaItem.Builder().setMediaId(id).setUri(uri).setMediaMetadata(m.build()).build();}
 String search(){return (title+" "+artist+" "+album).toLowerCase(java.util.Locale.ROOT);}
}
