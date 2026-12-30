package com.suriya.expensetracker;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.*;
import org.json.*;

/** The categories offered when sorting a payment. The user owns this list; a name typed once is not added to it. */
final class Categories {
    private static final String KEY="categories";
    private static final String[] FIRST={"Food","Snacks","Groceries","Clothes","Transport","Bills","Shopping","Health","Entertainment","Fuel","Home","PG Rent","Transfers"};
    private Categories(){}

    private static SharedPreferences prefs(Context c){return c.getSharedPreferences("profile",Context.MODE_PRIVATE);}

    static List<String> list(Context c){
        String saved=prefs(c).getString(KEY,null);
        if(saved!=null)try{JSONArray all=new JSONArray(saved);List<String> names=new ArrayList<>();for(int i=0;i<all.length();i++)names.add(all.getString(i));return names;}catch(JSONException ignored){/* Fall back to the starting list. */}
        return new ArrayList<>(Arrays.asList(FIRST));
    }
    /** Names the app uses itself, and the catch-all the user asked never to see. */
    static boolean reserved(String name){String n=name.trim().toLowerCase(Locale.ROOT);return n.isEmpty()||n.equals("uncategorized")||n.equals("unknown")||n.equals("other")||n.equals("all categories");}
    static boolean has(Context c,String name){for(String existing:list(c))if(existing.equalsIgnoreCase(name.trim()))return true;return false;}
    static boolean add(Context c,String name){
        if(reserved(name)||has(c,name))return false;
        List<String> names=list(c);names.add(name.trim());save(c,names);return true;
    }
    static void remove(Context c,String name){List<String> names=list(c);names.remove(name);save(c,names);}
    private static void save(Context c,List<String> names){prefs(c).edit().putString(KEY,new JSONArray(names).toString()).apply();}
}
