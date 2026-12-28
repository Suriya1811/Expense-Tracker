package com.suriya.expensetracker;

import java.util.*;

/** Finds entries from different sources that may be the same payment, so the user can decide. */
final class DuplicateRules {
    private static final long MINUTE=60L*1000;
    static final class Entry{
        final long id,amount,date;final String kind,bank,title;final boolean timed;final Set<String> sources=new TreeSet<>();
        Entry(long id,long amount,String kind,long date,String bank,String title,boolean timed){this.id=id;this.amount=amount;this.kind=kind;this.date=date;this.bank=bank==null?"":bank;this.title=title==null?"":title;this.timed=timed;}
    }
    static final class Pair{final Entry first,second;Pair(Entry first,Entry second){this.first=first;this.second=second;}
        String key(){return Math.min(first.id,second.id)+"-"+Math.max(first.id,second.id)+"-"+first.amount;}}

    private static boolean sameDay(long a,long b){Calendar x=Calendar.getInstance(),y=Calendar.getInstance();x.setTimeInMillis(a);y.setTimeInMillis(b);return x.get(Calendar.YEAR)==y.get(Calendar.YEAR)&&x.get(Calendar.DAY_OF_YEAR)==y.get(Calendar.DAY_OF_YEAR);}
    private static boolean payeesAgree(String a,String b){
        String x=PayeeParser.normalize(a),y=PayeeParser.normalize(b);
        if("SMS transaction".equalsIgnoreCase(a))x="";if("SMS transaction".equalsIgnoreCase(b))y="";
        return x.isEmpty()||y.isEmpty()||x.startsWith(y)||y.startsWith(x);
    }
    /** Two entries from one source are two real payments; entries typed by hand are only compared with captured ones. */
    static boolean possible(Entry a,Entry b){
        if(a.amount!=b.amount||!a.kind.equals(b.kind))return false;
        if(!a.bank.isEmpty()&&!b.bank.isEmpty()&&!a.bank.equalsIgnoreCase(b.bank))return false;
        if(a.sources.isEmpty()&&b.sources.isEmpty())return false;
        if(!Collections.disjoint(a.sources,b.sources))return false;
        if(a.timed&&b.timed)return Math.abs(a.date-b.date)<=20*MINUTE;
        return sameDay(a.date,b.date)&&payeesAgree(a.title,b.title);
    }
    /** Closest matches first; each entry appears in at most one pair. */
    static List<Pair> find(List<Entry> entries,Set<String> keptBoth){
        Map<String,List<Entry>> byValue=new HashMap<>();
        for(Entry e:entries){String k=e.kind+"|"+e.amount;List<Entry> list=byValue.get(k);if(list==null){list=new ArrayList<>();byValue.put(k,list);}list.add(e);}
        List<Pair> candidates=new ArrayList<>();
        for(List<Entry> list:byValue.values())for(int i=0;i<list.size();i++)for(int j=i+1;j<list.size();j++){Pair p=new Pair(list.get(i),list.get(j));if(possible(p.first,p.second)&&!keptBoth.contains(p.key()))candidates.add(p);}
        Collections.sort(candidates,(x,y)->{int gap=Long.compare(Math.abs(x.first.date-x.second.date),Math.abs(y.first.date-y.second.date));return gap!=0?gap:x.key().compareTo(y.key());});
        Set<Long> used=new HashSet<>();List<Pair> out=new ArrayList<>();
        for(Pair p:candidates)if(!used.contains(p.first.id)&&!used.contains(p.second.id)){used.add(p.first.id);used.add(p.second.id);out.add(p);}
        return out;
    }
}
