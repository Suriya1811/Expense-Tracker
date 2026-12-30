package com.suriya.expensetracker;

import android.content.Context;
import android.database.Cursor;
import java.util.*;

/** Own transfers stay in the list but are left out of what was spent and received. */
final class Transfers {
    private Transfers(){}
    static Set<Long> ids(Context context,Store store){
        String owner=context.getSharedPreferences("profile",Context.MODE_PRIVATE).getString("name","");
        List<TransferRules.Entry> entries=new ArrayList<>();Calendar clock=Calendar.getInstance();
        try(Cursor c=store.getReadableDatabase().rawQuery("SELECT _id,amount,kind,bank,title,date FROM transactions",null)){
            while(c.moveToNext()){long date=c.getLong(5);clock.setTimeInMillis(date);entries.add(new TransferRules.Entry(c.getLong(0),c.getLong(1),"Income".equals(c.getString(2)),c.getString(3),c.getString(4),date,!(clock.get(Calendar.HOUR_OF_DAY)==12&&clock.get(Calendar.MINUTE)==0)));}
        }
        return TransferRules.match(entries,owner);
    }
    /** A condition to add after a WHERE clause. */
    static String skip(Set<Long> ids){
        if(ids.isEmpty())return "";StringBuilder list=new StringBuilder();for(long id:ids){if(list.length()>0)list.append(',');list.append(id);}
        return " AND _id NOT IN ("+list+")";
    }
}
