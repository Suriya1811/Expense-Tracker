package com.suriya.expensetracker;
import java.util.*;
public final class MonthRulesTest {
 static Calendar month(int y,int m){Calendar c=Calendar.getInstance();c.clear();c.set(y,m-1,1);return c;}
 static void check(boolean c,String m){if(!c)throw new AssertionError(m);}
 public static void main(String[] args){TreeMap<Integer,TreeSet<Integer>> history=new TreeMap<>();history.put(2026,new TreeSet<>(Arrays.asList(Calendar.JANUARY,Calendar.MARCH,Calendar.NOVEMBER)));Calendar now=month(2026,12);MonthRules.includeCurrent(history,now);
 check(MonthRules.isCurrent(MonthRules.step(history,now,-1),month(2026,11)),"previous transaction month");check(MonthRules.isCurrent(MonthRules.step(history,month(2026,11),-1),month(2026,3)),"skip empty months");check(MonthRules.isCurrent(MonthRules.step(history,month(2026,3),1),month(2026,11)),"skip empty months forward");check(MonthRules.isCurrent(MonthRules.step(history,month(2026,11),1),now),"return to empty current month");check(MonthRules.step(history,now,1)==null,"no future month");check(MonthRules.step(history,month(2026,1),-1)==null,"no earlier month");Calendar january=month(2027,1);check(MonthRules.changed(now,january),"calendar rollover");MonthRules.includeCurrent(history,january);check(MonthRules.isCurrent(MonthRules.step(history,now,1),january),"year boundary");System.out.println("Month navigation, empty gaps, current month and year rollover passed");}
}
