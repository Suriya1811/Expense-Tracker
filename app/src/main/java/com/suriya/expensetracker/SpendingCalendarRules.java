package com.suriya.expensetracker;
import java.util.Calendar;
import java.util.Locale;
/** Small, UI-independent helpers for the spending calendar. */
final class SpendingCalendarRules {
 private SpendingCalendarRules(){}
 static boolean isFuture(Calendar day,Calendar now){Calendar today=(Calendar)now.clone();today.set(Calendar.HOUR_OF_DAY,0);today.set(Calendar.MINUTE,0);today.set(Calendar.SECOND,0);today.set(Calendar.MILLISECOND,0);Calendar date=(Calendar)day.clone();date.set(Calendar.HOUR_OF_DAY,0);date.set(Calendar.MINUTE,0);date.set(Calendar.SECOND,0);date.set(Calendar.MILLISECOND,0);return date.after(today);}
 static int mondayOffset(Calendar first){return (first.get(Calendar.DAY_OF_WEEK)+5)%7;}
 static boolean includeDebit(String kind,String category,String bank,long when,int type,String selectedCategory,String selectedBank,Long from,long until){
  return "Expense".equals(kind)&&type!=1&&(selectedBank==null||selectedBank.equals(bank))&&(selectedCategory==null||selectedCategory.equalsIgnoreCase(category))&&(from==null||(when>=from&&when<until));
 }
 /** 10673551 paise as "1,06,735.51": the last three digits, then pairs. */
 static String indian(long paise){
  long size=Math.abs(paise);String digits=Long.toString(size/100);
  if(digits.length()>3)digits=digits.substring(0,digits.length()-3).replaceAll("\\B(?=(\\d\\d)+$)",",")+","+digits.substring(digits.length()-3);
  return (paise<0?"-":"")+digits+"."+(size%100<10?"0":"")+size%100;
 }
 /** Whole rupees, for cards and charts where paise only add noise. */
 static String whole(long paise){String full=indian(Math.round(paise/100.0)*100);return full.substring(0,full.length()-3);}
 static String amount(long paise){if(paise<100000)return "₹"+(paise%100==0?Long.toString(paise/100):String.format(Locale.US,"%.2f",paise/100.0));if(paise<10000000)return "₹"+String.format(Locale.US,paise<1000000?"%.1fk":"%.0fk",paise/100000.0);return "₹"+String.format(Locale.US,"%.1fL",paise/10000000.0);}
}
