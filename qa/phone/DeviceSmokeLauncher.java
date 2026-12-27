package io.vesper.cinema;
import android.content.*;
import android.content.pm.PackageManager;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35,qualifiers="w960dp-h540dp-land-television-xhdpi")
@LooperMode(LooperMode.Mode.PAUSED)
public class DeviceSmokeLauncher {
    @Test public void sameApkRoutesTv(){
        Context c=RuntimeEnvironment.getApplication();
        Assert.assertEquals("io.vesper.cinema",c.getPackageName());
        for(String category:new String[]{Intent.CATEGORY_LAUNCHER,Intent.CATEGORY_LEANBACK_LAUNCHER}){
            Intent i=new Intent(Intent.ACTION_MAIN).addCategory(category).setPackage(c.getPackageName());
            Assert.assertEquals(1,c.getPackageManager().queryIntentActivities(i,0).size());
        }
        Assert.assertTrue(TrinityKt.isTv(c));
        try(var controller=Robolectric.buildActivity(NocturneActivity.class).create()){
            Assert.assertTrue(controller.get().isFinishing());
            Intent i=Shadows.shadowOf(controller.get()).getNextStartedActivity();
            Assert.assertEquals(EventHorizon.class.getName(),i.getComponent().getClassName());
        }
        c.getSharedPreferences("trinity",0).edit().putString("layout","phone").commit();
        Assert.assertFalse(TrinityKt.isTv(c));
    }
}
