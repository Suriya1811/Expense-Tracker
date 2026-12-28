package com.suriya.expensetracker;
import java.util.*;
/** Synthetic names only. */
public class DuplicateRulesTest {
    static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);}
    static long at(int day,int hour,int minute){Calendar c=Calendar.getInstance();c.clear();c.set(2027,Calendar.JANUARY,day,hour,minute);return c.getTimeInMillis();}
    static DuplicateRules.Entry entry(long id,long amount,long date,String title,boolean timed,String... sources){DuplicateRules.Entry e=new DuplicateRules.Entry(id,amount,"Expense",date,"Kotak",title,timed);e.sources.addAll(Arrays.asList(sources));return e;}
    public static void main(String[] args){
        check(DuplicateRules.possible(entry(1,2000,at(5,10,0),"Demo Shop",true,"mail"),entry(2,2000,at(5,10,19),"demo@upi",true,"sms")),"two sources close in time");
        check(!DuplicateRules.possible(entry(1,2000,at(5,10,0),"Demo Shop",true,"mail"),entry(2,2000,at(5,10,21),"Demo Shop",true,"sms")),"too far apart");
        check(!DuplicateRules.possible(entry(1,2000,at(5,10,0),"Demo Shop",true,"sms"),entry(2,2000,at(5,10,1),"Demo Shop",true,"sms")),"same source means two payments");
        check(DuplicateRules.possible(entry(1,2000,at(5,12,0),"Demo Shop",false,"pdf"),entry(2,2000,at(5,18,0),"Demo Shop",true,"mail")),"statement row without a time");
        check(!DuplicateRules.possible(entry(1,2000,at(5,12,0),"Demo Shop",false,"pdf"),entry(2,2000,at(6,12,0),"Demo Shop",true,"mail")),"another day");
        check(!DuplicateRules.possible(entry(1,2000,at(5,12,0),"Demo Shop",false,"pdf"),entry(2,2000,at(5,9,0),"Other Cafe",true,"mail")),"different payee");
        check(!DuplicateRules.possible(entry(1,2000,at(5,10,0),"Demo Shop",true),entry(2,2000,at(5,10,0),"Demo Shop",true)),"two typed entries");
        check(!DuplicateRules.possible(entry(1,2000,at(5,10,0),"Demo Shop",true,"mail"),entry(2,2100,at(5,10,0),"Demo Shop",true,"sms")),"different amount");
        List<DuplicateRules.Entry> list=Arrays.asList(entry(1,2000,at(5,10,0),"Demo",true,"mail"),entry(2,2000,at(5,10,1),"Demo",true,"sms"),entry(3,2000,at(5,10,9),"Demo",true,"notification"));
        List<DuplicateRules.Pair> pairs=DuplicateRules.find(list,new HashSet<>());
        check(pairs.size()==1&&pairs.get(0).key().equals("1-2-2000"),"closest pair, each entry once");
        check(DuplicateRules.find(list.subList(0,2),Collections.singleton("1-2-2000")).isEmpty(),"kept both is not asked again");
        System.out.println("Duplicate checks passed");
    }
}
