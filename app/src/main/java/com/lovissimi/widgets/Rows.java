package com.lovissimi.widgets;
import android.content.*;import android.widget.*;import android.view.View;import android.util.TypedValue;import java.util.*;import java.text.SimpleDateFormat;import org.json.JSONObject;
public class Rows extends RemoteViewsService {
 public RemoteViewsFactory onGetViewFactory(Intent i){final String list=i.getStringExtra("list");return new RemoteViewsFactory(){
 ArrayList<JSONObject> items=new ArrayList<>();
 public void onCreate(){} public void onDataSetChanged(){items=Lists.valid(Rows.this,list)?LoviData.items(Rows.this,list,false):new ArrayList<>();} public void onDestroy(){items.clear();}
 public int getCount(){return items.size();}
 public RemoteViews getViewAt(int p){
  if(p<0||p>=items.size())return null;JSONObject item=items.get(p);String s=item.optString("text");String id=item.optString("id");RemoteViews v=new RemoteViews(getPackageName(),R.layout.row);
  int font=Style.font(Rows.this,list),color=Style.color(Rows.this,list,"text","#E0E0DC");
  v.setTextViewText(R.id.item,s);v.setTextViewText(R.id.item_check,Style.symbol(Rows.this,list));v.setTextColor(R.id.item,color);v.setTextColor(R.id.item_check,color);
  v.setTextViewTextSize(R.id.item,TypedValue.COMPLEX_UNIT_SP,font);v.setTextViewTextSize(R.id.item_check,TypedValue.COMPLEX_UNIT_SP,Math.max(14,font+3));
  v.setViewVisibility(R.id.item_star,item.optBoolean("important")?View.VISIBLE:View.GONE);
  long due=item.optLong("dueAt",0);v.setViewVisibility(R.id.item_due,due>0?View.VISIBLE:View.GONE);
  if(due>0){v.setTextViewText(R.id.item_due,new SimpleDateFormat("d MMM · HH:mm",Locale.getDefault()).format(new Date(due)));v.setTextColor(R.id.item_due,(color&0xffffff)|0x99000000);v.setTextViewTextSize(R.id.item_due,TypedValue.COMPLEX_UNIT_SP,Math.max(9,font-3));}
  Intent edit=new Intent().putExtra("itemId",id).putExtra("rowAction","edit");
  v.setOnClickFillInIntent(R.id.item_row,edit);v.setOnClickFillInIntent(R.id.item_body,edit);v.setOnClickFillInIntent(R.id.item,edit);v.setOnClickFillInIntent(R.id.item_due,edit);v.setOnClickFillInIntent(R.id.item_star,edit);
  v.setOnClickFillInIntent(R.id.item_check,new Intent().putExtra("itemId",id).putExtra("rowAction","complete"));return v;
 }
 public RemoteViews getLoadingView(){return null;}public int getViewTypeCount(){return 1;}public long getItemId(int p){return p>=0&&p<items.size()?items.get(p).optString("id").hashCode():p;}public boolean hasStableIds(){return true;}
 };}
}
