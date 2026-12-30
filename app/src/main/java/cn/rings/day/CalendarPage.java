package cn.rings.day;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
import java.time.*;
import static cn.rings.day.Rules.fmt;

final class CalendarPage {
    final Main a;
    LocalDate selected;
    private Runnable removeBack;

    CalendarPage(Main activity,LocalDate day){
        a=activity;
        selected=day;
        if(Build.VERSION.SDK_INT>=33)removeBack=Back.register(a,this::close);
    }

    private static class Back {
        static Runnable register(Main a,Runnable action){
            android.window.OnBackInvokedCallback callback=action::run;
            android.window.OnBackInvokedDispatcher dispatcher=a.getOnBackInvokedDispatcher();
            dispatcher.registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,callback);
            return ()->dispatcher.unregisterOnBackInvokedCallback(callback);
        }
    }

    void close(){
        if(removeBack!=null)removeBack.run();
        a.calendar=null;
        a.render();
        a.scroll.scrollTo(0,0);
    }

    private void select(LocalDate date){
        selected=date;
        a.render();
    }

    private TextView center(String s,int size,int color,boolean bold){
        TextView t=a.text(s,size,color,bold);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private void fit(TextView t,int maxSp){
        t.setMaxLines(1);
        t.setAutoSizeTextTypeUniformWithConfiguration(8,maxSp,1,TypedValue.COMPLEX_UNIT_SP);
    }

    private TextView arrow(String label,String description,LocalDate target,boolean enabled){
        TextView t=a.button(label,Color.WHITE,0xff253e53,v->select(target));
        t.setTextSize(23);
        t.setPadding(0,0,0,0);
        t.setWidth(a.dp(42));t.setHeight(a.dp(42));
        t.setContentDescription(description);
        t.setEnabled(enabled);
        if(!enabled)t.setAlpha(.32f);
        return t;
    }

    void draw(){
        LocalDate now=LocalDate.now();
        if(selected.isAfter(now))selected=now;
        MonthSpend data=new MonthSpend(a.book,selected);
        YearMonth month=data.month;
        LinearLayout top=a.box(true,0);
        top.addView(a.button("返回",a.accent,Color.WHITE,v->close()));
        a.part(top,center("消费日历",21,a.ink,true),0);
        top.addView(a.button("今天",a.accent,0xffd8efe8,v->select(LocalDate.now())));
        a.put(a.content,top,2);

        LinearLayout summary=a.box(true,14);
        summary.setBackground(a.bg(a.navy,21));
        a.put(a.content,summary,14);
        summary.addView(arrow("‹","上个月",selected.minusMonths(1),true));
        LinearLayout totals=a.box(false,0);
        a.part(summary,totals,0);
        a.put(totals,center(month.getYear()+" 年 "+month.getMonthValue()+" 月  ·  净支出",14,0xffc6dae9,true),0);
        TextView total=center("¥"+fmt(data.total),28,Color.WHITE,true);
        fit(total,28);
        a.put(totals,total,2);
        LocalDate next=selected.plusMonths(1);
        summary.addView(arrow("›","下个月",next.isAfter(now)?now:next,month.isBefore(YearMonth.from(now))));

        LinearLayout grid=a.box(false,7);
        grid.setBackground(a.bg(Color.WHITE,20));
        a.put(a.content,grid,12);
        LinearLayout week=a.box(true,0);
        a.put(grid,week,5);
        for(String label:new String[]{"一","二","三","四","五","六","日"})
            a.part(week,center(label,13,a.muted,true),0);
        int end=data.offset+month.lengthOfMonth();
        for(int start=0;start<end;start+=7){
            LinearLayout row=a.box(true,0);
            a.put(grid,row,5);
            for(int col=0;col<7;col++){
                int n=start+col-data.offset+1;
                if(n<1||n>month.lengthOfMonth())a.part(row,new Space(a),0);
                else a.part(row,cell(month.atDay(n),now,data.daily[n]),0);
            }
        }
        a.put(a.content,center("单位为元  ·  已扣除退款，储蓄存取不计入",12,a.muted,false),9);
        LinearLayout detail=a.box(true,0);
        a.put(a.content,detail,14);
        LinearLayout title=a.box(false,0);
        a.part(detail,title,0);
        int n=selected.getDayOfMonth();
        a.put(title,a.text(month.getMonthValue()+" 月 "+n+" 日  ·  "+data.details.size()+" 笔消费",14,a.muted,true),0);
        a.put(title,a.text("¥"+fmt(data.daily[n]),23,a.ink,true),1);
        detail.addView(a.button("＋ 记一笔",Color.WHITE,a.accent,v->
            a.entry(null,0,0,"",selected.toString(),null,null)));
        if(data.details.isEmpty())a.put(a.content,a.text("这一天没有消费记录",14,a.muted,false),12);
        for(Book.Row r:data.details)a.addRow(a.content,r);
    }

    private View cell(LocalDate date,LocalDate now,long cents){
        boolean active=date.equals(selected),future=date.isAfter(now);
        LinearLayout day=a.box(false,0);
        day.setGravity(Gravity.CENTER);
        day.setMinimumHeight(a.dp(48));
        if(active)day.setBackground(a.bg(a.accent,13));
        else if(date.equals(now)){
            GradientDrawable outline=a.bg(0xffe7f6f1,13);
            outline.setStroke(a.dp(1),a.accent);
            day.setBackground(outline);
        }
        TextView number=center(""+date.getDayOfMonth(),15,active?Color.WHITE:future?0xffafbdc5:a.ink,true);
        a.put(day,number,0);
        String amount=fmt(cents);
        if(amount.length()>8)amount=fmt(Math.round(cents/10000.0))+"万";
        TextView sum=center(future?"":cents==0?"—":amount,12,
                active?Color.WHITE:cents==0?0xffa1b3bc:a.accent,cents>0);
        fit(sum,12);
        sum.setHeight(a.dp(18));
        a.put(day,sum,1);
        day.setSelected(active);
        day.setContentDescription(date+(future?"":", 支出"+fmt(cents)+"元"));
        if(!future)day.setOnClickListener(v->select(date));
        return day;
    }
}