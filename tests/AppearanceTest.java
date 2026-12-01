package com.suriya.expensetracker;
import java.util.Calendar;
public final class AppearanceTest {
 static Calendar time(int hour,int minute){Calendar c=Calendar.getInstance();c.set(Calendar.HOUR_OF_DAY,hour);c.set(Calendar.MINUTE,minute);c.set(Calendar.SECOND,0);c.set(Calendar.MILLISECOND,0);return c;}
 static void expect(int hour,int minute,boolean light,int nextHour,int nextMinute){Calendar c=time(hour,minute),next=Appearance.nextChange(c);if(Appearance.isLightAt(c)!=light||next.get(Calendar.HOUR_OF_DAY)!=nextHour||next.get(Calendar.MINUTE)!=nextMinute||!next.after(c))throw new AssertionError(hour+":"+minute);}
 public static void main(String[] args){expect(5,59,false,6,0);expect(6,0,true,18,1);expect(18,0,true,18,1);expect(18,1,false,6,0);expect(23,59,false,6,0);System.out.println("Automatic appearance boundaries passed");}
}
