package com.lovissimi.widgets;
import android.app.*;import android.appwidget.*;import android.app.job.*;import android.content.*;import android.graphics.*;import android.os.*;import android.widget.*;
public class InvestWidget extends AppWidgetProvider{
 static final int PERIODIC=21201,NOW=21202;static final String REFRESH="com.lovissimi.widgets.REFRESH_INVEST", TAP="com.lovissimi.widgets.TAP_INVEST";
 static void schedule(Context c){JobScheduler j=c.getSystemService(JobScheduler.class);int[] ids=AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c,InvestWidget.class));if(ids.length==0||!InvestData.connected(c)){j.cancel(PERIODIC);j.cancel(NOW);return;}if(j.getPendingJob(PERIODIC)==null)j.schedule(new JobInfo.Builder(PERIODIC,new ComponentName(c,InvestJob.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(15*60*1000L).build());}
 static void request(Context c){if(!InvestData.connected(c))return;JobScheduler j=c.getSystemService(JobScheduler.class);if(j.getPendingJob(NOW)!=null)return;JobInfo.Builder b=new JobInfo.Builder(NOW,new ComponentName(c,InvestJob.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY);if(Build.VERSION.SDK_INT>=31){try{if(j.schedule(b.setExpedited(true).build())==JobScheduler.RESULT_SUCCESS)return;}catch(Exception ignored){}}j.schedule(new JobInfo.Builder(NOW,new ComponentName(c,InvestJob.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).build());}
 static void refresh(Context c){AppWidgetManager m=AppWidgetManager.getInstance(c);for(int id:m.getAppWidgetIds(new ComponentName(c,InvestWidget.class)))render(c,m,id);}
 static void render(Context c,AppWidgetManager m,int id){Bitmap bitmap=draw(InvestData.read(c),InvestData.connected(c),!InvestData.p(c).getString("error","").isEmpty(),InvestData.p(c).getBoolean("hidden",false),InvestData.p(c).getBoolean("daily",false));RemoteViews v=views(c,id,bitmap);if(Build.VERSION.SDK_INT>=31){java.util.ArrayList<android.util.SizeF> sizes=m.getAppWidgetOptions(id).getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES);if(sizes!=null&&!sizes.isEmpty()&&sizes.size()<=16){java.util.Map<android.util.SizeF,RemoteViews> variants=new java.util.HashMap<>();for(android.util.SizeF size:sizes){RemoteViews rv=views(c,id,bitmap);float side=Math.min(size.getWidth(),size.getHeight());if(side>0){rv.setViewLayoutWidth(R.id.invest_panel,side,android.util.TypedValue.COMPLEX_UNIT_DIP);rv.setViewLayoutHeight(R.id.invest_panel,side,android.util.TypedValue.COMPLEX_UNIT_DIP);}variants.put(size,rv);}v=new RemoteViews(variants);}}m.updateAppWidget(id,v);}
 static RemoteViews views(Context c,int id,Bitmap bitmap){RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.invest_widget);v.setImageViewBitmap(R.id.invest_image,bitmap);v.setOnClickPendingIntent(R.id.invest_image,InvestLaunch.pendingIntent(c,id));v.setOnClickPendingIntent(R.id.invest_refresh,PendingIntent.getBroadcast(c,id,new Intent(c,InvestWidget.class).setAction(REFRESH).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));return v;}
 static void text(Canvas c,Paint p,String s,float x,float y,float size,int color,boolean bold,float max){p.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));p.setTextSize(size);p.setColor(color);float w=p.measureText(s);if(w>max)p.setTextSize(size*max/w);c.drawText(s,x,y,p);}
 static Bitmap draw(InvestData.Snapshot s,boolean connected,boolean error,boolean hidden,boolean daily){Bitmap b=Bitmap.createBitmap(480,480,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);Paint p=new Paint(3);p.setShader(new LinearGradient(0,0,350,480,0xff292a30,0xff18191b,Shader.TileMode.CLAMP));c.drawRoundRect(0,0,480,480,66,66,p);p.setShader(null);int white=0xfff1f1f6,muted=0xffbfc2ce; text(c,p,s!=null&&s.demo?"Invest · Demo":"Invest",48,91,40,white,true,300);
 p.setColor(0xff32c5f4);Path logo=new Path();logo.moveTo(398,54);logo.lineTo(415,54);logo.quadTo(418,54,420,59);logo.lineTo(438,91);logo.quadTo(441,99,433,99);logo.lineTo(424,99);logo.quadTo(420,99,418,94);logo.lineTo(407,74);logo.lineTo(396,94);logo.quadTo(394,99,390,99);logo.lineTo(381,99);logo.quadTo(374,99,378,91);logo.lineTo(394,59);logo.quadTo(396,54,398,54);logo.close();c.drawPath(logo,p);
 if(s==null||hidden){text(c,p,hidden?"••••••":connected?"—":"Not connected",48,177,57,white,true,384);text(c,p,"RESULT",48,322,35,muted,true,384);text(c,p,hidden?"Hidden":connected?"Awaiting update":"Set up in Lovi Studio",48,380,30,muted,false,384);return b;}
 String balance=InvestData.money(s.value,s.currency);int dot=balance.lastIndexOf('.');if(dot>0){String a=balance.substring(0,dot),d=balance.substring(dot);p.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));p.setTextSize(69);float aw=p.measureText(a);p.setTextSize(48);float dw=p.measureText(d);float scale=Math.min(1,384/(aw+dw));text(c,p,a,48,175,69*scale,white,true,384);text(c,p,d,48+aw*scale,175,48*scale,white,true,384-aw*scale);}else text(c,p,balance,48,175,69,white,true,384);
 text(c,p,"RESULT",48,326,35,muted,true,384);double profit=daily?s.dailyProfit:s.profit,percent=daily?s.dailyPercent:s.percent();int color=profit>0?0xff55e88a:profit<0?0xffff696e:muted;if(Double.isFinite(profit))for(int y:new int[]{354,405}){Path tri=new Path();if(profit>=0){tri.moveTo(61,y);tri.lineTo(76,y+27);tri.lineTo(46,y+27);}else{tri.moveTo(46,y);tri.lineTo(76,y);tri.lineTo(61,y+27);}tri.close();p.setColor(color);c.drawPath(tri,p);}text(c,p,Double.isFinite(profit)?InvestData.money(profit,s.currency):"—",88,382,40,white,true,345);text(c,p,Double.isFinite(percent)?String.format(java.util.Locale.US,"%.2f%%",percent):"—",88,432,38,white,true,165);String age=InvestData.age(s.time);p.setTypeface(Typeface.create("sans-serif",0));p.setTextSize(27);text(c,p,age,391-Math.min(132,p.measureText(age)),432,27,muted,false,132);if(daily&&s.dailyStale)text(c,p,"24h cached · "+InvestData.age(s.dailyTime),48,270,24,0xffe6b987,false,384);else if(error)text(c,p,"Refresh failed",48,270,24,0xffe6b987,false,384);else if(daily&&!Double.isFinite(percent))text(c,p,Double.isFinite(profit)?"24h percentage unavailable":"Awaiting 24h data",48,270,24,muted,false,384);return b;}
 @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){for(int id:ids)render(c,m,id);schedule(c);request(c);}
 @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle o){render(c,m,id);}
 @Override public void onDisabled(Context c){schedule(c);}
 @Override public void onReceive(Context c,Intent i){
  super.onReceive(c,i);
  int id=i.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,AppWidgetManager.INVALID_APPWIDGET_ID);
  if(TAP.equals(i.getAction())){
   // Compatibility for already-rendered v1.6.2 widgets, and the fallback
   // when Trading 212 was unavailable when the widget was rendered.
   if(id!=AppWidgetManager.INVALID_APPWIDGET_ID){
    android.appwidget.AppWidgetProviderInfo info=AppWidgetManager.getInstance(c).getAppWidgetInfo(id);
    if(info!=null&&new ComponentName(c,InvestWidget.class).equals(info.provider)){
     InvestLaunch.open(c);
     refresh(c);
    }
   }
  }else if(REFRESH.equals(i.getAction())){
   // Rebind existing widgets after an app update, even if not yet connected.
   refresh(c);
   if(!InvestData.connected(c)){Toast.makeText(c,"Connect Trading 212 first",Toast.LENGTH_SHORT).show();return;}
   Toast.makeText(c,"Refreshing investments…",Toast.LENGTH_SHORT).show();request(c);
  }else if(Intent.ACTION_MY_PACKAGE_REPLACED.equals(i.getAction())){
   refresh(c);schedule(c);
  }
 }
}