package sk.cockpit;

import android.content.Context;
import androidx.media3.common.MediaItem;
import org.json.*;
import java.util.*;

final class Recent {
    private static List<String> keys(Context c){
        List<String> keys=new ArrayList<>();
        try{
            JSONArray json=new JSONArray(Library.prefs(c).getString("recent","[]"));
            for(int i=0;i<json.length();i++)keys.add(json.getString(i));
        }catch(JSONException invalid){keys.clear();}
        return keys;
    }

    static void played(Context c,MediaItem track,String source){
        List<String> keys=keys(c);
        CharSequence album=track.mediaMetadata.albumTitle;
        if(album!=null && album.length()>0 && !"<unknown>".contentEquals(album)){
            String key="album:"+album;
            keys.remove(key);
            keys.add(0,key);
        }
        if(Playlists.names(c).containsKey(source)){
            keys.remove(source);
            keys.add(0,source);
        }
        Library.prefs(c).edit().putString("recent",new JSONArray(keys.subList(0,Math.min(12,keys.size()))).toString()).apply();
    }

    static List<MediaItem> folders(Context c,List<MediaItem> tracks){
        List<MediaItem> result=new ArrayList<>();
        Map<String,String> names=Playlists.names(c);
        for(String id:keys(c)){
            if(!names.containsKey(id)&&!id.startsWith("album:"))continue;
            if(Library.children(c,tracks,id).isEmpty())continue;
            result.add(Library.folder(id,names.containsKey(id)?"Playlist · "+names.get(id):"Album · "+id.substring(6)));
        }
        return result;
    }
}
