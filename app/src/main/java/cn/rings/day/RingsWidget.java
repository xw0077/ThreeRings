package cn.rings.day;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.graphics.*;
import android.widget.*;

public class RingsWidget extends AppWidgetProvider {
    static final int[] colors={0xff77baff,0xff50dec0,0xffffca66};
    static final String[] titles={"今日剩余","本月剩余","储蓄进度"};
    static Bitmap draw(int i,long value,long limit,long carry){
        long capacity=limit+(i==0?carry:0);
        Bitmap b=Bitmap.createBitmap(330,382,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(b);Paint p=new Paint(3);
        boolean over=i<2 && value<0 && limit>0;
        p.setStrokeWidth(22);p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(0xff304557);c.drawCircle(165,164,138,p);
        p.setColor(over?0xffff9088:colors[i]);
        if(capacity>0)c.drawArc(27,26,303,302,-90,Math.min(1f,Math.max(0f,value/(float)capacity))*360,false,p);
        p.setStyle(Paint.Style.FILL);p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(35);p.setTypeface(Typeface.DEFAULT_BOLD);
        c.drawText(over?"超支":titles[i],165,143,p);
        p.setTextSize(54);p.setColor(Color.WHITE);
        String amount=limit==0 && i<2?"待设置":"¥"+Rules.fmt(Math.abs(value));
        if(p.measureText(amount)>235)p.setTextSize(54*235/p.measureText(amount));
        c.drawText(amount,165,206,p);
        p.setColor(0xffc4d8e4);p.setTextSize(34);p.setTypeface(Typeface.DEFAULT);
        String info=limit>0?(i==2?"目标 ":i==0?"可用 ":"预算 ")+"¥"+Rules.fmt(capacity):"点此设置";
        if(p.measureText(info)>315)p.setTextSize(34*315/p.measureText(info));
        c.drawText(info,165,363,p);return b;
    }
    // One row keeps both the amount and the short label inside each ring.
    static Bitmap compact(int i, long value, long limit,long carry) {
        long capacity=limit+(i==0?carry:0);
        Bitmap b=Bitmap.createBitmap(240,240,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(b);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        boolean over=i<2 && value<0 && limit>0;
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(16); p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(0xff34495e); c.drawCircle(120,120,109,p);
        p.setColor(over?0xffff9088:colors[i]);
        if(capacity>0 && value>0)c.drawArc(11,11,229,229,-90,360*Math.min(1f,value/(float)capacity),false,p);
        p.setStyle(Paint.Style.FILL);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setTextSize(43);
        String label=i==2?"已存":over?(i==0?"日超支":"月超支"):(i==0?"今日":"本月");
        c.drawText(label,120,103,p);
        String amount=limit==0 && i<2?"设置":Rules.fmt(Math.abs(value));
        p.setColor(Color.WHITE);
        p.setTextSize(60);
        if(p.measureText(amount)>172)p.setTextSize(60*172/p.measureText(amount));
        c.drawText(amount,120,143-(p.ascent()+p.descent())/2,p);
        return b;
    }
    static int count(Context c){
        return AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c,RingsWidget.class)).length;
    }
    static RemoteViews views(Context c,boolean small,Book.Balance balance){
        long[] values=balance.remaining(),limits=balance.limits();
        RemoteViews rv=new RemoteViews(c.getPackageName(),small?R.layout.rings_small:R.layout.rings);
        int[] ids={R.id.today,R.id.month,R.id.goal,R.id.add};
        for(int i=0;i<4;i++){
            if(i<3){
                rv.setImageViewBitmap(ids[i],small?compact(i,values[i],limits[i],balance.carry()):draw(i,values[i],limits[i],balance.carry()));
                rv.setContentDescription(ids[i],titles[i]+(limits[i]==0?"待设置":Rules.fmt(values[i])+"元"));
            }
            Intent open=new Intent(c,Main.class).putExtra("page",i).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
            rv.setOnClickPendingIntent(ids[i],PendingIntent.getActivity(c,i,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
        }
        return rv;
    }
    @Override public void onReceive(Context c,Intent intent){
        if(Intent.ACTION_MY_PACKAGE_REPLACED.equals(intent.getAction()))Book.get(c);
        update(c);
        if("cn.rings.day.PINNED".equals(intent.getAction()) && count(c)>0)
            Toast.makeText(c,"三环已添加到桌面",Toast.LENGTH_SHORT).show();
    }
    static void update(Context c){
        AppWidgetManager w=AppWidgetManager.getInstance(c);
        int[] widgets=w.getAppWidgetIds(new ComponentName(c,RingsWidget.class));
        if(widgets.length==0)return;
        Book book=Book.get(c);
        Book.Balance balance=book.balance();
        RemoteViews small=null,shortRow=null,large=null;
        for(int id:widgets){
            android.os.Bundle opts=w.getAppWidgetOptions(id);
            // Min height on a phone usually refers to landscape. Use the current orientation.
            boolean land=c.getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE;
            int h=opts.getInt(land?AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT:AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,0);
            int width=opts.getInt(land?AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH:AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,0);
            if(h>=115 && width>=205){
                if(large==null)large=views(c,false,balance);
                w.updateAppWidget(id,large);
            }else if(h>0 && h<Math.max(60,width/3+10)){
                // Low cells need the full height for the rings and a gap beside the plus.
                if(shortRow==null){
                    shortRow=views(c,true,balance);
                    float density=c.getResources().getDisplayMetrics().density;
                    shortRow.setViewPadding(R.id.compact_row,Math.round(density),0,Math.round(15*density),0);
                }
                w.updateAppWidget(id,shortRow);
            }else{
                if(small==null)small=views(c,true,balance);
                w.updateAppWidget(id,small);
            }
        }
    }
}