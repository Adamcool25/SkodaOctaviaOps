package sk.cockpit;

import androidx.media3.common.*;
import androidx.media3.extractor.metadata.id3.*;
import androidx.media3.extractor.metadata.flac.VorbisComment;
import java.util.regex.*;

@androidx.annotation.OptIn(markerClass = androidx.media3.common.util.UnstableApi.class)
final class ReplayGain {
    private static final Pattern DB=Pattern.compile("([+-]?[0-9]{1,2}(?:[.,][0-9]+)?)\\s*(?:dB)?",Pattern.CASE_INSENSITIVE);

    // Keep headroom for positive gains. Never amplify or touch system volume.
    static float level(String value){
        Matcher match=DB.matcher(value.trim());
        if(!match.matches())return 1f;
        double db=Double.parseDouble(match.group(1).replace(',','.'));
        return (float)Math.pow(10,Math.max(-24,Math.min(0,db))/20);
    }

    static float volume(Metadata metadata){
        if(metadata==null)return 1f;
        for(int i=0;i<metadata.length();i++){
            Metadata.Entry entry=metadata.get(i);
            String key,value;
            if(entry instanceof VorbisComment tag){key=tag.key;value=tag.value;}
            else if(entry instanceof TextInformationFrame tag && "TXXX".equals(tag.id) && !tag.values.isEmpty()){
                key=tag.description;value=tag.values.get(0);
            }else if(entry instanceof InternalFrame tag){key=tag.description;value=tag.text;}
            else continue;
            if("REPLAYGAIN_TRACK_GAIN".equalsIgnoreCase(key))return level(value);
        }
        return 1f;
    }

    static void apply(Player player,boolean enabled){
        float gain=1f;
        if(enabled)for(Tracks.Group group:player.getCurrentTracks().getGroups()){
            if(group.getType()!=C.TRACK_TYPE_AUDIO)continue;
            for(int i=0;i<group.length;i++)if(group.isTrackSelected(i))
                gain=volume(group.getTrackFormat(i).metadata);
        }
        if(player.getVolume()!=gain)player.setVolume(gain);
    }
}
