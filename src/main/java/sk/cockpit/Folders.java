package sk.cockpit;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Only enumerate trees explicitly granted by the system picker. Never follow a raw path. */
final class Folders {
    private static final String[] FIELDS = {Document.COLUMN_DOCUMENT_ID,
        Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE};
    private static List<MediaItem> cached = Collections.emptyList();
    private static long expires;

    static Set<String> selected(Context context) {
        return new TreeSet<>(Library.prefs(context).getStringSet("trees", Collections.emptySet()));
    }

    static synchronized void invalidate() { expires = 0; }

    static synchronized List<MediaItem> read(Context context) {
        long now = android.os.SystemClock.elapsedRealtime();
        if (now < expires) return cached;
        Map<String,MediaItem> found = new LinkedHashMap<>();
        boolean failed = false;
        for (String value : selected(context)) {
            Uri tree = Uri.parse(value);
            Deque<String> waiting = new ArrayDeque<>();
            Set<String> seen = new HashSet<>();
            waiting.add(DocumentsContract.getTreeDocumentId(tree));
            while (!waiting.isEmpty() && !Thread.currentThread().isInterrupted()) {
                String parent = waiting.removeFirst();
                if (!seen.add(parent)) continue;
                Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parent);
                try (Cursor rows = context.getContentResolver().query(children, FIELDS, null, null, null)) {
                    if (rows == null) { failed = true; continue; }
                    while (rows.moveToNext()) {
                        String id = rows.getString(0), name = rows.getString(1), mime = rows.getString(2);
                        if (id == null || name == null) continue;
                        if (Document.MIME_TYPE_DIR.equals(mime)) {
                            waiting.addLast(id);
                        } else if ((mime != null && mime.startsWith("audio/")) ||
                                name.toLowerCase(Locale.ROOT).matches(".*[.](mp3|flac|aac|m4a|opus|ogg|wav)")) {
                            Uri uri = DocumentsContract.buildDocumentUriUsingTree(tree,id);
                            String path = parent.substring(parent.lastIndexOf('/') + 1);
                            MediaMetadata metadata = new MediaMetadata.Builder()
                                .setTitle(name).setAlbumTitle(path).setArtist("Súbory")
                                .setDescription(parent).setIsPlayable(true).setIsBrowsable(false)
                                .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC).build();
                            found.putIfAbsent(tree.getAuthority()+":"+id, new MediaItem.Builder()
                                .setMediaId(uri.toString()).setUri(uri).setMediaMetadata(metadata).build());
                        }
                    }
                } catch (RuntimeException unavailable) {
                    failed = true;
                }
            }
        }
        Library.prefs(context).edit().putBoolean("offlineTree", failed).apply();
        cached = new ArrayList<>(found.values());
        cached.sort(Comparator.comparing(t -> String.valueOf(t.mediaMetadata.title), String.CASE_INSENSITIVE_ORDER));
        expires = now + TimeUnit.SECONDS.toMillis(failed ? 5 : 60);
        return cached;
    }
}
