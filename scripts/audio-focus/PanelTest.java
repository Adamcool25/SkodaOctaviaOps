package test.cockpit.focus;

import android.app.Instrumentation;
import android.app.UiAutomation;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityNodeInfo;

/** Only the disposable API 35 fixture. The release application stays unchanged. */
public final class PanelTest extends Instrumentation {
    private static final String ADD="Pridať medzi obľúbené", REMOVE="Odobrať z obľúbených";
    private UiAutomation ui;

    @Override public void onCreate(Bundle args){super.onCreate(args); start();}

    private AccessibilityNodeInfo find(AccessibilityNodeInfo node,String value){
        if(node==null || !node.isVisibleToUser())return null;
        if(value.equals(String.valueOf(node.getText())) || value.equals(String.valueOf(node.getContentDescription())))return node;
        for(int i=0;i<node.getChildCount();i++){
            AccessibilityNodeInfo match=find(node.getChild(i),value);
            if(match!=null)return match;
        }
        return null;
    }

    // The seek bar changes every second. Read the current window without waiting for idle.
    private void expect(String title,String action,boolean click){
        long end=SystemClock.uptimeMillis()+5000;
        while(SystemClock.uptimeMillis()<end){
            ui.clearCache();
            AccessibilityNodeInfo root=ui.getRootInActiveWindow();
            if(root!=null && "sk.cockpit".equals(String.valueOf(root.getPackageName())) &&
                    find(root,title)!=null && find(root,"Pozastaviť")!=null){
                AccessibilityNodeInfo button=find(root,action);
                if(button!=null && button.isEnabled() && button.isClickable()){
                    if(click && !button.performAction(AccessibilityNodeInfo.ACTION_CLICK))
                        throw new AssertionError("Click rejected "+action);
                    return;
                }
            }
            SystemClock.sleep(120);
        }
        throw new AssertionError("Expected playing "+title+" with "+action);
    }

    @Override public void onStart(){
        Bundle result=new Bundle();
        try {
            ui=getUiAutomation();
            expect("Cockpit 440",ADD,true);
            expect("Cockpit 440",REMOVE,false);
            expect("Cockpit 440","Ďalšia",true);
            expect("Cockpit 660",ADD,false);
            expect("Cockpit 660","Predchádzajúca",true);
            expect("Cockpit 440",REMOVE,true);
            expect("Cockpit 440",ADD,false);
            result.putString("panel","LIVE_FAVORITES_OK");
            finish(-1,result);
        } catch(Throwable failure){
            result.putString("problem",failure.toString());
            finish(0,result);
        }
    }
}
