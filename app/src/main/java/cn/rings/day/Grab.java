package cn.rings.day;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.hardware.display.*;
import android.media.*;
import android.media.projection.*;
import android.os.*;
import android.util.DisplayMetrics;
import android.view.WindowManager;
import com.google.mlkit.vision.common.InputImage;

public class Grab extends Service {
    private MediaProjection projection;
    private VirtualDisplay display;
    private ImageReader reader;
    private ResultReceiver reply;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private boolean grabbed,done;
    public IBinder onBind(Intent i){return null;}
    @Override public int onStartCommand(Intent i,int flags,int id){
        if(i==null||reply!=null)return START_NOT_STICKY;
        reply=i.getParcelableExtra("reply");
        try{
            NotificationManager nm=getSystemService(NotificationManager.class);
            nm.createNotificationChannel(new NotificationChannel("shot","单次截屏",NotificationManager.IMPORTANCE_LOW));
            startForeground(177,new Notification.Builder(this,"shot").setSmallIcon(R.drawable.scan).setContentTitle("正在识别本次付款").build());
            projection=getSystemService(MediaProjectionManager.class).getMediaProjection(Activity.RESULT_OK,i.getParcelableExtra("proof"));
            projection.registerCallback(new MediaProjection.Callback(){public void onStop(){if(!grabbed)fail();}},handler);
            handler.postDelayed(this::capture,700);
            handler.postDelayed(this::fail,14000);
        }catch(RuntimeException e){fail();}
        return START_NOT_STICKY;
    }
    void capture(){
        try{
            DisplayMetrics m=new DisplayMetrics();getSystemService(WindowManager.class).getDefaultDisplay().getRealMetrics(m);
            int w=m.widthPixels,h=m.heightPixels;
            reader=ImageReader.newInstance(w,h,PixelFormat.RGBA_8888,2);
            reader.setOnImageAvailableListener(source->{
                if(grabbed||done)return;
                Bitmap bmp;
                try(Image frame=source.acquireLatestImage()){
                    if(frame==null)return;
                    Image.Plane plane=frame.getPlanes()[0];
                    Bitmap full=Bitmap.createBitmap(plane.getRowStride()/plane.getPixelStride(),h,Bitmap.Config.ARGB_8888);
                    full.copyPixelsFromBuffer(plane.getBuffer());
                    bmp=Bitmap.createBitmap(full,0,0,w,h);
                    if(full!=bmp)full.recycle();
                }catch(RuntimeException e){fail();return;}
                grabbed=true;release();
                try{Ocr.scan(InputImage.fromBitmap(bmp,0),r->{bmp.recycle();finish(r);});}
                catch(RuntimeException e){bmp.recycle();fail();}
            },handler);
            display=projection.createVirtualDisplay("Receipt",w,h,m.densityDpi,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,reader.getSurface(),null,handler);
        }catch(RuntimeException e){fail();}
    }
    void release(){
        if(display!=null){display.release();display=null;}
        if(reader!=null){reader.close();reader=null;}
        if(projection!=null){projection.stop();projection=null;}
    }
    void fail(){finish(new Rules.Result(0,false,"无法读取当前页面"));}
    void finish(Rules.Result r){
        if(done)return;
        done=true;handler.removeCallbacksAndMessages(null);release();
        deliver(this,reply,r);
        stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();
    }
    static void deliver(Context context,ResultReceiver reply,Rules.Result r){
        Book b=Book.get(context);String date=java.time.LocalDate.now().toString();
        Bundle info=new Bundle();info.putLong("amount",r.cents());info.putString("note","截屏识别");info.putString("reason",r.reason());
        info.putLongArray("choices",r.choices());
        if(r.day()!=null)info.putString("date",r.day());
        boolean auto=r.clear() && b.prefs.getBoolean("auto",false) && !b.near(r.cents(),date)
            && Listener.deliver(context,r,"截屏识别",date,"screen"+System.currentTimeMillis(),true);
        if(reply!=null)reply.send(auto?1:0,info);
    }
    public void onDestroy(){done=true;handler.removeCallbacksAndMessages(null);release();super.onDestroy();}
}