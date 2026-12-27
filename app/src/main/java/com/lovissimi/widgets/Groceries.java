package com.lovissimi.widgets;
import android.app.*;import android.appwidget.*;import android.content.*;import android.net.Uri;import android.widget.*;import android.view.View;
public class Groceries extends AppWidgetProvider {
 static void refresh(Context c){AppWidgetManager m=AppWidgetManager.getInstance(c);for(Class<?> cls:new Class<?>[]{Groceries.class,Todo.class,CustomList.class}){int[] ids=m.getAppWidgetIds(new ComponentName(c,cls));for(int id:ids)safeRender(c,m,id,cls);try{m.notifyAppWidgetViewDataChanged(ids,R.id.list);}catch(RuntimeException e){android.util.Log.w("LoviStartup","widget data refresh deferred");}}}
 static void safeRender(Context c,AppWidgetManager m,int id,Class<?> cls){try{render(c,m,id,cls);}catch(RuntimeException e){android.util.Log.w("LoviStartup","widget render deferred: "+e.getClass().getSimpleName());}}
 static void render(Context c,AppWidgetManager m,int id,Class<?> cls){
  String list=Lists.forProvider(c,id,cls);if(!Lists.valid(c,list)){renderDeleted(c,m,id,cls);return;}
  boolean lovi=Style.loviLayout(c,list);org.json.JSONObject record=LoviData.list(c,list);
  RemoteViews v=WidgetLayout.build(m,id,lovi,Style.flag(c,list,"accent"),R.id.panel,R.id.accent,
    (g,limit)->views(c,id,cls,list,g,limit,record));
  m.updateAppWidget(id,v);
 }
 static RemoteViews views(Context c,int id,Class<?> cls,String list,WidgetGeometry g,int limit){return views(c,id,cls,list,g,limit,LoviData.list(c,list));}
 static RemoteViews views(Context c,int id,Class<?> cls,String list,WidgetGeometry g,int limit,org.json.JSONObject record){
  RemoteViews v=new RemoteViews(c.getPackageName(),g.lovi?R.layout.widget:R.layout.widget_standard);
  boolean todo=list.equals("todo");int fg=Style.color(c,list,"foreground",todo?"#C0D8C5":"#DFCDC0");
  float density=c.getResources().getDisplayMetrics().density;
  int px=Math.min(limit,Math.max(1,Math.round(g.panelWidth*density)));
  int py=Math.min(limit,Math.max(1,Math.round(g.panelHeight*density)));
  android.graphics.Bitmap bitmap=android.graphics.Bitmap.createBitmap(px,py,android.graphics.Bitmap.Config.ARGB_8888);
  android.graphics.Canvas canvas=new android.graphics.Canvas(bitmap);android.graphics.Paint paint=new android.graphics.Paint(3);
  float rad=Math.min(Math.min(px,py)/2f,Style.radius(c,list)*px/g.panelWidth);
  android.graphics.Path outline=new android.graphics.Path();
  outline.addRoundRect(new android.graphics.RectF(0,0,px,py),rad,rad,android.graphics.Path.Direction.CW);
  canvas.clipPath(outline);paint.setColor(Style.color(c,list,"background","#1C1C1E"));
  canvas.drawRect(0,0,px,py,paint);paint.setColor(Style.color(c,list,"header",Style.header(list)));
  canvas.drawRect(0,0,px,36f*py/g.panelHeight,paint);v.setImageViewBitmap(R.id.surface,bitmap);
  v.setViewVisibility(R.id.shared_icon,record!=null&&record.optBoolean("shared")?View.VISIBLE:View.GONE);if(record!=null&&record.optBoolean("shared"))v.setImageViewBitmap(R.id.shared_icon,WidgetIcons.tint(c,R.drawable.widget_shared,Style.countColor(fg),15));v.setTextColor(R.id.title,fg);v.setTextColor(R.id.add,fg);String titleText=Style.prefs(c,list).getString("widget_title","").trim();if(titleText.isEmpty())titleText=record==null?Style.name(c,list):record.optString("name","My list");v.setTextViewText(R.id.title,titleText);v.setTextViewTextSize(R.id.title,android.util.TypedValue.COMPLEX_UNIT_SP,Style.titleFont(c,list));int remaining=0;if(record!=null)for(org.json.JSONObject item:LoviData.objects(LoviData.array(record,"items")))if(item.optLong("completedAt")==0)remaining++;v.setTextViewText(R.id.count,Integer.toString(remaining));v.setTextViewTextSize(R.id.count,android.util.TypedValue.COMPLEX_UNIT_SP,Style.countFont(c,list));v.setTextColor(R.id.count,Style.countColor(fg));v.setViewVisibility(R.id.count,Style.flag(c,list,"count")?View.VISIBLE:View.GONE);v.setTextViewText(R.id.add,"+");v.setViewVisibility(R.id.list,View.VISIBLE);v.setTextViewText(R.id.empty,"Tap + to add");v.setOnClickPendingIntent(R.id.empty,null);Intent service=new Intent(c,Rows.class).putExtra("list",list);service.setData(Uri.parse("lovissimi://widget/"+id+"/"+list));v.setRemoteAdapter(R.id.list,service);v.setEmptyView(R.id.list,R.id.empty);v.setOnClickPendingIntent(R.id.add,PendingIntent.getActivity(c,id,new Intent(c,QuickWidgetActivity.class).setAction("com.lovissimi.ADD").setData(Uri.parse("lovissimi://add/"+id)).putExtra("widgetId",id).putExtra("list",list).putExtra("rowAction","add"),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));Intent row=new Intent(c,QuickWidgetActivity.class).setAction("com.lovissimi.ROW").putExtra("widgetId",id).putExtra("list",list).setData(Uri.parse("lovissimi://row/"+id));v.setPendingIntentTemplate(R.id.list,PendingIntent.getActivity(c,id+200000,row,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_MUTABLE));Intent reorder=new Intent(c,QuickWidgetActivity.class).setAction("com.lovissimi.TITLE").putExtra("widgetId",id).putExtra("list",list).putExtra("rowAction","reorder").setData(Uri.parse("lovissimi://title/"+id));PendingIntent title=PendingIntent.getActivity(c,id+300000,reorder,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);v.setOnClickPendingIntent(R.id.title,title);v.setOnClickPendingIntent(R.id.shared_icon,title);v.setOnClickPendingIntent(R.id.count,title);v.setOnClickPendingIntent(R.id.header,title);return v;
 }
 static void renderDeleted(Context c,AppWidgetManager m,int id,Class<?> cls){
  RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget);
  v.setImageViewResource(R.id.surface,R.drawable.bg);
  v.setTextViewText(R.id.title,"List deleted");v.setTextViewTextSize(R.id.title,android.util.TypedValue.COMPLEX_UNIT_SP,Style.TITLE_FONT_DEFAULT);v.setViewVisibility(R.id.count,View.GONE);v.setTextViewText(R.id.add,"›");
  v.setTextViewText(R.id.empty,Lists.all(c).isEmpty()?"Tap › to create a list":"Tap › to choose another list");
  v.setViewVisibility(R.id.list,View.GONE);v.setViewVisibility(R.id.empty,View.VISIBLE);v.setViewVisibility(R.id.accent,View.GONE);
  Intent target=!Lists.all(c).isEmpty()?new Intent(c,ListConfig.class).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id):new Intent(c,WorkspaceActivity.class);
  target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
  PendingIntent open=PendingIntent.getActivity(c,id+100000,target,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  v.setOnClickPendingIntent(R.id.add,open);v.setOnClickPendingIntent(R.id.empty,open);m.updateAppWidget(id,v);
 }
 @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,android.os.Bundle options){safeRender(c,m,id,getClass());}
 @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){for(int id:ids)safeRender(c,m,id,getClass());}
 @Override public void onDeleted(Context c,int[] ids){for(int id:ids)Lists.unbind(c,id);super.onDeleted(c,ids);}
 @Override public void onReceive(Context c,Intent i){super.onReceive(c,i);if(Intent.ACTION_MY_PACKAGE_REPLACED.equals(i.getAction())){try{LoviSync.changed(c);}catch(RuntimeException e){android.util.Log.w("LoviStartup","post-update widget refresh deferred");}return;}if("com.lovissimi.REMOVE".equals(i.getAction())){String s=i.getStringExtra("item");if(s!=null){String list=Lists.forProvider(c,i.getIntExtra("widgetId",-1),getClass());if(Lists.valid(c,list)&&list.equals(i.getStringExtra("list"))){Store.removeId(c,list,i.getStringExtra("itemId"),s);refresh(c);}}}}
}