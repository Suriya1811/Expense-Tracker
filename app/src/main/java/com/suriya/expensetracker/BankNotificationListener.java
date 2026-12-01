package com.suriya.expensetracker;

import android.app.Notification;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

/** Processes only supported Kotak811 transaction notifications on this device. */
public final class BankNotificationListener extends NotificationListenerService {
    @Override public void onNotificationPosted(StatusBarNotification sbn){process(sbn);}
    @Override public void onListenerConnected(){super.onListenerConnected();StatusBarNotification[] active=getActiveNotifications();if(active!=null)for(StatusBarNotification sbn:active)if(sbn.getPostTime()>=System.currentTimeMillis()-24L*60*60*1000)process(sbn);}
    private void process(StatusBarNotification sbn){
        if(sbn==null||!KotakNotificationRules.PACKAGE.equals(sbn.getPackageName()))return;
        Notification n=sbn.getNotification();if(n==null||(n.flags&Notification.FLAG_GROUP_SUMMARY)!=0)return;
        Bundle e=n.extras;if(e==null)return;CharSequence title=e.getCharSequence(Notification.EXTRA_TITLE);CharSequence text=e.getCharSequence(Notification.EXTRA_BIG_TEXT);if(text==null)text=e.getCharSequence(Notification.EXTRA_TEXT);
        if(title==null||text==null)return;String t=title.toString(),b=text.toString();long date=sbn.getPostTime();String key=sbn.getKey();
        if(KotakNotificationRules.parse(sbn.getPackageName(),t,b)==null)return;
        android.content.Context app=getApplicationContext();ExpenseWidget.execute(()->{try(Store store=new Store(app)){if(store.importKotakNotification(key,t,b,date))ExpenseWidget.updateAllNow(app);}});
    }
}
