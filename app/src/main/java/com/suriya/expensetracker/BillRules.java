package com.suriya.expensetracker;

import java.util.Calendar;

/** When a bill that falls on a day of the month is due. */
final class BillRules {
    private BillRules(){}
    /** True the day before. A day past the end of a short month falls on its last day. */
    static boolean dueTomorrow(int day,Calendar now){
        Calendar next=(Calendar)now.clone();next.add(Calendar.DAY_OF_MONTH,1);
        return next.get(Calendar.DAY_OF_MONTH)==Math.min(day,next.getActualMaximum(Calendar.DAY_OF_MONTH));
    }
    static boolean sameDay(long time,Calendar day){
        Calendar c=(Calendar)day.clone();c.setTimeInMillis(time);
        return c.get(Calendar.YEAR)==day.get(Calendar.YEAR)&&c.get(Calendar.DAY_OF_YEAR)==day.get(Calendar.DAY_OF_YEAR);
    }
}
