package com.suriya.expensetracker;
import android.content.*;
import java.util.HashMap;
import java.util.Map;

/** Host-side checks for session lifetime and the process-level sleep receiver. */
public final class AppLockTest {
 static final class FakeContext extends Context {
  final Map<String,Boolean> values=new HashMap<>(); BroadcastReceiver receiver; int registrations;
  final SharedPreferences preferences=new SharedPreferences(){
   public boolean getBoolean(String key,boolean fallback){return values.getOrDefault(key,fallback);}
   public Editor edit(){return new Editor(){String key;boolean value;public Editor putBoolean(String k,boolean v){key=k;value=v;return this;}public boolean commit(){values.put(key,value);return true;}};}
  };
  public Context getApplicationContext(){return this;}
  public SharedPreferences getSharedPreferences(String name,int mode){return preferences;}
  public Intent registerReceiver(BroadcastReceiver r,IntentFilter filter){registrations++;receiver=r;return null;}
  void deviceSleeps(){receiver.onReceive(this,new Intent(Intent.ACTION_SCREEN_OFF));}
 }
 static void check(boolean condition,String message){if(!condition)throw new AssertionError(message);}
 public static void main(String[] args){
  FakeContext context=new FakeContext();AppLock.startMonitor(context);AppLock.startMonitor(context);
  check(context.registrations==1,"Monitor is registered once per process");
  check(!AppLock.enabled(context)&&!AppLock.requiresUnlock(context),"App lock is optional and defaults to off");
  check(AppLock.enable(context)&&!AppLock.requiresUnlock(context),"Authentication unlocks the enabled app");
  int[] lockEvents={0};Runnable listener=()->lockEvents[0]++;AppLock.setLockListener(listener);
  check(!AppLock.requiresUnlock(context),"Activity close or background does not reset the session");
  context.deviceSleeps();check(AppLock.requiresUnlock(context)&&lockEvents[0]==1,"Device sleep locks an active session");
  AppLock.unlocked();check(!AppLock.requiresUnlock(context),"Successful authentication unlocks again");
  AppLock.clearLockListener(listener);context.deviceSleeps();check(AppLock.requiresUnlock(context)&&lockEvents[0]==1,"Device sleep locks after activity closes");
  AppLock.unlocked();check(AppLock.disable(context)&&!AppLock.requiresUnlock(context),"Turning off the lock removes the prompt");
  context.deviceSleeps();check(!AppLock.requiresUnlock(context),"Sleep does not lock when the option is off");
  System.out.println("App lock session checks passed");
 }
}
