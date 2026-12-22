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
@Config(sdk=35,qualifiers="w960dp-h540dp-land-television-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
public class TvSmoke {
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

    void press(int code) throws Exception {
        boolean hit=v.dispatchKeyEvent(new KeyEvent(0,code));
        boolean up=v.dispatchKeyEvent(new KeyEvent(1,code));settle();
        System.out.println("focus17 "+code+" consumed="+hit+"/"+up+" touch="+v.isInTouchMode()+" focus="+v.hasFocus()+" win="+v.hasWindowFocus()+" offer="+Core.INSTANCE.getOffer());
    }
    String post(String op,String secret,String path) throws Exception {
        String host=Link.INSTANCE.getAddress();
        String[] parts=host.split(":");
        try(java.net.Socket s=new java.net.Socket(parts[0],Integer.parseInt(parts[1]))){
            s.setSoTimeout(4200);
            OutputStream out=s.getOutputStream();
            byte[] data=op.getBytes("UTF-8");
            out.write(("POST /"+path+" HTTP/1.1\r\nHost: "+host+"\r\nX-Vesper: "+secret+"\r\nContent-Length: "+data.length+"\r\n\r\n").getBytes("UTF-8"));
            out.write(data);
            out.flush();
            return new String(s.getInputStream().readAllBytes(),"UTF-8");
        }
    }
    void verifyLink(android.content.Context c) throws Exception{
        Link l=Link.INSTANCE;
        l.open(c);
        Assert.assertFalse(l.getIssue(),l.getAddress().isBlank());
        String req="{\"op\":\"state\"}";
        Assert.assertTrue(post(req,l.getMaster(),"control").contains("\"owner\":true"));
        Assert.assertTrue(post(req,l.getGuest(),"control").contains("\"owner\":false"));
        Assert.assertTrue(post(req,"abc","control").contains("403"));
        Assert.assertTrue(post(req,l.getGuest(),"install").contains("403"));
        String pair=l.getAddress()+":"+l.getMaster();
        var live=ConnectKt.send14(pair,new org.json.JSONObject(req),null,false);
        Assert.assertTrue(live.getBoolean("owner")&&live.getBoolean("relay"));
        var currentPackage=c.getPackageManager().getPackageInfo(c.getPackageName(),0);
        Assert.assertEquals(currentPackage.versionCode,live.getInt("code"));
        Assert.assertEquals(currentPackage.versionName,live.getString("version"));
        Assert.assertTrue(Signal18Kt.probe18(pair).getMbps()>0);
        var party=ConnectKt.send14(l.getAddress()+":"+l.getGuest(),new org.json.JSONObject(req),null,true);
        Assert.assertFalse(party.getBoolean("owner"));
        Assert.assertFalse(party.has("report"));
        Nearby18 nearby=Nearby18.INSTANCE;
        nearby.start();
        String code=nearby.getPin();
        var mark=new java.util.concurrent.atomic.AtomicReference<String>();
        var join=java.util.concurrent.CompletableFuture.supplyAsync(()->nearby.request(l.getAddress(),code,fp->{mark.set(fp);return kotlin.Unit.INSTANCE;}));
        for(int i=0;i<180 && nearby.getCheck().isEmpty()&&!join.isDone();i++)Thread.sleep(40);
        if(join.isCompletedExceptionally())join.get();
        Assert.assertFalse(nearby.getCheck().isEmpty());
        Assert.assertEquals(nearby.getCheck(),mark.get());
        nearby.answer(true);
        Assert.assertTrue(pair.equals(join.get(7,TimeUnit.SECONDS)));
        Assert.assertTrue(nearby.getPin().isEmpty());
        var sync=ConnectKt.send14(pair,LinkKt.packSync(c).put("op","sync"),null,false);
        Assert.assertTrue(sync.has("saved")&&sync.has("history"));
        System.out.println("CONNECT encrypted state and sync verified");
        l.getGame().begin(java.util.List.of("Матрица","Титаник"));
        String cast=new org.json.JSONObject().put("op","vote").put("round",l.getGame().getUid()).put("side",1).toString();
        Assert.assertTrue(post(cast,l.getGuest(),"control").contains("\"counts\":[0,1]"));
        Assert.assertTrue(post(cast,l.getGuest(),"control").contains("\"counts\":[0,1]"));
        System.out.println("LINK guest, voting, isolation verified");
        l.close();
    }
    void verifyCore(android.content.Context c)throws Exception {
        android.content.pm.PackageManager pm=c.getPackageManager();
        var shadow=Shadows.shadowOf(pm);
        android.content.pm.PackageInfo current=shadow.getInternalMutablePackageInfo(c.getPackageName());
        current.signatures=new android.content.pm.Signature[]{new android.content.pm.Signature("aabbeeff")};
        var method=Core.class.getDeclaredMethod("verify",android.content.Context.class,File.class,Integer.class);
        method.setAccessible(true);
        var f=new File(c.getCacheDir(),"archive.apk");
        for(int i=0;i<4;i++){
            android.content.pm.PackageInfo a=new android.content.pm.PackageInfo();
            a.packageName=i==1?"io.vesper.cinema.tv":current.packageName;
            a.versionCode=current.versionCode+(i==2?0:1);
            a.signatures=i==3?new android.content.pm.Signature[]{new android.content.pm.Signature("11223344")}:current.signatures;
            shadow.setPackageArchiveInfo(f.getPath(),a);
            try{method.invoke(Core.INSTANCE,c,f,null);Assert.assertEquals(0,i);}
            catch(java.lang.reflect.InvocationTargetException exc){System.out.println("CORE "+i+" "+exc.getCause());Assert.assertTrue(i>0&&exc.getCause() instanceof IllegalArgumentException);}
        }
    }
    @Test public void openHome() throws Exception {
        org.robolectric.shadows.ShadowChoreographer.setPaused(true);
        org.robolectric.shadows.ShadowChoreographer.setFrameDelay(java.time.Duration.ofMillis(16));
        org.robolectric.RuntimeEnvironment.getApplication().getSharedPreferences("trinity",0).edit().putString("layout","tv").commit();
        RuntimeEnvironment.getApplication().getSharedPreferences("core13",0).edit().putBoolean("guide18",true).commit();
        try(var controller=Robolectric.buildActivity(EventHorizon.class).setup()){
            v=controller.get().getWindow().getDecorView();
            for(int i=0;i<5;i++)settle();
            Thread.sleep(3600);
            controller.windowFocusChanged(true);
            capture("tvInitial17");
            for(int t=0;t<12 && !v.hasFocus();t++){settle();v.draw(new Canvas());}
            Assert.assertTrue("Initial TV focus after launcher handoff",v.hasFocus());
            settle();settle();capture("tv13");
            press(20);press(22);press(22);settle();capture("focus13");
            var prefs=controller.get().getSharedPreferences("rolls",0);
            String first=prefs.getString("horizon","");
            press(23);settle();capture("after13");
            System.out.println("Changed by DPAD "+(!first.equals(prefs.getString("horizon",""))));
            Assert.assertNotEquals(first,prefs.getString("horizon",""));
            Thread.sleep(2500);settle();capture("after13");
            press(22);press(23);settle();for(int f=0;f<10;f++){settle();Thread.sleep(900);}capture("duel13");press(23);settle();press(23);settle();press(23);settle();press(23);settle();press(23);settle();press(23);settle();press(23);settle();capture("winner13");press(23);settle();for(int f=0;f<7;f++){settle();Thread.sleep(1550);}capture("tvdetails13");
            verifyLink(controller.get());
            verifyCore(controller.get());
        }
    }
}
