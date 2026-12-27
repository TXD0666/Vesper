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
public class DeviceSmokeWide extends DeviceBase {
    @Test @Config(qualifiers="w1280dp-h800dp-land-mdpi")
    public void wide() throws Exception { tablet("wide16",1280,800); }
}