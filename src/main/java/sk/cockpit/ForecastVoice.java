package sk.cockpit;

import android.content.Context;
import android.media.*;
import android.os.*;
import android.speech.tts.*;
import android.widget.Toast;
import java.util.Set;

final class ForecastVoice {
    private final Handler timer=new Handler(Looper.getMainLooper());
    private TextToSpeech engine;
    private AudioManager manager;
    private AudioFocusRequest focus;
    private int generation;

    void stop(){
        generation++;
        timer.removeCallbacksAndMessages(null);
        if(engine!=null){
            engine.stop();
            engine.shutdown();
            engine=null;
        }
        if(focus!=null){
            manager.abandonAudioFocusRequest(focus);
            focus=null;
        }
    }

    void read(Context context,String forecast){
        stop();
        int request=generation;
        String locale=context.getResources().getConfiguration().getLocales().get(0).getLanguage();
        String[] lines=forecast.split("\n");
        String text=lines.length>=3 ? lines[0]+". "+lines[1]+". "+lines[2] : forecast;
        Runnable finish=()->{if(request==generation)stop();};
        timer.postDelayed(finish,45000);
        engine=new TextToSpeech(context,status->timer.post(()->{
            if(request!=generation || engine==null) return;
            Set<Voice> voices=status==TextToSpeech.SUCCESS?engine.getVoices():null;
            if(voices!=null) for(Voice candidate:voices){
                if(candidate.isNetworkConnectionRequired() || !candidate.getLocale().getLanguage().equals(locale)
                        || engine.setVoice(candidate)!=TextToSpeech.SUCCESS)continue;
                AudioAttributes attributes=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build();
                engine.setAudioAttributes(attributes);
                engine.setOnUtteranceProgressListener(new UtteranceProgressListener(){
                    public void onStart(String id){}
                    public void onDone(String id){timer.post(finish);}
                    public void onError(String id){timer.post(finish);}
                });
                manager=context.getSystemService(AudioManager.class);
                focus=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(attributes).setOnAudioFocusChangeListener(change->{
                        if(change<0)timer.post(finish);
                    }).build();
                if(manager.requestAudioFocus(focus)!=AudioManager.AUDIOFOCUS_REQUEST_GRANTED){stop();return;}
                if(engine.speak(text,TextToSpeech.QUEUE_FLUSH,null,"forecast")==TextToSpeech.SUCCESS)return;
                break;
            }
            stop();
            Toast.makeText(context,R.string.missing_voice,Toast.LENGTH_LONG).show();
        }));
    }
}
