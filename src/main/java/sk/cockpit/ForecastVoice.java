package sk.cockpit;

import android.content.Context;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import android.widget.Toast;
import java.util.Set;

final class ForecastVoice {
    private TextToSpeech engine;
    private int generation;

    void stop(){
        generation++;
        if(engine!=null){
            engine.stop();
            engine.shutdown();
            engine=null;
        }
    }

    void read(Context context,String forecast){
        stop();
        int request=generation;
        String locale=context.getResources().getConfiguration().getLocales().get(0).getLanguage();
        String[] lines=forecast.split("\n");
        String text=lines.length>=3 ? lines[0]+". "+lines[1]+". "+lines[2] : forecast;
        engine=new TextToSpeech(context,status->androidx.core.content.ContextCompat.getMainExecutor(context).execute(()->{
            if(request!=generation || engine==null) return;
            Set<Voice> voices=status==TextToSpeech.SUCCESS?engine.getVoices():null;
            if(voices!=null) for(Voice candidate:voices){
                if(!candidate.isNetworkConnectionRequired() && candidate.getLocale().getLanguage().equals(locale)
                        && engine.setVoice(candidate)==TextToSpeech.SUCCESS &&
                        engine.speak(text,TextToSpeech.QUEUE_FLUSH,null,"forecast")==TextToSpeech.SUCCESS) return;
            }
            Toast.makeText(context,R.string.missing_voice,Toast.LENGTH_LONG).show();
        }));
    }
}
