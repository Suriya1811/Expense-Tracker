package com.suriya.expensetracker;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Recognises only explicit Kotak811 transaction alerts; unknown messages are ignored. */
final class KotakNotificationRules {
    static final String PACKAGE="com.kotak811mobilebankingapp.instantsavingsupiscanandpayrecharge";
    private static final Pattern TITLE=Pattern.compile("(?is)^\\s*(?:₹|rs\\.?|inr)\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)\\s+(paid\\s+to|sent\\s+to|received\\s+from|credited\\s+from)\\s+(.+?)\\s*$");
    private static final Pattern REJECT=Pattern.compile("(?i)\\b(?:otp|one.time.password|verification|offer|coupon|reward|failed|declined|unsuccessful|revers(?:ed|al)|will\\s+be|not\\s+(?:paid|sent|debited|credited))\\b");
    private static final Pattern ACCOUNT=Pattern.compile("(?i)\\b(?:a\\s*/?\\s*c|account|acct|from|to)\\s*(?:no\\.?\\s*)?(?:ending\\s+(?:in\\s*)?)?([x*•]+[0-9]{2,6}|[0-9]{4,6})\\b");
    private KotakNotificationRules(){}
    static final class Result {final long amount;final String kind,payee,account;Result(long a,String k,String p,String ac){amount=a;kind=k;payee=p;account=ac;}}
    static String account(String text){if(text==null)return "";Matcher m=ACCOUNT.matcher(text);if(!m.find())return "";String digits=m.group(1).replaceAll("[^0-9]","");return digits.length()>=4?digits.substring(digits.length()-4):digits;}
    static Result parse(String pkg,String title,String body){
        if(!PACKAGE.equals(pkg)||title==null||body==null||title.length()>500||body.length()>1000||REJECT.matcher(title+" "+body).find())return null;
        Matcher m=TITLE.matcher(title.trim());if(!m.matches())return null;
        String action=m.group(2).toLowerCase(Locale.ROOT),kind=action.startsWith("received")||action.startsWith("credited")?"Income":"Expense";
        String lower=body.toLowerCase(Locale.ROOT);if(kind.equals("Expense")&&!lower.matches("(?s).*\\bdebited\\b.*"))return null;if(kind.equals("Income")&&!lower.matches("(?s).*\\bcredited\\b.*"))return null;
        String payee=m.group(3).replaceAll("\\s+"," ").trim();if(payee.isEmpty()||payee.length()>100)return null;
        try{long amount=new BigDecimal(m.group(1).replace(",","")).movePointRight(2).longValueExact();if(amount<=0||amount>=100000000000L)return null;return new Result(amount,kind,payee,account(body));}catch(Exception e){return null;}
    }
}
