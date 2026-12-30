package com.suriya.expensetracker;

import android.database.Cursor;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

/** Finds payments in every month, by name, note, category or bank, and adds them up. */
final class SearchPage {
    private final MainActivity a;private final Store store;private final Cells cells;
    SearchPage(MainActivity activity,Store database){a=activity;store=database;cells=new Cells(activity);}

    void show(LinearLayout content,String first,java.util.function.Consumer<String> typed){
        a.pageHeader(content,"Search",null);
        EditText field=new EditText(a);field.setHint("Name, note, category or bank");field.setSingleLine(true);field.setText(first);a.styleField(field);content.addView(field);
        LinearLayout results=a.column();content.addView(results);
        field.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int x,int y,int z){}public void onTextChanged(CharSequence s,int x,int y,int z){}public void afterTextChanged(Editable e){typed.accept(e.toString());fill(results,e.toString());}});
        fill(results,first);
    }
    private void fill(LinearLayout results,String query){
        results.removeAllViews();String wanted=query.trim().toLowerCase(Locale.ROOT);if(wanted.isEmpty())return;
        boolean light=a.isLight();long spent=0,received=0;int count=0;List<Object[]> found=new ArrayList<>();
        try(Cursor c=store.getReadableDatabase().rawQuery("SELECT _id,title,category,note,bank,kind,amount,date FROM transactions ORDER BY date DESC",null)){
            while(c.moveToNext()){
                if(!(c.getString(1)+" "+c.getString(2)+" "+c.getString(3)+" "+c.getString(4)).toLowerCase(Locale.ROOT).contains(wanted))continue;
                boolean in="Income".equals(c.getString(5));if(in)received+=c.getLong(6);else spent+=c.getLong(6);count++;
                if(found.size()<100)found.add(new Object[]{c.getLong(0),c.getString(1),c.getString(2),c.getString(3),in,c.getLong(6),c.getLong(7)});
            }
        }
        if(count==0){LinearLayout none=cells.card(results,null);cells.row(none,null,"Nothing found",null,null);return;}
        LinearLayout total=cells.card(results,null);
        cells.row(total,null,"Spent",count+(count==1?" payment":" payments")+" in all months",cells.amount(a.money(spent),17,Tones.ink(light)));
        if(received>0)cells.row(total,null,"Received",null,cells.amount(a.money(received),17,a.accentColor(0xff70dba8)));
        LinearLayout list=cells.card(results,count>100?"Newest 100":"Payments");
        for(Object[] f:found){long id=(Long)f[0];boolean in=(Boolean)f[4];String note=(String)f[3];
            View row=cells.row(list,in?"Salary":(String)f[2],NameRules.show((String)f[1]),new SimpleDateFormat("d MMM yyyy",Locale.ENGLISH).format(new Date((Long)f[6]))+(note.isEmpty()?"":" · "+note),
                cells.amount((in?"+":"−")+a.money((Long)f[5]),15,a.accentColor(in?0xff70dba8:0xffff858c)));
            row.setOnClickListener(v->a.edit(id));}
    }
}
