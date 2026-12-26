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
abstract class DeviceBase {
    View v;
    void settle() throws Exception {
        for(int i=0;i<9;i++){
            Thread.sleep(25);
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(33,TimeUnit.MILLISECONDS);
        }
    }
    void capture(String name) throws Exception {
        settle();
        Assert.assertTrue(v.getWidth()>300 && v.getHeight()>600);
        Bitmap bmp=Bitmap.createBitmap(v.getWidth(),v.getHeight(),Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(bmp));
        try(FileOutputStream s=new FileOutputStream("build/device-"+name+".png")){
            bmp.compress(Bitmap.CompressFormat.PNG,100,s);
        }
        bmp.recycle();
    }
    void touch(float x,float y) throws Exception {
        long t=android.os.SystemClock.uptimeMillis();
        for(int i=0;i<=1;i++) {
            MotionEvent event=MotionEvent.obtain(t,t+i*65,i,x*v.getWidth(),y*v.getHeight(),0);
            v.dispatchTouchEvent(event);
            event.recycle();
        }
    }
    void tablet(String name,int w,int h) throws Exception {
        org.robolectric.shadows.ShadowChoreographer.setPaused(true);
        org.robolectric.shadows.ShadowChoreographer.setFrameDelay(java.time.Duration.ofMillis(16));
        RuntimeEnvironment.getApplication().getSharedPreferences("core13",0).edit().putBoolean("guide18",true).commit();
        try(var controller=Robolectric.buildActivity(NocturneActivity.class).setup()){
            v=controller.get().getWindow().getDecorView();
            for(int i=0;i<6;i++)settle();
            for(int i=0;i<32 && controller.get().getSharedPreferences("rolls",0).getString("horizon","").length()<2;i++)settle();
            Assert.assertTrue(controller.get().getSharedPreferences("rolls",0).getString("horizon","").length()>1);
            Thread.sleep(5200);settle();settle();capture(name);
            Assert.assertEquals(w,v.getWidth());
            Assert.assertEquals(h,v.getHeight());
            touch(42f/w,200f/h);
            settle();settle();Thread.sleep(4300);settle();capture(name+"catalog");
            touch(160f/w,435f/h);
            settle();settle();Thread.sleep(3100);for(int s=0;s<6;s++)settle();capture(name+"film");
        }
    }
}
