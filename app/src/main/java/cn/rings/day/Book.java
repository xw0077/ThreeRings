package cn.rings.day;

import android.content.*;
import android.database.Cursor;
import android.database.sqlite.*;
import java.time.*;
import java.util.*;

final class Book extends SQLiteOpenHelper {
    private static Book instance;
    static synchronized Book get(Context c){
        if(instance==null)instance=new Book(c.getApplicationContext());
        return instance;
    }
    final SharedPreferences prefs;
    final Context app;
    private Book(Context c){
        super(c,"ring.db",null,1);app=c;prefs=c.getSharedPreferences("daily",0);
        long existing=prefs.getLong("day",0);
        if(existing>0 && new DailyPlan(prefs).changes.isEmpty())
            DailyPlan.set(prefs,LocalDate.now(),existing);
    }
    public void onCreate(SQLiteDatabase d){
        d.execSQL("CREATE TABLE entries(id INTEGER PRIMARY KEY AUTOINCREMENT, day TEXT NOT NULL, amount INTEGER NOT NULL, kind INTEGER NOT NULL, note TEXT NOT NULL, created INTEGER, token TEXT UNIQUE, refund INTEGER DEFAULT 0)");
    }
    public void onUpgrade(SQLiteDatabase d,int old,int now){}
    record Row(long id,String day,long value,int kind,String note,long time,long refund) {}
    List<Row> rows(String month){
        ArrayList<Row> r=new ArrayList<>();
        try(Cursor c=getReadableDatabase().rawQuery("SELECT id,day,amount,kind,note,created,refund FROM entries WHERE day LIKE ? ORDER BY day DESC,id DESC",new String[]{month+"%"})){
            while(c.moveToNext())r.add(new Row(c.getLong(0),c.getString(1),c.getLong(2),c.getInt(3),c.getString(4),c.getLong(5),c.getLong(6)));
        }return r;
    }
    long sum(String where){
        try(Cursor c=getReadableDatabase().rawQuery("SELECT COALESCE(SUM(amount-refund),0) FROM entries WHERE "+where,null)){c.moveToFirst();return c.getLong(0);}
    }
    long[] limits(){return new long[]{prefs.getLong("day",0),prefs.getLong("month",0),prefs.getLong("goal",0)};}
    record Balance(long[] remaining,long[] limits,long carry) {}
    Balance balance(LocalDate day){
        long[] limits=limits();
        DailyPlan.Period plan=new DailyPlan(prefs).period(day);
        long carry=0;
        if(plan.start()!=null){
            long spent=sum("kind=0 AND day>='"+plan.start()+"' AND day<'"+day+"'");
            carry=plan.grants()-plan.base()-spent;
            limits[0]=plan.base();
        }
        long[] v=limits.clone();
        v[0]+=carry-sum("kind=0 AND day='"+day+"'");
        v[1]-=sum("kind=0 AND day LIKE '"+YearMonth.from(day)+"%'");
        v[2]=sum("kind=1");return new Balance(v,limits,carry);
    }
    Balance balance(){return balance(LocalDate.now());}
    long[] current(){return balance().remaining();}
    int stars(){
        DailyPlan plan=new DailyPlan(prefs);
        long original=plan.changes.isEmpty()?limits()[0]:plan.changes.firstEntry().getValue();
        LocalDate start=null;
        int stars=0;
        long spent=0;
        try(Cursor c=getReadableDatabase().rawQuery("SELECT day,SUM(amount-refund) FROM entries WHERE kind=0 AND day<? GROUP BY day ORDER BY day",new String[]{LocalDate.now().toString()})){
            while(c.moveToNext()){
                LocalDate day=LocalDate.parse(c.getString(0));
                long net=c.getLong(1);
                DailyPlan.Period period=plan.period(day);
                if(period.start()==null){
                    if((plan.changes.isEmpty()||day.isBefore(plan.changes.firstKey()))&&net<=original)stars++;
                    continue;
                }
                if(!period.start().equals(start)){spent=0;start=period.start();}
                spent+=net;
                if(spent<=period.grants())stars++;
            }
        }
        return stars;
    }
    boolean exists(String token){
        if(token==null)return false;
        try(Cursor c=getReadableDatabase().rawQuery("SELECT id FROM entries WHERE token=?",new String[]{token})){return c.moveToFirst();}
    }
    boolean near(long a,String date){
        try(Cursor c=getReadableDatabase().rawQuery("SELECT id FROM entries WHERE kind=0 AND amount=? AND day=? AND created>?",new String[]{""+a,date,""+(System.currentTimeMillis()-180000)})){return c.moveToFirst();}
    }
    synchronized long save(long id,String day,long amount,int kind,String note,String token){
        ContentValues v=new ContentValues();
        v.put("day",day);v.put("amount",amount);v.put("kind",kind);v.put("note",note);
        if(id==0){
            v.put("created",System.currentTimeMillis());v.put("token",token);
            id=getWritableDatabase().insertWithOnConflict("entries",null,v,SQLiteDatabase.CONFLICT_IGNORE);
        }else getWritableDatabase().update("entries",v,"id=?",new String[]{""+id});
        refresh();return id;
    }
    void remove(long id){
        getWritableDatabase().delete("entries","id=?",new String[]{""+id});refresh();
    }
    void refund(long id,long a){
        getWritableDatabase().execSQL("UPDATE entries SET refund=? WHERE id=? AND kind=0 AND amount>=?",new Object[]{a,id,a});refresh();
    }
    void refresh(){
        RingsWidget.update(app);
        app.sendBroadcast(new Intent("cn.rings.day.REFRESH").setPackage(app.getPackageName()));
    }
}