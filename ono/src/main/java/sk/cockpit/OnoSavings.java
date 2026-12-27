package sk.cockpit;

import android.content.Context;
import android.content.SharedPreferences;
import java.time.*;

/**
 * Savings against the national average without a fuel log: the tank size from the phone
 * settings times the price difference, and an optional "Filled up" tap that adds one tank to
 * this month's and this year's total. Only sums and counts are kept, on the phone.
 */
final class OnoSavings {
    static final int DEFAULT_TANK=45;
    static final String TANK="onoTank";

    static int tank(Context c){return Library.prefs(c).getInt(TANK,DEFAULT_TANK);}

    /** Kč saved on one full tank, or null without an average for the fuel. Negative = dearer. */
    static Double perTank(Double difference,int litres){
        if(difference==null || litres<=0)return null;
        return Math.round(-difference*litres*100)/100.0;
    }

    private static SharedPreferences store(Context c){return c.getSharedPreferences("ono-savings",Context.MODE_PRIVATE);}
    static String month(LocalDate d){return String.format(java.util.Locale.ROOT,"%04d-%02d",d.getYear(),d.getMonthValue());}
    static String year(LocalDate d){return String.valueOf(d.getYear());}

    /** Records one tank. A tap without a known saving still counts the fill. */
    static void filled(Context c,LocalDate day,Double saving){
        long cents=saving==null?0:Math.round(saving*100);
        SharedPreferences p=store(c);
        String m=month(day),y=year(day);
        p.edit().putLong("kc:"+m,p.getLong("kc:"+m,0)+cents).putInt("n:"+m,p.getInt("n:"+m,0)+1)
            .putLong("kc:"+y,p.getLong("kc:"+y,0)+cents).putInt("n:"+y,p.getInt("n:"+y,0)+1)
            .putString("last",day+";"+cents).apply();
    }

    /** Takes back the last tap, when it was made this year. */
    static boolean undo(Context c){
        SharedPreferences p=store(c);
        String last=p.getString("last",null);
        if(last==null)return false;
        String[] f=last.split(";");
        LocalDate day=LocalDate.parse(f[0]);
        long cents=Long.parseLong(f[1]);
        String m=month(day),y=year(day);
        if(p.getInt("n:"+m,0)<=0)return false;
        p.edit().putLong("kc:"+m,p.getLong("kc:"+m,0)-cents).putInt("n:"+m,p.getInt("n:"+m,0)-1)
            .putLong("kc:"+y,p.getLong("kc:"+y,0)-cents).putInt("n:"+y,p.getInt("n:"+y,0)-1)
            .remove("last").apply();
        return true;
    }

    static double savedKc(Context c,String period){return store(c).getLong("kc:"+period,0)/100.0;}
    static int fills(Context c,String period){return store(c).getInt("n:"+period,0);}

    /** Whole crowns for display: "193 Kč". */
    static String kc(double value){return Math.round(value)+" Kč";}
}
