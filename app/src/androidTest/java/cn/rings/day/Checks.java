package cn.rings.day;
import android.app.*;
import android.graphics.*;
import android.os.*;
import java.time.*;
import java.util.concurrent.*;
import com.google.mlkit.vision.common.InputImage;

public class Checks extends Instrumentation {
    private boolean offlineImage;
    public void onCreate(Bundle args){
        super.onCreate(args);
        offlineImage=args!=null&&"yes".equals(args.getString("receipt"));
        start();
    }
    // Optional, local-only fixture. Never package the user's image or log raw OCR.
    void checkImage(Bundle out)throws Exception{
        var file=new java.io.File(getTargetContext().getCacheDir(),"local_case.jpg");
        Bitmap image=BitmapFactory.decodeFile(file.getAbsolutePath());
        check(image!=null,"No test image");
        try {
            CountDownLatch latch=new CountDownLatch(1);
            Ocr.scan(InputImage.fromBitmap(image,0),r->{
                out.putLong("cents",r.cents());
                out.putString("status",r.reason());
                out.putBoolean("automatic",r.clear());
                out.putString("date",r.day());
                out.putInt("alternatives",r.choices().length);
                latch.countDown();
            });
            check(latch.await(30,TimeUnit.SECONDS),"OCR timeout");
        } finally {
            image.recycle();
            if(!file.delete())out.putString("cleanup","remove emulator cache");
        }
    }
    void check(boolean condition,String msg){if(!condition)throw new AssertionError(msg);}
    public void onStart(){
        Bundle out=new Bundle();
        try{
            if(offlineImage){checkImage(out);finish(Activity.RESULT_OK,out);return;}
            Book b=Book.get(getTargetContext());
            check(b.rows("").isEmpty()&&b.limits()[0]==0,"use a clean test device");
            b.prefs.edit().putLong("day",10000).putLong("month",300000).putLong("goal",200000).commit();
            String today=LocalDate.now().toString();
            DailyPlan.set(b.prefs,LocalDate.now(),10000);
            android.content.ComponentName target=new android.content.ComponentName(getTargetContext(),SingleShot.class);
            check(ShotMode.listed("other/.Test:"+target.flattenToShortString(),target)&&
                ShotMode.listed(target.flattenToString(),target)&&!ShotMode.listed("other/.Test",target),"service component");
            out.putString("service","PASS full and short component matching");
            b.save(0,today,60000,1,"旅行基金",null);
            long x=b.save(0,today,2500,0,"午餐","demo");
            check(b.current()[0]==7500&&b.current()[1]==297500&&b.current()[2]==60000,"budget");
            check(b.near(2500,today)&&b.save(0,today,2500,0,"午餐","demo")==-1,"dup");
            b.refund(x,500);check(b.current()[0]==8000,"refund");
            b.refund(x,0);b.save(x,today,12500,0,"午餐",null);check(b.current()[0]==-2500,"over");
            b.remove(x);check(b.current()[0]==10000,"undo");
            b.save(0,YearMonth.now().minusMonths(1).atEndOfMonth().toString(),5000,0,"上月消费",null);
            check(b.current()[0]==10000&&b.current()[1]==300000&&b.stars()==1,"rollover");
            b.save(0,today,2500,0,"午餐","meal");
            b.save(0,today,1250,0,"咖啡",null);
            LocalDate now=LocalDate.parse(today);
            MonthSpend m=new MonthSpend(b,now);
            check(m.total==3750&&m.daily[now.getDayOfMonth()]==3750&&m.details.size()==2,"daily net excluding savings");
            check(new MonthSpend(b,YearMonth.now().minusMonths(1).atEndOfMonth()).total==5000,"separate months");
            long leap=b.save(0,"2024-02-29",1575,0,"测试",null);
            b.refund(leap,225);
            MonthSpend feb=new MonthSpend(b,LocalDate.of(2024,2,29));
            check(feb.offset==3&&feb.daily[29]==1350&&feb.total==1350,"leap day partial refund");
            b.save(leap,"2024-03-01",1575,0,"测试",null);
            check(new MonthSpend(b,LocalDate.of(2024,2,29)).total==0,"edit day");
            b.refund(leap,1575);
            check(new MonthSpend(b,LocalDate.of(2024,3,1)).total==0,"full refund");
            b.remove(leap);
            MonthSpend six=new MonthSpend(b,LocalDate.of(2025,6,1));
            check(six.offset==6&&six.offset+six.month.lengthOfMonth()>35,"six weeks");
            int[] samples={2600,0,1450,800,6200,15260,0,2800,1240,5000,0,3250,7800,0,1550,2600,0,4125,9300,780,0,2870,0,1800,6380,13500,0,3280};
            for(int i=0;i<samples.length&&i+1<now.getDayOfMonth();i++){
                if(samples[i]>0)b.save(0,now.withDayOfMonth(i+1).toString(),samples[i],0,"日常消费",null);
            }
            check(new MonthSpend(b,now).total==300000-b.current()[1],"calendar agrees with monthly budget");
            check(b.balance().carry()==0,"no pre-upgrade carry");
            check(b.balance(now.plusDays(1)).carry()==6250&&b.balance(now.plusDays(1)).remaining()[0]==16250,"credit");
            long extra=b.save(0,today,7500,0,"测试",null);
            check(b.balance(now.plusDays(1)).remaining()[0]==8750,"debt");
            check(b.balance(now.plusDays(3)).remaining()[0]==28750,"missed days");
            b.refund(extra,2500);
            check(b.balance(now.plusDays(1)).remaining()[0]==11250,"backdated refund");
            b.save(extra,today,35000,0,"测试",null);
            check(b.balance(now.plusDays(1)).remaining()[0]==-16250,"debt exceeds allowance");
            b.remove(extra);
            LocalDate boundary=YearMonth.now().plusMonths(1).atDay(1);
            long grants=(1+java.time.temporal.ChronoUnit.DAYS.between(now,boundary))*10000;
            check(b.balance(boundary).remaining()[0]==grants-3750&&b.balance(boundary).remaining()[1]==300000,"carry across month");
            DailyPlan.set(b.prefs,now.plusDays(1),8000);
            check(b.balance(now.plusDays(1)).remaining()[0]==14250,"new rate does not change yesterday");
            DailyPlan.set(b.prefs,now.plusDays(2),0);
            DailyPlan.set(b.prefs,now.plusDays(3),10000);
            check(b.balance(now.plusDays(3)).remaining()[0]==10000,"pause and restart");
            for(int i=1;i<=3;i++)b.prefs.edit().remove("daily_rate_"+now.plusDays(i)).apply();
            check(b.balance().remaining()[2]==60000,"savings independent");
            out.putString("carry","PASS start, credit, debt, refund, deep debt, missed days, month, rate, reset, savings");
            out.putString("calendar","PASS totals, savings, edit, refund, leap day, six weeks, month rollover");
            out.putString("ledger","PASS budget, savings, dup, refund, edit, overspend, undo, rollover, stars");
            Bitmap bitmap=Bitmap.createBitmap(1000,1400,Bitmap.Config.ARGB_8888);
            Canvas c=new Canvas(bitmap);c.drawColor(Color.WHITE);Paint p=new Paint(1);
            p.setColor(Color.BLACK);p.setTextSize(72);
            c.drawText("支付成功",300,300,p);c.drawText("原价 ¥30.00",220,570,p);
            c.drawText("优惠 ¥5.00",220,770,p);c.drawText("实付 ¥25.00",220,970,p);
            CountDownLatch latch=new CountDownLatch(1);
            Ocr.scan(InputImage.fromBitmap(bitmap,0),r->{out.putString("ocr",r.toString());latch.countDown();});
            check(latch.await(25,TimeUnit.SECONDS),"OCR timeout");
            finish(Activity.RESULT_OK,out);
        }catch(Throwable e){out.putString("error",e.toString());finish(Activity.RESULT_CANCELED,out);}
    }
}