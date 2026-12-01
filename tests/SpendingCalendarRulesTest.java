package com.suriya.expensetracker;
import java.util.Calendar;
public class SpendingCalendarRulesTest {
 static void check(boolean v,String s){if(!v)throw new AssertionError(s);}
 public static void main(String[] args){
  Calendar c=Calendar.getInstance();c.clear();c.set(2026,Calendar.DECEMBER,1);check(SpendingCalendarRules.mondayOffset(c)==1,"Tuesday offset");
  Calendar now=(Calendar)c.clone();now.set(Calendar.HOUR_OF_DAY,20);check(!SpendingCalendarRules.isFuture(c,now),"today enabled");c.add(Calendar.DAY_OF_MONTH,1);check(SpendingCalendarRules.isFuture(c,now),"tomorrow disabled");c.add(Calendar.DAY_OF_MONTH,-2);check(!SpendingCalendarRules.isFuture(c,now),"yesterday enabled");
  c.set(2024,Calendar.FEBRUARY,1);check(c.getActualMaximum(Calendar.DAY_OF_MONTH)==29,"leap year");
  check(SpendingCalendarRules.includeDebit("Expense","Food","Kotak",100,0,null,null,null,0),"debit included");
  check(!SpendingCalendarRules.includeDebit("Income","Food","Kotak",100,0,null,null,null,0),"credit excluded");
  check(!SpendingCalendarRules.includeDebit("Expense","Food","Kotak",100,1,null,null,null,0),"credit filter");
  check(!SpendingCalendarRules.includeDebit("Expense","Food","Kotak",100,0,"Fuel",null,null,0),"category filter");
  check(!SpendingCalendarRules.includeDebit("Expense","Food","Kotak",100,0,null,"IOB",null,0),"bank filter");
  check(SpendingCalendarRules.includeDebit("Expense","Food","Kotak",100,0,"food","Kotak",100L,200),"inclusive start");
  check(!SpendingCalendarRules.includeDebit("Expense","Food","Kotak",200,0,null,null,100L,200),"exclusive end");
  check("₹22.50".equals(SpendingCalendarRules.amount(2250)),"paise");check("₹13k".equals(SpendingCalendarRules.amount(1300000)),"thousands");
  System.out.println("Spending calendar checks passed");
 }
}
