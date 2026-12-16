package sk.cockpit;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import androidx.media3.common.MediaItem;
import org.json.JSONArray;
import org.json.JSONException;
import java.io.*;
import java.util.*;

final class PlaylistStore {
    private static final String MAGIC="Cockpit playlists 1";
    private static final int MAX_BYTES=8*1024*1024;

    // Legacy sets have no order. Keep library order and retain disconnected USB entries.
    static List<String> ids(Context c,String key,List<MediaItem> library){
        SharedPreferences p=Library.prefs(c);
        Set<String> remaining=new TreeSet<>(p.getStringSet(key,Collections.emptySet()));
        List<String> result=new ArrayList<>();
        try {
            JSONArray order=new JSONArray(p.getString("order:"+key,"[]"));
            for(int i=0;i<order.length();i++){
                String id=order.getString(i);
                if(remaining.remove(id)) result.add(id);
            }
        } catch(JSONException ignored){ /* Recover remaining entries from membership. */ }
        for(MediaItem t:library) if(remaining.remove(t.mediaId)) result.add(t.mediaId);
        result.addAll(remaining);
        return result;
    }

    static List<MediaItem> tracks(Context c,String key,List<MediaItem> library){
        Map<String,MediaItem> index=new HashMap<>();
        for(MediaItem item:library) index.put(item.mediaId,item);
        List<MediaItem> result=new ArrayList<>();
        for(String id:ids(c,key,library)){
            MediaItem item=index.get(id);
            if(item!=null) result.add(item);
        }
        return result;
    }

    private static void stage(SharedPreferences.Editor editor,String key,List<String> items){
        editor.putStringSet(key,new HashSet<>(items)).putString("order:"+key,new JSONArray(items).toString());
    }

    static void saveQueue(Context c,List<String> items){
        SharedPreferences.Editor editor=Library.prefs(c).edit().putString("queue","manualQueue");
        stage(editor,"manualQueue",items);
        editor.apply();
    }

    static void save(Context c,String key,List<String> items){
        if(!Playlists.names(c).containsKey(key)) throw new IllegalArgumentException();
        SharedPreferences.Editor editor=Library.prefs(c).edit();
        stage(editor,key,items);
        editor.apply();
    }

    static byte[] backup(Context c,List<MediaItem> library) throws IOException {
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        DataOutputStream out=new DataOutputStream(bytes);
        out.writeUTF(MAGIC);
        Set<String> keys=Playlists.names(c).keySet();
        out.writeInt(keys.size());
        for(String key:keys){
            out.writeUTF(key);
            List<String> items=ids(c,key,library);
            out.writeInt(items.size());
            for(String id:items){
                out.writeUTF(id);
                if(bytes.size()>MAX_BYTES) throw new IOException();
            }
        }
        byte[] data=bytes.toByteArray();
        decode(new ByteArrayInputStream(data));
        return data;
    }

    static Map<String,List<String>> decode(InputStream source) throws IOException {
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        byte[] buffer=new byte[8192];
        for(int n;(n=source.read(buffer))!=-1;){
            if(bytes.size()+n>MAX_BYTES) throw new IOException();
            bytes.write(buffer,0,n);
        }
        DataInputStream in=new DataInputStream(new ByteArrayInputStream(bytes.toByteArray()));
        if(!MAGIC.equals(in.readUTF())) throw new IOException();
        int count=in.readInt();
        if(count<2 || count>1000) throw new IOException();
        Map<String,List<String>> lists=new LinkedHashMap<>();
        int total=0;
        for(int i=0;i<count;i++){
            String key=in.readUTF();
            if(!key.equals("star") && !key.equals("mix") &&
                !(key.startsWith("list/") && key.length()<=65 && !key.substring(5).trim().isEmpty()
                    && !key.contains(":"))) throw new IOException();
            int size=in.readInt();
            if(size<0 || size>100000-total || lists.containsKey(key)) throw new IOException();
            total+=size;
            Set<String> items=new LinkedHashSet<>();
            for(int j=0;j<size;j++){
                String id=in.readUTF();
                if(!"content".equals(Uri.parse(id).getScheme()) || !items.add(id)) throw new IOException();
            }
            lists.put(key,new ArrayList<>(items));
        }
        if(in.read()!=-1 || !lists.containsKey("star") || !lists.containsKey("mix")) throw new IOException();
        return lists;
    }

    // Imported IDs are only matched against the scanned catalog, never opened directly.
    static void merge(Context c,List<MediaItem> library,Map<String,List<String>> lists){
        SharedPreferences p=Library.prefs(c);
        SharedPreferences.Editor editor=p.edit();
        Set<String> names=new HashSet<>(p.getStringSet("names",Collections.emptySet()));
        for(Map.Entry<String,List<String>> entry:lists.entrySet()){
            String key=entry.getKey();
            if(key.startsWith("list/")) names.add(key.substring(5));
            Set<String> combined=new LinkedHashSet<>(ids(c,key,library));
            combined.addAll(entry.getValue());
            stage(editor,key,new ArrayList<>(combined));
        }
        editor.putStringSet("names",names).apply();
    }
}
