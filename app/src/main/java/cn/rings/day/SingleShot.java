package cn.rings.day;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.graphics.Bitmap;
import android.hardware.HardwareBuffer;
import android.view.Display;
import android.view.accessibility.AccessibilityEvent;
import com.google.mlkit.vision.common.InputImage;
import java.util.function.Consumer;

// No events, UI tree access, gesture injection, or background polling. The non-exported
// capture activity asks the bound service for one frame after a user taps the tile.
@android.annotation.TargetApi(30)
public final class SingleShot extends AccessibilityService {
    private static volatile SingleShot connected;
    @Override protected void onServiceConnected(){
        super.onServiceConnected();
        connected=this;
        sendBroadcast(new Intent("cn.rings.day.SHOT_STATE").setPackage(getPackageName()));
    }
    @Override public boolean onUnbind(Intent i){
        if(connected==this){
            connected=null;
            sendBroadcast(new Intent("cn.rings.day.SHOT_STATE").setPackage(getPackageName()));
        }
        return super.onUnbind(i);
    }
    @Override public void onDestroy(){
        if(connected==this)connected=null;
        super.onDestroy();
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent ignored){}
    @Override public void onInterrupt(){}
    static boolean available(){return connected!=null;}

    static void readOnce(Consumer<Rules.Result> done) {
        SingleShot service=connected;
        Rules.Result error=new Rules.Result(0,false,"无法截取当前画面。请检查服务状态，或手动输入");
        if(service==null){done.accept(error);return;}
        try {
            service.takeScreenshot(Display.DEFAULT_DISPLAY,service.getMainExecutor(),new TakeScreenshotCallback(){
                @Override public void onFailure(int code){
                    if(code==ERROR_TAKE_SCREENSHOT_INTERVAL_TIME_SHORT){
                        done.accept(new Rules.Result(0,false,"两次截屏间隔过短，请稍后重试"));
                    }else done.accept(error);
                }
                @Override public void onSuccess(ScreenshotResult frame){
                    Bitmap pixels;
                    try(HardwareBuffer buffer=frame.getHardwareBuffer()){
                        Bitmap image=Bitmap.wrapHardwareBuffer(buffer,frame.getColorSpace());
                        if(image==null){done.accept(error);return;}
                        try{pixels=image.copy(Bitmap.Config.ARGB_8888,false);}
                        finally{image.recycle();}
                    }catch(RuntimeException e){done.accept(error);return;}
                    if(pixels==null){done.accept(error);return;}
                    try{
                        Ocr.scan(InputImage.fromBitmap(pixels,0),result->{
                            pixels.recycle();
                            done.accept(result);
                        });
                    }catch(RuntimeException e){pixels.recycle();done.accept(error);}
                }
            });
        }catch(RuntimeException e){done.accept(error);}
    }
}