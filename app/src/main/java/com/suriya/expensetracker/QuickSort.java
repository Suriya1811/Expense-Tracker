package com.suriya.expensetracker;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

/** Gives a category to this month's uncategorized payments, one payee at a time. */
final class QuickSort {
    private static final class Payee{String name;long total;final ArrayList<Long> ids=new ArrayList<>();final ArrayList<long[]> payments=new ArrayList<>();boolean named;}
    private final MainActivity a;private final Store store;private final ArrayList<Payee> payees=new ArrayList<>();private int index;private boolean remember=true;
    private LinearLayout content;private long start,end;
    private ArrayList<Long> lastIds;private String lastName,lastRule;private boolean lastRemembered;
    QuickSort(MainActivity activity,Store database){a=activity;store=database;}

    private TextView label(String value,int size,int color){TextView t=new TextView(a);t.setText(value);t.setTextSize(size);t.setTextColor(color);return t;}
    private GradientDrawable box(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(a.dp(radius));return d;}

    void show(LinearLayout into,Calendar month){
        content=into;Calendar next=(Calendar)month.clone();next.add(Calendar.MONTH,1);start=month.getTimeInMillis();end=next.getTimeInMillis();
        LinkedHashMap<String,Payee> found=new LinkedHashMap<>();
        try(Cursor c=store.getReadableDatabase().rawQuery("SELECT _id,title,amount,date FROM transactions WHERE kind='Expense' AND category='Uncategorized' AND date>=? AND date<?"+Transfers.skip(Transfers.ids(a,store))+" ORDER BY date DESC",new String[]{""+start,""+end})){
            while(c.moveToNext()){String title=c.getString(1),normal=PayeeParser.normalize(title);boolean named=!normal.isEmpty()&&!"SMS transaction".equalsIgnoreCase(title);
                String key=named?normal:"#"+c.getLong(0);Payee p=found.get(key);if(p==null){p=new Payee();p.name=title;p.named=named;found.put(key,p);}p.total+=c.getLong(2);p.ids.add(c.getLong(0));p.payments.add(new long[]{c.getLong(3),c.getLong(2)});}
        }
        payees.clear();payees.addAll(found.values());Collections.sort(payees,(x,y)->Long.compare(y.total,x.total));index=0;lastIds=null;draw();
    }
    private void draw(){
        boolean light=a.isLight();int ink=Tones.ink(light),muted=Tones.muted(light),accent=Tones.accent(light);content.removeAllViews();
        a.pageHeader(content,"Quick sort",a::showHome);a.space(content,4);
        ProgressLine progress=new ProgressLine(a,Tones.line(light),accent);progress.set(payees.isEmpty()?1:(float)index/payees.size());content.addView(progress,new LinearLayout.LayoutParams(-1,a.dp(3)));a.space(content,18);
        if(index>=payees.size()){
            a.space(content,60);TextView tick=label("✓",36,accent);tick.setGravity(Gravity.CENTER);GradientDrawable circle=box(0,44);circle.setStroke(a.dp(1),accent);tick.setBackground(circle);LinearLayout.LayoutParams tickLp=new LinearLayout.LayoutParams(a.dp(88),a.dp(88));tickLp.gravity=Gravity.CENTER_HORIZONTAL;content.addView(tick,tickLp);a.space(content,18);
            TextView all=label("All sorted",26,ink);all.setGravity(Gravity.CENTER);content.addView(all);
        }else{
            Payee p=payees.get(index);TextView step=label("Payee "+(index+1)+" of "+payees.size(),12,muted);step.setGravity(Gravity.CENTER);content.addView(step);
            LinearLayout card=a.column();card.setGravity(Gravity.CENTER_HORIZONTAL);card.setPadding(a.dp(18),a.dp(22),a.dp(18),a.dp(22));card.setBackground(box(Tones.surface(light),Look.CARD));
            TextView amount=label(a.money(p.total),36,ink);amount.setTypeface(Fonts.display(a));amount.setFontFeatureSettings("tnum");amount.setGravity(Gravity.CENTER);card.addView(amount);
            TextView name=label(NameRules.show(p.name),17,ink);name.setTypeface(Fonts.medium(a));name.setGravity(Gravity.CENTER);card.addView(name);TextView times=label(p.ids.size()+(p.ids.size()==1?" payment this month":" payments this month"),12,muted);times.setGravity(Gravity.CENTER);card.addView(times);addWhen(card,p,ink,muted);
            a.space(content,8);content.addView(card);a.space(content,12);
            if(p.named){Switch keep=new Switch(a);keep.setText("Remember for this payee");keep.setTextColor(ink);keep.setTextSize(13);keep.setChecked(remember);keep.setOnCheckedChangeListener((v,on)->remember=on);content.addView(keep,new LinearLayout.LayoutParams(-1,a.dp(48)));}
            a.space(content,6);
            LinkedHashSet<String> names=new LinkedHashSet<>();
            try(Cursor c=store.getReadableDatabase().rawQuery("SELECT category FROM transactions WHERE kind='Expense' AND category!='' GROUP BY category ORDER BY COUNT(*) DESC",null)){while(c.moveToNext())names.add(c.getString(0));}
            java.util.List<String> mine=Categories.list(a);names.addAll(mine);names.retainAll(mine);
            LinearLayout line=null;int column=0;
            for(String category:names){
                if(column%2==0){line=new LinearLayout(a);content.addView(line);}
                TextView choice=label(category,14,ink);CategoryIcons.before(choice,category);choice.setPadding(a.dp(14),0,a.dp(10),0);choice.setGravity(Gravity.CENTER_VERTICAL);choice.setSingleLine(true);choice.setBackground(box(Tones.surface(light),100));choice.setClickable(true);choice.setFocusable(true);
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,a.dp(50),1);lp.setMargins(a.dp(4),a.dp(4),a.dp(4),a.dp(4));line.addView(choice,lp);choice.setOnClickListener(v->assign(p,category,true));column++;
            }
            if(column%2==0){line=new LinearLayout(a);content.addView(line);}
            /* A name typed here goes on this payment only; the list is managed under Profile. */
            TextView fresh=label("+ New",14,accent);fresh.setTypeface(Fonts.semibold(a));fresh.setGravity(Gravity.CENTER);fresh.setBackground(box(Tones.surface(light),100));fresh.setClickable(true);fresh.setFocusable(true);fresh.setOnClickListener(v->typeCategory(p));
            LinearLayout.LayoutParams cell=new LinearLayout.LayoutParams(0,a.dp(50),1);cell.setMargins(a.dp(4),a.dp(4),a.dp(4),a.dp(4));line.addView(fresh,cell);
            if(column%2==0)line.addView(new View(a),new LinearLayout.LayoutParams(0,a.dp(50),1));
            a.space(content,10);LinearLayout foot=new LinearLayout(a);
            if(lastIds!=null)foot.addView(pill("Undo last",accent,light,v->undo()),half(0));
            /* Not knowing this one says nothing about the next, so it is never remembered for the payee. */
            foot.addView(pill("Unknown",ink,light,v->assign(p,"Unknown",false)),half(1));content.addView(foot);
        }
        /* After the last payee there is no Unknown to sit beside. */
        if(lastIds!=null&&index>=payees.size()){LinearLayout foot=new LinearLayout(a);foot.addView(pill("Undo last",accent,light,v->undo()),half(0));content.addView(foot);}
    }
    /** When each payment was made, newest first. Statement imports carry a date only, stored as noon. */
    private void addWhen(LinearLayout card,Payee p,int ink,int muted){
        a.space(card,10);
        for(int i=0;i<p.payments.size()&&i<5;i++){
            Date date=new Date(p.payments.get(i)[0]);String when=new SimpleDateFormat("EEE, d MMM",Locale.ENGLISH).format(date);
            if(!new SimpleDateFormat("HH:mm",Locale.US).format(date).equals("12:00"))when+=" · "+new SimpleDateFormat("h:mm a",Locale.ENGLISH).format(date);
            if(p.payments.size()>1)when+="   "+a.money(p.payments.get(i)[1]);
            TextView line=label(when,14,ink);line.setGravity(Gravity.CENTER);line.setPadding(0,a.dp(2),0,a.dp(2));card.addView(line);
        }
        if(p.payments.size()>5){TextView more=label("+"+(p.payments.size()-5)+" more",12,muted);more.setGravity(Gravity.CENTER);card.addView(more);}
    }
    private void typeCategory(Payee p){
        android.widget.EditText input=new android.widget.EditText(a);input.setHint("Category name");a.styleField(input);LinearLayout box=a.column();box.setPadding(a.dp(22),a.dp(8),a.dp(22),0);box.addView(input);
        android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(a).setTitle("New category").setView(box).setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();
        dialog.setOnShowListener(x->dialog.getButton(-1).setOnClickListener(w->{
            String name=input.getText().toString().trim();
            if(name.length()>40||Categories.reserved(name)){input.setError("Enter a name of your own, up to 40 characters");return;}
            dialog.dismiss();assign(p,name,true);
        }));
        a.showStyled(dialog);
    }
    private TextView pill(String text,int color,boolean light,android.view.View.OnClickListener tap){
        TextView t=label(text,15,color);t.setTypeface(Fonts.semibold(a));t.setGravity(Gravity.CENTER);t.setBackground(box(Tones.surface(light),100));t.setClickable(true);t.setFocusable(true);t.setOnClickListener(tap);return t;
    }
    private LinearLayout.LayoutParams half(int at){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,a.dp(50),1);p.setMargins(a.dp(4),0,a.dp(4),0);return p;}
    private void assign(Payee p,String category,boolean mayRemember){
        ArrayList<Long> ids=new ArrayList<>(p.ids);boolean keep=mayRemember&&p.named&&remember;SQLiteDatabase db=store.getWritableDatabase();
        lastRule=keep?store.categoryFor(p.name):null;lastName=p.name;lastRemembered=keep;
        if(keep){String normal=PayeeParser.normalize(p.name);try(Cursor c=db.rawQuery("SELECT _id,title FROM transactions WHERE kind='Expense' AND category='Uncategorized'",null)){while(c.moveToNext())if(normal.equals(PayeeParser.normalize(c.getString(1)))&&!ids.contains(c.getLong(0)))ids.add(c.getLong(0));}}
        db.beginTransaction();try{for(long id:ids)set(db,id,category);if(keep)store.saveRule(p.name,category);db.setTransactionSuccessful();}finally{db.endTransaction();}
        lastIds=ids;index++;ExpenseWidget.requestUpdate(a);draw();
    }
    private void undo(){
        SQLiteDatabase db=store.getWritableDatabase();db.beginTransaction();
        try{for(long id:lastIds)set(db,id,"Uncategorized");if(lastRemembered){if(lastRule==null)store.removeRule(lastName);else store.saveRule(lastName,lastRule);}db.setTransactionSuccessful();}finally{db.endTransaction();}
        lastIds=null;index=Math.max(0,index-1);draw();
    }
    private void set(SQLiteDatabase db,long id,String category){ContentValues v=new ContentValues();v.put("category",category);v.put("review",ReviewRules.needsReview("Expense",category)?1:0);db.update("transactions",v,"_id=?",new String[]{""+id});}
}
