package com.suriya.expensetracker;

/** Whether an SMS and a notification for the same account and amount can be one payment. */
final class AlertMatchRules {
    private static final long MINUTE=60L*1000;
    static boolean compatible(String kind,String smsPayee,String notificationPayee,long gap){
        if(gap<0)return false;
        String sms=PayeeParser.normalize(smsPayee),notification=PayeeParser.normalize(notificationPayee);
        if(!sms.isEmpty()&&!notification.isEmpty()&&sms.equals(notification))return gap<=20*MINUTE;
        if("Income".equals(kind)&&(sms.isEmpty()||notification.isEmpty())&&gap<=2*MINUTE)return true;
        /* Some SMS cut the payee name at 20 characters. */
        return "Expense".equals(kind)&&gap<=5*MINUTE&&!sms.isEmpty()&&!notification.isEmpty()&&sms.length()==20
            &&notification.length()>sms.length()&&sms.length()*2>=notification.length()&&notification.startsWith(sms);
    }
}
