package sk.cockpit;

import android.content.*;
import android.database.Cursor;
import android.provider.MediaStore.Audio.Media;
import android.net.Uri;
import androidx.media3.common.*;
import java.util.*;

final class Library {
    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("cockpit",0);
    }
    static List<MediaItem> scan(Context c) {
        List<MediaItem> tracks = new ArrayList<>();
        Uri source = Media.getContentUri("external");
        boolean modern=android.os.Build.VERSION.SDK_INT>=29;
        String[] projection = {Media._ID, Media.TITLE, Media.ARTIST, Media.ALBUM, modern?Media.RELATIVE_PATH:Media.DATA};
        try (Cursor rows = c.getContentResolver().query(source,projection,Media.IS_MUSIC+"!=0",null,Media.TITLE+" COLLATE NOCASE")) {
            while (rows != null && rows.moveToNext()) {
                String uri = ContentUris.withAppendedId(source,rows.getLong(0)).toString();
                String folder=rows.getString(4);
                if(!modern && folder!=null) folder=new java.io.File(folder).getParent();
                MediaMetadata info = new MediaMetadata.Builder()
                    .setTitle(rows.getString(1)).setArtist(known(rows.getString(2)))
                    .setAlbumTitle(known(rows.getString(3))).setDescription(folder)
                    .setIsBrowsable(false).setIsPlayable(true).setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC).build();
                tracks.add(new MediaItem.Builder().setUri(uri).setMediaId(uri).setMediaMetadata(info).build());
            }
        } catch (SecurityException ignored) { tracks.clear(); }
        tracks.addAll(Folders.read(c));
        return tracks;
    }
    // MediaStore fills missing tags with "<unknown>"; show nothing rather than the placeholder.
    static String known(String tag) {
        return tag==null || tag.isBlank() || tag.equals(android.provider.MediaStore.UNKNOWN_STRING) ? null : tag;
    }
    /** Artist for one-line labels: empty when the file has no artist tag. */
    static String artist(MediaMetadata m) {
        return m.artist==null ? "" : m.artist.toString();
    }
    /** Title with the artist after the separator, or the title alone. */
    static String label(MediaMetadata m,String separator) {
        String a=artist(m);
        return m.title+(a.isEmpty() ? "" : separator+a);
    }
    /** Artist and album for the player, leaving out whichever tag is missing. */
    static String byline(Context c,MediaMetadata m) {
        String a=artist(m),b=m.albumTitle==null ? "" : m.albumTitle.toString();
        if(a.isEmpty() || b.isEmpty()) return a+b;
        return c.getString(R.string.byline,a,b);
    }
    static MediaItem inGroup(MediaItem item,String group) {
        return item.buildUpon().setMediaId("group|"+Uri.encode(group)+"|"+item.mediaId).build();
    }
    static MediaItem folder(String id,String title) {
        return new MediaItem.Builder().setMediaId(id).setMediaMetadata(new MediaMetadata.Builder()
            .setTitle(title).setIsBrowsable(true).setIsPlayable(false)
            .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED).build()).build();
    }
    static String group(Context c,MediaItem item,String type) {
        MediaMetadata m=item.mediaMetadata;
        CharSequence value=type.equals("album") ? m.albumTitle : type.equals("artist") ? m.artist : m.description;
        return value==null ? Language.context(c).getString(R.string.unknown_tag) : value.toString();
    }
    static List<MediaItem> children(Context c,List<MediaItem> tracks,String id) {
        if(id.equals("root")) return Arrays.asList(folder("all","Skladby"),
            folder("star",Language.context(c).getString(R.string.favorite)),folder("album","Albumy"),folder("artist",Language.context(c).getString(R.string.artists)),folder("dir",Language.context(c).getString(R.string.directories)),folder("playlists","Playlisty"),
            folder("recent",Language.context(c).getString(R.string.recent)));
        if(id.equals("recent"))return Recent.folders(c,tracks);
        if(id.equals("manualQueue"))return PlaylistStore.tracks(c,id,tracks);
        if(id.equals("playlists")){
            List<MediaItem> folders=new ArrayList<>();
            Playlists.names(c).forEach((key,name)->folders.add(folder(key,name)));
            return folders;
        }
        List<MediaItem> result=new ArrayList<>();
        if(Arrays.asList("artist","album","dir").contains(id)) {
            Set<String> names=new TreeSet<>();
            for(MediaItem t:tracks) names.add(group(c,t,id));
            for(String name:names) result.add(folder(id+":"+name,name));
        } else {
            String type=id.split(":",2)[0];
            if(Playlists.names(c).containsKey(id)) return PlaylistStore.tracks(c,id,tracks);
            for(MediaItem t:tracks)
                if(id.equals("all") || id.equals(type+":"+group(c,t,type))) result.add(t);
        }
        return result;
    }
}
