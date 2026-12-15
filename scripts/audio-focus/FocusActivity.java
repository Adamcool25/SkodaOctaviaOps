package test.cockpit.focus;

import android.app.Activity;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

/** Standalone emulator test fixture. It never records or plays audio. */
public final class FocusActivity extends Activity {
    private final Handler timer=new Handler(Looper.getMainLooper());
    private AudioFocusRequest request;

    @Override public void onWindowFocusChanged(boolean focused){
        super.onWindowFocusChanged(focused);
        if(!focused || request!=null) return;
        AudioAttributes attributes=new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build();
        request=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(attributes).setOnAudioFocusChangeListener(change->{}).build();
        int result=getSystemService(AudioManager.class).requestAudioFocus(request);
        Log.i("CockpitFixture","request="+result);
        timer.postDelayed(this::finish,8000);
    }

    @Override protected void onStop(){
        timer.removeCallbacksAndMessages(null);
        if(request!=null){
            int result=getSystemService(AudioManager.class).abandonAudioFocusRequest(request);
            Log.i("CockpitFixture","release="+result);
            request=null;
        }
        super.onStop();
    }
}
