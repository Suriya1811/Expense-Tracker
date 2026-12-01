package com.suriya.expensetracker;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;

/** A successful system authentication stays valid until the device sleeps or the process stops. */
final class AppLock {
    private static final String PREFS="app_security", KEY="lock_enabled";
    private static boolean authenticated,monitorRegistered;
    private static Runnable lockListener;
    private static final BroadcastReceiver DEVICE_SLEEP=new BroadcastReceiver(){@Override public void onReceive(Context context,Intent intent){if(Intent.ACTION_SCREEN_OFF.equals(intent.getAction())){ended();if(lockListener!=null)lockListener.run();}}};
    static void startMonitor(Context context){if(!monitorRegistered){context.getApplicationContext().registerReceiver(DEVICE_SLEEP,new IntentFilter(Intent.ACTION_SCREEN_OFF));monitorRegistered=true;}}
    static void setLockListener(Runnable listener){lockListener=listener;}
    static void clearLockListener(Runnable listener){if(lockListener==listener)lockListener=null;}
    static boolean enabled(Context context){return context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).getBoolean(KEY,false);}
    static boolean enable(Context context){boolean saved=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit().putBoolean(KEY,true).commit();if(saved)authenticated=true;return saved;}
    static boolean disable(Context context){boolean saved=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit().putBoolean(KEY,false).commit();if(saved)authenticated=false;return saved;}
    static boolean requiresUnlock(Context context){return enabled(context)&&!authenticated;}
    static void unlocked(){authenticated=true;}
    static void ended(){authenticated=false;}
}
