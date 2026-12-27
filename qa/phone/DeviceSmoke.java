package io.vesper.cinema;
import android.graphics.*;
import android.view.*;
import java.util.concurrent.TimeUnit;
import java.io.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35,qualifiers="w392dp-h849dp-port-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
public class DeviceSmoke extends DeviceBase {
    @Test public void openHome() throws Exception {
        org.robolectric.shadows.ShadowChoreographer.setPaused(true);
        org.robolectric.shadows.ShadowChoreographer.setFrameDelay(java.time.Duration.ofMillis(16));
        RuntimeEnvironment.getApplication().getSharedPreferences("core13",0).edit().putBoolean("guide18",true).commit();
        try(var controller=Robolectric.buildActivity(NocturneActivity.class).setup()){
            v=controller.get().getWindow().getDecorView();
            for(int i=0;i<5;i++)settle();
            Thread.sleep(3700);
            settle();settle();capture("home13");
            var prefs=controller.get().getSharedPreferences("rolls",0);
            String first=prefs.getString("horizon","");
            Assert.assertTrue(first.length()>2);
            touch(.89f,.40f);
            settle();settle();Thread.sleep(2600);settle();settle();capture("roll13");
            Assert.assertNotEquals(first,prefs.getString("horizon",""));
            touch(.384f,.95f);
            settle();settle();Thread.sleep(3200);settle();capture("catalog13");
            touch(.34f,.13f);
            settle();settle();Thread.sleep(1600);settle();capture("charts13");
            touch(.73f,.21f);
            settle();settle();capture("ct13");
        }
    }
}
