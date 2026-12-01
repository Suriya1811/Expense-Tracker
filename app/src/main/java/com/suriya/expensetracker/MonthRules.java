package com.suriya.expensetracker;

import java.util.Calendar;
import java.util.TreeMap;
import java.util.TreeSet;

/** Helpers for showing the current calendar month alongside recorded history. */
final class MonthRules {
    static void includeCurrent(TreeMap<Integer,TreeSet<Integer>> months,Calendar now){
        int year=now.get(Calendar.YEAR),month=now.get(Calendar.MONTH);
        if(!months.containsKey(year))months.put(year,new TreeSet<Integer>());
        months.get(year).add(month);
    }
    static Calendar step(TreeMap<Integer,TreeSet<Integer>> months,Calendar selected,int direction){
        int chosen=selected.get(Calendar.YEAR)*12+selected.get(Calendar.MONTH),candidate=direction<0?Integer.MIN_VALUE:Integer.MAX_VALUE;
        for(java.util.Map.Entry<Integer,TreeSet<Integer>> year:months.entrySet())for(int m:year.getValue()){int value=year.getKey()*12+m;if(direction<0&&value<chosen&&value>candidate)candidate=value;if(direction>0&&value>chosen&&value<candidate)candidate=value;}
        if(candidate==Integer.MIN_VALUE||candidate==Integer.MAX_VALUE)return null;Calendar result=Calendar.getInstance();result.clear();result.set(Math.floorDiv(candidate,12),Math.floorMod(candidate,12),1);return result;
    }
    static boolean isCurrent(Calendar selected,Calendar now){
        return selected.get(Calendar.YEAR)==now.get(Calendar.YEAR)&&selected.get(Calendar.MONTH)==now.get(Calendar.MONTH);
    }
    static boolean changed(Calendar previous,Calendar now){return !isCurrent(previous,now);}
}
