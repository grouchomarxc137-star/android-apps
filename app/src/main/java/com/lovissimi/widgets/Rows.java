package com.lovissimi.widgets;
import android.content.*;import android.widget.*;import android.view.View;import android.util.TypedValue;import java.util.*;import java.text.SimpleDateFormat;import org.json.JSONObject;
public class Rows extends RemoteViewsService {
 public RemoteViewsFactory onGetViewFactory(Intent i){final String list=i.getStringExtra("list");return new RemoteViewsFactory(){
 ArrayList<JSONObject> items=new ArrayList<>();
 public void onCreate(){} public void onDataSetChanged(){items=Lists.valid(Rows.this,list)?LoviData.items(Rows.this,list,false):new ArrayList<>();WidgetPending.recover(Rows.this);} public void onDestroy(){items.clear();}
 public int getCount(){return items.size();}
 public RemoteViews getViewAt(int p){
  if(p<0||p>=items.size())return null;JSONObject item=items.get(p);String s=item.optString("text");String id=item.optString("id");RemoteViews v=new RemoteViews(getPackageName(),R.layout.row);
  int font=Style.font(Rows.this,list),color=Style.color(Rows.this,list,"text","#E0E0DC");
  boolean checked=WidgetPending.pending(Rows.this,list,id);int muted=(color&0xffffff)|0x99000000;
  if(checked){android.text.SpannableString strike=new android.text.SpannableString(s);if(!s.isEmpty())strike.setSpan(new android.text.style.StrikethroughSpan(),0,s.length(),0);v.setTextViewText(R.id.item,strike);}else v.setTextViewText(R.id.item,s);
  v.setTextViewText(R.id.item_check,checked?"✓":Style.symbol(Rows.this,list));v.setTextColor(R.id.item,checked?muted:color);v.setTextColor(R.id.item_check,checked?0xff9bb69b:color);
  v.setTextViewTextSize(R.id.item,TypedValue.COMPLEX_UNIT_SP,font);v.setTextViewTextSize(R.id.item_check,TypedValue.COMPLEX_UNIT_SP,Math.max(14,font+3));
  v.setViewVisibility(R.id.item_star,item.optBoolean("important")?View.VISIBLE:View.GONE);
  long due=item.optLong("dueAt",0);String repeat=item.optString("repeat","none");boolean recurring="daily".equals(repeat)||"weekly".equals(repeat);v.setViewVisibility(R.id.item_due,due>0||recurring?View.VISIBLE:View.GONE);
  if(due>0||recurring){String meta=recurring?"↻ "+("daily".equals(repeat)?"Daily":"Weekly"):"";if(due>0)meta+=(meta.isEmpty()?"":" · ")+new SimpleDateFormat("d MMM · HH:mm",Locale.getDefault()).format(new Date(due));v.setTextViewText(R.id.item_due,meta);v.setTextColor(R.id.item_due,(color&0xffffff)|0x99000000);v.setTextViewTextSize(R.id.item_due,TypedValue.COMPLEX_UNIT_SP,Math.max(9,font-3));}
  Intent edit=new Intent().putExtra("itemId",id).putExtra("rowAction","edit");
  v.setOnClickFillInIntent(R.id.item_row,edit);v.setOnClickFillInIntent(R.id.item_body,edit);v.setOnClickFillInIntent(R.id.item,edit);v.setOnClickFillInIntent(R.id.item_due,edit);v.setOnClickFillInIntent(R.id.item_star,edit);
  v.setOnClickFillInIntent(R.id.item_check,new Intent().putExtra("itemId",id).putExtra("rowAction",checked?"undo":"complete"));return v;
 }
 public RemoteViews getLoadingView(){return null;}public int getViewTypeCount(){return 1;}public long getItemId(int p){return p>=0&&p<items.size()?items.get(p).optString("id").hashCode():p;}public boolean hasStableIds(){return true;}
 };}
}
