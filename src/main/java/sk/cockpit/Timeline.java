package sk.cockpit;

import android.content.res.ColorStateList;
import android.view.*;
import android.widget.*;
import androidx.media3.common.Player;
import java.util.Locale;
import java.util.function.Supplier;

/** Only seek on release, never jump to another track while the user is dragging. */
final class Timeline extends LinearLayout {
    private final TextView elapsed,total;
    private final SeekBar slider;
    private boolean dragging;
    private String item;
    private long duration;
    static String time(long millis){
        long seconds=Math.max(0,millis)/1000;
        return seconds<3600?String.format(Locale.ROOT,"%d:%02d",seconds/60,seconds%60):
            String.format(Locale.ROOT,"%d:%02d:%02d",seconds/3600,seconds/60%60,seconds%60);
    }
    Timeline(LinearLayout parent,int accent,Supplier<Player> source){
        super(parent.getContext());
        parent.addView(this,-1,-2);
        setGravity(Gravity.CENTER_VERTICAL);
        elapsed=new TextView(getContext());
        total=new TextView(getContext());
        elapsed.setTextColor(accent);
        total.setTextColor(accent);
        addView(elapsed);
        slider=new SeekBar(getContext());
        slider.setMax(1000);
        slider.setContentDescription(getContext().getString(R.string.seek));
        slider.setThumbTintList(ColorStateList.valueOf(accent));
        slider.setProgressTintList(ColorStateList.valueOf(accent));
        addView(slider,new LayoutParams(0,Math.round(48*getResources().getDisplayMetrics().density),1));
        addView(total);
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar s){ dragging=true; }
            public void onProgressChanged(SeekBar s,int progress,boolean user){
                if(!user) return;
                elapsed.setText(time(duration*progress/1000));
                if(!dragging) seek();
            }
            public void onStopTrackingTouch(SeekBar s){ dragging=false; seek(); }
            private void seek(){
                Player p=source.get();
                if(p!=null && p.getCurrentMediaItem()!=null && p.getCurrentMediaItem().mediaId.equals(item)
                    && p.isCurrentMediaItemSeekable()) p.seekTo(duration*slider.getProgress()/1000);
            }
        });
        setVisibility(GONE);
    }
    void update(Player p){
        if(dragging) return;
        if(p==null || p.getCurrentMediaItem()==null || p.getDuration()<=0){setVisibility(GONE);return;}
        item=p.getCurrentMediaItem().mediaId;
        duration=p.getDuration();
        long position=Math.max(0,p.getCurrentPosition());
        setVisibility(VISIBLE);
        slider.setEnabled(p.isCurrentMediaItemSeekable());
        slider.setProgress((int)(position*1000/duration));
        elapsed.setText(time(position));
        total.setText(time(duration));
    }
}
