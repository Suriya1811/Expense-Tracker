package com.suriya.expensetracker;

import java.text.SimpleDateFormat;
import java.util.*;

/** Due from the 2nd of a month, at most once a day, until the previous month is covered. */
final class StatementReminder {
    private StatementReminder(){}
    static String month(Calendar c){return new SimpleDateFormat("yyyy-MM",Locale.US).format(c.getTime());}
    static boolean due(Calendar now,Set<String> coveredMonths,String lastShownDay){
        if(now.get(Calendar.DAY_OF_MONTH)<2)return false;
        if(new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(now.getTime()).equals(lastShownDay))return false;
        Calendar previous=(Calendar)now.clone();previous.set(Calendar.DAY_OF_MONTH,1);previous.add(Calendar.MONTH,-1);
        return !coveredMonths.contains(month(previous));
    }
    /** Months that lie wholly inside the statement period. */
    static Set<String> covered(long from,long to){
        Set<String> out=new HashSet<>();if(from<=0||to<from)return out;
        Calendar c=Calendar.getInstance();c.setTimeInMillis(from);if(c.get(Calendar.DAY_OF_MONTH)!=1){c.set(Calendar.DAY_OF_MONTH,1);c.add(Calendar.MONTH,1);}
        while(true){Calendar last=(Calendar)c.clone();last.set(Calendar.DAY_OF_MONTH,last.getActualMaximum(Calendar.DAY_OF_MONTH));if(StatementRules.dayNumber(last.getTimeInMillis())>StatementRules.dayNumber(to))return out;out.add(month(c));c.add(Calendar.MONTH,1);}
    }
}
