package com.suriya.expensetracker;

import java.util.*;

/** Finds money the user moved between their own accounts: it left one bank and reached another. */
final class TransferRules {
    static final class Entry {
        final long id,amount,date;final boolean income,timed;final String bank,title;
        Entry(long id,long amount,boolean income,String bank,String title,long date,boolean timed){this.id=id;this.amount=amount;this.income=income;this.bank=bank==null?"":bank;this.title=title==null?"":title;this.date=date;this.timed=timed;}
    }
    private static final long CLOSE=30L*60*1000;
    private TransferRules(){}

    /** Ids of both sides of each transfer. One side must carry the owner's name, so equal amounts alone never match. */
    static Set<Long> match(List<Entry> entries,String owner){
        Set<Long> found=new HashSet<>();if(letters(owner).length()<6)return found;
        List<Entry> sorted=new ArrayList<>(entries);Collections.sort(sorted,(x,y)->x.date!=y.date?Long.compare(x.date,y.date):Long.compare(x.id,y.id));
        Map<Long,List<Entry>> received=new HashMap<>();
        for(Entry e:sorted)if(e.income){List<Entry> same=received.get(e.amount);if(same==null){same=new ArrayList<>();received.put(e.amount,same);}same.add(e);}
        for(Entry out:sorted){
            if(out.income||out.bank.isEmpty())continue;List<Entry> same=received.get(out.amount);if(same==null)continue;
            Entry best=null;
            for(Entry in:same){
                if(found.contains(in.id)||in.bank.isEmpty()||in.bank.equalsIgnoreCase(out.bank))continue;
                if(!together(out,in)||!(own(out.title,owner)||own(in.title,owner)))continue;
                if(best==null||Math.abs(in.date-out.date)<Math.abs(best.date-out.date))best=in;
            }
            if(best!=null){found.add(out.id);found.add(best.id);}
        }
        return found;
    }
    /** Within half an hour, or on the same day when one side has a date only. */
    private static boolean together(Entry x,Entry y){
        if(x.timed&&y.timed)return Math.abs(x.date-y.date)<=CLOSE;
        Calendar a=Calendar.getInstance(),b=Calendar.getInstance();a.setTimeInMillis(x.date);b.setTimeInMillis(y.date);
        return a.get(Calendar.YEAR)==b.get(Calendar.YEAR)&&a.get(Calendar.DAY_OF_YEAR)==b.get(Calendar.DAY_OF_YEAR);
    }
    /** Banks shorten names, so either one may be the start of the other. */
    static boolean own(String title,String owner){
        String t=letters(title),o=letters(owner);return t.length()>=6&&o.length()>=6&&(t.startsWith(o)||o.startsWith(t));
    }
    private static String letters(String value){return value==null?"":value.toUpperCase(Locale.ROOT).replaceAll("[^A-Z]","");}
}
