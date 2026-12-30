package cn.rings.day;

import android.app.*;
import android.content.*;
import android.os.Build;
import android.provider.Settings;
import android.widget.Toast;

final class ShotMode {
    private static final String CONSENT="single_shot_disclosure";
    static boolean supported(){return Build.VERSION.SDK_INT>=30;}
    static boolean agreed(Context c){return Book.get(c).prefs.getBoolean(CONSENT,false);}
    static boolean ready(Context c){
        return supported() && agreed(c) && SingleShot.available();
    }

    // The system can have this component enabled before its binder is connected.
    static boolean enabled(Context c){
        if(!supported())return false;
        if(SingleShot.available())return true;
        try{
            String list=Settings.Secure.getString(c.getContentResolver(),Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            return listed(list,new ComponentName(c,SingleShot.class));
        }catch(SecurityException unavailable){return false;}
    }
    static boolean listed(String list,ComponentName target){
        if(list==null)return false;
        for(String name:list.split(":"))
            if(target.equals(ComponentName.unflattenFromString(name)))return true;
        return false;
    }
    static String status(Context c){
        if(ready(c))return "一键截屏已连接 · 管理";
        if(enabled(c))return agreed(c)?"服务已开启，尚未连接 · 查看":"服务已开启 · 确认单次截屏";
        return "开启一键截屏 · 免每次共享";
    }
    static void openSettings(Activity a) {
        try{a.startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));}
        catch(ActivityNotFoundException|SecurityException e) {
            Toast.makeText(a,"请在系统设置的无障碍服务里找到「三环记账 · 单次截屏」",Toast.LENGTH_LONG).show();
        }
    }

    static void explain(Activity a, Runnable justOnce, Runnable leave) {
        boolean active=enabled(a), on=ready(a);
        boolean reconnect=active && agreed(a) && !on;
        String title=on?"单次截屏已连接":reconnect?"服务已开启，尚未连接":active?"确认单次截屏":"一键截屏记账";
        String message=reconnect
                ?"系统开关已经打开，但手机还没有连接截屏服务，本次未截屏。请先返回付款页重试。若仍未连接，在系统无障碍设置里把「三环记账 · 单次截屏」关闭后再开启。"
                :(active?"系统已开启「三环记账 · 单次截屏」。":"开启系统无障碍服务「三环记账 · 单次截屏」后，点「识别记账」即可截屏。")
                +"\n\n这项权限允许截取屏幕，可能包含敏感信息。仅在你点快捷开关时截一帧，在本机识别付款金额和日期，不保存或上传截图，不监听操作。请避开密码和验证码页面。\n\n可随时在系统无障碍设置中关闭。";
        AlertDialog.Builder dialog=new AlertDialog.Builder(a,android.R.style.Theme_Material_Light_Dialog_Alert)
            .setTitle(title).setMessage(message)
            .setOnCancelListener(d->leave.run())
            .setNegativeButton("取消",(d,w)->leave.run())
            .setPositiveButton(on||reconnect?"管理服务":active?"同意单次截屏":"同意并去开启",(d,w)->{
                Book.get(a).prefs.edit().putBoolean(CONSENT,true).apply();
                if(on||reconnect||!enabled(a))openSettings(a);
                else Toast.makeText(a,"已确认，请回到付款页再点识别记账",Toast.LENGTH_LONG).show();
                leave.run();
            });
        if(justOnce!=null && !active)dialog.setNeutralButton("本次共享屏幕",(d,w)->justOnce.run());
        dialog.show();
    }
}