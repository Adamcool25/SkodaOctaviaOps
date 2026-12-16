package sk.cockpit;

import android.content.pm.PackageInfo;
import android.content.pm.Signature;
import java.io.*;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
public class UpdatesTest {
    private JSONObject feed() throws Exception {
        return new JSONObject().put("code",BuildConfig.VERSION_CODE+1).put("version","1.2.3")
            .put("sk","Novinky").put("cs","Změny").put("sha256","a".repeat(64));
    }
    @Test public void notesFollowLanguageAndCodeMustIncrease() throws Exception {
        assertEquals("Změny",new Updates(feed().toString(),true).notes);
        assertEquals("Novinky",new Updates(feed().toString(),false).notes);
        assertTrue(new Updates(feed().toString(),false).newer());
        for(int code:new int[]{BuildConfig.VERSION_CODE-1,BuildConfig.VERSION_CODE})
            assertFalse(new Updates(feed().put("code",code).toString(),true).newer());
    }
    @Test public void cannotRedirectDownloadOrSkipHash() throws Exception {
        assertThrows(IOException.class,()->new Updates(feed().put("version","../evil").toString(),false));
        assertThrows(IOException.class,()->new Updates(feed().put("sha256","x").toString(),false));
    }
    @Test public void digestIncludesLeadingZeroes() throws Exception {
        File f=File.createTempFile("apk",".tmp");
        try {
            assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",Updates.digest(f));
        } finally {f.delete();}
    }
    @Test public void missingSignaturesRejected() throws Exception {
        Updates release=new Updates(feed().toString(),false);
        PackageInfo apk=new PackageInfo();
        apk.packageName="sk.cockpit";
        apk.versionName=release.version;
        apk.setLongVersionCode(release.code);
        assertFalse(release.matches(apk,apk));
        assertFalse(release.matches(apk,null));
    }
    private PackageInfo signed(byte key){
        PackageInfo apk=new PackageInfo();
        apk.packageName="sk.cockpit";
        apk.versionName="1.2.3";
        apk.setLongVersionCode(BuildConfig.VERSION_CODE+1);
        apk.signingInfo=new android.content.pm.SigningInfo();
        org.robolectric.shadows.ShadowSigningInfo shadow=org.robolectric.shadow.api.Shadow.extract(apk.signingInfo);
        shadow.setSignatures(new Signature[]{new Signature(new byte[]{key})});
        return apk;
    }
    @Test public void onlyExactReleaseFromSamePublisherAccepted() throws Exception {
        Updates release=new Updates(feed().toString(),false);
        PackageInfo current=signed((byte)1),candidate=signed((byte)1);
        assertTrue(release.matches(current,candidate));
        assertFalse(release.matches(current,signed((byte)2)));
        candidate.packageName="other";
        assertFalse(release.matches(current,candidate));
        candidate.packageName=current.packageName;
        candidate.setLongVersionCode(1);
        assertFalse(release.matches(current,candidate));
    }
}
