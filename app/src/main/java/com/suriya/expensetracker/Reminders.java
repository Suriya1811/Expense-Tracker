package com.suriya.expensetracker;

import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.widget.RemoteViews;
import org.json.*;
import java.util.*;

/** A nine o'clock evening check: payments still to sort, and bills due tomorrow. Nothing leaves the phone. */
public final class Reminders extends BroadcastReceiver {
    static final String ACTION="com.suriya.expensetracker.action.REMIND",ON="reminders_on",BILLS="bills";
    private static final String CHECKED="reminders_checked";
    private static final String CHANNEL="reminders";
    static final String ACTION_SORT="com.suriya.expensetracker.action.SORT",ACTION_SUMMARY="com.suriya.expensetracker.action.SUMMARY";

    static boolean on(Context c){return c.getSharedPreferences("profile",Context.MODE_PRIVATE).getBoolean(ON,false);}
    static JSONArray bills(Context c){try{return new JSONArray(c.getSharedPreferences("profile",Context.MODE_PRIVATE).getString(BILLS,"[]"));}catch(JSONException e){return new JSONArray();}}
    static void saveBills(Context c,JSONArray bills){c.getSharedPreferences("profile",Context.MODE_PRIVATE).edit().putString(BILLS,bills.toString()).apply();}

    static void schedule(Context c){
        AlarmManager alarms=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);if(alarms==null)return;
        PendingIntent run=PendingIntent.getBroadcast(c,0,new Intent(c,Reminders.class).setAction(ACTION),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        if(!on(c)){alarms.cancel(run);return;}
        Calendar next=Calendar.getInstance();next.set(Calendar.HOUR_OF_DAY,21);next.set(Calendar.MINUTE,0);next.set(Calendar.SECOND,0);next.set(Calendar.MILLISECOND,0);
        /* Past nine and tonight's check has not run yet: run it now, or opening the app would push it to tomorrow. */
        if(today().equals(c.getSharedPreferences("profile",Context.MODE_PRIVATE).getString(CHECKED,"")))next.add(Calendar.DAY_OF_MONTH,1);
        else if(next.getTimeInMillis()<System.currentTimeMillis()+5000)next.setTimeInMillis(System.currentTimeMillis()+5000);
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next.getTimeInMillis(),run);
    }

    private static String today(){Calendar now=Calendar.getInstance();return now.get(Calendar.YEAR)+"-"+now.get(Calendar.DAY_OF_YEAR);}

    @Override public void onReceive(Context context,Intent intent){
        Context app=context.getApplicationContext();
        if(!ACTION.equals(intent.getAction())){schedule(app);return;}
        if(!on(app))return;
        app.getSharedPreferences("profile",Context.MODE_PRIVATE).edit().putString(CHECKED,today()).commit();
        final PendingResult pending=goAsync();
        new Thread(()->{try{check(app);}catch(Exception ignored){/* Tomorrow's check still runs. */}finally{schedule(app);pending.finish();}}).start();
    }
    private static void check(Context context)throws Exception{
        try(Store store=new Store(context)){
            Calendar now=Calendar.getInstance(),start=(Calendar)now.clone();start.set(Calendar.DAY_OF_MONTH,1);start.set(Calendar.HOUR_OF_DAY,0);start.set(Calendar.MINUTE,0);start.set(Calendar.SECOND,0);start.set(Calendar.MILLISECOND,0);
            Set<Long> own=Transfers.ids(context,store);int unsorted=0;long waiting=0;
            try(Cursor c=store.getReadableDatabase().rawQuery("SELECT COUNT(*),SUM(amount) FROM transactions WHERE kind='Expense' AND category='Uncategorized' AND date>=?"+Transfers.skip(own),new String[]{""+start.getTimeInMillis()})){if(c.moveToFirst()){unsorted=c.getInt(0);waiting=c.getLong(1);}}
            if(unsorted>0){
                int all=unsorted;try(Cursor c=store.getReadableDatabase().rawQuery("SELECT COUNT(*) FROM transactions WHERE kind='Expense' AND date>=?"+Transfers.skip(own),new String[]{""+start.getTimeInMillis()})){if(c.moveToFirst())all=Math.max(all,c.getInt(0));}
                String month=new java.text.SimpleDateFormat("MMMM",Locale.ENGLISH).format(now.getTime()),count=unsorted+(unsorted==1?" payment":" payments");
                post(context,1,new Card(rupees((waiting+50)/100*100)+" to sort",count+" · "+(all-unsorted)*100/all+"% of "+month+" done",all-unsorted,all,"Sort"),open(context,ACTION_SORT,5));
            }
            List<String> due=new ArrayList<>();long total=0;JSONArray bills=bills(context);
            for(int i=0;i<bills.length();i++){JSONObject bill=bills.getJSONObject(i);if(BillRules.dueTomorrow(bill.getInt("day"),now))due.add(bill.getString("name"));}
            Calendar tomorrow=(Calendar)now.clone();tomorrow.add(Calendar.DAY_OF_MONTH,1);
            for(RepeatRules.Repeat r:SummaryPage.repeats(store,own))if(BillRules.sameDay(r.next,tomorrow)){due.add(NameRules.show(r.name));total+=r.amount;}
            if(!due.isEmpty()){
                String headline=due.size()==1?"1 bill due":due.size()+" bills due";
                post(context,2,new Card(headline+" tomorrow",android.text.TextUtils.join(", ",due)+(total>0?" · about "+rupees(total):""),0,0,"Open"),open(context,ExpenseWidget.ACTION_HOME,2));
            }
        }
    }
    private static String rupees(long paise){java.text.NumberFormat f=java.text.NumberFormat.getCurrencyInstance(new Locale("en","IN"));f.setMaximumFractionDigits(paise%100==0?0:2);f.setMinimumFractionDigits(paise%100==0?0:2);return f.format(paise/100.0);}
    private static PendingIntent open(Context context,String action,int request){return PendingIntent.getActivity(context,request,new Intent(context,MainActivity.class).setAction(action).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
    /** What one reminder says. A {@code total} of zero leaves the progress bar out. */
    private static final class Card{
        final String title,text,button;final int done,total;
        Card(String title,String text,int done,int total,String button){this.title=title;this.text=text;this.done=done;this.total=total;this.button=button;}
    }
    /** One small design for every reminder. The only logo is the one Android puts beside it. */
    private static void post(Context context,int id,Card card,PendingIntent tap){
        NotificationManager manager=(NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE);if(manager==null)return;
        manager.createNotificationChannel(new NotificationChannel(CHANNEL,"Reminders",NotificationManager.IMPORTANCE_DEFAULT));
        RemoteViews small=views(context,card,tap),big=views(context,card,tap);
        if(card.total>0){big.setViewVisibility(R.id.note_progress,android.view.View.VISIBLE);big.setProgressBar(R.id.note_progress,card.total,card.done,false);}
        manager.notify(id,new Notification.Builder(context,CHANNEL).setSmallIcon(R.drawable.ic_stat_ring).setColor(0xff2f63a6).setContentTitle(card.title).setContentText(card.text)
            .setStyle(new Notification.DecoratedCustomViewStyle()).setCustomContentView(small).setCustomBigContentView(big).setContentIntent(tap).setAutoCancel(true).setVisibility(Notification.VISIBILITY_PRIVATE).build());
    }
    private static RemoteViews views(Context context,Card card,PendingIntent tap){
        RemoteViews views=new RemoteViews(context.getPackageName(),R.layout.notification_reminder);views.setTextViewText(R.id.note_title,card.title);views.setTextViewText(R.id.note_text,card.text);views.setTextViewText(R.id.note_button,card.button);views.setOnClickPendingIntent(R.id.note_button,tap);return views;
    }
}
