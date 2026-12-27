package com.lovissimi.widgets;

import android.app.*;import android.content.*;import android.os.*;import android.text.InputType;import android.view.*;import android.widget.*;
/** Profile codes are never placed in the WebView, logs, or synced list data. */
public class AccessActivity extends Activity{
 TextView masked,action,copy;String visible="";boolean saving,authPending;Handler handler=new Handler(Looper.getMainLooper());Runnable conceal=()->hide();
 int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
 TextView label(String t,int size,int color){TextView v=new TextView(this);v.setText(t);v.setTextColor(color);v.setTextSize(size);return v;}
 void gap(LinearLayout l,int n){l.addView(new View(this),new LinearLayout.LayoutParams(1,dp(n)));}
 TextView button(LinearLayout l,String text,Runnable run){TextView b=label(text,16,LoviTheme.sage(this));b.setGravity(Gravity.CENTER);b.setPadding(dp(12),dp(13),dp(12),dp(13));b.setBackground(Style.shape(LoviTheme.actionBg(this),dp(15)));l.addView(b,new LinearLayout.LayoutParams(-1,-2));b.setOnClickListener(v->{v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);run.run();});return b;}
 @Override public void onCreate(Bundle b){
  super.onCreate(b);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);LoviTheme.bars(this,false);
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(LoviTheme.base(this));root.setPadding(dp(20),dp(16),dp(20),dp(20));
  root.setOnApplyWindowInsetsListener((v,i)->{if(Build.VERSION.SDK_INT>=30){android.graphics.Insets in=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(dp(20)+in.left,dp(16)+in.top,dp(20)+in.right,dp(20)+in.bottom);}return i;});
  TextView back=label("‹  Settings",16,LoviTheme.sage(this));back.setPadding(0,dp(10),0,dp(16));root.addView(back);back.setOnClickListener(v->finish());
  TextView title=label("Profile access",30,LoviTheme.ink(this));title.setTypeface(android.graphics.Typeface.create("sans-serif-medium",0));root.addView(title);gap(root,20);
  LinearLayout card=new LinearLayout(this);card.setOrientation(1);card.setPadding(dp(18),dp(18),dp(18),dp(18));card.setBackground(Style.shape(LoviTheme.surface(this),dp(22)));root.addView(card);
  String p=LoviData.account(this);card.addView(label(p.equals("principessa")?"Principessa":p.equals("principe")?"Príncipe":"Not connected",20,LoviTheme.ink(this)));gap(card,10);
  card.addView(label("Private access code",13,LoviTheme.muted(this)));gap(card,5);masked=label("••••••••••••",18,LoviTheme.ink(this));masked.setTextIsSelectable(false);card.addView(masked);gap(card,12);
  action=button(card,"Reveal code",()->{if(!visible.isEmpty()){hide();return;}if(LoviSync.hasAccessCode(this))authenticate();else remember();});gap(card,8);
  copy=button(card,"Copy code",()->{if(visible.isEmpty())return;ClipboardManager cm=getSystemService(ClipboardManager.class);ClipData clip=ClipData.newPlainText("Lovi profile code",visible);PersistableBundle meta=new PersistableBundle();meta.putBoolean("android.content.extra.IS_SENSITIVE",true);clip.getDescription().setExtras(meta);cm.setPrimaryClip(clip);Toast.makeText(this,"Private code copied",Toast.LENGTH_SHORT).show();hide();});copy.setVisibility(View.GONE);
  gap(card,10);card.addView(label("Saved encrypted on this phone. Use your code when signing in on another device.",13,LoviTheme.muted(this)));
  if(!LoviData.profile(p)){action.setEnabled(false);action.setText("Connect your profile first");}else if(!LoviSync.hasAccessCode(this)){masked.setText("Not saved on this device");action.setText("Save existing code");}
  setContentView(root);root.requestApplyInsets();
 }
 void authenticate(){
  KeyguardManager km=getSystemService(KeyguardManager.class);
  if(km!=null&&km.isDeviceSecure()){Intent i=km.createConfirmDeviceCredentialIntent("Show Lovi access code","Confirm your phone lock to reveal the private code");if(i!=null){authPending=true;startActivityForResult(i,312);return;}}
  reveal();
 }
 void reveal(){try{visible=LoviSync.readAccessCode(this);if(visible.isEmpty()){hide();remember();return;}masked.setText(visible);action.setText("Hide code");copy.setVisibility(View.VISIBLE);handler.removeCallbacks(conceal);handler.postDelayed(conceal,30000);}catch(Exception e){hide();Toast.makeText(this,"Could not unlock saved code. Save it again.",Toast.LENGTH_LONG).show();}}
 void hide(){visible="";handler.removeCallbacks(conceal);if(masked!=null){masked.setText(LoviSync.hasAccessCode(this)?"••••••••••••":"Not saved on this device");action.setText(LoviSync.hasAccessCode(this)?"Reveal code":"Save existing code");copy.setVisibility(View.GONE);}}
 void remember(){
  if(saving||!LoviData.profile(LoviData.account(this)))return;
  EditText input=new EditText(this);input.setSingleLine(true);input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);input.setHint("Existing profile code");input.setSaveEnabled(false);input.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
  LinearLayout wrapper=new LinearLayout(this);wrapper.setPadding(dp(20),dp(8),dp(20),0);wrapper.addView(input,new LinearLayout.LayoutParams(-1,-2));
  AlertDialog d=new AlertDialog.Builder(this).setTitle("Save your profile code").setMessage("Enter your existing code once. It is verified and encrypted locally. Your lists and connection stay unchanged.").setView(wrapper).setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();
  d.setOnShowListener(v->d.getButton(-1).setOnClickListener(w->{String code=input.getText().toString().trim();if(code.isEmpty()){input.setError("Enter your profile code");return;}
    input.setText("");saving=true;action.setText("Verifying…");action.setEnabled(false);d.dismiss();
    LoviSync.rememberAccessCode(this,code,error->runOnUiThread(()->{if(isDestroyed()||isFinishing())return;saving=false;action.setEnabled(true);hide();Toast.makeText(this,error==null?"Code saved securely":error,Toast.LENGTH_LONG).show();}));
  }));d.show();if(d.getWindow()!=null)d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
 }
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==312){authPending=false;if(result==RESULT_OK)reveal();}}
 @Override protected void onPause(){super.onPause();hide();}
 @Override protected void onDestroy(){handler.removeCallbacks(conceal);super.onDestroy();}
}
