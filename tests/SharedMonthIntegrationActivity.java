package com.suriya.expensetracker;
import android.app.Activity;
import android.content.ContentValues;
import android.os.Bundle;
import java.util.*;
public final class SharedMonthIntegrationActivity extends Activity {
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 static Calendar date(int y,int m){Calendar c=Calendar.getInstance();c.clear();c.set(y,m-1,1);return c;}
 static final class Screen extends MainActivity {TreeMap<Integer,TreeSet<Integer>> available;@Override TreeMap<Integer,TreeSet<Integer>> monthsWithTransactions(){return available;}@Override void refresh(){}}
 @Override public void onCreate(Bundle state){super.onCreate(state);try{runTests();android.util.Log.i("SHARED_MONTH_TEST","PASS shared selection, gap navigation, EMI periods and categories");}catch(Throwable error){android.util.Log.e("SHARED_MONTH_TEST","FAIL",error);}finally{finish();}}
 void runTests()throws Exception{
  check("com.suriya.expensetracker.monthtest20261130".equals(getPackageName()),"isolated test package");
  Screen screen=new Screen();screen.available=new TreeMap<>();screen.available.put(2026,new TreeSet<>(Arrays.asList(Calendar.JANUARY,Calendar.MARCH,Calendar.NOVEMBER,Calendar.DECEMBER)));
  java.lang.reflect.Field field=MainActivity.class.getDeclaredField("month");field.setAccessible(true);Calendar value=(Calendar)field.get(screen);value.setTimeInMillis(date(2026,12).getTimeInMillis());screen.stepMonth(-1);check(MonthRules.isCurrent(screen.selectedMonth(),date(2026,11)),"tracker selection");screen.stepMonth(-1);check(MonthRules.isCurrent(screen.selectedMonth(),date(2026,3)),"skip empty months");java.lang.reflect.Field follow=MainActivity.class.getDeclaredField("homeFollowLatest");follow.setAccessible(true);check(!(Boolean)follow.get(screen),"historical selection remains when returning Home");screen.stepMonth(1);check(MonthRules.isCurrent(screen.selectedMonth(),date(2026,11)),"forward gap navigation");
  Calendar copy=screen.selectedMonth();copy.add(Calendar.MONTH,1);check(MonthRules.isCurrent(screen.selectedMonth(),date(2026,11)),"shared month cannot be mutated by another page");
  check(EmiSchedule.installmentForMonth(date(2026,6).getTimeInMillis(),6,screen.selectedMonth())==5,"EMI uses selected month");check(EmiSchedule.installmentForMonth(date(2026,12).getTimeInMillis(),6,screen.selectedMonth())<0,"future EMI not shown");
  java.lang.reflect.Field categories=MainActivity.class.getDeclaredField("categories");categories.setAccessible(true);List<String> names=Arrays.asList((String[])categories.get(screen));check(names.contains("Home")&&names.contains("PG Rent"),"new tracker categories");
  deleteDatabase("expenses.db");getSharedPreferences("profile",MODE_PRIVATE).edit().clear().putString("fixed_due_legacy_test","retained").commit();java.io.File backup=new java.io.File(getCacheDir(),"old-commitments.xlsx");
  try(Store store=new Store(this)){android.database.sqlite.SQLiteDatabase db=store.getWritableDatabase();ContentValues tx=new ContentValues();tx.put("title","PG");tx.put("amount",90000);tx.put("kind","Expense");tx.put("category","PG Rent");tx.put("date",date(2026,11).getTimeInMillis());tx.put("review",0);tx.put("bank","");long txId=db.insertOrThrow("transactions",null,tx);ContentValues due=new ContentValues();due.put("name","Old rent");due.put("expected_amount",90000);long dueId=db.insertOrThrow("commitments",null,due);ContentValues link=new ContentValues();link.put("commitment_id",dueId);link.put("month","2026-11");link.put("expense_id",txId);db.insertOrThrow("commitment_links",null,link);check(store.personalSpent(date(2026,11).getTimeInMillis(),date(2026,12).getTimeInMillis(),"2026-11")==90000,"old fixed links no longer hide expenses");try(java.io.OutputStream out=new java.io.FileOutputStream(backup)){WorkbookIO.write(out,new BackupSnapshot(this,store).capture());}}
  check(deleteDatabase("expenses.db"),"delete isolated test database");getSharedPreferences("profile",MODE_PRIVATE).edit().clear().commit();try(Store restored=new Store(this)){check(new BackupSnapshot(this,restored).merge(BackupSnapshot.validate(WorkbookIO.readMeta(backup)))==1,"restore tracker");try(android.database.Cursor c=restored.getReadableDatabase().rawQuery("SELECT COUNT(*) FROM commitment_links",null)){check(c.moveToFirst()&&c.getInt(0)==1,"retain old commitment records in backup");}check("retained".equals(getSharedPreferences("profile",MODE_PRIVATE).getString("fixed_due_legacy_test","")),"retain legacy settings");}

 }
}
