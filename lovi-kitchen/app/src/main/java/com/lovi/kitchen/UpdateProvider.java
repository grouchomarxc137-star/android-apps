package com.lovi.kitchen;
import android.content.*;import android.database.*;import android.net.Uri;import android.os.*;import android.provider.OpenableColumns;import java.io.*;
public class UpdateProvider extends ContentProvider{
 public boolean onCreate(){return true;}
 public String getType(Uri u){return "/scan.jpg".equals(u.getPath())?"image/jpeg":"application/vnd.android.package-archive";}
 public Cursor query(Uri u,String[] p,String s,String[] a,String sort){MatrixCursor m=new MatrixCursor(new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE});boolean photo="/scan.jpg".equals(u.getPath());File f=new File(getContext().getCacheDir(),photo?"scan.jpg":"update.apk");m.addRow(new Object[]{photo?"scan.jpg":"Lovi-Kitchen-update.apk",f.length()});return m;}
 public ParcelFileDescriptor openFile(Uri u,String mode)throws FileNotFoundException{if("/scan.jpg".equals(u.getPath()))return ParcelFileDescriptor.open(new File(getContext().getCacheDir(),"scan.jpg"),ParcelFileDescriptor.parseMode(mode));if(!"r".equals(mode)||!"/update.apk".equals(u.getPath()))throw new FileNotFoundException();return ParcelFileDescriptor.open(new File(getContext().getCacheDir(),"update.apk"),ParcelFileDescriptor.MODE_READ_ONLY);}
 public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
}
