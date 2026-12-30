package com.suriya.expensetracker;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.Dialog;
import android.content.ContentValues;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.*;
import android.widget.*;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.*;

/** Add or edit one transaction in a sheet that slides up from the bottom. */
final class TransactionSheet {
    private final int ACCENT;
    private final MainActivity a;private final Store store;
    private String kind="Expense",category="Uncategorized",bank="",note="",loan="";
    private boolean ruleTouched=false,settingRule=false;
    TransactionSheet(MainActivity activity,Store database){a=activity;store=database;ACCENT=Tones.accent(a.isLight());}

    void show(long id,Runnable onClosed){
        long amount=0,date=id<0?a.newEntryDate():System.currentTimeMillis();String name="";
        if(id!=-1)try(Cursor c=store.getReadableDatabase().rawQuery("SELECT amount,kind,category,title,date,bank,note,loan FROM transactions WHERE _id=?",new String[]{""+id})){if(!c.moveToFirst())return;amount=c.getLong(0);kind=c.getString(1);category=c.getString(2);name=c.getString(3);date=c.getLong(4);bank=c.getString(5)==null?"":c.getString(5);note=c.getString(6);loan=c.getString(7);}
        /* Banks report their own payments, so one typed by hand is usually cash. */
        if(id<0)bank="Cash";
        final Calendar selected=Calendar.getInstance();selected.setTimeInMillis(date);
        final Dialog dialog=new Dialog(a);dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout sheet=a.column();GradientDrawable surface=new GradientDrawable();surface.setColor(a.isLight()?Color.WHITE:0xff1c1c1e);surface.setCornerRadius(a.dp(32));sheet.setBackground(new android.graphics.drawable.InsetDrawable(surface,a.dp(8),0,a.dp(8),a.dp(8)));sheet.setPadding(a.dp(28),a.dp(8),a.dp(28),a.dp(24));
        sheet.setOnApplyWindowInsetsListener((v,insets)->{v.setPadding(a.dp(28),a.dp(8),a.dp(28),a.dp(24)+insets.getSystemWindowInsetBottom());return insets;});

        LinearLayout top=a.column();View handle=new View(a);handle.setBackground(Look.shape(a,a.isLight()?0xffc9ccd4:0xff545458,3));LinearLayout.LayoutParams handleLp=new LinearLayout.LayoutParams(a.dp(40),a.dp(5));handleLp.gravity=Gravity.CENTER_HORIZONTAL;top.addView(handle,handleLp);a.space(top,8);
        LinearLayout header=new LinearLayout(a);header.setGravity(Gravity.CENTER_VERTICAL);header.addView(a.bold(id<0?"Add transaction":"Edit transaction",20,Color.WHITE),new LinearLayout.LayoutParams(0,-2,1));
        if(id>=0){TextView delete=a.accentText("Delete",14,Tones.EXPENSE,true);delete.setPadding(a.dp(14),a.dp(12),a.dp(6),a.dp(12));header.addView(delete);delete.setOnClickListener(v->confirmDelete(id,dialog));}
        top.addView(header,new LinearLayout.LayoutParams(-1,a.dp(48)));sheet.addView(top);swipeToClose(top,sheet,dialog);

        ScrollView scroll=new ScrollView(a);LinearLayout form=a.column();form.setFocusableInTouchMode(true);scroll.addView(form);sheet.addView(scroll,new LinearLayout.LayoutParams(-1,-2,1));

        LinearLayout money=new LinearLayout(a);money.setGravity(Gravity.CENTER);TextView rupee=a.accentText("₹",28,Tones.EXPENSE,true);money.addView(rupee);
        EditText value=new EditText(a);value.setHint("0.00");value.setInputType(8194);if(amount>0)value.setText(String.format(Locale.US,"%d.%02d",amount/100,amount%100));value.setSingleLine(true);value.setTextSize(40);value.setTypeface(Fonts.bold(a));value.setHintTextColor(0xff808080);value.setBackgroundColor(Color.TRANSPARENT);value.setMinWidth(a.dp(90));value.setPadding(a.dp(8),a.dp(4),0,a.dp(4));money.addView(value,new LinearLayout.LayoutParams(-2,-2));form.addView(money);a.space(form,4);

        LinearLayout segments=new LinearLayout(a);segments.setBackground(Look.shape(a,a.isLight()?0x1f767680:0xff2c2c2e,100));segments.setPadding(a.dp(4),a.dp(4),a.dp(4),a.dp(4));TextView expense=segment("Expense"),income=segment("Income");segments.addView(expense,new LinearLayout.LayoutParams(0,a.dp(44),1));segments.addView(income,new LinearLayout.LayoutParams(0,a.dp(44),1));form.addView(segments);a.space(form,14);

        form.addView(a.formLabel("Payee or description"));EditText title=new EditText(a);title.setHint("e.g. MAAZI CAFE");title.setText(name);a.styleField(title);form.addView(title);a.space(form,14);

        form.addView(a.formLabel("Note"));EditText memo=new EditText(a);memo.setHint("What was it for?");memo.setText(note);a.styleField(memo);form.addView(memo);a.space(form,8);
        Switch lent=new Switch(a);lent.setTextSize(13);lent.setTextColor(a.isLight()?0xff171717:Color.WHITE);lent.setPadding(0,a.dp(6),0,a.dp(6));lent.setChecked("get".equals(loan)||"give".equals(loan));form.addView(lent,new LinearLayout.LayoutParams(-1,-2));a.space(form,14);

        LinearLayout categoryBlock=a.column();categoryBlock.addView(a.formLabel("Category"));HorizontalScrollView categoryScroll=new HorizontalScrollView(a);categoryScroll.setHorizontalScrollBarEnabled(false);LinearLayout chips=new LinearLayout(a);categoryScroll.addView(chips);categoryBlock.addView(categoryScroll);a.space(categoryBlock,8);
        Switch rule=new Switch(a);rule.setTextSize(13);rule.setTextColor(a.isLight()?0xff171717:Color.WHITE);rule.setPadding(0,a.dp(6),0,a.dp(6));categoryBlock.addView(rule,new LinearLayout.LayoutParams(-1,-2));a.space(categoryBlock,6);form.addView(categoryBlock);

        form.addView(a.formLabel("Bank"));HorizontalScrollView bankScroll=new HorizontalScrollView(a);bankScroll.setHorizontalScrollBarEnabled(false);LinearLayout banks=new LinearLayout(a);bankScroll.addView(banks);form.addView(bankScroll);a.space(form,14);
        form.addView(a.formLabel("Date"));LinearLayout dates=new LinearLayout(a);TextView today=chip("Today"),yesterday=chip("Yesterday"),other=chip("");dates.addView(today,side(0));dates.addView(yesterday,side(8));LinearLayout.LayoutParams otherLp=new LinearLayout.LayoutParams(0,a.dp(44),1);otherLp.leftMargin=a.dp(8);dates.addView(other,otherLp);if(id<0){form.addView(dates);a.space(form,14);}else form.removeViewAt(form.getChildCount()-1);

        TextView save=chip(id<0?"Add transaction":"Save changes");save.setTextSize(16);paint(save,a.isLight()?Look.NAVY:0xff2f5f9e,true);save.setContentDescription(id<0?"Save transaction":"Save changes");sheet.addView(save,new LinearLayout.LayoutParams(-1,a.dp(54)));

        Runnable drawRule=()->{
            String payee=title.getText().toString().trim();boolean useful="Expense".equals(kind)&&!payee.isEmpty()&&!"Uncategorized".equalsIgnoreCase(category);
            rule.setVisibility(useful?View.VISIBLE:View.GONE);if(!useful)return;rule.setText("Always use "+category+" for "+payee);
            if(!ruleTouched){settingRule=true;rule.setChecked(category.equals(store.categoryFor(payee)));settingRule=false;}
        };
        rule.setOnCheckedChangeListener((v,checked)->{if(!settingRule)ruleTouched=true;});
        title.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int x,int y,int z){}public void onTextChanged(CharSequence s,int x,int y,int z){}public void afterTextChanged(Editable s){drawRule.run();}});

        Runnable drawKind=()->{
            boolean in="Income".equals(kind);int color=a.accentColor(in?0xff70dba8:0xffff858c);value.setTextColor(color);rupee.setTextColor(color);
            thumb(expense,!in,color);thumb(income,in,color);
            categoryBlock.setVisibility(in?View.GONE:View.VISIBLE);drawRule.run();
            lent.setText(in?"I have to give this back":"I should get this back");
        };
        expense.setOnClickListener(v->{kind="Expense";drawKind.run();});income.setOnClickListener(v->{kind="Income";drawKind.run();});

        final ArrayList<String> names=categoryNames();if(!names.contains(category))names.add(1,category);
        final Runnable[] drawChips={null};
        drawChips[0]=()->{
            chips.removeAllViews();View chosen=null;
            for(String item:names){boolean active=item.equals(category);TextView c=chip(item);paint(c,active?ACCENT:0xff2c2c2e,active);CategoryIcons.before(c,item);c.setSelected(active);chips.addView(c,wrap());if(active)chosen=c;c.setOnClickListener(v->{category=item;drawChips[0].run();drawRule.run();});}
            TextView add=chip("+ New");chips.addView(add,wrap());add.setOnClickListener(v->askName("New category","Category name",text->{if(!names.contains(text))names.add(1,text);category=text;drawChips[0].run();drawRule.run();}));
            final View target=chosen;if(target!=null)categoryScroll.post(()->categoryScroll.smoothScrollTo(Math.max(0,target.getLeft()-a.dp(12)),0));
        };

        final Runnable[] drawBanks={null};
        drawBanks[0]=()->{
            banks.removeAllViews();ArrayList<String> saved=a.savedBankNames();if(!saved.contains("Cash"))saved.add("Cash");if(!bank.isEmpty()&&!saved.contains(bank))saved.add(bank);
            for(String item:saved){boolean active=item.equals(bank);TextView c=chip(item);paint(c,active?ACCENT:0xff2c2c2e,active);c.setSelected(active);banks.addView(c,wrap());c.setOnClickListener(v->{bank=active?"":item;drawBanks[0].run();});}
            TextView add=chip("+ Add bank");banks.addView(add,wrap());add.setOnClickListener(v->askName("Add bank","Bank name",text->{for(String existing:a.savedBankNames())if(existing.equalsIgnoreCase(text)){bank=existing;drawBanks[0].run();return;}bank=text;drawBanks[0].run();}));
        };

        Runnable drawDate=()->{
            long day=StatementRules.dayNumber(selected.getTimeInMillis()),now=StatementRules.dayNumber(System.currentTimeMillis());
            paint(today,day==now?ACCENT:0xff2c2c2e,day==now);paint(yesterday,day==now-1?ACCENT:0xff2c2c2e,day==now-1);boolean older=day!=now&&day!=now-1;
            other.setText(older?new SimpleDateFormat("dd MMM yyyy",Locale.ENGLISH).format(selected.getTime()):"Pick date");paint(other,older?ACCENT:0xff2c2c2e,older);
        };
        today.setOnClickListener(v->{moveTo(selected,0);drawDate.run();});yesterday.setOnClickListener(v->{moveTo(selected,-1);drawDate.run();});
        other.setOnClickListener(v->a.showStyled(new DatePickerDialog(a,(view,y,m,d)->{selected.set(y,m,d);drawDate.run();},selected.get(Calendar.YEAR),selected.get(Calendar.MONTH),selected.get(Calendar.DAY_OF_MONTH))));

        save.setOnClickListener(v->{
            try{
                long paise=new BigDecimal(value.getText().toString().trim()).movePointRight(2).longValueExact();if(paise<=0||paise>=100000000000L)throw new NumberFormatException();
                String payee=title.getText().toString().trim();if(payee.isEmpty())throw new NumberFormatException();
                String chosen="Income".equals(kind)?"Uncategorized":category;
                ContentValues cv=new ContentValues();cv.put("amount",paise);cv.put("kind",kind);cv.put("category",chosen);cv.put("title",payee);cv.put("date",selected.getTimeInMillis());cv.put("review",ReviewRules.needsReview(kind,chosen)?1:0);cv.put("bank",bank);cv.put("note",memo.getText().toString().trim());
                cv.put("loan",lent.isChecked()?("Income".equals(kind)?"give":"get"):"done".equals(loan)?"done":"");
                SQLiteDatabase db=store.getWritableDatabase();if(id<0)db.insertOrThrow("transactions",null,cv);else db.update("transactions",cv,"_id=?",new String[]{""+id});
                if(rule.getVisibility()==View.VISIBLE&&"Expense".equals(kind)){if(rule.isChecked())store.saveRule(payee,chosen);else if(ruleTouched&&chosen.equals(store.categoryFor(payee)))store.removeRule(payee);}
                dialog.dismiss();a.refresh();
            }catch(Exception e){Toast.makeText(a,"Enter a description and a valid amount (up to 2 decimals).",Toast.LENGTH_LONG).show();}
        });

        drawChips[0].run();drawBanks[0].run();drawKind.run();drawDate.run();
        dialog.setContentView(sheet);if(onClosed!=null)dialog.setOnDismissListener(d->onClosed.run());
        Window window=dialog.getWindow();window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));window.getAttributes().windowAnimations=R.style.SheetAnimation;window.setGravity(Gravity.BOTTOM);window.setDimAmount(0.6f);window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN|WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        dialog.show();window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);form.requestFocus();
    }

    private ArrayList<String> categoryNames(){
        LinkedHashSet<String> names=new LinkedHashSet<>();names.add("Uncategorized");
        try(Cursor c=store.getReadableDatabase().rawQuery("SELECT category FROM transactions WHERE kind='Expense' AND category!='' GROUP BY category ORDER BY COUNT(*) DESC",null)){while(c.moveToNext())names.add(c.getString(0));}
        Collections.addAll(names,a.categoryList());
        /* A name typed for one payment stays on that payment; it is not offered again. */
        names.retainAll(Arrays.asList(a.categoryList()));return new ArrayList<>(names);
    }
    private static void moveTo(Calendar selected,int daysFromToday){Calendar day=Calendar.getInstance();day.add(Calendar.DAY_OF_MONTH,daysFromToday);selected.set(day.get(Calendar.YEAR),day.get(Calendar.MONTH),day.get(Calendar.DAY_OF_MONTH));}
    private TextView segment(String label){TextView t=chip(label);t.setTextSize(14);return t;}
    private TextView chip(String label){TextView t=new TextView(a);t.setText(label);t.setTextSize(13);t.setTypeface(Fonts.medium(a));t.setGravity(Gravity.CENTER);t.setSingleLine(true);t.setPadding(a.dp(14),0,a.dp(14),0);t.setClickable(true);t.setFocusable(true);paint(t,0xff2c2c2e,false);return t;}
    /** Fills a chip and gives it a press ripple; selected chips use dark text on the colour. */
    private void paint(TextView t,int color,boolean active){
        GradientDrawable shape=new GradientDrawable();shape.setCornerRadius(a.dp(100));shape.setColor(color==Color.TRANSPARENT?color:active?color:a.isLight()?0xffe9eaf0:color);
        GradientDrawable mask=new GradientDrawable();mask.setCornerRadius(a.dp(100));mask.setColor(Color.WHITE);
        t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x40888888),shape,mask));t.setTextColor(active?Tones.ON_ACCENT:a.isLight()?0xff171717:Color.WHITE);
    }
    /** The white pill under the chosen side of Expense and Income; the word keeps the colour that says which it is. */
    private void thumb(TextView t,boolean on,int color){
        t.setBackground(on?Look.shape(a,a.isLight()?Color.WHITE:0xff48484a,100):null);t.setTextColor(on?color:Tones.muted(a.isLight()));
    }
    private LinearLayout.LayoutParams wrap(){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,a.dp(44));p.rightMargin=a.dp(8);return p;}
    private LinearLayout.LayoutParams side(int left){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,a.dp(44));p.leftMargin=a.dp(left);return p;}

    private interface Named{void use(String name);}
    private void askName(String heading,String hint,Named done){
        EditText input=new EditText(a);input.setHint(hint);a.styleField(input);LinearLayout box=a.column();box.setPadding(a.dp(22),a.dp(8),a.dp(22),0);box.addView(input);
        AlertDialog d=new AlertDialog.Builder(a).setTitle(heading).setView(box).setNegativeButton("Cancel",null).setPositiveButton("Add",null).create();
        d.setOnShowListener(x->d.getButton(-1).setOnClickListener(w->{String text=input.getText().toString().trim();if(text.isEmpty()||text.length()>40){input.setError("Enter up to 40 characters");return;}d.dismiss();done.use(text);}));a.showStyled(d);
    }
    private void confirmDelete(long id,Dialog sheet){
        a.showStyled(new AlertDialog.Builder(a).setTitle("Delete transaction?").setMessage("This transaction will be removed from your tracker.").setNegativeButton("Cancel",null).setPositiveButton("Delete",(d,w)->{store.getWritableDatabase().delete("transactions","_id=?",new String[]{""+id});sheet.dismiss();a.refresh();}));
    }
    private void swipeToClose(View grip,View sheet,Dialog dialog){
        final float[] start={0};
        grip.setOnTouchListener((v,e)->{
            float moved=Math.max(0,e.getRawY()-start[0]);
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:start[0]=e.getRawY();return true;
                case MotionEvent.ACTION_MOVE:sheet.setTranslationY(moved);return true;
                case MotionEvent.ACTION_UP:if(moved>a.dp(110)){dialog.dismiss();return true;}
                case MotionEvent.ACTION_CANCEL:sheet.animate().translationY(0).setDuration(150).start();return true;
                default:return false;
            }
        });
    }
}
