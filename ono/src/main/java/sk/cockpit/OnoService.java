package sk.cockpit;

import android.content.Intent;
import androidx.car.app.CarAppService;
import androidx.car.app.Screen;
import androidx.car.app.Session;
import androidx.car.app.validation.HostValidator;

public final class OnoService extends CarAppService {
    @Override public HostValidator createHostValidator(){
        return new HostValidator.Builder(this)
            .addAllowedHosts(androidx.car.app.R.array.hosts_allowlist_sample).build();
    }

    @Override public Session onCreateSession(){
        return new Session(){
            @Override public void onCarConfigurationChanged(android.content.res.Configuration configuration){
                getCarContext().getCarService(androidx.car.app.ScreenManager.class).getTop().invalidate();
            }

            // The session is visible while Cockpit ONO is on the car screen; the position follows that.
            @Override public Screen onCreateScreen(Intent intent){
                return new OnoScreen(getCarContext(),getLifecycle());
            }
        };
    }
}
