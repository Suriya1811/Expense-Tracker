package com.suriya.expensetracker;
import android.content.SharedPreferences;
import java.util.Calendar;
final class Appearance {
 static int selection(SharedPreferences prefs){String mode=prefs.getString("appearance_mode","");if("automatic".equals(mode))return 2;if("light".equals(mode))return 1;if("dark".equals(mode))return 0;return prefs.getBoolean("light_mode",false)?1:0;}
 static boolean isAutomatic(SharedPreferences prefs){return selection(prefs)==2;}
 static boolean isLightAt(Calendar now){int minute=now.get(Calendar.HOUR_OF_DAY)*60+now.get(Calendar.MINUTE);return minute>=360&&minute<=1080;}
 static boolean isLight(SharedPreferences prefs,Calendar now){int mode=selection(prefs);return mode==2?isLightAt(now):mode==1;}
 static String label(SharedPreferences prefs){int mode=selection(prefs);return mode==2?"Automatic · Light 6:00 AM–6:00 PM":mode==1?"Light mode":"Dark mode";}
 static Calendar nextChange(Calendar now){Calendar next=(Calendar)now.clone();next.set(Calendar.SECOND,0);next.set(Calendar.MILLISECOND,0);int minute=now.get(Calendar.HOUR_OF_DAY)*60+now.get(Calendar.MINUTE);if(minute<360){next.set(Calendar.HOUR_OF_DAY,6);next.set(Calendar.MINUTE,0);}else if(minute<=1080){next.set(Calendar.HOUR_OF_DAY,18);next.set(Calendar.MINUTE,1);}else{next.add(Calendar.DAY_OF_MONTH,1);next.set(Calendar.HOUR_OF_DAY,6);next.set(Calendar.MINUTE,0);}return next;}
}
