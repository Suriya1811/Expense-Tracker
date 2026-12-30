package com.suriya.expensetracker;

import java.util.*;

/** Finds payments that come back about once a month: rent, recharges, subscriptions. */
final class RepeatRules {
    static final class Payment {
        final String key,name;final long amount,date;
        Payment(String key,String name,long amount,long date){this.key=key;this.name=name;this.amount=amount;this.date=date;}
    }
    static final class Repeat {
        final String name;final long amount,next;final int months;
        Repeat(String name,long amount,long next,int months){this.name=name;this.amount=amount;this.next=next;this.months=months;}
    }
    private RepeatRules(){}

    /** A repeat: the same payee and nearly the same amount in three or more months, near the same day, once a month. */
    static List<Repeat> find(List<Payment> payments,long now){
        Map<String,List<Payment>> byPayee=new LinkedHashMap<>();
        /* Under fifty rupees it is a tea or a snack, not a bill. */
        for(Payment p:payments){if(p.key.isEmpty()||p.amount<5000)continue;List<Payment> list=byPayee.get(p.key);if(list==null){list=new ArrayList<>();byPayee.put(p.key,list);}list.add(p);}
        List<Repeat> out=new ArrayList<>();
        for(List<Payment> list:byPayee.values()){
            Collections.sort(list,(x,y)->Long.compare(x.amount,y.amount));
            for(int from=0;from<list.size();){
                int to=from+1;while(to<list.size()&&list.get(to).amount<=list.get(from).amount*11/10)to++;
                /* A shop visited often hits the same small amount by chance; a bill is most of what that payee gets. */
                Repeat found=(to-from)*2<list.size()?null:repeat(list.subList(from,to),now);if(found!=null)out.add(found);from=to;
            }
        }
        Collections.sort(out,(x,y)->Long.compare(x.next,y.next));return out;
    }
    private static Repeat repeat(List<Payment> group,long now){
        Set<Integer> months=new HashSet<>();List<Integer> days=new ArrayList<>();Payment last=null;
        for(Payment p:group){Calendar c=Calendar.getInstance();c.setTimeInMillis(p.date);months.add(c.get(Calendar.YEAR)*12+c.get(Calendar.MONTH));days.add(c.get(Calendar.DAY_OF_MONTH));if(last==null||p.date>last.date)last=p;}
        if(months.size()<3||group.size()>months.size()+1||now-last.date>45L*24*60*60*1000)return null;
        Collections.sort(days);int usual=days.get(days.size()/2),near=0;
        for(int day:days){int apart=Math.abs(day-usual);if(Math.min(apart,30-apart)<=5)near++;}
        if(near*4<days.size()*3)return null;
        Calendar next=Calendar.getInstance();next.setTimeInMillis(last.date);
        /* A month end payment can slip into the first days of the next month; count it for the month it was due. */
        if(usual>=26&&next.get(Calendar.DAY_OF_MONTH)<=5)next.add(Calendar.MONTH,-1);
        next.set(Calendar.DAY_OF_MONTH,1);next.add(Calendar.MONTH,1);next.set(Calendar.DAY_OF_MONTH,Math.min(usual,next.getActualMaximum(Calendar.DAY_OF_MONTH)));
        return new Repeat(last.name,last.amount,next.getTimeInMillis(),months.size());
    }
}
