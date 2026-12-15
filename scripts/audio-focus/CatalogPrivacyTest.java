package test.cockpit.focus;

import android.app.Instrumentation;
import android.content.ComponentName;
import android.media.browse.MediaBrowser;
import android.os.Bundle;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/** Negative control. A separate, unprivileged application must not see the music library. */
public final class CatalogPrivacyTest extends Instrumentation {
    private MediaBrowser browser;

    @Override public void onCreate(Bundle args){super.onCreate(args);start();}

    @Override public void onStart(){
        var denied=new CompletableFuture<Boolean>();
        var report=new Bundle();
        int result=0;
        try{
            runOnMainSync(()->{
                browser=new MediaBrowser(getTargetContext(),new ComponentName("sk.cockpit","sk.cockpit.Music"),
                    new MediaBrowser.ConnectionCallback(){
                        @Override public void onConnected(){denied.complete(false);}
                        @Override public void onConnectionFailed(){denied.complete(true);}
                    },null);
                browser.connect();
            });
            if(!denied.get(7,TimeUnit.SECONDS))throw new AssertionError("Unexpected library connection");
            report.putString("privacy","CATALOG_DENIED");
            result=-1;
        }catch(Throwable failure){report.putString("problem",failure.toString());}
        finally{if(browser!=null)runOnMainSync(browser::disconnect);}
        finish(result,report);
    }
}
