package cn.rings.day;

import android.app.*;
import android.content.*;
import android.media.projection.MediaProjectionManager;
import android.os.*;
import android.widget.Toast;

public class Capture extends Activity {
    private final Handler handler=new Handler(Looper.getMainLooper());
    private boolean pending,single,complete;
    private final ResultReceiver reply=new ResultReceiver(handler){
        @Override protected void onReceiveResult(int code,Bundle data){
            if(isDestroyed()||isFinishing()||complete)return;
            complete=true;
            handler.removeCallbacksAndMessages(null);
            if(code==1)Toast.makeText(Capture.this,"已自动记账，可在通知中撤销",Toast.LENGTH_SHORT).show();
            else startActivity(new Intent(Capture.this,Main.class).putExtras(data).putExtra("page",3).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP));
            finish();
        }
    };

    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        if(state!=null){finish();return;}
        if(!ShotMode.supported()){requestProjection();return;}
        if(!ShotMode.agreed(this)){
            ShotMode.explain(this,this::requestProjection,this::finish);
            return;
        }
        single=true;pending=true;
        handler.postDelayed(()->{
            if(pending&&!isFinishing()){
                Toast.makeText(this,"未能收起面板，请返回付款页重试",Toast.LENGTH_SHORT).show();
                finish();
            }
        },6000);
    }
    private void requestProjection(){
        startActivityForResult(getSystemService(MediaProjectionManager.class).createScreenCaptureIntent(),7);
    }
    @Override public void onWindowFocusChanged(boolean focus){
        super.onWindowFocusChanged(focus);
        if(!pending||!focus)return;
        pending=false;
        // Allow the shade to collapse, then wait for a cold service binding.
        long deadline=SystemClock.uptimeMillis()+4500;
        handler.postDelayed(()->waitForService(deadline),550);
    }
    private void waitForService(long deadline){
        if(complete||isFinishing()||isDestroyed())return;
        if(!hasWindowFocus()||getSystemService(KeyguardManager.class).isKeyguardLocked()){
            finish();return;
        }
        if(!ShotMode.ready(this)){
            if(SystemClock.uptimeMillis()<deadline){
                handler.postDelayed(()->waitForService(deadline),150);
                return;
            }
            single=false;
            ShotMode.explain(this,this::requestProjection,this::finish);
            return;
        }
        handler.postDelayed(()->singleResult(new Rules.Result(0,false,"识别超时，请重试")),14000);
        SingleShot.readOnce(this::singleResult);
    }
    private void singleResult(Rules.Result r){
        if(complete||isFinishing()||isDestroyed())return;
        if(!hasWindowFocus()){finish();return;}
        handler.removeCallbacksAndMessages(null);
        Grab.deliver(this,reply,r);
    }
    @Override protected void onStop(){
        if(single&&!complete)finish();
        super.onStop();
    }
    @Override protected void onDestroy(){
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
    @Override protected void onActivityResult(int request,int code,Intent data){
        super.onActivityResult(request,code,data);
        if(code!=RESULT_OK || data==null){
            Toast.makeText(this,"已取消，未记账",Toast.LENGTH_SHORT).show();finish();return;
        }
        try{
            startForegroundService(new Intent(this,Grab.class).putExtra("proof",data).putExtra("reply",reply));
        }catch(RuntimeException e){Toast.makeText(this,"无法启动截屏，未记账",Toast.LENGTH_SHORT).show();finish();}
    }
}