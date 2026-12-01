package android.content;
public abstract class Context {
 public static final int MODE_PRIVATE=0;
 public abstract Context getApplicationContext();
 public abstract SharedPreferences getSharedPreferences(String name,int mode);
 public abstract Intent registerReceiver(BroadcastReceiver receiver,IntentFilter filter);
}
