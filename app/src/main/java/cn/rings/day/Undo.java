package cn.rings.day;
import android.content.*;
import android.app.NotificationManager;
public class Undo extends BroadcastReceiver {
    public void onReceive(Context c,Intent i){
        Book.get(c).remove(i.getLongExtra("id",-1));
        c.getSystemService(NotificationManager.class).cancel(i.getIntExtra("key",-1));
    }
}