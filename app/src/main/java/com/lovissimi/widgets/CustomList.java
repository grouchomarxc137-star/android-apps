package com.lovissimi.widgets;
import android.content.*;public class CustomList extends Groceries{
 @Override public void onDeleted(Context c,int[] ids){for(int id:ids)Lists.unbind(c,id);super.onDeleted(c,ids);}
}