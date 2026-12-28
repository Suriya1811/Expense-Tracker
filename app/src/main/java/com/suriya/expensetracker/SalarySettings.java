package com.suriya.expensetracker;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.text.SimpleDateFormat;
import java.util.*;

/** Salary is a Tracker credit from a chosen start month onwards; it is never typed or added separately. */
final class SalarySettings {
    static final String TRACKER="tracker", START="salary_start";
    final SharedPreferences prefs; final Store store; final Context context;
    SalarySettings(Context c,Store s){context=c.getApplicationContext();prefs=c.getSharedPreferences("profile",Context.MODE_PRIVATE);store=s;}
    static String period(Calendar month){return new SimpleDateFormat("yyyy-MM",Locale.US).format(month.getTime());}
    /** First month that has a salary; earlier months have none. Null until a credit is chosen. */
    String start(){String chosen=prefs.getString(START,"");if(!chosen.isEmpty())return chosen;String first=null;for(Map.Entry<String,?> e:prefs.getAll().entrySet())if(e.getKey().startsWith(SalaryRules.MODE_PREFIX)&&TRACKER.equals(e.getValue())){String p=e.getKey().substring(SalaryRules.MODE_PREFIX.length());if(first==null||p.compareTo(first)<0)first=p;}return first;}
    /** The latest month, from the start month up to this one, where a credit was picked. */
    String source(String month){String start=start();if(start==null||month.compareTo(start)<0)return null;Set<String> keys=new HashSet<>();for(Map.Entry<String,?> e:prefs.getAll().entrySet())if(TRACKER.equals(e.getValue())&&e.getKey().startsWith(SalaryRules.MODE_PREFIX)&&e.getKey().substring(SalaryRules.MODE_PREFIX.length()).compareTo(start)>=0)keys.add(e.getKey());return SalaryRules.mostRecentPeriod(keys,month);}
    String linkedUid(String month){return prefs.getString("salary_link_"+month,"");}
    long linkedId(String month){
        String source=source(month);if(source==null)return -1;String uid=linkedUid(month);SQLiteDatabase db=store.getReadableDatabase();Calendar first=Calendar.getInstance();first.clear();try{first.setTime(new SimpleDateFormat("yyyy-MM",Locale.US).parse(month));}catch(Exception e){return -1;}Calendar end=(Calendar)first.clone();end.add(Calendar.MONTH,1);
        String[] range={""+first.getTimeInMillis(),""+end.getTimeInMillis()};
        if(!uid.isEmpty())try(Cursor c=db.rawQuery("SELECT t._id FROM backup_ids i JOIN transactions t ON t._id=i.local_id WHERE i.kind='transactions' AND i.uid=? AND t.kind='Income' AND t.date>=? AND t.date<?",new String[]{uid,range[0],range[1]})){return c.moveToFirst()?c.getLong(0):-1;}
        String pattern=prefs.getString("salary_pattern_"+source,""),bank=prefs.getString("salary_bank_"+source,""),payer=prefs.getString("salary_payer_"+source,"");long amount=prefs.getLong("salary_amount_"+source,0);if(amount<=0)return -1;
        if(payer.isEmpty())try(Cursor c=db.rawQuery("SELECT t.title FROM backup_ids i JOIN transactions t ON t._id=i.local_id WHERE i.kind='transactions' AND i.uid=?",new String[]{linkedUid(source)})){if(c.moveToFirst())payer=SalaryRules.payer(c.getString(0));}
        List<SalaryRules.Credit> credits=new ArrayList<>();
        try(Cursor c=db.rawQuery("SELECT t._id,t.amount,t.title,l.fingerprint FROM transactions t LEFT JOIN sms_links l ON l.transaction_id=t._id WHERE t.kind='Income' AND t.bank=? AND t.date>=? AND t.date<?",new String[]{bank,range[0],range[1]})){
            while(c.moveToNext())credits.add(new SalaryRules.Credit(c.getLong(0),c.getLong(1),!pattern.isEmpty()&&!c.isNull(3)&&pattern.equals(prefs.getString("salary_sms_signature_"+c.getString(3),"")),SalaryRules.payer(c.getString(2))));
        }
        return SalaryRules.match(credits,amount,payer);
    }
    long linkedAmount(String month){long id=linkedId(month);if(id<0)return 0;try(Cursor c=store.getReadableDatabase().rawQuery("SELECT amount FROM transactions WHERE _id=?",new String[]{""+id})){return c.moveToFirst()?c.getLong(0):0;}}
    /** Choosing a new start month replaces every earlier choice. */
    void saveStart(String month,long id){SharedPreferences.Editor edit=prefs.edit();for(String key:prefs.getAll().keySet())if(key.matches("salary_(mode|value|link|pattern|bank|amount|payer)_[0-9]{4}-[0-9]{2}"))edit.remove(key);edit.remove("salary").putString(START,month).apply();saveTracker(month,id);}
    void saveTracker(String month,long id){SQLiteDatabase db=store.getWritableDatabase();String uid=BackupSnapshot.uid(db,"transactions",id),bank="",fingerprint="",pattern="",payer="";long amount=0,date=0;try(Cursor c=db.rawQuery("SELECT t.bank,t.amount,t.date,l.fingerprint,t.title FROM transactions t LEFT JOIN sms_links l ON l.transaction_id=t._id WHERE t._id=? AND t.kind='Income'",new String[]{""+id})){if(!c.moveToFirst())throw new IllegalArgumentException("Credit no longer exists");bank=c.getString(0);amount=c.getLong(1);date=c.getLong(2);if(!c.isNull(3))fingerprint=c.getString(3);payer=SalaryRules.payer(c.getString(4));}
        if(!fingerprint.isEmpty()){pattern=prefs.getString("salary_sms_signature_"+fingerprint,"");if(pattern.isEmpty()&&context.checkSelfPermission(android.Manifest.permission.READ_SMS)==android.content.pm.PackageManager.PERMISSION_GRANTED){try(Cursor sms=context.getContentResolver().query(android.provider.Telephony.Sms.Inbox.CONTENT_URI,new String[]{"address","body","date"},"date=?",new String[]{""+date},null)){if(sms!=null)while(sms.moveToNext()){String sender=sms.getString(0),body=sms.getString(1);if(body!=null&&fingerprint.equals(Store.fingerprint(sender,body,sms.getLong(2)))){pattern=SalaryPattern.signature(sender,body);break;}}}catch(Exception ignored){}}}
        prefs.edit().putString(SalaryRules.MODE_PREFIX+month,TRACKER).putString("salary_link_"+month,uid).putString("salary_pattern_"+month,pattern).putString("salary_bank_"+month,bank==null?"":bank).putLong("salary_amount_"+month,amount).putString("salary_payer_"+month,payer).apply();}

}
