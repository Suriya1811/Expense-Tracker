package com.suriya.expensetracker;
import android.app.Activity;
import android.os.Bundle;
import android.database.Cursor;
import android.util.Log;
public final class NotificationIntegrationActivity extends Activity {
 static final String APP="com.suriya.expensetracker.notificationtest";
 static long count(Store s){try(Cursor c=s.getReadableDatabase().rawQuery("SELECT COUNT(*) FROM transactions",null)){c.moveToFirst();return c.getLong(0);}}
 static void check(boolean v,String msg){if(!v)throw new AssertionError(msg);}
 static String sms(String person,String ref){return "Sent Rs.22.00 from Kotak Bank A/c X1234 to "+person+" on 25-11-26. UPI Ref "+ref;}
 protected void onCreate(Bundle b){super.onCreate(b);try{
  if(!APP.equals(getPackageName()))throw new AssertionError("wrong test package");deleteDatabase("expenses.db");long t=System.currentTimeMillis();
  try(Store s=new Store(this)){
   check(s.importKotakNotification("k1","₹22.00 paid to Demo Person","Amount debited from XX1234",t),"notification inserted");
   check(!s.importSms("VM-KOTAKB-S",sms("Demo Person","10001"),t+1000),"notification first match");check(count(s)==1,"notification first count");
   check(s.importSms("VM-KOTAKB-S",sms("Other Person","10002"),t+2000),"SMS inserted");
   check(!s.importKotakNotification("k2","₹22.00 paid to Other Person","Amount debited from XX1234",t+3000),"SMS first match");check(count(s)==2,"SMS first count");
   check(!s.importKotakNotification("k1","₹22.00 paid to Demo Person","Amount debited from XX1234",t),"reposted notification");
   check(s.importKotakNotification("k3","₹22.00 paid to Third Person","Amount debited from XX9999",t+4000),"different account notification");
   check(s.importSms("VM-KOTAKB-S",sms("Third Person","10003"),t+5000),"different account remains separate");check(count(s)==4,"different account count");
   check(s.importKotakNotification("k4","₹22.00 paid to Later Person","Amount debited from XX1234",t+6000),"later notification");
   check(s.importSms("VM-KOTAKB-S",sms("Later Person","10004"),t+3*60*60*1000),"late SMS remains separate");check(count(s)==6,"late count");
   check(s.importSms("VM-KOTAKB-S",sms("Repeat Person","10005"),t+7000),"repeat SMS first");check(s.importSms("VM-KOTAKB-S",sms("Repeat Person","10006"),t+8000),"repeat SMS second");
   check(s.importKotakNotification("k5","₹22.00 paid to Repeat Person","Amount debited from XX1234",t+9000),"ambiguous notification stays separate");check(count(s)==9,"ambiguous count");
   s.getWritableDatabase().delete("transactions","title=?",new String[]{"Third Person"});
   check(!s.importKotakNotification("k3","₹22.00 paid to Third Person","Amount debited from XX9999",t+4000),"deleted notification must not reappear");
  }
  try(Store old=new Store(this)){android.database.sqlite.SQLiteDatabase db=old.getWritableDatabase();db.execSQL("DROP TRIGGER alert_transaction_delete");db.execSQL("DROP TABLE alert_links");db.setVersion(7);}
  try(Store upgraded=new Store(this)){check(upgraded.getWritableDatabase().getVersion()==8,"schema upgrade");check(upgraded.importKotakNotification("upgrade","₹25 paid to Upgrade Test","Amount debited from XX1234",t),"import after schema upgrade");}
  Log.i("NotificationIntegration","PASS");
 }catch(Throwable e){Log.e("NotificationIntegration","FAIL",e);}finally{finish();}}
}
