package cn.rings.day;

import java.time.*;
import java.util.*;

final class MonthSpend {
    final YearMonth month;
    final int offset;
    final long[] daily;
    final List<Book.Row> details=new ArrayList<>();
    long total;

    MonthSpend(Book book,LocalDate selected){
        month=YearMonth.from(selected);
        offset=month.atDay(1).getDayOfWeek().getValue()-1; // Monday first
        daily=new long[month.lengthOfMonth()+1];
        for(Book.Row row:book.rows(month.toString())){
            if(row.kind()!=0)continue;
            int day=LocalDate.parse(row.day()).getDayOfMonth();
            long net=row.value()-row.refund();
            total+=net;
            daily[day]+=net;
            if(day==selected.getDayOfMonth())details.add(row);
        }
    }
}