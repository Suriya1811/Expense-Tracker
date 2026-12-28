package com.suriya.expensetracker;

import java.math.BigDecimal;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.regex.*;

/** Reads Kotak's UPI transaction alerts and NEFT credit alerts. Anything else is left alone. */
final class MailRules {
    static final String SENDER="bankalerts@kotak.bank.in";
    static final class Result{long amount,day,time;String kind,account,payee,reference;}
    private static final Pattern ALERT=Pattern.compile("Rs\\.?\\s?([\\d,]+(?:\\.\\d{1,2})?) has been successfully (credited to|debited from) your Kotak Bank Account ending (\\d{4}) on (\\d{2}-\\d{2}-\\d{2}) (?:from|to) (.{1,80}?) under UPI Reference Number \\(RRN\\) (\\d{12})(?!\\d)");
    private static final Pattern NEFT=Pattern.compile("Rs\\.?\\s?([\\d,]+(?:\\.\\d{1,2})?) has been credited to your Kotak Bank a/c [Xx*]*(\\d{4}) on (\\d{1,2}-[A-Za-z]{3}-\\d{4}) (\\d{2}:\\d{2}:\\d{2}) via NEFT transaction from (.{1,80}?)\\. Your Unique Transaction Reference Number \\(UTR\\) is ?: ?([A-Z0-9]{8,30})");
    private static Result neft(String text){
        Matcher m=NEFT.matcher(text);if(!m.find())return null;Result r=new Result();
        try{r.amount=new BigDecimal(m.group(1).replace(",","")).movePointRight(2).longValueExact();}catch(ArithmeticException|NumberFormatException e){return null;}
        SimpleDateFormat format=new SimpleDateFormat("dd-MMM-yyyy HH:mm:ss",Locale.ENGLISH);format.setLenient(false);
        Date at=format.parse(m.group(3)+" "+m.group(4),new ParsePosition(0)),noon=format.parse(m.group(3)+" 12:00:00",new ParsePosition(0));
        if(r.amount<=0||at==null||noon==null)return null;
        r.time=at.getTime();r.day=noon.getTime();r.kind="Income";r.account=m.group(2);r.payee=m.group(5).trim();r.reference=m.group(6);return r;
    }
    private static final Pattern SIGNED=Pattern.compile("dkim=pass[^;]*?header\\.(?:i=@?|d=)(?:[\\w-]+\\.)*kotak\\.bank\\.in(?=[\\s;]|$)");

    /** The From address must be the bank's and Gmail must have verified the bank's signature. */
    static boolean trusted(String from,String gmailAuthentication){
        if(from==null||gmailAuthentication==null)return false;String f=from.trim().toLowerCase(Locale.ROOT);
        boolean address=f.equals(SENDER)||f.endsWith("<"+SENDER+">");
        return address&&gmailAuthentication.trim().startsWith("mx.google.com;")&&SIGNED.matcher(gmailAuthentication).find();
    }
    static String plain(String text){
        return text.replaceAll("(?is)<(style|script|head)\\b.*?</\\1>"," ").replaceAll("(?s)<[^>]*>"," ")
            .replace("&nbsp;"," ").replace("&#160;"," ").replace("&amp;","&").replace('\u00a0',' ').replaceAll("\\s+"," ").trim();
    }
    static Result parse(String body){
        if(body==null)return null;String text=plain(body);Matcher m=ALERT.matcher(text);if(!m.find())return neft(text);Result r=new Result();
        try{r.amount=new BigDecimal(m.group(1).replace(",","")).movePointRight(2).longValueExact();}catch(ArithmeticException|NumberFormatException e){return null;}
        SimpleDateFormat format=new SimpleDateFormat("dd-MM-yy HH",Locale.ENGLISH);format.setLenient(false);String day=m.group(4)+" 12";ParsePosition position=new ParsePosition(0);Date date=format.parse(day,position);
        if(r.amount<=0||date==null||position.getIndex()!=day.length())return null;
        r.day=date.getTime();r.kind=m.group(2).startsWith("credited")?"Income":"Expense";r.account=m.group(3);r.payee=m.group(5).trim();r.reference=m.group(6);return r;
    }
}
