package sk.cockpit;

import android.app.AlertDialog;
import android.content.*;
import android.os.*;
import android.speech.*;
import android.widget.EditText;
import java.util.*;
import java.util.function.Consumer;

final class VoiceCommands {
    static final List<String> actions=Arrays.asList("play","pause","next","previous","star","weather","prices","fuel","home","brief","chat");
    private final Dashboard a;
    private final SharedPreferences prefs,aliases;
    private final Consumer<String> dispatch;
    private final Handler timer=new Handler(Looper.getMainLooper());
    private SpeechRecognizer mic;
    private AlertDialog listening;
    private int generation;

    VoiceCommands(Dashboard a,Consumer<String> dispatch){
        this.a=a;
        this.dispatch=dispatch;
        prefs=Library.prefs(a);
        aliases=a.getSharedPreferences("voiceAliases",0);
    }
    private String tr(String sk,String cs){return a.tr(sk,cs);}
    void settings(){
        boolean local=prefs.getBoolean("localVoice",false);
        a.dialog().setTitle(tr("Hlasové povely","Hlasové povely")).setItems(new String[]{
            (local?"✓ ":"")+tr("Iba v zariadení","Pouze v zařízení"),
            (!local?"✓ ":"")+tr("Systémové • môže použiť internet","Systémové • může použít internet"),
            tr("Vlastné skratky","Vlastní zkratky"),tr("Prehľad pred cestou","Přehled před cestou")
        },(d,i)->{
            if(i==2) shortcuts();
            else if(i==3) a.brief();
            else {
                prefs.edit().putBoolean("localVoice",i==0).apply();
                if(i==0 && !available()) unavailable();
            }
        }).show();
    }
    private void shortcuts(){
        List<String> keys=new ArrayList<>(new TreeSet<>(aliases.getAll().keySet()));
        keys.add(0,tr("＋ Nová skratka","＋ Nová zkratka"));
        a.dialog().setItems(keys.toArray(new String[0]),(d,i)->edit(i==0?"":keys.get(i))).show();
    }
    private void edit(String old){
        EditText field=new EditText(a);
        field.setSingleLine();
        field.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(64)});
        field.setText(old);
        String[] labels=a.isCzech()?new String[]{"Přehrát","Pauza","Další","Předchozí","Oblíbené","Počasí","Ceny","TANK ONO","Domů","Přehled","ChatGPT"}
            :new String[]{"Prehrať","Pauza","Ďalšia","Predošlá","Obľúbené","Počasie","Ceny","TANK ONO","Domov","Prehľad","ChatGPT"};
        int selected=actions.indexOf(aliases.getString(old,""));
        AlertDialog.Builder b=a.dialog().setTitle(tr("Fráza a akcia","Fráze a akce")).setView(field)
            .setSingleChoiceItems(labels,Math.max(0,selected),null)
            .setPositiveButton(R.string.save,(d,i)->{
                String phrase=Rules.clean(field.getText().toString());
                int index=((AlertDialog)d).getListView().getCheckedItemPosition();
                if(phrase.isEmpty()||index<0||(!phrase.equals(old)&&aliases.contains(phrase))){
                    a.notice(tr("Zadajte novú frázu","Zadej novou frázi"));return;
                }
                aliases.edit().remove(old).putString(phrase,actions.get(index)).apply();
            }).setNegativeButton(android.R.string.cancel,null);
        if(!old.isEmpty()) b.setNeutralButton(tr("Zmazať","Smazat"),(d,i)->aliases.edit().remove(old).apply());
        b.show();
    }
    void heard(String words){
        if(a.inDrive()||words==null)return;
        String alias=aliases.getString(Rules.clean(words),"");
        dispatch.accept(actions.contains(alias)?alias:Rules.command(words));
    }
    private boolean available(){
        return Build.VERSION.SDK_INT>=31 && SpeechRecognizer.isOnDeviceRecognitionAvailable(a);
    }
    private void unavailable(){
        a.notice(tr("Miestny hlas nedostupný. Skontrolujte Android 12+, mikrofón a jazykový balík.",
            "Místní hlas nedostupný. Zkontroluj Android 12+, mikrofon a jazykový balíček."));
    }
    void cancel(){
        generation++;
        timer.removeCallbacksAndMessages(null);
        if(mic!=null){mic.cancel();mic.destroy();mic=null;}
        if(listening!=null){listening.dismiss();listening=null;}
    }
    void listen(Intent intent){
        cancel();
        if(a.inDrive())return;
        if(Build.VERSION.SDK_INT<31||!available()){unavailable();return;}
        if(a.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=android.content.pm.PackageManager.PERMISSION_GRANTED){
            a.requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},11);return;
        }
        int id=generation;
        try{
            mic=SpeechRecognizer.createOnDeviceSpeechRecognizer(a);
            listening=a.dialog().setMessage(tr("Počúvam…","Poslouchám…"))
                .setNegativeButton(android.R.string.cancel,(d,i)->cancel()).show();
            listening.setOnCancelListener(d->cancel());
            mic.setRecognitionListener(new RecognitionListener(){
                public void onReadyForSpeech(Bundle p){}
                public void onBeginningOfSpeech(){}
                public void onRmsChanged(float rms){}
                public void onBufferReceived(byte[] bytes){}
                public void onEndOfSpeech(){}
                public void onPartialResults(Bundle p){}
                public void onEvent(int type,Bundle p){}
                public void onError(int error){
                    if(id!=generation)return;
                    cancel();
                    if(error==SpeechRecognizer.ERROR_NO_MATCH||error==SpeechRecognizer.ERROR_SPEECH_TIMEOUT)
                        a.notice(tr("Skúste povel znova","Zkus povel znovu"));
                    else unavailable();
                }
                public void onResults(Bundle result){
                    if(id!=generation)return;
                    cancel();
                    List<String> words=result.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if(words!=null&&!words.isEmpty())heard(words.get(0));
                }
            });
            timer.postDelayed(()->{if(id==generation){cancel();unavailable();}},15000);
            mic.startListening(intent);
        }catch(RuntimeException failure){cancel();unavailable();}
    }
}
