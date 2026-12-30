package cn.rings.day;

import android.app.*;
import android.content.*;
import android.service.notification.*;
import java.time.*;

public class Listener extends NotificationListenerService {
    static final String WX="com.tencent.mm", ALI="com.eg.android.AlipayGphone";
    @Override public void onNotificationPosted(StatusBarNotification s){
        boolean wx=WX.equals(s.getPackageName());
        if(!wx&&!ALI.equals(s.getPackageName()))return;
        Notification n=s.getNotification();
        if((n.flags&Notification.FLAG_GROUP_SUMMARY)!=0 || n.extras==null)return;
        String title=String.valueOf(n.extras.getCharSequence(Notification.EXTRA_TITLE));
        String body=String.valueOf(n.extras.getCharSequence(Notification.EXTRA_BIG_TEXT,n.extras.getCharSequence(Notification.EXTRA_TEXT,"")));
        boolean named=wx?title.matches("微信支付|微信支付凭证|微信支付通知|微信支付扣费凭证")
                :title.matches("支付宝|支付宝支付|支付成功|付款成功|支付宝支付成功|支付宝扣款通知|支付宝扣费通知|支付宝支付凭证");
        if(!named)return;
        Rules.Result r=Rules.parse(title+"\n"+body);
        if(r.cents()<=0||(!r.clear()&&!Rules.notificationEvidence(title+"\n"+body)))return;
        String date=Instant.ofEpochMilli(s.getPostTime()).atZone(ZoneId.systemDefault()).toLocalDate().toString();
        boolean reliable=!Notification.CATEGORY_MESSAGE.equals(n.category) && !n.extras.containsKey(Notification.EXTRA_MESSAGES)
           && !n.extras.containsKey(Notification.EXTRA_CONVERSATION_TITLE)
           && n.getChannelId()!=null && n.getChannelId().toLowerCase(java.util.Locale.ROOT).matches(".*(payment|pay_success|transaction).*");
        deliver(this,r,wx?"微信支付":"支付宝",r.day()==null?date:r.day(),s.getKey()+"#"+s.getPostTime(),reliable);
    }
    static boolean enabled(Context c){return c.getSystemService(NotificationManager.class).areNotificationsEnabled();}
    static synchronized boolean deliver(Context c,Rules.Result r,String note,String date,String token,boolean trusted){
        Book b=Book.get(c);
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("receipts","记账结果和确认",NotificationManager.IMPORTANCE_DEFAULT));
        NotificationChannel channel=nm.getNotificationChannel("receipts");
        if(!enabled(c)||channel.getImportance()==NotificationManager.IMPORTANCE_NONE)return false;
        if(b.exists(token))return true;
        boolean dup=b.near(r.cents(),date);
        boolean auto=b.prefs.getBoolean("auto",false) && trusted && r.clear() && !dup;
        int key=token.hashCode()&0x3fffffff;
        Intent open=new Intent(c,Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
        Notification.Builder builder=new Notification.Builder(c,"receipts").setSmallIcon(R.drawable.scan)
          .setAutoCancel(true).setVisibility(Notification.VISIBILITY_PRIVATE);
        if(auto){
            long id=b.save(0,date,r.cents(),0,note,token);
            if(id<0)return true;
            PendingIntent undo=PendingIntent.getBroadcast(c,key,new Intent(c,Undo.class).putExtra("id",id).putExtra("key",key),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
            builder.addAction(new Notification.Action.Builder(null,"撤销",undo).build());
        } else {
            open.putExtra("amount",r.cents()).putExtra("note",note).putExtra("date",date).putExtra("token",token)
                    .putExtra("reason",r.reason()).putExtra("choices",r.choices());
        }
        builder.setContentTitle(auto?"已自动记账":dup?"可能重复 · 点击核对":"待确认 · 点击记账")
            .setContentText(note+"  ¥"+Rules.fmt(r.cents()))
            .setContentIntent(PendingIntent.getActivity(c,key,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
        nm.notify(key,builder.build());
        return true;
    }
}