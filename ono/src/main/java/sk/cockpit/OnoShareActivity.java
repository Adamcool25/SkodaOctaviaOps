package sk.cockpit;

import android.app.Activity;
import android.content.*;
import android.os.Bundle;
import android.widget.Toast;

/** "Share" from Mapy.com ends here: remember the destination, say so and close. */
public final class OnoShareActivity extends Activity {
    @Override protected void attachBaseContext(Context base){super.attachBaseContext(Language.context(base));}

    @Override protected void onCreate(Bundle bundle){
        super.onCreate(bundle);
        Intent intent=getIntent();
        CharSequence text=Intent.ACTION_SEND.equals(intent.getAction())?intent.getCharSequenceExtra(Intent.EXTRA_TEXT):null;
        String link=OnoShare.link(text==null?null:text.toString());
        if(link==null){
            done(R.string.ono_share_unknown);
            return;
        }
        Context app=getApplicationContext();
        new Thread(()->{
            int message;
            try{
                OnoShare.Destination to=OnoShare.resolve(link,OnoShare::location);
                if(to==null)message=R.string.ono_share_unknown;
                else{
                    OnoTrip.save(app,to,System.currentTimeMillis());
                    message=OnoTrip.key(app).isEmpty()?R.string.ono_share_no_key:R.string.ono_share_saved;
                }
            }catch(java.io.IOException offline){
                OnoTrip.saveLink(app,link);
                message=R.string.ono_share_offline;
            }
            int result=message;
            runOnUiThread(()->done(result));
        }).start();
    }

    private void done(int message){
        Toast.makeText(getApplicationContext(),getString(message),Toast.LENGTH_LONG).show();
        finish();
    }
}
