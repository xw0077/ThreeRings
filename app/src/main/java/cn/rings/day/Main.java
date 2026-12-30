package cn.rings.day;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import android.provider.Settings;
import java.time.*;
import java.util.*;
import com.google.mlkit.vision.common.InputImage;
import static cn.rings.day.Rules.fmt;

public class Main extends Activity {
    Book book;
    LinearLayout content,hero,list;
    ScrollView scroll;
    YearMonth month=YearMonth.now();
    boolean today;
    CalendarPage calendar;
    TextView shotSettings;
    int navy=0xff122538,ink=0xff162d40,muted=0xff577083,accent=0xff06695c,paper=0xfff1f5f6;
    final BroadcastReceiver refresh=new BroadcastReceiver(){public void onReceive(Context c,Intent i){
        if("cn.rings.day.SHOT_STATE".equals(i.getAction()))showShotState();else render();
    }};
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    GradientDrawable bg(int color,int rad){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(rad));return d;}
    LinearLayout box(boolean row,int pad){
        LinearLayout b=new LinearLayout(this);b.setOrientation(row?0:1);b.setPadding(dp(pad),dp(pad),dp(pad),dp(pad));b.setGravity(Gravity.CENTER_VERTICAL);return b;
    }
    TextView text(String s,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);return t;
    }
    TextView button(String s,int fg,int fill,View.OnClickListener click){
        TextView b=text(s,15,fg,true);b.setGravity(Gravity.CENTER);
        b.setBackground(bg(fill,16));b.setPadding(dp(10),dp(13),dp(10),dp(13));b.setOnClickListener(click);return b;
    }
    void put(LinearLayout parent,View v,int gap){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(gap);parent.addView(v,lp);
    }
    void part(LinearLayout parent,View v,int gap){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.leftMargin=dp(gap);parent.addView(v,lp);
    }
    void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_SHORT).show();}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);book=Book.get(this);
        scroll=new ScrollView(this);scroll.setBackgroundColor(paper);content=box(false,18);
        scroll.addView(content);setContentView(scroll);
        getWindow().setStatusBarColor(navy);getWindow().setNavigationBarColor(navy);
        if(Build.VERSION.SDK_INT>=35)getWindow().getInsetsController().setSystemBarsAppearance(8|16,8|16);
        if(Build.VERSION.SDK_INT>=35)scroll.setOnApplyWindowInsetsListener((v,i)->{
            Insets z=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
            v.setPadding(z.left,z.top,z.right,z.bottom);return i;
        });
        IntentFilter f=new IntentFilter("cn.rings.day.REFRESH");
        f.addAction("cn.rings.day.SHOT_STATE");
        f.addAction(Intent.ACTION_DATE_CHANGED);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        if(Build.VERSION.SDK_INT>=33)registerReceiver(refresh,f,RECEIVER_NOT_EXPORTED);else registerReceiver(refresh,f);
        Intent i=getIntent();int page=i.getIntExtra("page",-1);
        today=page==0;
        if(state!=null && state.containsKey("selectedDay"))
            calendar=new CalendarPage(this,LocalDate.parse(state.getString("selectedDay")));
        render();
        if(state!=null)return;
        if(Intent.ACTION_APPLICATION_PREFERENCES.equals(i.getAction())){settings();return;}
        if(Intent.ACTION_SEND.equals(i.getAction())){share(i);return;}
        if(i.hasExtra("amount")||page==3){
            String date=i.getStringExtra("date");try{LocalDate.parse(date);}catch(Exception e){date=LocalDate.now().toString();}
            String key=i.getStringExtra("token");if(book.exists(key)){toast("已经记过这笔");return;}
            entry(null,0,i.getLongExtra("amount",0),i.getStringExtra("note"),date,key,i.getStringExtra("reason"),i.getLongArrayExtra("choices"));
        }else if(page>=0&&page<3&&book.limits()[page]==0)settings();
        else if(page==2)savings();
    }
    void share(Intent i){
        android.net.Uri uri=i.getParcelableExtra(Intent.EXTRA_STREAM);
        if(uri==null||!"content".equals(uri.getScheme())){toast("无法打开图片");return;}
        toast("正在本地识别");
        new Thread(()->{
            try{
                InputImage img=InputImage.fromFilePath(this,uri);
                runOnUiThread(()->Ocr.scan(img,r->{
                    if(!isFinishing()&&!isDestroyed())entry(null,0,r.cents(),"图片识别",r.day()==null?LocalDate.now().toString():r.day(),null,r.reason(),r.choices());
                }));
            }catch(Exception e){runOnUiThread(()->toast("图片读取失败，未记账"));}
        }).start();
    }
    void showShotState(){
        if(shotSettings!=null)shotSettings.setText(ShotMode.status(this));
    }
    public void onResume(){super.onResume();showShotState();render();RingsWidget.update(this);}
    public void onDestroy(){unregisterReceiver(refresh);super.onDestroy();}
    @Override protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);
        if(calendar!=null)out.putString("selectedDay",calendar.selected.toString());
    }
    @Override public void onBackPressed(){
        if(calendar!=null)calendar.close();else super.onBackPressed();
    }
    void render(){
        content.removeAllViews();
        if(calendar!=null){calendar.draw();return;}
        LinearLayout top=box(true,0);part(top,text("三环记账",25,ink,true),0);
        top.addView(button("日历",Color.WHITE,accent,v->{
            LocalDate start=today||month.equals(YearMonth.now())?LocalDate.now():month.atEndOfMonth();
            calendar=new CalendarPage(this,start);
            render();scroll.scrollTo(0,0);
        }));
        top.addView(new Space(this),dp(8),1);
        top.addView(button("设置",accent,Color.WHITE,v->settings()));put(content,top,2);
        hero=box(false,14);hero.setBackground(bg(navy,25));put(content,hero,16);
        LocalDate date=LocalDate.now();
        put(hero,text(date.getMonthValue()+" 月 "+date.getDayOfMonth()+" 日     /     "+(book.stars())+" 颗守约星",14,0xffc6dae9,true),0);
        Book.Balance balance=book.balance(date);
        long[] val=balance.remaining(),lim=balance.limits();
        LinearLayout tracks=box(true,0);put(hero,tracks,14);
        for(int i=0;i<3;i++){
            final int j=i;ImageView ring=new ImageView(this);
            ring.setAdjustViewBounds(true);ring.setImageBitmap(RingsWidget.draw(i,val[i],lim[i],balance.carry()));
            ring.setContentDescription(RingsWidget.titles[i]+fmt(val[i])+"元");
            ring.setOnClickListener(v->{if(lim[j]==0)settings();else if(j==2)savings();else {today=j==0;month=YearMonth.now();render();}});
            part(tracks,ring,2);
        }
        if(lim[0]>0){
            long carry=balance.carry();
            String change=(carry<0?"−":carry>0?"+":"")+"¥"+fmt(Math.abs(carry));
            put(hero,text("每日基础 ¥"+fmt(lim[0])+"    ·    昨日结转 "+change,13,
                carry<0?0xffffaba4:0xffbce4f5,true),12);
        }
        int badges=lim[2]>0?(int)Math.min(4,val[2]*4/lim[2]):0;
        String marks="";for(int i=0;i<4;i++)marks+=i<badges?"◆ ":"◇ ";
        put(hero,text(lim[2]==0?"轻点圆环，设置你的第一份预算":marks+"  "+(val[2]>=lim[2]?"储蓄目标已达成！":"离目标还差 ¥"+fmt(lim[2]-val[2])),14,0xffffdc93,true),16);
        LinearLayout actions=box(true,0);put(content,actions,14);
        part(actions,button("＋  记一笔",Color.WHITE,accent,v->fresh(0)),0);
        part(actions,button("储蓄存取",accent,0xffd8efe8,v->savings()),10);
        if(lim[0]==0||lim[1]==0||lim[2]==0)put(content,button("设置每日、每月和储蓄额度 →",accent,Color.WHITE,v->settings()),12);
        LinearLayout nav=box(true,0);put(content,nav,17);
        nav.addView(button("‹",ink,Color.WHITE,v->{today=false;month=month.minusMonths(1);render();}));
        TextView label=button(today?"今天的账单  ·  查看本月":month.getYear()+" 年 "+month.getMonthValue()+" 月  ·  查看今天",ink,paper,v->{today=!today;month=YearMonth.now();render();});part(nav,label,0);
        nav.addView(button("›",ink,Color.WHITE,v->{if(month.isBefore(YearMonth.now())){month=month.plusMonths(1);render();}}));
        list=box(false,0);put(content,list,4);
        for(Book.Row r:book.rows(today?date.toString():month.toString())){
            addRow(list,r);
        }
        if(list.getChildCount()==0)put(list,text("还没有记录。记下第一笔，看看圆环的变化。",14,muted,false),16);
        put(content,text("有消费且未超出当天可用额度，每天可得一颗星。\n点击账单可修改、退款或撤销。",13,muted,false),22);
    }
    void addRow(LinearLayout list,Book.Row r){
        LinearLayout row=box(true,15);row.setBackground(bg(Color.WHITE,16));put(list,row,8);
        String title=r.note().isEmpty()?(r.kind()==0?"日常消费":r.value()>0?"存入":"取出"):r.note();
        LinearLayout desc=box(false,0);part(row,desc,0);
        put(desc,text(title,16,ink,true),0);
        put(desc,text(r.day().substring(5).replace("-"," / ")+"    "+(r.kind()==0?"支出":"储蓄")+(r.refund()>0?"   已退 ¥"+fmt(r.refund()):""),12,muted,false),5);
        row.addView(text((r.kind()==1&&r.value()>0?"+":"−")+"¥"+fmt(Math.abs(r.value()-r.refund())),18,r.kind()==0?ink:accent,true));
        row.setOnClickListener(v->options(r));
    }
    void savings(){
        new AlertDialog.Builder(this).setTitle("已存 ¥"+fmt(book.current()[2])).setItems(new String[]{"存入一笔","取出一笔","调整目标"},(d,k)->{if(k==2)settings();else fresh(k+1);}).show();
    }
    void fresh(int kind){entry(null,kind,0,"",LocalDate.now().toString(),null,null);}
    EditText field(LinearLayout p,String hint,String value,boolean money){
        EditText e=new EditText(this);e.setHint(hint);e.setText(value);e.setSingleLine();
        if(money)e.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(money?11:60)});put(p,e,3);return e;
    }
    AlertDialog dialog(String title,LinearLayout body,String action){
        ScrollView sc=new ScrollView(this);sc.addView(body);
        AlertDialog d=new AlertDialog.Builder(this).setTitle(title).setView(sc).setNegativeButton("取消",null).setPositiveButton(action,null).create();
        d.show();return d;
    }
    void entry(Book.Row row,int kind,long amount,String note,String date,String token,String reason,long... choices){
        LinearLayout p=box(false,19);
        if(reason!=null)put(p,text(reason,14,accent,true),0);
        EditText value=field(p,"金额（元）",amount>0?fmt(amount):"",true);
        if(choices!=null && choices.length>1){
            LinearLayout options=box(true,0);
            HorizontalScrollView wrap=new HorizontalScrollView(this);
            wrap.addView(options);
            for(int index=0; index<Math.min(6,choices.length); index++){
                long cents=choices[index];
                if(cents<=0 || cents>9999999999L)continue;
                String label=fmt(cents);
                TextView chip=button("¥"+label,accent,0xffd8efe8,v->{
                    value.setText(label);
                    value.setSelection(label.length());
                    value.setError(null);
                });
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);
                lp.rightMargin=dp(7);
                options.addView(chip,lp);
            }
            put(p,wrap,5);
        }
        EditText desc=field(p,"备注（选填）",note==null?"":note,false);
        TextView when=button(date,ink,paper,v->{
            LocalDate day=LocalDate.parse(((TextView)v).getText());
            DatePickerDialog d=new DatePickerDialog(this,(picker,y,m,n)->((TextView)v).setText(LocalDate.of(y,m+1,n).toString()),day.getYear(),day.getMonthValue()-1,day.getDayOfMonth());
            d.getDatePicker().setMaxDate(System.currentTimeMillis());d.show();
        });put(p,when,8);
        AlertDialog d=dialog((row==null?"新增":"修改")+new String[]{"消费","存入","取出"}[kind],p,reason==null?"保存":"确认记账");
        d.getButton(-1).setOnClickListener(v->{
            long a=Rules.money(value.getText().toString());
            if(a<=0 || (row!=null&&row.refund()>a)){value.setError("请填有效金额，不能低于已退款额");return;}
            long signed=kind==2?-a:a;
            if(kind>0&&book.current()[2]+signed-(row==null?0:row.value())<0){value.setError("储蓄余额不足");return;}
            String day=when.getText().toString();
            Runnable save=()->{
                long saved=book.save(row==null?0:row.id(),day,signed,kind==0?0:1,desc.getText().toString().trim(),token);
                d.dismiss();month=YearMonth.parse(day.substring(0,7));today=false;
                if(calendar!=null)calendar.selected=LocalDate.parse(day);
                render();
                if(calendar==null){hero.setAlpha(.55f);hero.animate().alpha(1).setDuration(300).start();}
                if(saved<0)toast("已经记过这笔");
            };
            if(row==null&&kind==0&&book.near(a,day))new AlertDialog.Builder(this).setTitle("可能重复记账").setMessage("最近 3 分钟已记过 ¥"+fmt(a)+"，确认是另一笔消费吗？").setPositiveButton("再记一笔",(x,y)->save.run()).setNegativeButton("取消",null).show();
            else save.run();
        });
    }
    void options(Book.Row r){
        String[] menu=r.kind()==0?new String[]{"修改","撤销这笔","设置累计退款"}:new String[]{"修改","撤销这笔"};
        new AlertDialog.Builder(this).setItems(menu,(d,k)->{
            if(k==0)entry(r,r.kind()==0?0:r.value()>0?1:2,Math.abs(r.value()),r.note(),r.day(),null,null);
            if(k==1)new AlertDialog.Builder(this).setMessage("确认移除这笔记录？").setNegativeButton("取消",null).setPositiveButton("移除",(x,y)->{
                if(r.kind()==1&&book.current()[2]<r.value()){toast("撤销会导致储蓄为负");return;}
                book.remove(r.id());
            }).show();
            if(k==2){
                LinearLayout p=box(false,16);EditText input=field(p,"最多 ¥"+fmt(r.value()),fmt(r.refund()),true);
                AlertDialog a=dialog("累计退款 · 原消费 ¥"+fmt(r.value()),p,"保存");
                a.getButton(-1).setOnClickListener(v->{long val=Rules.money(input.getText().toString());
                    if(val<0||val>r.value()){input.setError("请核对退款金额");return;}
                    book.refund(r.id(),val);a.dismiss();
                });
            }
        }).show();
    }
    void pin(){
        android.appwidget.AppWidgetManager manager=getSystemService(android.appwidget.AppWidgetManager.class);
        int before=RingsWidget.count(this);
        LinearLayout body=box(false,18);
        View preview=RingsWidget.views(this,true,book.balance()).apply(this,body);
        for(int id:new int[]{R.id.today,R.id.month,R.id.goal,R.id.add})preview.findViewById(id).setClickable(false);
        LinearLayout.LayoutParams previewSize=new LinearLayout.LayoutParams(dp(176),dp(80));
        previewSize.gravity=Gravity.CENTER_HORIZONTAL;
        body.addView(preview,previewSize);
        TextView status=text("",15,accent,true);
        put(body,status,15);
        String brand=Build.MANUFACTURER.toLowerCase(Locale.ROOT);
        boolean mi=brand.contains("xiaomi")||brand.contains("redmi")||brand.contains("poco");
        String guide=mi?"没有添加弹窗时，按以下步骤操作：\n1. 长按桌面空白处，点底部「小部件」。\n2. 点「全部应用」，滑到列表底部。\n3. 选「安卓小部件」，找到「三环记账」。"
                :"长按桌面空白处，点「小组件」或「小部件」，找到「三环记账」并拖到桌面。";
        put(body,text(guide,14,ink,false),10);
        put(body,text("横向占两格，高一行。原有组件可长按后向内拖动边框缩小。",13,muted,false),9);
        AlertDialog d=new AlertDialog.Builder(this).setTitle("桌面小组件 · 一行两格")
                .setView(body).setNegativeButton("关闭",null)
                .setNeutralButton("去桌面",(dialog,which)->{
                    if(mi)toast("长按桌面 → 小部件 → 全部应用 → 底部的安卓小部件");
                    startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME));
                })
                .setPositiveButton(before>0?"再添加一个":"重新请求",null).create();
        d.show();
        int[] attempt={0};
        Runnable request=()->{
            int sequence=++attempt[0];
            int oldCount=RingsWidget.count(this);
            status.setText("已请求添加，请在桌面弹窗中确认。");
            d.getButton(-1).setEnabled(false);
            try {
                Intent pinned=new Intent(this,RingsWidget.class).setAction("cn.rings.day.PINNED");
                PendingIntent callback=PendingIntent.getBroadcast(this,19,pinned,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
                Bundle extras=new Bundle();
                extras.putParcelable(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_PREVIEW,
                        RingsWidget.views(this,true,new Book.Balance(new long[]{6250,296250,60000},new long[]{10000,300000,200000},0)));
                if(!manager.isRequestPinAppWidgetSupported()
                        || !manager.requestPinAppWidget(new ComponentName(this,RingsWidget.class),extras,callback)){
                    status.setText("桌面未接受请求，请按下方步骤手动添加。");
                    d.getButton(-1).setEnabled(true);
                    return;
                }
            }catch(RuntimeException unavailable){
                status.setText("无法打开添加窗口，请从桌面手动添加。");
                d.getButton(-1).setEnabled(true);
                return;
            }
            status.postDelayed(new Runnable(){
                int tries;
                public void run(){
                    if(sequence!=attempt[0]||!d.isShowing()||isFinishing()||isDestroyed())return;
                    if(RingsWidget.count(Main.this)>oldCount){
                        status.setText("已添加，可回桌面查看。");
                        d.getButton(-1).setVisibility(View.GONE);
                        return;
                    }
                    if(++tries==4){
                        status.setText("桌面还未确认添加，可按下方步骤手动添加。");
                        d.getButton(-1).setEnabled(true);
                    }
                    if(tries<90)status.postDelayed(this,650);
                }
            },650);
        };
        d.getButton(-1).setOnClickListener(v->request.run());
        if(before>0)status.setText("桌面已有 "+before+" 个三环组件。");
        else request.run();
    }
    void tile(){
        if(Build.VERSION.SDK_INT>=33){
            getSystemService(StatusBarManager.class).requestAddTileService(new ComponentName(this,Tile.class),"识别记账",
                Icon.createWithResource(this,R.drawable.scan),getMainExecutor(),r->{
                    if(r==StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED)toast("已在快捷面板中");
                    else if(r!=StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED)toast("也可以在下拉面板手动添加");
                });
        }else toast("下拉快捷面板，点击编辑并添加识别记账");
    }
    void settings(){
        long[] l=book.limits();EditText[] fields=new EditText[3];
        LinearLayout p=box(false,18);
        String[] labels={"每日基础预算","每月预算","储蓄目标"};
        for(int j=0;j<3;j++){
            put(p,text(labels[j]+"（元）",14,muted,true),5);
            fields[j]=field(p,"未设置",l[j]==0?"":fmt(l[j]),true);
        }
        put(p,text("每日结余自动累加，超支从次日扣除。修改基础预算从今天生效，清空日预算会停止结转。",13,muted,false),6);
        LinearLayout pins=box(true,0);put(p,pins,8);
        part(pins,button("桌面小组件",accent,0xffd8efe8,v->pin()),0);
        part(pins,button("下拉快捷键",accent,0xffd8efe8,v->tile()),6);
        if(ShotMode.supported()){
            shotSettings=button("",accent,paper,v->ShotMode.explain(this,null,()->showShotState()));
            showShotState();put(p,shotSettings,8);
        }
        CheckBox auto=new CheckBox(this);auto.setText("明确的付款通知或截屏结果自动记账");
        auto.setChecked(book.prefs.getBoolean("auto",false));put(p,auto,10);
        put(p,text("允许发送通知才能收到确认和撤销按钮。系统的通知使用权可读取其他应用的通知，本应用仅筛选微信、支付宝付款信息。可随时在系统中关闭。",13,muted,false),6);
        put(p,button("允许发送记账结果",accent,paper,v->{
            if(Build.VERSION.SDK_INT>=33&&!Listener.enabled(this))requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},3);
            else startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));
        }),8);
        put(p,button("管理通知使用权",accent,paper,v->{
            try{startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));}catch(Exception e){toast("请在设置中搜索通知使用权");}
        }),8);
        put(p,text("在下拉快捷面板中编辑并添加「识别记账」。在付款成功页或账单详情页点按钮，截取一帧。历史账单、扣费凭证和多个金额会先让你核对。也可以从相册分享截图。",13,muted,false),12);
        AlertDialog d=dialog("预算与识别",p,"保存");
        d.getButton(-1).setOnClickListener(v->{
            for(int j=0;j<3;j++){
                String val=fields[j].getText().toString();l[j]=val.isEmpty()?0:Rules.money(val);
                if(l[j]<0){fields[j].setError("最多保留两位小数");return;}
            }
            if(l[0]!=book.limits()[0])DailyPlan.set(book.prefs,LocalDate.now(),l[0]);
            book.prefs.edit().putLong("month",l[1]).putLong("goal",l[2]).putBoolean("auto",auto.isChecked()).apply();
            book.refresh();d.dismiss();render();
        });
    }
}