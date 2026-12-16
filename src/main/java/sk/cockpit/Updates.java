package sk.cockpit;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.security.*;
import java.util.*;

final class Updates {
    private static final String ROOT="https://raw.githubusercontent.com/Adamcool25/SkodaOctaviaOps/builds/";
    private static final int LIMIT=64*1024*1024;
    final int code;
    final String version,hash,notes;

    Updates(String json,boolean cs) throws Exception {
        JSONObject data=new JSONObject(json);
        code=data.getInt("code");
        version=data.getString("version");
        hash=data.getString("sha256");
        notes=data.getString(cs?"cs":"sk");
        if(code<1 || !version.matches("[0-9]{1,5}([.][0-9]{1,5}){2}") ||
            !hash.matches("[a-f0-9]{64}") || notes.trim().isEmpty() || notes.length()>1500)
            throw new IOException("Invalid release");
    }
    boolean newer(){return code>BuildConfig.VERSION_CODE;}

    static Updates latest(boolean cs) throws Exception {
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        fetch("latest.json",out,16384);
        return new Updates(out.toString("UTF-8"),cs);
    }
    private static void fetch(String name,OutputStream out,int max) throws IOException {
        HttpURLConnection conn=(HttpURLConnection)new URL(ROOT+name).openConnection();
        conn.setInstanceFollowRedirects(false);
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(20000);
        conn.setUseCaches(false);
        try {
            if(conn.getResponseCode()!=200 || conn.getContentLengthLong()>max)throw new IOException();
            try(InputStream in=conn.getInputStream()){
                byte[] b=new byte[32768];
                for(int n;(n=in.read(b))!=-1;){
                    if(Thread.currentThread().isInterrupted() || (max-=n)<0)throw new IOException();
                    out.write(b,0,n);
                }
            }
        } finally {conn.disconnect();}
    }
    static String digest(File file) throws Exception {
        MessageDigest sha=MessageDigest.getInstance("SHA-256");
        try(InputStream in=new FileInputStream(file)){
            byte[] b=new byte[32768];
            for(int n;(n=in.read(b))!=-1;)sha.update(b,0,n);
        }
        StringBuilder text=new StringBuilder();
        for(byte b:sha.digest())text.append(String.format(Locale.ROOT,"%02x",b));
        return text.toString();
    }
    @SuppressWarnings("deprecation")
    boolean matches(PackageInfo current,PackageInfo apk){
        if(!newer() || apk==null || !current.packageName.equals(apk.packageName) ||
           !version.equals(apk.versionName) || code!=(Build.VERSION.SDK_INT>=28?apk.getLongVersionCode():apk.versionCode))return false;
        if(Build.VERSION.SDK_INT>=28){
            return current.signingInfo!=null && apk.signingInfo!=null &&
                current.signingInfo.getApkContentsSigners()!=null && current.signingInfo.getApkContentsSigners().length>0 &&
                Arrays.equals(current.signingInfo.getApkContentsSigners(),apk.signingInfo.getApkContentsSigners());
        }
        return current.signatures!=null && current.signatures.length>0 && Arrays.equals(current.signatures,apk.signatures);
    }
    @SuppressWarnings("deprecation")
    synchronized static File download(Context context,Updates release) throws Exception {
        if(!release.newer())throw new SecurityException();
        File dir=new File(context.getCacheDir(),"updates");
        if(!dir.isDirectory() && !dir.mkdirs())throw new IOException();
        File apk=new File(dir,release.hash+".apk");
        if(!apk.exists()){
            File part=File.createTempFile("update",".part",dir);
            try {
                try(OutputStream out=new FileOutputStream(part)){
                    fetch("Cockpit-"+release.version+".apk",out,LIMIT);
                }
                if(!release.hash.equals(digest(part)))throw new SecurityException();
                if(!part.renameTo(apk))throw new IOException();
            } finally {part.delete();}
        }
        PackageManager pm=context.getPackageManager();
        int flags=Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES;
        if(!release.hash.equals(digest(apk)) || !release.matches(pm.getPackageInfo(context.getPackageName(),flags),
                pm.getPackageArchiveInfo(apk.getPath(),flags))){
            apk.delete();
            throw new SecurityException();
        }
        return apk;
    }
}
