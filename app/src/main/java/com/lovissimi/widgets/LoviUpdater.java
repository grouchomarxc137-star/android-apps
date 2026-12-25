package com.lovissimi.widgets;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.Build;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Locale;

/** Shared GitHub-release updater. The host app supplies its own release channel. */
final class LoviUpdater {
    private static final long MAX_APK = 100L * 1024 * 1024;
    private static final long MAX_JSON = 8L * 1024 * 1024;

    static final class Release {
        final long code, size;
        final String name, url, sha256;
        Release(long code, long size, String name, String url, String sha256) {
            this.code=code; this.size=size; this.name=name; this.url=url; this.sha256=sha256;
        }
    }

    static Release find(String repo, String prefix, String assetName, long installed) throws Exception {
        Release best=null;
        // GitHub's repository-wide /latest may refer to a completely different app.
        for(int page=1; page<=10; page++) {
            String url="https://api.github.com/repos/"+repo+"/releases?per_page=100&page="+page;
            JSONArray releases=new JSONArray(new String(fetch(url,MAX_JSON),StandardCharsets.UTF_8));
            for(int i=0;i<releases.length();i++){
                JSONObject r=releases.getJSONObject(i);
                if(r.optBoolean("draft")||r.optBoolean("prerelease"))continue;
                String tag=r.optString("tag_name");
                if(!tag.startsWith(prefix))continue;
                String number=tag.substring(prefix.length());
                if(!number.matches("[0-9]{1,10}"))continue;
                long code=Long.parseLong(number);
                if(code<=installed||(best!=null&&code<=best.code))continue;
                JSONArray assets=r.optJSONArray("assets");
                if(assets==null)continue;
                for(int j=0;j<assets.length();j++){
                    JSONObject a=assets.getJSONObject(j);
                    if(!assetName.equals(a.optString("name")))continue;
                    String expected="https://github.com/"+repo+"/releases/download/"+tag+"/"+assetName;
                    String digest=a.optString("digest");
                    long size=a.optLong("size",-1);
                    if(!expected.equals(a.optString("browser_download_url"))||!digest.matches("sha256:[a-fA-F0-9]{64}")||size<=0||size>MAX_APK)continue;
                    best=new Release(code,size,r.optString("name",tag),expected,digest.substring(7).toLowerCase(Locale.ROOT));
                }
            }
            if(releases.length()<100)break;
            if(page==10)throw new IOException("Too many releases to check safely");
        }
        return best;
    }

    private static HttpURLConnection connect(String address) throws IOException {
        URL u=new URL(address);
        for(int i=0;i<6;i++){
            // Never fetch over plaintext or outside the GitHub release infrastructure.
            String h=u.getHost().toLowerCase(Locale.ROOT);
            if(!"https".equals(u.getProtocol())||u.getUserInfo()!=null||
                !(h.equals("github.com")||h.equals("api.github.com")||h.equals("release-assets.githubusercontent.com")||
                  h.equals("objects.githubusercontent.com")||h.equals("github-releases.githubusercontent.com")))
                throw new IOException("Untrusted update host");
            HttpURLConnection c=(HttpURLConnection)u.openConnection();
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(15000);c.setReadTimeout(30000);
            c.setRequestProperty("User-Agent","LoviUpdater/1");
            if(h.equals("api.github.com"))c.setRequestProperty("Accept","application/vnd.github+json");
            int s=c.getResponseCode();
            if(s==200)return c;
            String next=c.getHeaderField("Location");c.disconnect();
            if(s>=300&&s<400&&next!=null){u=new URL(u,next);continue;}
            throw new IOException("Update server status "+s);
        }
        throw new IOException("Unexpected redirect");
    }

    private static byte[] fetch(String address,long limit)throws IOException{
        HttpURLConnection c=connect(address);
        try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] b=new byte[8192];int n;long size=0;
            while((n=in.read(b))!=-1){size+=n;if(size>limit)throw new IOException("Response too large");out.write(b,0,n);}
            return out.toByteArray();
        }finally{c.disconnect();}
    }
    private static String hex(byte[] bytes){
        StringBuilder s=new StringBuilder();for(byte b:bytes)s.append(String.format(Locale.ROOT,"%02x",b&255));return s.toString();
    }

    static void install(Context context, Release release, Class<?> callbackActivity)throws Exception{
        File apk=File.createTempFile("update-", ".apk", context.getCacheDir());
        PackageInstaller pi=context.getPackageManager().getPackageInstaller();
        int sid=-1;
        try{
            MessageDigest digest=MessageDigest.getInstance("SHA-256");
            HttpURLConnection c=connect(release.url);
            long size=0;
            try(InputStream in=c.getInputStream();FileOutputStream out=new FileOutputStream(apk)){
                byte[] b=new byte[16384];int n;
                while((n=in.read(b))!=-1){
                    size+=n;if(size>release.size||size>MAX_APK)throw new IOException("APK too large");
                    digest.update(b,0,n);out.write(b,0,n);
                }
            }finally{c.disconnect();}
            if(size!=release.size||!release.sha256.equals(hex(digest.digest())))throw new SecurityException("APK digest mismatch");
            PackageManager pm=context.getPackageManager();
            int flags=Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES;
            PackageInfo current=pm.getPackageInfo(context.getPackageName(),flags);
            PackageInfo next=pm.getPackageArchiveInfo(apk.getAbsolutePath(),flags);
            if(next==null||!context.getPackageName().equals(next.packageName))throw new SecurityException("Wrong package");
            long oldCode=Build.VERSION.SDK_INT>=28?current.getLongVersionCode():current.versionCode;
            long nextCode=Build.VERSION.SDK_INT>=28?next.getLongVersionCode():next.versionCode;
            Signature[] oldSignatures=Build.VERSION.SDK_INT>=28?current.signingInfo.getApkContentsSigners():current.signatures;
            Signature[] nextSignatures=Build.VERSION.SDK_INT>=28?next.signingInfo.getApkContentsSigners():next.signatures;
            if(nextCode!=release.code||nextCode<=oldCode||oldSignatures==null||oldSignatures.length==0||
               !Arrays.equals(oldSignatures,nextSignatures))throw new SecurityException("Update signature or version mismatch");
            PackageInstaller.SessionParams params=new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
            params.setAppPackageName(context.getPackageName());
            params.setSize(size);
            if(Build.VERSION.SDK_INT>=31)params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED);
            sid=pi.createSession(params);
            try(PackageInstaller.Session session=pi.openSession(sid)){
                try(InputStream in=new FileInputStream(apk);OutputStream out=session.openWrite("base.apk",0,size)){
                    byte[] b=new byte[16384];int n;while((n=in.read(b))!=-1)out.write(b,0,n);
                    session.fsync(out);
                }
                Intent result=new Intent(context,callbackActivity).setAction("lovi.install."+sid);
                PendingIntent callback=PendingIntent.getActivity(context,sid,result,PendingIntent.FLAG_UPDATE_CURRENT|
                        (Build.VERSION.SDK_INT>=31?PendingIntent.FLAG_MUTABLE:0));
                session.commit(callback.getIntentSender());
            }
        }catch(Exception e){if(sid!=-1)try{pi.abandonSession(sid);}catch(Exception ignored){}throw e;}
        finally{apk.delete();}
    }
}
