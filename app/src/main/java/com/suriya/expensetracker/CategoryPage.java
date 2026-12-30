package com.suriya.expensetracker;

import android.app.AlertDialog;
import android.database.Cursor;
import android.view.View;
import android.widget.*;
import java.util.*;

/** Every category, with a way to add one or take one off the list. */
final class CategoryPage {
    private final MainActivity a;private final Store store;private final Cells cells;
    CategoryPage(MainActivity activity,Store database){a=activity;store=database;cells=new Cells(activity);}

    void show(LinearLayout content){
        a.pageHeader(content,"Categories",null);
        LinkedHashMap<String,Integer> used=new LinkedHashMap<>();
        try(Cursor c=store.getReadableDatabase().rawQuery("SELECT category,COUNT(*) FROM transactions WHERE kind='Expense' AND category!='' GROUP BY category ORDER BY COUNT(*) DESC",null)){while(c.moveToNext())used.put(c.getString(0),c.getInt(1));}
        List<String> mine=Categories.list(a);mine.sort((x,y)->{int most=Integer.compare(used.getOrDefault(y,0),used.getOrDefault(x,0));return most!=0?most:x.compareToIgnoreCase(y);});

        LinearLayout list=cells.card(content,"Your categories");
        for(String name:mine){
            TextView delete=cells.text("Delete",14,a.accentColor(0xffff858c));delete.setPadding(a.dp(10),a.dp(10),0,a.dp(10));delete.setClickable(true);delete.setFocusable(true);delete.setContentDescription("Delete "+name);
            delete.setOnClickListener(v->confirm(name));
            cells.row(list,name,name,count(used.getOrDefault(name,0)),delete);
        }
        View add=cells.row(list,null,"Add a category",null,cells.text("＋",20,Tones.accent(a.isLight())));add.setOnClickListener(v->add());

        List<String> typed=new ArrayList<>();for(String name:used.keySet())if(!Categories.reserved(name)&&!Categories.has(a,name)&&!"Salary".equals(name))typed.add(name);
        if(typed.isEmpty())return;
        LinearLayout others=cells.card(content,"On your payments, not in your list");
        for(String name:typed){
            View row=cells.row(others,name,name,count(used.get(name)),cells.text("Add",14,Tones.accent(a.isLight())));
            row.setOnClickListener(v->{Categories.add(a,name);a.refresh();});
        }
    }
    private static String count(int n){return n==0?"Not used yet":n+(n==1?" payment":" payments");}
    private void confirm(String name){
        a.showStyled(new AlertDialog.Builder(a).setTitle("Delete "+name+"?").setMessage("It will no longer be offered, and payees remembered under it are forgotten. Payments already marked "+name+" keep that name.")
            .setNegativeButton("Cancel",null).setPositiveButton("Delete",(d,w)->{Categories.remove(a,name);store.getWritableDatabase().delete("payee_rules","category=? COLLATE NOCASE",new String[]{name});a.refresh();}));
    }
    private void add(){
        EditText input=new EditText(a);input.setHint("Category name");a.styleField(input);LinearLayout box=a.column();box.setPadding(a.dp(22),a.dp(8),a.dp(22),0);box.addView(input);
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle("New category").setView(box).setNegativeButton("Cancel",null).setPositiveButton("Add",null).create();
        dialog.setOnShowListener(x->dialog.getButton(-1).setOnClickListener(w->{
            String name=input.getText().toString().trim();
            if(name.isEmpty()||name.length()>40){input.setError("Enter up to 40 characters");return;}
            if(!Categories.add(a,name)){input.setError("That name is already used");return;}
            dialog.dismiss();a.refresh();
        }));
        a.showStyled(dialog);
    }
}
