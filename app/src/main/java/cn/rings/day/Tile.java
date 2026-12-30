package cn.rings.day;
import android.app.PendingIntent;
import android.content.Intent;
import android.service.quicksettings.TileService;
public class Tile extends TileService {
    @Override public void onClick(){
        if(isLocked()){unlockAndRun(this::launch);return;}
        launch();
    }
    private void launch(){
        Intent i=new Intent(this,Capture.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);
        if(android.os.Build.VERSION.SDK_INT>=34)
            startActivityAndCollapse(PendingIntent.getActivity(this,8,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
        else startActivityAndCollapse(i);
    }
}