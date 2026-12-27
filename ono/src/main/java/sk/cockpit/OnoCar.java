package sk.cockpit;

import android.content.pm.PackageManager;
import androidx.car.app.CarContext;
import androidx.car.app.hardware.CarHardwareManager;
import androidx.car.app.hardware.common.CarValue;
import androidx.car.app.hardware.common.OnCarDataAvailableListener;
import androidx.car.app.hardware.info.CarInfo;
import androidx.car.app.hardware.info.EnergyLevel;
import androidx.car.app.versioning.CarAppApiLevels;
import java.util.concurrent.Executor;

/**
 * Fuel level, range and fuel type from the car, when the car sends them to Android Auto and the
 * driver allowed it on the phone. Many cars send nothing, so every value is optional.
 */
final class OnoCar {
    static final String FUEL="com.google.android.gms.permission.CAR_FUEL";
    /** Range in km, NaN when unknown. */
    double rangeKm=Double.NaN;
    boolean low;
    /** TANK ONO fuel matching the car, or null. */
    String fuel;
    private CarInfo info;
    private OnCarDataAvailableListener<EnergyLevel> energy;

    void start(CarContext car,Executor executor,Runnable changed){
        if(info!=null)return;
        try{
            if(car.getCarAppApiLevel()<CarAppApiLevels.LEVEL_3
                || car.checkSelfPermission(FUEL)!=PackageManager.PERMISSION_GRANTED)return;
            info=car.getCarService(CarHardwareManager.class).getCarInfo();
            info.fetchEnergyProfile(executor,profile->{
                CarValue<java.util.List<Integer>> types=profile.getFuelTypes();
                String match=types.getStatus()==CarValue.STATUS_SUCCESS?OnoBoard.fuelOf(types.getValue()):null;
                if(match!=null && !match.equals(fuel)){fuel=match;changed.run();}
            });
            energy=level->{
                double range=Double.NaN;
                CarValue<Float> meters=level.getRangeRemainingMeters();
                if(meters.getStatus()==CarValue.STATUS_SUCCESS && meters.getValue()!=null && meters.getValue()>=0)range=meters.getValue()/1000.0;
                CarValue<Boolean> flag=level.getEnergyIsLow();
                boolean isLow=flag.getStatus()==CarValue.STATUS_SUCCESS && Boolean.TRUE.equals(flag.getValue());
                // Redraw only on a visible change, so the car screen is not refreshed every few metres.
                boolean redraw=isLow!=low || Double.isNaN(range)!=Double.isNaN(rangeKm)
                    || (!Double.isNaN(range) && Math.abs(range-rangeKm)>=5);
                low=isLow;
                if(redraw)rangeKm=range;
                if(redraw)changed.run();
            };
            info.addEnergyLevelListener(executor,energy);
        }catch(RuntimeException unavailable){
            // The host may not offer car data at all; the station list works without it.
            info=null;
            energy=null;
        }
    }

    void stop(){
        if(info!=null && energy!=null)try{info.removeEnergyLevelListener(energy);}catch(RuntimeException ignored){}
        info=null;
        energy=null;
    }
}
