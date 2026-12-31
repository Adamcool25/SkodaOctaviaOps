package sk.cockpit;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.LruCache;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.*;
import java.util.concurrent.*;

/**
 * OpenStreetMap's standard tiles, under https://operations.osmfoundation.org/policies/tiles/:
 * an own User-Agent, only the tiles being looked at, and each kept on the phone for 7 days.
 */
final class OnoTiles implements OnoMapRenderer.Tiles {
    static final String URL_PATTERN="https://tile.openstreetmap.org/%d/%d/%d.png";
    static final long KEEP=TimeUnit.DAYS.toMillis(7);
    private static final long RETRY=TimeUnit.SECONDS.toMillis(30);

    private final File folder;
    private final String agent;
    private final Runnable loaded;
    private final LruCache<String,Bitmap> memory=new LruCache<>(96);
    private final Set<String> pending=ConcurrentHashMap.newKeySet();
    private final Map<String,Long> failed=new ConcurrentHashMap<>();
    private final ExecutorService io=Executors.newFixedThreadPool(2);

    OnoTiles(File cache,String version,Runnable loaded){
        folder=new File(cache,"osm-tiles");
        agent="CockpitONO/"+version+" (sk.cockpit.pumpy; Android Auto)";
        this.loaded=loaded;
    }

    @Override public Bitmap tile(int zoom,int x,int y){
        String key=zoom+"/"+x+"/"+y;
        Bitmap ready=memory.get(key);
        if(ready!=null)return ready;
        Long last=failed.get(key);
        if(last!=null && System.currentTimeMillis()-last<RETRY)return null;
        if(!io.isShutdown() && pending.add(key))io.execute(()->{
            Bitmap tile=load(zoom,x,y);
            if(tile!=null){
                memory.put(key,tile);
                failed.remove(key);
                loaded.run();
            }else failed.put(key,System.currentTimeMillis());
            pending.remove(key);
        });
        return null;
    }

    /** The stored tile while it is fresh, else the server's; offline the old one still serves. */
    Bitmap load(int zoom,int x,int y){
        File file=new File(folder,zoom+"-"+x+"-"+y+".png");
        boolean stored=file.isFile();
        if(stored && System.currentTimeMillis()-file.lastModified()<KEEP)return BitmapFactory.decodeFile(file.getPath());
        HttpURLConnection connection=null;
        try{
            connection=(HttpURLConnection)new URL(String.format(Locale.ROOT,URL_PATTERN,zoom,x,y)).openConnection();
            connection.setRequestProperty("User-Agent",agent);
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(8000);
            if(stored)connection.setIfModifiedSince(file.lastModified());
            int code=connection.getResponseCode();
            if(code==HttpURLConnection.HTTP_NOT_MODIFIED){
                file.setLastModified(System.currentTimeMillis());
                return BitmapFactory.decodeFile(file.getPath());
            }
            if(code!=HttpURLConnection.HTTP_OK)return stored?BitmapFactory.decodeFile(file.getPath()):null;
            ByteArrayOutputStream bytes=new ByteArrayOutputStream();
            try(InputStream in=connection.getInputStream()){
                byte[] buffer=new byte[8192];
                for(int n;(n=in.read(buffer))>0;){
                    bytes.write(buffer,0,n);
                    if(bytes.size()>1_000_000)throw new IOException("Oversized tile");
                }
            }
            byte[] data=bytes.toByteArray();
            Bitmap tile=BitmapFactory.decodeByteArray(data,0,data.length);
            if(tile!=null && (folder.isDirectory() || folder.mkdirs()))
                try(OutputStream out=new FileOutputStream(file)){out.write(data);}
            return tile;
        }catch(IOException offline){
            return stored?BitmapFactory.decodeFile(file.getPath()):null;
        }finally{
            if(connection!=null)connection.disconnect();
        }
    }

    void close(){io.shutdownNow();}
}
