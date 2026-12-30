package com.suriya.expensetracker;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.database.Cursor;
import android.view.View;
import android.widget.LinearLayout;
import java.text.SimpleDateFormat;
import java.util.*;

/** Money to get back and money to give back. Payments are marked from their edit screen. */
final class LoanPage {
    private final MainActivity a;private final Store store;private final Cells cells;
    LoanPage(MainActivity activity,Store database){a=activity;store=database;cells=new Cells(activity);}

    static long total(Store store,String kind){
        try(Cursor c=store.getReadableDatabase().rawQuery("SELECT IFNULL(SUM(amount),0) FROM transactions WHERE loan=?",new String[]{kind})){return c.moveToFirst()?c.getLong(0):0;}
    }
    void show(LinearLayout content){
        a.pageHeader(content,"Lent and borrowed",null);
        boolean any=group(content,"get","To get back");any|=group(content,"give","To give back");any|=group(content,"done","Settled");
        if(!any){LinearLayout card=cells.card(content,null);cells.row(card,null,"Nothing marked yet","Open a payment and switch on “I should get this back”.",null);}
    }
    private boolean group(LinearLayout content,String kind,String heading){
        LinearLayout card=null;
        try(Cursor c=store.getReadableDatabase().rawQuery("SELECT _id,title,note,amount,date FROM transactions WHERE loan=? ORDER BY date DESC LIMIT 100",new String[]{kind})){
            while(c.moveToNext()){
                if(card==null)card=cells.card(content,heading+("done".equals(kind)?"":" · "+a.money(total(store,kind))));
                long id=c.getLong(0);String name=NameRules.show(c.getString(1)),note=c.getString(2);
                View row=cells.row(card,"Transfers",name,new SimpleDateFormat("d MMM yyyy",Locale.ENGLISH).format(new Date(c.getLong(4)))+(note.isEmpty()?"":" · "+note),cells.amount(a.money(c.getLong(3)),15,Tones.ink(a.isLight())));
                row.setOnClickListener(v->{
                    if("done".equals(kind)){a.edit(id);return;}
                    a.showStyled(new AlertDialog.Builder(a).setTitle(name).setMessage("Has this been paid back?").setNegativeButton("Open payment",(d,w)->a.edit(id)).setPositiveButton("Mark settled",(d,w)->{ContentValues v2=new ContentValues();v2.put("loan","done");store.getWritableDatabase().update("transactions",v2,"_id=?",new String[]{""+id});a.refresh();}));
                });
            }
        }
        return card!=null;
    }
}
