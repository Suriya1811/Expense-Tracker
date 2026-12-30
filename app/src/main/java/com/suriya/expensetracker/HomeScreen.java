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

/** The Home screen: large title, balance card, payments to sort, category ring. */
final class HomeScreen {
    private final MainActivity a;private final Store store;
    private TextView avatar,caption,balance,received,spent,empty,sortTitle,sortDetail,duplicateTitle;
    private LinearLayout banks;
    private Set<Long> own=new HashSet<>();private LinearLayout duplicateBanner,sortBanner,categories;private Ring ring;
    private String opened=null,picked=null;private LinearLayout recent;private boolean exact;private long shownBalance,shownReceived,shownSpent;private boolean first=true;private ValueAnimator counter;

    HomeScreen(MainActivity activity,Store database){a=activity;store=database;}

    private TextView label(String value,int size,int color){TextView t=new TextView(a);t.setText(value);t.setTextSize(size);t.setTextColor(color);return t;}
    private TextView semi(String value,int size,int color){TextView t=label(value,size,color);t.setTypeface(Fonts.semibold(a));return t;}
    private TextView strong(String value,int size,int color){TextView t=label(value,size,color);t.setTypeface(Fonts.bold(a));t.setSingleLine(true);t.setFontFeatureSettings("tnum");return t;}
    private GradientDrawable box(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(a.dp(radius));return d;}
    private LinearLayout card(){LinearLayout l=a.column();l.setPadding(a.dp(16),a.dp(16),a.dp(16),a.dp(16));l.setBackground(box(Tones.surface(a.isLight()),Look.CARD));return l;}
    private void add(LinearLayout content,View view,int gap){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=a.dp(gap);content.addView(view,p);}
    private TextView section(LinearLayout content,String title){TextView t=strong(title,20,Tones.ink(a.isLight()));t.setLetterSpacing(-0.015f);t.setPadding(a.dp(4),a.dp(8),0,0);add(content,t,8);return t;}

    void build(LinearLayout content){
        boolean light=a.isLight();int ink=Tones.ink(light),muted=Tones.muted(light),accent=Tones.accent(light);first=true;opened=null;

        content.setPadding(a.dp(Look.SIDE),a.dp(12),a.dp(Look.SIDE),a.dp(12));
        LinearLayout header=new LinearLayout(a);header.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout brand=new LinearLayout(a);brand.setGravity(Gravity.CENTER_VERTICAL);ImageView logo=new ImageView(a);logo.setImageResource(R.drawable.app_logo_premium);logo.setBackground(box(Look.NAVY,8));logo.setClipToOutline(true);brand.addView(logo,new LinearLayout.LayoutParams(a.dp(30),a.dp(30)));
        TextView product=label("Paylog",32,ink);product.setTypeface(Fonts.display(a));product.setLetterSpacing(-0.02f);product.setIncludeFontPadding(false);product.setSingleLine(true);product.setGravity(Gravity.CENTER_VERTICAL);product.setPadding(a.dp(8),0,a.dp(6),0);
        /* A long month name leaves less room, so the name shrinks a little and never wraps. */
        product.setAutoSizeTextTypeUniformWithConfiguration(20,32,1,android.util.TypedValue.COMPLEX_UNIT_SP);brand.addView(product,new LinearLayout.LayoutParams(0,a.dp(44),1));header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        avatar=semi("",15,0xffffffff);avatar.setGravity(Gravity.CENTER);avatar.setBackground(box(light?Look.NAVY:0xff2f5f9e,100));avatar.setContentDescription("Profile");Look.pressable(avatar,a::showProfile);

        LinearLayout period=new LinearLayout(a);a.overviewMonth=a.trackerButton("",false);a.overviewYear=a.trackerButton("",false);
        for(TextView chip:new TextView[]{a.overviewMonth,a.overviewYear}){chip.setTextSize(14);chip.setBackground(box(Tones.surface(light),100));chip.setMinWidth(0);chip.setMinimumWidth(0);chip.setSingleLine(true);chip.setPadding(a.dp(12),0,a.dp(12),0);}
        period.addView(a.overviewMonth,new LinearLayout.LayoutParams(-2,a.dp(36)));LinearLayout.LayoutParams yearLp=new LinearLayout.LayoutParams(-2,a.dp(36));yearLp.leftMargin=a.dp(6);period.addView(a.overviewYear,yearLp);
        a.overviewMonth.setOnClickListener(v->a.chooseOverviewMonth());a.overviewYear.setOnClickListener(v->a.chooseOverviewYear());
        header.addView(period,new LinearLayout.LayoutParams(-2,-2));LinearLayout.LayoutParams face=new LinearLayout.LayoutParams(a.dp(40),a.dp(40));face.leftMargin=a.dp(8);header.addView(avatar,face);add(content,header,Look.GAP);

        int white=0xffffffff,soft=Look.ON_NAVY_SOFT;
        /* What is in the banks now comes first; the chosen month follows below the line. */
        LinearLayout hero=card();hero.setBackground(Look.feature(a));hero.setPadding(a.dp(20),a.dp(18),a.dp(20),a.dp(16));caption=label("",13,soft);hero.addView(caption);
        balance=strong("",36,white);balance.setTypeface(Fonts.display(a));balance.setFontFeatureSettings("tnum");balance.setAutoSizeTextTypeUniformWithConfiguration(22,36,1,android.util.TypedValue.COMPLEX_UNIT_SP);hero.addView(balance,new LinearLayout.LayoutParams(-1,a.dp(48)));
        banks=new LinearLayout(a);LinearLayout.LayoutParams chipsLp=new LinearLayout.LayoutParams(-1,-2);chipsLp.topMargin=a.dp(6);hero.addView(banks,chipsLp);a.space(hero,16);
        View rule=new View(a);rule.setBackgroundColor(0x26ffffff);hero.addView(rule,new LinearLayout.LayoutParams(-1,1));a.space(hero,12);
        received=monthLine(hero,"Received",Look.ON_NAVY_GOOD);spent=monthLine(hero,"Spent",Look.ON_NAVY_BAD);
        empty=label("No transactions yet for this month",13,soft);empty.setPadding(0,a.dp(8),0,0);hero.addView(empty);add(content,hero,Look.GAP);


        sortBanner=new LinearLayout(a);sortBanner.setGravity(Gravity.CENTER_VERTICAL);sortBanner.setPadding(a.dp(16),a.dp(12),a.dp(12),a.dp(12));sortBanner.setBackground(box(Tones.surface(light),Look.CARD));
        LinearLayout words=a.column();sortTitle=semi("",17,ink);sortDetail=label("",13,muted);words.addView(sortTitle);words.addView(sortDetail);sortBanner.addView(words,new LinearLayout.LayoutParams(0,-2,1));
        TextView review=semi("Review",14,accent);review.setGravity(Gravity.CENTER);review.setBackground(box(light?Look.SOFT:Tones.raised(false),100));sortBanner.addView(review,new LinearLayout.LayoutParams(a.dp(86),a.dp(36)));
        sortBanner.setClickable(true);sortBanner.setFocusable(true);sortBanner.setOnClickListener(v->a.showQuickSort());add(content,sortBanner,12);

        duplicateBanner=new LinearLayout(a);duplicateBanner.setGravity(Gravity.CENTER_VERTICAL);duplicateBanner.setPadding(a.dp(16),a.dp(12),a.dp(12),a.dp(12));duplicateBanner.setBackground(box(Tones.surface(light),Look.CARD));
        LinearLayout about=a.column();duplicateTitle=semi("",17,ink);about.addView(duplicateTitle);about.addView(label("Same amount from two sources",13,muted));duplicateBanner.addView(about,new LinearLayout.LayoutParams(0,-2,1));
        TextView check=semi("Check",15,accent);check.setGravity(Gravity.CENTER);check.setBackground(box(light?Look.SOFT:Tones.raised(false),100));duplicateBanner.addView(check,new LinearLayout.LayoutParams(a.dp(86),a.dp(36)));
        duplicateBanner.setClickable(true);duplicateBanner.setFocusable(true);duplicateBanner.setOnClickListener(v->a.showDuplicates());duplicateBanner.setVisibility(View.GONE);add(content,duplicateBanner,12);

        section(content,"Where it went");
        LinearLayout where=card();LinearLayout top=new LinearLayout(a);top.setGravity(Gravity.END);
        a.chartBankFilter=a.trackerButton("",false);a.chartBankFilter.setOnClickListener(v->a.chooseBankFilter(true));top.addView(a.chartBankFilter,new LinearLayout.LayoutParams(a.dp(124),a.dp(36)));where.addView(top);a.space(where,6);
        ring=new Ring(a);where.addView(ring,new LinearLayout.LayoutParams(-1,a.dp(210)));a.space(where,8);categories=a.column();where.addView(categories);add(content,where,12);

        recent=a.column();content.addView(recent);
    }

    private TextView monthLine(LinearLayout into,String name,int color){
        LinearLayout line=new LinearLayout(a);line.setGravity(Gravity.CENTER_VERTICAL);line.addView(label(name,14,Look.ON_NAVY_SOFT),new LinearLayout.LayoutParams(0,-2,1));
        TextView amount=strong("",17,color);amount.setTypeface(Fonts.semibold(a));line.addView(amount);into.addView(line,new LinearLayout.LayoutParams(-1,a.dp(30)));return amount;
    }

    /** "Spent · 172 transactions", the count quieter than the word. */
    private void countBeside(TextView amount,String name,int count){
        TextView word=(TextView)((LinearLayout)amount.getParent()).getChildAt(0);
        android.text.SpannableString text=new android.text.SpannableString(name+" · "+count+(count==1?" transaction":" transactions"));
        text.setSpan(new android.text.style.ForegroundColorSpan(Look.ON_NAVY_SOFT),name.length(),text.length(),0);text.setSpan(new android.text.style.RelativeSizeSpan(0.88f),name.length(),text.length(),0);
        word.setTextColor(0xffffffff);word.setSingleLine(true);word.setEllipsize(android.text.TextUtils.TruncateAt.END);word.setText(text);
    }

    /** A pill for each bank with a balance entered; returns their total, or null when none is entered. */
    private Long showBanks(){
        banks.removeAllViews();long total=0;
        for(String bank:BankBalance.BANKS){
            Long value=BankBalance.of(a,store,bank);if(value==null)continue;total+=value;
            TextView pill=label(bank+"  "+BankBalance.show(a,value),13,value<0?Look.ON_NAVY_BAD:0xffffffff);pill.setTypeface(Fonts.medium(a));pill.setFontFeatureSettings("tnum");pill.setBackground(box(0x1fffffff,100));pill.setPadding(a.dp(12),a.dp(6),a.dp(12),a.dp(6));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);if(banks.getChildCount()>0)lp.leftMargin=a.dp(8);banks.addView(pill,lp);
        }
        banks.setVisibility(banks.getChildCount()==0?View.GONE:View.VISIBLE);return banks.getChildCount()==0?null:total;
    }

    void update(Calendar month,String chartBank){
        long start=month.getTimeInMillis();Calendar end=(Calendar)month.clone();end.add(Calendar.MONTH,1);
        long income=0,expense=0,unsorted=0;int credits=0,debits=0,unsortedCount=0;
        own=Transfers.ids(a,store);
        try(Cursor c=store.getReadableDatabase().rawQuery("SELECT amount,kind,category FROM transactions WHERE date>=? AND date<?"+Transfers.skip(own),new String[]{""+start,""+end.getTimeInMillis()})){
            while(c.moveToNext()){long amount=c.getLong(0);if("Income".equals(c.getString(1))){income+=amount;credits++;}else{expense+=amount;debits++;if("Uncategorized".equalsIgnoreCase(c.getString(2))){unsorted+=amount;unsortedCount++;}}}
        }
        String person=a.getSharedPreferences("profile",Context.MODE_PRIVATE).getString("name","").trim();StringBuilder initials=new StringBuilder();for(String part:person.split("\\s+"))if(!part.isEmpty()&&initials.length()<2)initials.append(part.substring(0,1).toUpperCase(Locale.ROOT));avatar.setText(initials.length()==0?"?":initials.toString());
        long net=income-expense;
        /* A balance is what the banks hold today, so only the current month shows it; a past month shows what it left. */
        boolean current=MonthRules.isCurrent(month,Calendar.getInstance());Long total=current?showBanks():null;banks.setVisibility(total==null?View.GONE:View.VISIBLE);String name=new SimpleDateFormat("MMMM",Locale.ENGLISH).format(month.getTime());
        long headline=total!=null?total:net;caption.setText(total!=null?"In your banks":net<0?"Overspent in "+name:"Left in "+name);
        caption.setTextColor(headline<0?Look.ON_NAVY_BAD:Look.ON_NAVY_SOFT);
        exact=total!=null;count(headline,income,expense);
        countBeside(received,"Received",credits);countBeside(spent,"Spent",debits);
        empty.setVisibility(credits+debits==0?View.VISIBLE:View.GONE);
        sortBanner.setVisibility(unsortedCount>0?View.VISIBLE:View.GONE);sortTitle.setText(unsortedCount+(unsortedCount==1?" payment to sort":" payments to sort"));sortDetail.setText(a.whole(unsorted)+" uncategorized");
        int doubles=DuplicateReview.find(a,store,month).size();duplicateBanner.setVisibility(doubles>0?View.VISIBLE:View.GONE);duplicateTitle.setText(doubles+(doubles==1?" possible duplicate":" possible duplicates"));
        showRecent();updateCategories(start,end.getTimeInMillis(),chartBank);first=false;
    }

    /** The last few entries, so a new payment can be seen and sorted at once. */
    private void showRecent(){
        recent.removeAllViews();Cells cells=new Cells(a);boolean light=a.isLight();
        LinearLayout list=card();list.setPadding(0,a.dp(4),0,a.dp(4));
        try(Cursor c=store.getReadableDatabase().rawQuery("SELECT _id,title,amount,date,kind,category FROM transactions ORDER BY date DESC LIMIT 4",null)){
            while(c.moveToNext()){
                final long id=c.getLong(0);boolean in="Income".equals(c.getString(4));String category=c.getString(5);
                TextView amount=cells.amount((in?"+":"−")+a.money(c.getLong(2)),15,a.accentColor(in?0xff70dba8:0xffff858c));
                View row=cells.row(list,own.contains(id)?"Transfers":category,NameRules.show(c.getString(1)),(own.contains(id)?"Own transfer":category)+" · "+new SimpleDateFormat("d MMM",Locale.ENGLISH).format(new Date(c.getLong(3))),amount);
                row.setClickable(true);row.setFocusable(true);row.setOnClickListener(v->a.edit(id));
            }
        }
        if(list.getChildCount()==0)return;
        section(recent,"Recent");
        View rule=new View(a);rule.setBackgroundColor(Tones.line(light));list.addView(rule,new LinearLayout.LayoutParams(-1,1));
        TextView all=semi("View all transactions  ›",15,Tones.accent(light));all.setGravity(Gravity.CENTER);all.setClickable(true);all.setFocusable(true);all.setOnClickListener(v->a.showTracker());list.addView(all,new LinearLayout.LayoutParams(-1,a.dp(48)));
        add(recent,list,12);
    }

    private void count(long net,long income,long expense){
        if(counter!=null)counter.cancel();final long fromNet=shownBalance,fromIn=shownReceived,fromOut=shownSpent;
        if(!first&&fromNet==net&&fromIn==income&&fromOut==expense){show(net,income,expense);return;}
        counter=ValueAnimator.ofFloat(0,1);counter.setDuration(first?800:400);counter.setInterpolator(new DecelerateInterpolator());
        counter.addUpdateListener(v->{float f=(Float)v.getAnimatedValue();show(f>=1?net:fromNet+Math.round((net-fromNet)*(double)f),f>=1?income:fromIn+Math.round((income-fromIn)*(double)f),f>=1?expense:fromOut+Math.round((expense-fromOut)*(double)f));});counter.start();
    }
    private void show(long net,long income,long expense){shownBalance=net;shownReceived=income;shownSpent=expense;balance.setText((exact&&net<0?"−":"")+a.money(Math.abs(net)));received.setText(a.whole(income));spent.setText(a.whole(expense));}

    private void updateCategories(long start,long end,String chartBank){
        boolean light=a.isLight();int ink=Tones.ink(light),muted=Tones.muted(light);
        a.chartBankFilter.setText("Bank: "+(chartBank==null?"All":chartBank.isEmpty()?"None":chartBank)+"  ▾");
        ArrayList<String> names=new ArrayList<>();ArrayList<Long> values=new ArrayList<>();long total=0;
        try(Cursor c=store.getReadableDatabase().rawQuery("SELECT category,SUM(amount) FROM transactions WHERE kind='Expense' AND date>=? AND date<? AND (? = '1' OR bank=?)"+Transfers.skip(own)+" GROUP BY category ORDER BY SUM(amount) DESC,category",new String[]{""+start,""+end,chartBank==null?"1":"0",chartBank==null?"":chartBank})){while(c.moveToNext()){names.add(c.getString(0));values.add(c.getLong(1));total+=c.getLong(1);}}
        if(opened!=null&&!names.contains(opened))opened=null;
        /* picked is the slice tapped on the ring: null for none, "" for the grey slice of small categories. */
        if(picked!=null&&!picked.isEmpty()&&!names.contains(picked))picked=null;
        categories.removeAllViews();ring.setVisibility(total==0?View.GONE:View.VISIBLE);
        if(total==0){categories.addView(label(chartBank==null?"No spending to show yet.":"No spending for this bank this month.",15,muted));return;}
        long rest=0;int firstSmall=-1;for(int i=0;i<values.size();i++)if(small(values.get(i),total)){rest+=values.get(i);if(firstSmall<0)firstSmall=i;}
        if("".equals(picked)&&firstSmall<0)picked=null;
        /* Only the three biggest are listed; any other slice tapped on the ring is shown by itself. */
        List<Integer> shown=new ArrayList<>();
        if("".equals(picked)){for(int i=0;i<names.size();i++)if(small(values.get(i),total))shown.add(i);}
        else if(picked!=null&&names.indexOf(picked)>=3)shown.add(names.indexOf(picked));
        else for(int i=0;i<names.size()&&i<3;i++)shown.add(i);
        String focus=picked!=null?picked:opened;
        int chosen=focus==null?-1:focus.isEmpty()?firstSmall:names.indexOf(focus);
        ring.set(names,values,total,chosen,chosen<0?"Total spent":focus.isEmpty()?"Other categories":focus,a.whole(chosen<0?total:focus.isEmpty()?rest:values.get(chosen)),first);
        ring.tap=at->{
            String next=at==-2?null:at==-1?"":names.get(at);
            picked=next==null||next.equals(picked)?null:next;opened=null;updateCategories(start,end,chartBank);
        };
        boolean divide=false;
        for(int i:shown){
            final String name=names.get(i);int color=CategoryIcons.color(name);boolean open=name.equals(opened);
            if(divide){View line=new View(a);line.setBackgroundColor(Tones.line(light));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,1);p.leftMargin=a.dp(44);categories.addView(line,p);}divide=true;
            LinearLayout row=new LinearLayout(a);row.setGravity(Gravity.CENTER_VERTICAL);
            View dot=new View(a);dot.setBackground(CategoryIcons.tile(a,name,color,32));dot.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);row.addView(dot,new LinearLayout.LayoutParams(a.dp(32),a.dp(32)));
            LinearLayout words=a.column();TextView title=label(name,16,ink);title.setTypeface(Fonts.medium(a));title.setSingleLine(true);title.setEllipsize(android.text.TextUtils.TruncateAt.END);words.addView(title);words.addView(label(Math.round(values.get(i)*100.0/total)+"% of spending",13,muted));
            LinearLayout.LayoutParams wordsLp=new LinearLayout.LayoutParams(0,-2,1);wordsLp.leftMargin=a.dp(12);row.addView(words,wordsLp);row.addView(semi(a.whole(values.get(i)),16,ink));
            row.setClickable(true);row.setFocusable(true);row.setContentDescription(name+", "+a.money(values.get(i))+(open?", expanded":""));
            row.setOnClickListener(v->{opened=open?null:name;updateCategories(start,end,chartBank);});categories.addView(row,new LinearLayout.LayoutParams(-1,a.dp(56)));
            if(open)addPayments(name,start,end,chartBank);
        }
        View rule=new View(a);rule.setBackgroundColor(Tones.line(light));categories.addView(rule,new LinearLayout.LayoutParams(-1,1));
        TextView all=semi("View all categories  ›",15,Tones.accent(light));all.setGravity(Gravity.CENTER);all.setClickable(true);all.setFocusable(true);all.setOnClickListener(v->a.openCategories());
        categories.addView(all,new LinearLayout.LayoutParams(-1,a.dp(48)));
    }
    private void addPayments(String category,long start,long end,String chartBank){
        boolean light=a.isLight();LinearLayout inside=a.column();inside.setPadding(a.dp(14),a.dp(4),a.dp(14),a.dp(4));inside.setBackground(box(Tones.raised(light),14));
        try(Cursor c=store.getReadableDatabase().rawQuery("SELECT _id,title,amount,date FROM transactions WHERE kind='Expense' AND category=? AND date>=? AND date<? AND (? = '1' OR bank=?)"+Transfers.skip(own)+" ORDER BY amount DESC LIMIT 8",new String[]{category,""+start,""+end,chartBank==null?"1":"0",chartBank==null?"":chartBank})){
            while(c.moveToNext()){final long id=c.getLong(0);LinearLayout line=new LinearLayout(a);line.setGravity(Gravity.CENTER_VERTICAL);
                TextView title=label(NameRules.show(c.getString(1))+" · "+new SimpleDateFormat("d MMM",Locale.ENGLISH).format(new Date(c.getLong(3))),15,Tones.muted(light));title.setSingleLine(true);title.setEllipsize(android.text.TextUtils.TruncateAt.END);
                line.addView(title,new LinearLayout.LayoutParams(0,-2,1));line.addView(label("  "+a.money(c.getLong(2)),15,Tones.ink(light)));line.setOnClickListener(v->a.edit(id));inside.addView(line,new LinearLayout.LayoutParams(-1,a.dp(44)));}
        }
        categories.addView(inside);inside.setAlpha(0);inside.animate().alpha(1).setDuration(220).start();
    }

    private static final int OTHER=0xff636366;
    private static boolean small(long value,long total){return value*25<total;}

    /** Ring of category shares that draws itself; categories under 4% share one grey segment and the opened one is thicker. */
    private final class Ring extends View {
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);private ArrayList<Long> values=new ArrayList<>();private ArrayList<String> kinds=new ArrayList<>();private long total=1;private int chosen=-1;private String top="",bottom="";private float sweep=1;private ValueAnimator drawing;
        Ring(Context context){super(context);}
        /** Told which category's slice was touched: its index, -1 for the grey slice, -2 for the middle. */
        java.util.function.IntConsumer tap;private int touched=-3;
        private int sliceAt(float px,float py){
            float side=Math.min(getWidth(),getHeight())-a.dp(30),dx=px-getWidth()/2f,dy=py-getHeight()/2f;double far=Math.hypot(dx,dy);
            if(far<side/2f-a.dp(20))return -2;if(far>side/2f+a.dp(20))return -3;
            double angle=(Math.toDegrees(Math.atan2(dy,dx))+450)%360,end=0;long rest=0;
            for(int i=0;i<values.size();i++){if(small(values.get(i),total)){rest+=values.get(i);continue;}end+=360.0*values.get(i)/total;if(angle<end)return i;}
            return rest>0?-1:-3;
        }
        @Override public boolean onTouchEvent(android.view.MotionEvent event){
            if(event.getAction()==android.view.MotionEvent.ACTION_DOWN){touched=sliceAt(event.getX(),event.getY());return touched!=-3;}
            if(event.getAction()==android.view.MotionEvent.ACTION_UP&&touched!=-3&&sliceAt(event.getX(),event.getY())==touched){performClick();if(tap!=null)tap.accept(touched);}
            return true;
        }
        @Override public boolean performClick(){return super.performClick();}
        void set(ArrayList<String> k,ArrayList<Long> v,long t,int selected,String upper,String lower,boolean animate){kinds=k;values=v;total=t;chosen=selected;top=upper;bottom=lower;setContentDescription(upper+" "+lower+". Categories are listed below.");
            if(drawing!=null)drawing.cancel();sweep=1;if(animate){drawing=ValueAnimator.ofFloat(0,1);drawing.setDuration(900);drawing.setStartDelay(150);drawing.setInterpolator(new DecelerateInterpolator());sweep=0;drawing.addUpdateListener(x->{sweep=(Float)x.getAnimatedValue();invalidate();});drawing.start();}invalidate();}
        @Override protected void onDraw(Canvas canvas){
            boolean light=a.isLight();float side=Math.min(getWidth(),getHeight())-a.dp(30),x=(getWidth()-side)/2f,y=(getHeight()-side)/2f;RectF bounds=new RectF(x,y,x+side,y+side);
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeCap(Paint.Cap.BUTT);float start=-90;float gap=(float)Math.toDegrees(a.dp(2)/(side/2f));
            ArrayList<Long> parts=new ArrayList<>();ArrayList<Integer> colors=new ArrayList<>();long rest=0;int marked=-1;
            for(int i=0;i<values.size();i++){if(small(values.get(i),total)){rest+=values.get(i);continue;}if(i==chosen)marked=parts.size();parts.add(values.get(i));colors.add(CategoryIcons.color(kinds.get(i)));}
            if(rest>0){if(chosen>=0&&small(values.get(chosen),total))marked=parts.size();parts.add(rest);colors.add(OTHER);}
            for(int i=0;i<parts.size();i++){float angle=360f*parts.get(i)/total*sweep;paint.setStrokeWidth(a.dp(i==marked?30:22));paint.setColor(colors.get(i));canvas.drawArc(bounds,start,parts.size()==1?angle:Math.max(0.5f,angle-gap),false,paint);start+=angle;}
            paint.setStyle(Paint.Style.FILL);paint.setTextAlign(Paint.Align.CENTER);paint.setTypeface(Fonts.regular(a));paint.setColor(Tones.muted(light));paint.setTextSize(a.dp(13));
            canvas.drawText(top.length()>18?top.substring(0,17)+"…":top,getWidth()/2f,getHeight()/2f-a.dp(8),paint);
            paint.setColor(Tones.ink(light));paint.setTypeface(Fonts.bold(a));paint.setTextSize(a.dp(24));while(paint.measureText(bottom)>side-a.dp(44)&&paint.getTextSize()>a.dp(12))paint.setTextSize(paint.getTextSize()-1);
            canvas.drawText(bottom,getWidth()/2f,getHeight()/2f+a.dp(20),paint);
        }
    }
}
