package com.suriya.expensetracker;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Whether two records for the same account and amount can be one payment. */
final class AlertMatchRules {
    private static final Pattern ACCOUNT=Pattern.compile("(?i)\\b(?:a\\s*/?\\s*c|account|acct|from|to)\\s*(?:no\\.?\\s*)?(?:ending\\s+(?:in\\s*)?)?([x*•]+[0-9]{2,6}|[0-9]{4,6})\\b");
    static String account(String text){if(text==null)return "";Matcher m=ACCOUNT.matcher(text);if(!m.find())return "";String digits=m.group(1).replaceAll("[^0-9]","");return digits.length()>=4?digits.substring(digits.length()-4):digits;}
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
