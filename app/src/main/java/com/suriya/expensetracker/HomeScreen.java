package com.suriya.expensetracker;

import android.animation.ValueAnimator;
import android.content.Context;
import android.database.Cursor;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.view.animation.DecelerateInterpolator;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

/** The Home screen: large title, balance card, payments to sort, category ring and six month trend. */
final class HomeScreen {
    private final MainActivity a;private final Store store;
    private TextView avatar,caption,balance,note,received,receivedCount,spent,spentCount,salary,empty,sortTitle,sortDetail,trendNote,duplicateTitle;
    private ProgressLine progress;private LinearLayout duplicateBanner,sortBanner,categories,bars;private Ring ring;
    private String opened=null;private long shownBalance,shownReceived,shownSpent;private boolean first=true;private ValueAnimator counter;

    HomeScreen(MainActivity activity,Store database){a=activity;store=database;}

    private TextView label(String value,int size,int color){TextView t=new TextView(a);t.setText(value);t.setTextSize(size);t.setTextColor(color);return t;}
    private TextView semi(String value,int size,int color){TextView t=label(value,size,color);t.setTypeface(Fonts.semibold(a));return t;}
    private TextView strong(String value,int size,int color){TextView t=label(value,size,color);t.setTypeface(Fonts.bold(a));t.setSingleLine(true);t.setFontFeatureSettings("tnum");return t;}
    private GradientDrawable box(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(a.dp(radius));return d;}
    private LinearLayout card(){LinearLayout l=a.column();l.setPadding(a.dp(18),a.dp(18),a.dp(18),a.dp(18));l.setBackground(box(Tones.surface(a.isLight()),22));return l;}
    private void add(LinearLayout content,View view,int gap){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=a.dp(gap);content.addView(view,p);
        view.setAlpha(0);view.setTranslationY(a.dp(16));view.animate().alpha(1).translationY(0).setStartDelay(content.getChildCount()*60L).setDuration(380).setInterpolator(new DecelerateInterpolator()).start();}
    private TextView section(LinearLayout content,String title){TextView t=strong(title,22,Tones.ink(a.isLight()));t.setPadding(a.dp(2),a.dp(12),0,a.dp(2));add(content,t,8);return t;}

    void build(LinearLayout content){
        boolean light=a.isLight();int ink=Tones.ink(light),muted=Tones.muted(light),accent=Tones.accent(light);first=true;opened=null;

        LinearLayout header=new LinearLayout(a);header.setGravity(Gravity.CENTER_VERTICAL);header.addView(strong("Home",34,ink),new LinearLayout.LayoutParams(0,-2,1));
        avatar=semi("",15,0xffffffff);avatar.setGravity(Gravity.CENTER);GradientDrawable circle=box(0xff7d8cc4,22);avatar.setBackground(circle);avatar.setContentDescription("Profile");avatar.setOnClickListener(v->a.showProfile());header.addView(avatar,new LinearLayout.LayoutParams(a.dp(42),a.dp(42)));add(content,header,12);

        LinearLayout period=new LinearLayout(a);a.overviewMonth=a.trackerButton("",false);a.overviewYear=a.trackerButton("",false);
        period.addView(a.overviewMonth,new LinearLayout.LayoutParams(a.dp(128),a.dp(40)));LinearLayout.LayoutParams yearLp=new LinearLayout.LayoutParams(a.dp(92),a.dp(40));yearLp.leftMargin=a.dp(8);period.addView(a.overviewYear,yearLp);
        a.overviewMonth.setOnClickListener(v->a.chooseOverviewMonth());a.overviewYear.setOnClickListener(v->a.chooseOverviewYear());add(content,period,14);

        LinearLayout hero=card();caption=semi("Left this month",15,accent);hero.addView(caption);a.space(hero,4);
        balance=strong("",40,ink);balance.setAutoSizeTextTypeUniformWithConfiguration(22,40,1,android.util.TypedValue.COMPLEX_UNIT_SP);hero.addView(balance,new LinearLayout.LayoutParams(-1,a.dp(52)));a.space(hero,10);
        progress=new ProgressLine(a,a.accentColor(0xff70dba8),a.accentColor(0xffff858c));hero.addView(progress,new LinearLayout.LayoutParams(-1,a.dp(8)));a.space(hero,10);
        note=label("",13,muted);hero.addView(note);a.space(hero,14);
        View rule=new View(a);rule.setBackgroundColor(Tones.line(light));hero.addView(rule,new LinearLayout.LayoutParams(-1,1));a.space(hero,14);
        LinearLayout tiles=new LinearLayout(a);LinearLayout in=a.column(),out=a.column();
        in.addView(label("Received",15,muted));received=strong("",20,a.accentColor(0xff70dba8));in.addView(received);receivedCount=label("",13,muted);in.addView(receivedCount);
        out.addView(label("Spent",15,muted));spent=strong("",20,a.accentColor(0xffff858c));out.addView(spent);spentCount=label("",13,muted);out.addView(spentCount);
        tiles.addView(in,new LinearLayout.LayoutParams(0,-2,1));tiles.addView(out,new LinearLayout.LayoutParams(0,-2,1));hero.addView(tiles);
        salary=label("",13,muted);salary.setPadding(0,a.dp(12),0,0);hero.addView(salary);
        empty=label("No transactions yet for this month",13,muted);empty.setPadding(0,a.dp(8),0,0);hero.addView(empty);add(content,hero,12);

        sortBanner=new LinearLayout(a);sortBanner.setGravity(Gravity.CENTER_VERTICAL);sortBanner.setPadding(a.dp(18),a.dp(14),a.dp(14),a.dp(14));sortBanner.setBackground(box(Tones.surface(light),22));
        LinearLayout words=a.column();sortTitle=semi("",17,ink);sortDetail=label("",13,muted);words.addView(sortTitle);words.addView(sortDetail);sortBanner.addView(words,new LinearLayout.LayoutParams(0,-2,1));
        TextView review=semi("Review",15,accent);review.setGravity(Gravity.CENTER);review.setBackground(box(Tones.raised(light),100));sortBanner.addView(review,new LinearLayout.LayoutParams(a.dp(86),a.dp(36)));
        sortBanner.setClickable(true);sortBanner.setFocusable(true);sortBanner.setOnClickListener(v->a.showQuickSort());add(content,sortBanner,12);

        duplicateBanner=new LinearLayout(a);duplicateBanner.setGravity(Gravity.CENTER_VERTICAL);duplicateBanner.setPadding(a.dp(18),a.dp(14),a.dp(14),a.dp(14));duplicateBanner.setBackground(box(Tones.surface(light),22));
        LinearLayout about=a.column();duplicateTitle=semi("",17,ink);about.addView(duplicateTitle);about.addView(label("Same amount from two sources",13,muted));duplicateBanner.addView(about,new LinearLayout.LayoutParams(0,-2,1));
        TextView check=semi("Check",15,accent);check.setGravity(Gravity.CENTER);check.setBackground(box(Tones.raised(light),100));duplicateBanner.addView(check,new LinearLayout.LayoutParams(a.dp(86),a.dp(36)));
        duplicateBanner.setClickable(true);duplicateBanner.setFocusable(true);duplicateBanner.setOnClickListener(v->a.showDuplicates());duplicateBanner.setVisibility(View.GONE);add(content,duplicateBanner,12);

        section(content,"Where it went");
        LinearLayout where=card();LinearLayout top=new LinearLayout(a);top.setGravity(Gravity.END);
        a.chartBankFilter=a.trackerButton("",false);a.chartBankFilter.setOnClickListener(v->a.chooseBankFilter(true));top.addView(a.chartBankFilter,new LinearLayout.LayoutParams(a.dp(124),a.dp(36)));where.addView(top);a.space(where,6);
        ring=new Ring(a);where.addView(ring,new LinearLayout.LayoutParams(-1,a.dp(210)));a.space(where,8);categories=a.column();where.addView(categories);add(content,where,12);

        section(content,"Trends");
        LinearLayout trend=card();trend.addView(semi("Six months of spending",15,Tones.ORANGE));trendNote=label("",13,muted);trend.addView(trendNote);a.space(trend,16);
        bars=new LinearLayout(a);bars.setGravity(Gravity.BOTTOM);trend.addView(bars,new LinearLayout.LayoutParams(-1,a.dp(140)));add(content,trend,12);
    }

    void update(Calendar month,String chartBank){
        long start=month.getTimeInMillis();Calendar end=(Calendar)month.clone();end.add(Calendar.MONTH,1);
        long income=0,expense=0,unsorted=0;int credits=0,debits=0,unsortedCount=0;
        try(Cursor c=store.getReadableDatabase().rawQuery("SELECT amount,kind,category FROM transactions WHERE date>=? AND date<?",new String[]{""+start,""+end.getTimeInMillis()})){
            while(c.moveToNext()){long amount=c.getLong(0);if("Income".equals(c.getString(1))){income+=amount;credits++;}else{expense+=amount;debits++;if("Uncategorized".equalsIgnoreCase(c.getString(2))){unsorted+=amount;unsortedCount++;}}}
        }
        String person=a.getSharedPreferences("profile",Context.MODE_PRIVATE).getString("name","").trim();StringBuilder initials=new StringBuilder();for(String part:person.split("\\s+"))if(!part.isEmpty()&&initials.length()<2)initials.append(part.substring(0,1).toUpperCase(Locale.ROOT));avatar.setText(initials.length()==0?"?":initials.toString());
        long net=income-expense;caption.setText(net<0?"Overspent":"Left this month");
        count(net,income,expense);
        receivedCount.setText(credits+(credits==1?" transaction":" transactions"));spentCount.setText(debits+(debits==1?" transaction":" transactions"));
        long share=income>0?Math.round(expense*100.0/income):expense>0?100:0;progress.set(share/100f);
        Calendar now=Calendar.getInstance();boolean current=MonthRules.isCurrent(month,now);int days=current?now.get(Calendar.DAY_OF_MONTH):month.getActualMaximum(Calendar.DAY_OF_MONTH);
        String text=income>0?share+"% spent":expense>0?"Nothing received yet":"Nothing received or spent yet";
        int left=month.getActualMaximum(Calendar.DAY_OF_MONTH)-now.get(Calendar.DAY_OF_MONTH)+1;
        if(current&&net>0)text+=" · "+left+(left==1?" day":" days")+" left · "+a.money(net/left)+" a day";else if(expense>0)text+=" · "+a.money(expense/days)+" a day on average";
        note.setText(text);
        empty.setVisibility(credits+debits==0?View.VISIBLE:View.GONE);
        SalarySettings setting=new SalarySettings(a,store);String period=SalarySettings.period(month);boolean active=setting.source(period)!=null;salary.setVisibility(active?View.VISIBLE:View.GONE);
        if(active)salary.setText(setting.linkedId(period)<0?"Salary · No matching credit this month":"Salary in Tracker · "+a.money(setting.linkedAmount(period)));
        sortBanner.setVisibility(unsortedCount>0?View.VISIBLE:View.GONE);sortTitle.setText(unsortedCount+(unsortedCount==1?" payment to sort":" payments to sort"));sortDetail.setText(a.money(unsorted)+" uncategorized");
        int doubles=DuplicateReview.find(a,store,month).size();duplicateBanner.setVisibility(doubles>0?View.VISIBLE:View.GONE);duplicateTitle.setText(doubles+(doubles==1?" possible duplicate":" possible duplicates"));
        updateCategories(start,end.getTimeInMillis(),chartBank);updateTrend(month);first=false;
    }

    private void count(long net,long income,long expense){
        if(counter!=null)counter.cancel();final long fromNet=shownBalance,fromIn=shownReceived,fromOut=shownSpent;
        if(!first&&fromNet==net&&fromIn==income&&fromOut==expense){show(net,income,expense);return;}
        counter=ValueAnimator.ofFloat(0,1);counter.setDuration(first?800:400);counter.setInterpolator(new DecelerateInterpolator());
        counter.addUpdateListener(v->{float f=(Float)v.getAnimatedValue();show(f>=1?net:fromNet+Math.round((net-fromNet)*(double)f),f>=1?income:fromIn+Math.round((income-fromIn)*(double)f),f>=1?expense:fromOut+Math.round((expense-fromOut)*(double)f));});counter.start();
    }
    private void show(long net,long income,long expense){shownBalance=net;shownReceived=income;shownSpent=expense;balance.setText((net<0?"−":"")+a.money(Math.abs(net)));received.setText(a.money(income));spent.setText(a.money(expense));}

    private void updateCategories(long start,long end,String chartBank){
        boolean light=a.isLight();int ink=Tones.ink(light),muted=Tones.muted(light);
        a.chartBankFilter.setText("Bank: "+(chartBank==null?"All":chartBank.isEmpty()?"None":chartBank)+"  ▾");
        ArrayList<String> names=new ArrayList<>();ArrayList<Long> values=new ArrayList<>();long total=0;
        try(Cursor c=store.getReadableDatabase().rawQuery("SELECT category,SUM(amount) FROM transactions WHERE kind='Expense' AND date>=? AND date<? AND (? = '1' OR bank=?) GROUP BY category ORDER BY SUM(amount) DESC,category",new String[]{""+start,""+end,chartBank==null?"1":"0",chartBank==null?"":chartBank})){while(c.moveToNext()){names.add(c.getString(0));values.add(c.getLong(1));total+=c.getLong(1);}}
        if(opened!=null&&!names.contains(opened))opened=null;
        categories.removeAllViews();ring.setVisibility(total==0?View.GONE:View.VISIBLE);
        if(total==0){categories.addView(label(chartBank==null?"No spending to show yet.":"No spending for this bank this month.",15,muted));return;}
        int chosen=opened==null?-1:names.indexOf(opened);ring.set(values,total,chosen,chosen<0?"Total spent":opened,a.money(chosen<0?total:values.get(chosen)),first);
        for(int i=0;i<names.size();i++){
            final String name=names.get(i);int color=small(values.get(i),total)?OTHER:Tones.CATEGORY[i%Tones.CATEGORY.length];boolean open=name.equals(opened);
            if(i>0){View line=new View(a);line.setBackgroundColor(Tones.line(light));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,1);p.leftMargin=a.dp(48);categories.addView(line,p);}
            LinearLayout row=new LinearLayout(a);row.setGravity(Gravity.CENTER_VERTICAL);
            TextView dot=label(a.categoryIcon(name),16,0xffffffff);dot.setGravity(Gravity.CENTER);dot.setBackground(box((color&0x00ffffff)|0x55000000,100));dot.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);row.addView(dot,new LinearLayout.LayoutParams(a.dp(36),a.dp(36)));
            LinearLayout words=a.column();TextView title=label(name,17,ink);title.setSingleLine(true);title.setEllipsize(android.text.TextUtils.TruncateAt.END);words.addView(title);words.addView(label(Math.round(values.get(i)*100.0/total)+"% of spending",13,muted));
            LinearLayout.LayoutParams wordsLp=new LinearLayout.LayoutParams(0,-2,1);wordsLp.leftMargin=a.dp(12);row.addView(words,wordsLp);row.addView(semi(a.money(values.get(i)),17,ink));
            row.setClickable(true);row.setFocusable(true);row.setContentDescription(name+", "+a.money(values.get(i))+(open?", expanded":""));
            row.setOnClickListener(v->{opened=open?null:name;updateCategories(start,end,chartBank);});categories.addView(row,new LinearLayout.LayoutParams(-1,a.dp(62)));
            if(open)addPayments(name,start,end,chartBank);
        }
    }
    private void addPayments(String category,long start,long end,String chartBank){
        boolean light=a.isLight();LinearLayout inside=a.column();inside.setPadding(a.dp(14),a.dp(4),a.dp(14),a.dp(4));inside.setBackground(box(Tones.raised(light),14));
        try(Cursor c=store.getReadableDatabase().rawQuery("SELECT _id,title,amount,date FROM transactions WHERE kind='Expense' AND category=? AND date>=? AND date<? AND (? = '1' OR bank=?) ORDER BY amount DESC LIMIT 8",new String[]{category,""+start,""+end,chartBank==null?"1":"0",chartBank==null?"":chartBank})){
            while(c.moveToNext()){final long id=c.getLong(0);LinearLayout line=new LinearLayout(a);line.setGravity(Gravity.CENTER_VERTICAL);
                TextView title=label(c.getString(1)+" · "+new SimpleDateFormat("d MMM",Locale.ENGLISH).format(new Date(c.getLong(3))),15,Tones.muted(light));title.setSingleLine(true);title.setEllipsize(android.text.TextUtils.TruncateAt.END);
                line.addView(title,new LinearLayout.LayoutParams(0,-2,1));line.addView(label("  "+a.money(c.getLong(2)),15,Tones.ink(light)));line.setOnClickListener(v->a.edit(id));inside.addView(line,new LinearLayout.LayoutParams(-1,a.dp(44)));}
        }
        categories.addView(inside);inside.setAlpha(0);inside.animate().alpha(1).setDuration(220).start();
    }

    private void updateTrend(Calendar month){
        boolean light=a.isLight();long[] totals=new long[6];Calendar[] months=new Calendar[6];long max=0;
        for(int i=0;i<6;i++){months[i]=(Calendar)month.clone();months[i].add(Calendar.MONTH,i-5);Calendar next=(Calendar)months[i].clone();next.add(Calendar.MONTH,1);
            try(Cursor c=store.getReadableDatabase().rawQuery("SELECT IFNULL(SUM(amount),0) FROM transactions WHERE kind='Expense' AND date>=? AND date<?",new String[]{""+months[i].getTimeInMillis(),""+next.getTimeInMillis()})){if(c.moveToFirst())totals[i]=c.getLong(0);}max=Math.max(max,totals[i]);}
        trendNote.setText(totals[4]>0?Math.round(Math.abs(totals[5]-totals[4])*100.0/totals[4])+"% "+(totals[5]>=totals[4]?"more":"less")+" than "+new SimpleDateFormat("MMMM",Locale.ENGLISH).format(months[4].getTime()):"");
        bars.removeAllViews();
        for(int i=0;i<6;i++){LinearLayout column=a.column();column.setGravity(Gravity.CENTER_HORIZONTAL|Gravity.BOTTOM);
            TextView value=label(SpendingCalendarRules.amount(totals[i]),11,Tones.muted(light));value.setGravity(Gravity.CENTER);column.addView(value);a.space(column,6);
            View bar=new View(a);bar.setBackground(box(i==5?Tones.ORANGE:light?0xffd1d1d6:0xff48484a,4));int height=max==0?3:Math.max(3,(int)(92*totals[i]/max));column.addView(bar,new LinearLayout.LayoutParams(a.dp(18),a.dp(height)));a.space(column,6);
            TextView name=label(new SimpleDateFormat("MMM",Locale.ENGLISH).format(months[i].getTime()),11,Tones.muted(light));name.setGravity(Gravity.CENTER);column.addView(name);
            column.setContentDescription(new SimpleDateFormat("MMMM yyyy",Locale.ENGLISH).format(months[i].getTime())+", spent "+a.money(totals[i]));bars.addView(column,new LinearLayout.LayoutParams(0,-1,1));
            if(first){bar.setPivotY(a.dp(height));bar.setScaleY(0);bar.animate().scaleY(1).setStartDelay(250+i*60L).setDuration(450).start();}}
    }

    private static final int OTHER=0xff636366;
    private static boolean small(long value,long total){return value*25<total;}

    /** Ring of category shares that draws itself; categories under 4% share one grey segment and the opened one is thicker. */
    private final class Ring extends View {
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);private ArrayList<Long> values=new ArrayList<>();private long total=1;private int chosen=-1;private String top="",bottom="";private float sweep=1;private ValueAnimator drawing;
        Ring(Context context){super(context);}
        void set(ArrayList<Long> v,long t,int selected,String upper,String lower,boolean animate){values=v;total=t;chosen=selected;top=upper;bottom=lower;setContentDescription(upper+" "+lower+". Categories are listed below.");
            if(drawing!=null)drawing.cancel();sweep=1;if(animate){drawing=ValueAnimator.ofFloat(0,1);drawing.setDuration(900);drawing.setStartDelay(150);drawing.setInterpolator(new DecelerateInterpolator());sweep=0;drawing.addUpdateListener(x->{sweep=(Float)x.getAnimatedValue();invalidate();});drawing.start();}invalidate();}
        @Override protected void onDraw(Canvas canvas){
            boolean light=a.isLight();float side=Math.min(getWidth(),getHeight())-a.dp(30),x=(getWidth()-side)/2f,y=(getHeight()-side)/2f;RectF bounds=new RectF(x,y,x+side,y+side);
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeCap(Paint.Cap.BUTT);float start=-90;float gap=(float)Math.toDegrees(a.dp(2)/(side/2f));
            ArrayList<Long> parts=new ArrayList<>();ArrayList<Integer> colors=new ArrayList<>();long rest=0;int marked=-1;
            for(int i=0;i<values.size();i++){if(small(values.get(i),total)){rest+=values.get(i);continue;}if(i==chosen)marked=parts.size();parts.add(values.get(i));colors.add(Tones.CATEGORY[i%Tones.CATEGORY.length]);}
            if(rest>0){if(chosen>=0&&small(values.get(chosen),total))marked=parts.size();parts.add(rest);colors.add(OTHER);}
            for(int i=0;i<parts.size();i++){float angle=360f*parts.get(i)/total*sweep;paint.setStrokeWidth(a.dp(i==marked?30:22));paint.setColor(colors.get(i));canvas.drawArc(bounds,start,parts.size()==1?angle:Math.max(0.5f,angle-gap),false,paint);start+=angle;}
            paint.setStyle(Paint.Style.FILL);paint.setTextAlign(Paint.Align.CENTER);paint.setTypeface(Fonts.regular(a));paint.setColor(Tones.muted(light));paint.setTextSize(a.dp(13));
            canvas.drawText(top.length()>18?top.substring(0,17)+"…":top,getWidth()/2f,getHeight()/2f-a.dp(8),paint);
            paint.setColor(Tones.ink(light));paint.setTypeface(Fonts.bold(a));paint.setTextSize(a.dp(24));while(paint.measureText(bottom)>side-a.dp(44)&&paint.getTextSize()>a.dp(12))paint.setTextSize(paint.getTextSize()-1);
            canvas.drawText(bottom,getWidth()/2f,getHeight()/2f+a.dp(20),paint);
        }
    }
}
