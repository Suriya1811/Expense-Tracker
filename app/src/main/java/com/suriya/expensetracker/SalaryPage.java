package com.suriya.expensetracker;

import android.app.AlertDialog;
import android.database.Cursor;
import android.graphics.Color;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

/** Picks the salary credit from Tracker: once for the start month, and again only to correct a month. */
final class SalaryPage {
    final MainActivity a; final Store store; final SalarySettings settings; Runnable afterSave=()->{};
    SalaryPage(MainActivity a,Store store){this.a=a;this.store=store;settings=new SalarySettings(a,store);}
    static String name(String period){try{return new SimpleDateFormat("MMMM yyyy",Locale.ENGLISH).format(new SimpleDateFormat("yyyy-MM",Locale.US).parse(period));}catch(Exception e){return period;}}
    void edit(Runnable afterSave){
        this.afterSave=afterSave;if(settings.start()==null){months(true);return;}
        a.aShowChoice("Monthly salary",new String[]{"Change start month","Pick the credit for one month"},-1,which->months(which==0));
    }
    /** Months with at least one credit, newest first. */
    private void months(boolean isStart){
        String start=settings.start();TreeSet<String> found=new TreeSet<>(Collections.reverseOrder());
        try(Cursor c=store.getReadableDatabase().rawQuery("SELECT date FROM transactions WHERE kind='Income'",null)){while(c.moveToNext()){String period=new SimpleDateFormat("yyyy-MM",Locale.US).format(new Date(c.getLong(0)));if(isStart||start==null||period.compareTo(start)>=0)found.add(period);}}
        if(found.isEmpty()){none("Import or add the salary credit to Transaction first, then select it here.");return;}
        ArrayList<String> periods=new ArrayList<>(found);String[] labels=new String[periods.size()];for(int i=0;i<labels.length;i++)labels[i]=name(periods.get(i));
        a.aShowChoice(isStart?"Salary starts from":"Which month?",labels,-1,which->pick(periods.get(which),isStart));
    }
    private void none(String message){a.showStyled(new AlertDialog.Builder(a).setTitle("No credits found").setMessage(message).setPositiveButton("OK",null));}
    private void pick(String period,boolean isStart){
        Calendar month=Calendar.getInstance();month.clear();try{month.setTime(new SimpleDateFormat("yyyy-MM",Locale.US).parse(period));}catch(Exception e){return;}Calendar end=(Calendar)month.clone();end.add(Calendar.MONTH,1);
        ArrayList<Long> ids=new ArrayList<>();ArrayList<String> labels=new ArrayList<>();
        try(Cursor c=store.getReadableDatabase().rawQuery("SELECT _id,title,amount,date,bank FROM transactions WHERE kind='Income' AND date>=? AND date<? ORDER BY amount DESC,date DESC",new String[]{""+month.getTimeInMillis(),""+end.getTimeInMillis()})){while(c.moveToNext()){ids.add(c.getLong(0));labels.add(NameRules.show(c.getString(1))+" · "+a.money(c.getLong(2))+"\n"+new SimpleDateFormat("d MMM yyyy",Locale.ENGLISH).format(new Date(c.getLong(3)))+" · "+(c.getString(4).isEmpty()?"Bank not set":c.getString(4)));}}
        if(ids.isEmpty()){none("There is no credit in "+name(period)+".");return;}
        LinearLayout box=a.column();box.setPadding(a.dp(20),a.dp(8),a.dp(20),a.dp(8));ScrollView scroll=new ScrollView(a);LinearLayout items=a.column();scroll.addView(items);box.addView(scroll,new LinearLayout.LayoutParams(-1,a.dp(380)));
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle("Salary for "+name(period)).setView(box).setNegativeButton("Cancel",null).create();long current=settings.linkedId(period);
        for(int i=0;i<ids.size();i++){long id=ids.get(i);TextView item=a.text(labels.get(i)+(id==current?"  ✓":""),14,Color.WHITE);item.setPadding(a.dp(12),a.dp(14),a.dp(12),a.dp(14));items.addView(item);item.setOnClickListener(v->{dialog.dismiss();save(period,id,isStart);});}
        a.showStyled(dialog);
    }
    private void save(String period,long id,boolean isStart){
        Toast.makeText(a,"Saving salary…",Toast.LENGTH_SHORT).show();new Thread(()->{try{
            if(a.checkSelfPermission(android.Manifest.permission.READ_SMS)==android.content.pm.PackageManager.PERMISSION_GRANTED)try{store.recoverSmsLinks(a);}catch(Exception ignored){}
            if(isStart)settings.saveStart(period,id);else settings.saveTracker(period,id);ExpenseWidget.requestUpdate(a);
            a.runOnUiThread(()->{if(!a.isFinishing()&&!a.isDestroyed())afterSave.run();});
        }catch(Exception error){a.runOnUiThread(()->Toast.makeText(a,"Could not save salary selection",Toast.LENGTH_LONG).show());}}).start();
    }
}
