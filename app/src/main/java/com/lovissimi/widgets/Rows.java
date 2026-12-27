package com.lovissimi.widgets;
import android.content.*;import android.widget.*;import java.util.*;import org.json.JSONObject;
public class Rows extends RemoteViewsService {
 public RemoteViewsFactory onGetViewFactory(Intent i){final String list=i.getStringExtra("list");return new RemoteViewsFactory(){
 ArrayList<JSONObject> items=new ArrayList<>();
 public void onCreate(){} public void onDataSetChanged(){items=Lists.valid(Rows.this,list)?LoviData.items(Rows.this,list,false):new ArrayList<>();} public void onDestroy(){items.clear();}
 public int getCount(){return items.size();} public RemoteViews getViewAt(int p){if(p<0||p>=items.size())return null;JSONObject item=items.get(p);String s=item.optString("text");RemoteViews v=new RemoteViews(getPackageName(),R.layout.row);v.setTextViewText(R.id.item,Style.symbol(Rows.this,list)+"  "+(item.optBoolean("important")?"★ ":"")+s);v.setTextViewTextSize(R.id.item,android.util.TypedValue.COMPLEX_UNIT_SP,Style.font(Rows.this,list));v.setTextColor(R.id.item,Style.color(Rows.this,list,"text","#E0E0DC"));v.setOnClickFillInIntent(R.id.item,new Intent().putExtra("item",s).putExtra("itemId",item.optString("id")));return v;}
 public RemoteViews getLoadingView(){return null;}public int getViewTypeCount(){return 1;}public long getItemId(int p){return p>=0&&p<items.size()?items.get(p).optString("id").hashCode():p;}public boolean hasStableIds(){return true;}
 };}
}
