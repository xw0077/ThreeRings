package cn.rings.day;

import android.content.SharedPreferences;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

// Store budget changes, never a running balance. Backdated edits and refunds
// therefore take effect immediately, even if several midnights were skipped.
final class DailyPlan {
    private static final String PREFIX="daily_rate_";
    final TreeMap<LocalDate,Long> changes=new TreeMap<>();

    DailyPlan(SharedPreferences prefs){
        for(var item:prefs.getAll().entrySet()){
            if(item.getKey().startsWith(PREFIX))
                changes.put(LocalDate.parse(item.getKey().substring(PREFIX.length())),(Long)item.getValue());
        }
    }
    static void set(SharedPreferences prefs,LocalDate day,long cents){
        prefs.edit().putLong("day",cents).putLong(PREFIX+day,cents).apply();
    }

    // Return the sum of all base amounts from the start of the current
    // uninterrupted budget through the given date. A disabled budget resets it.
    record Period(LocalDate start,long grants,long base){}
    Period period(LocalDate date){
        LocalDate start=null,previous=null;
        long grants=0,rate=0;
        for(var change:changes.headMap(date,true).entrySet()){
            LocalDate day=change.getKey();
            if(previous!=null)grants+=rate*ChronoUnit.DAYS.between(previous,day);
            rate=change.getValue();
            if(rate==0){start=null;grants=0;}
            else if(start==null)start=day;
            previous=day;
        }
        if(start==null)return new Period(null,0,0);
        return new Period(start,grants+rate*(1+ChronoUnit.DAYS.between(previous,date)),rate);
    }
}