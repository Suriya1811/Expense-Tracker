package com.suriya.expensetracker;

import android.graphics.*;
import android.database.Cursor;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

/** A month or a year on one page: what was saved, what changed, the big payments and the repeats. */
final class SummaryPage {
    private final MainActivity a;private final Store store;private final Cells cells;
    SummaryPage(MainActivity activity,Store database){a=activity;store=database;cells=new Cells(activity);}

    static final class Change{final String category;final long now,before;Change(String c,long n,long b){category=c;now=n;before=b;}long difference(){return now-before;}}

    /** Category changes, biggest first. While a month is running it is set against the same days of the one before. */
    static List<Change> changes(Store store,Calendar month,Set<Long> own){
        Calendar end=(Calendar)month.clone();end.add(Calendar.MONTH,1);Calendar before=(Calendar)month.clone();before.add(Calendar.MONTH,-1);Calendar cut=(Calendar)month.clone();
        Calendar today=Calendar.getInstance();
        if(MonthRules.isCurrent(month,today)){cut=(Calendar)before.clone();cut.set(Calendar.DAY_OF_MONTH,Math.min(today.get(Calendar.DAY_OF_MONTH),cut.getActualMaximum(Calendar.DAY_OF_MONTH)));cut.add(Calendar.DAY_OF_MONTH,1);}
        Map<String,Long> now=totals(store,month,end,own),then=totals(store,before,cut,own);List<Change> out=new ArrayList<>();
        if(then.isEmpty())return out;
        Set<String> names=new LinkedHashSet<>(now.keySet());names.addAll(then.keySet());
        for(String name:names){long x=now.containsKey(name)?now.get(name):0,y=then.containsKey(name)?then.get(name):0;if(x!=y)out.add(new Change(name,x,y));}
        Collections.sort(out,(x,y)->Long.compare(Math.abs(y.difference()),Math.abs(x.difference())));return out;
    }
    private static Map<String,Long> totals(Store store,Calendar from,Calendar to,Set<Long> own){
        Map<String,Long> out=new LinkedHashMap<>();
        try(Cursor c=store.getReadableDatabase().rawQuery("SELECT category,SUM(amount) FROM transactions WHERE kind='Expense' AND date>=? AND date<?"+Transfers.skip(own)+" GROUP BY category ORDER BY SUM(amount) DESC",new String[]{""+from.getTimeInMillis(),""+to.getTimeInMillis()})){while(c.moveToNext())out.put(c.getString(0),c.getLong(1));}
        return out;
    }
    static String monthName(Calendar month){return new SimpleDateFormat("MMMM",Locale.ENGLISH).format(month.getTime());}

    /** What the page asks of the app: switch views, step through time, open a month or the sorting page. */
    interface Actions{void view(boolean year);void section(int section);void step(int by);void month(Calendar month);void sort();void opened(String category);}
    private static final class Entry{long id,amount,date;boolean income;String category,title,bank;}

    void show(LinearLayout content,Calendar month,boolean year,int section,String opened,Actions actions){
        Set<Long> own=Transfers.ids(a,store);
        Calendar from=(Calendar)month.clone();if(year)from.set(Calendar.MONTH,0);Calendar to=(Calendar)from.clone();to.add(year?Calendar.YEAR:Calendar.MONTH,1);
        LinearLayout head=new LinearLayout(a);head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(a.largeTitle("Summary"),new LinearLayout.LayoutParams(0,-2,1));
        head.addView(Segments.view(a,new String[]{"Month","Year"},year?1:0,lastView,34,13,i->actions.view(i==1)),new LinearLayout.LayoutParams(a.dp(148),-2));lastView=year?1:0;
        content.addView(head);a.space(content,10);
        stepper(content,from,to,year,actions);a.space(content,10);
        List<Entry> entries=load(from,to,own);
        if(entries.isEmpty()){LinearLayout none=cells.card(content,null);cells.row(none,null,"Nothing recorded",year?"No payments in this year.":"No payments in this month.",null);return;}
        content.addView(Segments.view(a,new String[]{"Overview","Categories","Payments"},section,lastSection,42,14,actions::section));lastSection=section;a.space(content,12);
        long spent=0,received=0;List<Entry> paid=new ArrayList<>();Map<String,long[]> categories=new HashMap<>();
        for(Entry e:entries){if(e.income)received+=e.amount;else{spent+=e.amount;paid.add(e);add(categories,e.category,e.amount);}}
        List<Map.Entry<String,long[]>> ranked=ranked(categories);
        if(section==0){
            hero(content,received,spent);
            compareBanks(content,entries,from,to,own);
            if(!paid.isEmpty()){grid(content,from,to,year,spent,paid,own,actions);if(year)months(content,from,entries,actions);else weeks(content,from,paid);topCategories(content,ranked,spent,actions);}
            moneyIn(content,entries,received);
        }else if(section==1){
            if(ranked.isEmpty()){LinearLayout none=cells.card(content,null);cells.row(none,null,"No spending",null,null);}
            else categoryList(content,month,year,ranked,paid,spent,own,opened,actions);
        }else{
            biggest(content,paid);
            payees(content,paid);
            banks(content,entries);
            if(!year)repeating(content,own);
        }
    }
    private List<Entry> load(Calendar from,Calendar to,Set<Long> own){
        List<Entry> out=new ArrayList<>();
        try(Cursor c=store.getReadableDatabase().rawQuery("SELECT _id,amount,date,kind,category,title,bank FROM transactions WHERE date>=? AND date<?"+Transfers.skip(own)+" ORDER BY date DESC",new String[]{""+from.getTimeInMillis(),""+to.getTimeInMillis()})){
            while(c.moveToNext()){Entry e=new Entry();e.id=c.getLong(0);e.amount=c.getLong(1);e.date=c.getLong(2);e.income="Income".equals(c.getString(3));e.category=c.getString(4);e.title=c.getString(5);e.bank=c.getString(6);out.add(e);}
        }
        return out;
    }
    /** Adds to the total and the count kept for a name. */
    private static void add(Map<String,long[]> map,String key,long amount){long[] v=map.get(key);if(v==null){v=new long[2];map.put(key,v);}v[0]+=amount;v[1]++;}
    private static List<Map.Entry<String,long[]>> ranked(Map<String,long[]> map){List<Map.Entry<String,long[]>> list=new ArrayList<>(map.entrySet());Collections.sort(list,(x,y)->Long.compare(y.getValue()[0],x.getValue()[0]));return list;}
    private static String times(long n){return n+(n==1?" payment":" payments");}
    private static String day(long date,String pattern){return new SimpleDateFormat(pattern,Locale.ENGLISH).format(new Date(date));}
    /** Whole rupees, for places where paise only add noise. */
    private String rupees(long paise){return a.whole(paise);}

    /** Where each switch stood last time, so the capsule can glide from there after the page is rebuilt. */
    private static int lastView=0,lastSection=0;

    private void stepper(LinearLayout content,Calendar from,Calendar to,boolean year,Actions actions){
        long first=Long.MAX_VALUE;try(Cursor c=store.getReadableDatabase().rawQuery("SELECT MIN(date) FROM transactions",null)){if(c.moveToFirst()&&!c.isNull(0))first=c.getLong(0);}
        LinearLayout line=new LinearLayout(a);line.setGravity(Gravity.CENTER_VERTICAL);
        line.addView(arrow("‹",first<from.getTimeInMillis(),year?"Previous year":"Previous month",()->actions.step(-1)),new LinearLayout.LayoutParams(a.dp(36),a.dp(36)));
        TextView name=cells.text(day(from.getTimeInMillis(),year?"yyyy":"MMMM yyyy"),17,Tones.ink(a.isLight()));name.setTypeface(Fonts.semibold(a));name.setGravity(Gravity.CENTER);line.addView(name,new LinearLayout.LayoutParams(0,-2,1));
        line.addView(arrow("›",to.getTimeInMillis()<=System.currentTimeMillis(),year?"Next year":"Next month",()->actions.step(1)),new LinearLayout.LayoutParams(a.dp(36),a.dp(36)));
        content.addView(line);
    }
    private TextView arrow(String glyph,boolean on,String label,Runnable run){
        TextView t=cells.text(glyph,22,Tones.ink(a.isLight()));t.setGravity(Gravity.CENTER);t.setIncludeFontPadding(false);t.setContentDescription(label);t.setBackground(Look.shape(a,Tones.surface(a.isLight()),100));
        if(on){t.setClickable(true);t.setFocusable(true);t.setOnClickListener(v->run.run());}else t.setAlpha(0.35f);return t;
    }
    /** Money in, money out and what that leaves, read from top to bottom. */
    private void hero(LinearLayout content,long received,long spent){
        int white=0xffffffff;LinearLayout hero=a.column();hero.setPadding(a.dp(18),a.dp(16),a.dp(18),a.dp(16));hero.setBackground(Look.feature(a));
        long most=Math.max(1,Math.max(received,spent));
        flow(hero,"Came in",received,received/(float)most,Look.ON_NAVY_GOOD);a.space(hero,14);
        flow(hero,"Went out",spent,spent/(float)most,Look.ON_NAVY_BAD);a.space(hero,16);
        boolean saved=received>=spent;LinearLayout left=new LinearLayout(a);left.setGravity(Gravity.CENTER_VERTICAL);
        left.addView(cells.text(saved?"Left with you":"Spent more than came in",15,white),new LinearLayout.LayoutParams(0,-2,1));
        TextView big=cells.amount(a.money(Math.abs(received-spent)),28,saved?Look.ON_NAVY_GOOD:Look.ON_NAVY_BAD);big.setTypeface(Fonts.display(a));left.addView(big);
        hero.addView(left);content.addView(hero);
    }
    private void flow(LinearLayout into,String name,long amount,float part,int color){
        LinearLayout line=new LinearLayout(a);line.setGravity(Gravity.CENTER_VERTICAL);
        line.addView(cells.text(name,15,0xffffffff),new LinearLayout.LayoutParams(0,-2,1));line.addView(cells.amount(a.whole(amount),18,0xffffffff));into.addView(line);
        LinearLayout track=new LinearLayout(a);track.setWeightSum(1);View bar=new View(a);bar.setBackground(Look.shape(a,color,100));
        track.addView(bar,new LinearLayout.LayoutParams(0,-1,part<=0?0:Math.max(0.02f,part)));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,a.dp(9));p.topMargin=a.dp(7);into.addView(track,p);
    }
    /** The banks as a small table: what came into and went out of each. */
    private void compareBanks(LinearLayout content,List<Entry> entries,Calendar from,Calendar to,Set<Long> own){
        boolean light=a.isLight();int ink=Tones.ink(light),muted=Tones.muted(light),in=a.accentColor(0xff70dba8),out=a.accentColor(0xffff858c);
        LinkedHashMap<String,long[]> banks=new LinkedHashMap<>();for(String bank:BankBalance.BANKS)banks.put(bank,new long[3]);
        for(Entry e:entries){
            String name=e.bank==null||e.bank.isEmpty()?"Other":e.bank;long[] v=banks.get(name);if(v==null){v=new long[3];banks.put(name,v);}
            v[e.income?0:1]+=e.amount;v[2]++;
        }
        /* Cash is not a bank; it stays in the totals of the card above. */
        banks.remove("Cash");banks.remove("Other");
        for(Iterator<long[]> it=banks.values().iterator();it.hasNext();)if(it.next()[2]==0)it.remove();
        if(banks.isEmpty())return;
        a.space(content,10);LinearLayout card=panel(content);
        bankColumns(card,"Bank","Came in","Went out",muted,muted,muted,12,false);
        for(Map.Entry<String,long[]> bank:banks.entrySet()){
            View rule=new View(a);rule.setBackgroundColor(Tones.line(light));card.addView(rule,new LinearLayout.LayoutParams(-1,1));
            bankColumns(card,bank.getKey(),rupees(bank.getValue()[0]),rupees(bank.getValue()[1]),ink,in,out,15,true);
        }
        long moved=0;if(!own.isEmpty())try(Cursor c=store.getReadableDatabase().rawQuery("SELECT COALESCE(SUM(amount),0) FROM transactions WHERE kind='Income' AND date>=? AND date<? AND _id IN ("+android.text.TextUtils.join(",",own)+")",new String[]{""+from.getTimeInMillis(),""+to.getTimeInMillis()})){if(c.moveToFirst())moved=c.getLong(0);}
        if(moved>0){TextView note=cells.text(rupees(moved)+" moved between your banks, not counted",12,muted);note.setPadding(a.dp(4),a.dp(8),a.dp(4),0);content.addView(note);}
    }
    private void bankColumns(LinearLayout card,String name,String came,String gone,int nameColor,int inColor,int outColor,int size,boolean tall){
        LinearLayout line=new LinearLayout(a);line.setGravity(Gravity.CENTER_VERTICAL);
        TextView first=cells.text(name,size,nameColor);first.setSingleLine(true);if(tall)first.setTypeface(Fonts.medium(a));line.addView(first,new LinearLayout.LayoutParams(0,-2,0.8f));
        for(int i=0;i<2;i++){TextView t=cells.amount(i==0?came:gone,size,i==0?inColor:outColor);t.setSingleLine(true);t.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
            t.setAutoSizeTextTypeUniformWithConfiguration(10,size,1,android.util.TypedValue.COMPLEX_UNIT_SP);line.addView(t,new LinearLayout.LayoutParams(0,a.dp(24),1));}
        card.addView(line,new LinearLayout.LayoutParams(-1,a.dp(tall?46:28)));
    }
    private LinearLayout panel(LinearLayout content){
        LinearLayout card=a.column();card.setPadding(a.dp(16),a.dp(14),a.dp(16),a.dp(14));card.setBackground(Look.shape(a,Tones.surface(a.isLight()),Look.CARD));content.addView(card);return card;
    }
    /** A card with its heading inside; rows go into the box returned. */
    private LinearLayout titled(LinearLayout content,String title){
        a.space(content,10);LinearLayout card=panel(content);card.setPadding(0,a.dp(14),0,0);card.setClipToOutline(true);
        TextView t=heading(title);t.setPadding(a.dp(14),0,a.dp(14),a.dp(4));card.addView(t);
        LinearLayout box=a.column();card.addView(box,new LinearLayout.LayoutParams(-1,-2));return box;
    }
    private TextView heading(String text){TextView t=cells.text(text,15,Tones.ink(a.isLight()));t.setTypeface(Fonts.semibold(a));return t;}
    /** One line that shrinks its text instead of wrapping. */
    private void fit(LinearLayout into,TextView t,int size,int height){t.setSingleLine(true);t.setAutoSizeTextTypeUniformWithConfiguration(14,size,1,android.util.TypedValue.COMPLEX_UNIT_SP);into.addView(t,new LinearLayout.LayoutParams(-1,a.dp(height)));}
    /** The facts, one to a line. */
    private void grid(LinearLayout content,Calendar from,Calendar to,boolean year,long spent,List<Entry> paid,Set<Long> own,Actions actions){
        Calendar now=Calendar.getInstance();boolean running=to.getTimeInMillis()>now.getTimeInMillis();
        int days=running?now.get(year?Calendar.DAY_OF_YEAR:Calendar.DAY_OF_MONTH):from.getActualMaximum(year?Calendar.DAY_OF_YEAR:Calendar.DAY_OF_MONTH);
        a.space(content,10);LinearLayout card=panel(content);card.setPadding(a.dp(16),a.dp(4),a.dp(16),a.dp(4));
        int ink=Tones.ink(a.isLight());
        fact(card,"Each day",times(paid.size()),rupees(spent/Math.max(1,days)),ink);
        Map<String,long[]> perDay=new HashMap<>();for(Entry e:paid)add(perDay,day(e.date,"EEE, d MMM"),e.amount);Map.Entry<String,long[]> heavy=ranked(perDay).get(0);
        fact(card,"Costliest day",heavy.getKey(),rupees(heavy.getValue()[0]),ink);
        Calendar before=(Calendar)from.clone();before.add(year?Calendar.YEAR:Calendar.MONTH,-1);Calendar cut=(Calendar)from.clone();
        if(running){cut=(Calendar)now.clone();cut.add(year?Calendar.YEAR:Calendar.MONTH,-1);}
        long earlier=0;for(long v:totals(store,before,cut,own).values())earlier+=v;
        String then="Against "+day(before.getTimeInMillis(),year?"yyyy":"MMMM");
        if(earlier>0&&recordedFrom(before)){long d=spent-earlier;fact(card,then,(d>0?"more":"less")+(running?" by this date":""),(d>0?"↑ ":"↓ ")+rupees(Math.abs(d)),a.accentColor(d>0?0xffff858c:0xff70dba8));}
        long unsorted=0,count=0;for(Entry e:paid)if("Uncategorized".equalsIgnoreCase(e.category)){unsorted+=e.amount;count++;}
        if(count>0){
            boolean sortable=!year&&running;View last=fact(card,"Not sorted",times(count)+(sortable?" · Sort":""),rupees(unsorted),ink);
            if(sortable)Look.pressable(last,actions::sort);
        }
    }
    private View fact(LinearLayout card,String name,String detail,String value,int color){
        boolean light=a.isLight();
        if(card.getChildCount()>0){View rule=new View(a);rule.setBackgroundColor(Tones.line(light));card.addView(rule,new LinearLayout.LayoutParams(-1,1));}
        LinearLayout line=new LinearLayout(a);line.setGravity(Gravity.CENTER_VERTICAL);LinearLayout words=a.column();
        words.addView(cells.text(name,14,Tones.ink(light)));words.addView(cells.text(detail,12,Tones.muted(light)));
        line.addView(words,new LinearLayout.LayoutParams(0,-2,1));line.addView(cells.amount(value,17,color));
        card.addView(line,new LinearLayout.LayoutParams(-1,a.dp(54)));return line;
    }
    private boolean recordedFrom(Calendar start){
        Calendar by=(Calendar)start.clone();by.add(Calendar.DAY_OF_MONTH,7);
        try(Cursor c=store.getReadableDatabase().rawQuery("SELECT COUNT(*) FROM transactions WHERE date<?",new String[]{""+by.getTimeInMillis()})){return c.moveToFirst()&&c.getInt(0)>0;}
    }
    /** Upright bars; tapping one shows its figures underneath. */
    /** A line through the weeks; touching it picks the nearest one and tells about it underneath. */
    private void trend(LinearLayout content,String title,String[] names,long[] values,int chosen,java.util.function.IntFunction<String[]> about){
        boolean light=a.isLight();a.space(content,10);LinearLayout card=panel(content);card.addView(heading(title));
        long most=1;for(long v:values)most=Math.max(most,v);final long max=most;final int[] picked={chosen};
        LinearLayout told=a.column();
        Runnable mark=()->{told.removeAllViews();String[] t=about.apply(picked[0]);pair(told,t[0],t[1],15,Tones.ink(light),Tones.ink(light),true);if(t[2]!=null)pair(told,t[2],t[3],13,Tones.muted(light),Tones.muted(light),false);};
        View line=new View(a){
            private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
            private float x(int i){return getWidth()*(i+0.5f)/values.length;}
            private float y(int i){float top=a.dp(8),base=getHeight()-a.dp(22);return base-(base-top)*values[i]/max;}
            @Override protected void onDraw(Canvas canvas){
                int accent=Tones.accent(light),last=values.length-1;float base=getHeight()-a.dp(22);
                android.graphics.Path path=new android.graphics.Path();path.moveTo(x(0),y(0));for(int i=1;i<=last;i++)path.lineTo(x(i),y(i));
                android.graphics.Path area=new android.graphics.Path(path);area.lineTo(x(last),base);area.lineTo(x(0),base);area.close();
                paint.setStyle(Paint.Style.FILL);paint.setColor(accent&0x00ffffff|0x2e000000);canvas.drawPath(area,paint);
                paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(a.dp(3));paint.setStrokeJoin(Paint.Join.ROUND);paint.setStrokeCap(Paint.Cap.ROUND);paint.setColor(accent);canvas.drawPath(path,paint);
                paint.setStyle(Paint.Style.FILL);canvas.drawCircle(x(picked[0]),y(picked[0]),a.dp(6),paint);
                paint.setTextAlign(Paint.Align.CENTER);paint.setTextSize(11*getResources().getDisplayMetrics().scaledDensity);
                for(int i=0;i<=last;i++){paint.setTypeface(i==picked[0]?Fonts.semibold(a):Typeface.DEFAULT);paint.setColor(i==picked[0]?Tones.ink(light):Tones.muted(light));canvas.drawText(names[i],x(i),getHeight()-a.dp(4),paint);}
            }
            @Override public boolean onTouchEvent(android.view.MotionEvent event){
                if(event.getAction()==android.view.MotionEvent.ACTION_UP)performClick();
                if(event.getAction()==android.view.MotionEvent.ACTION_DOWN||event.getAction()==android.view.MotionEvent.ACTION_UP){
                    picked[0]=Math.max(0,Math.min(values.length-1,(int)(event.getX()*values.length/Math.max(1,getWidth()))));setContentDescription(about.apply(picked[0])[0]+" "+about.apply(picked[0])[1]);invalidate();mark.run();
                }
                return true;
            }
            @Override public boolean performClick(){return super.performClick();}
        };
        line.setContentDescription(about.apply(chosen)[0]+" "+about.apply(chosen)[1]);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,a.dp(112));p.topMargin=a.dp(10);card.addView(line,p);
        told.setPadding(0,a.dp(10),0,0);card.addView(told);mark.run();
    }
    private void chart(LinearLayout content,String title,String[] names,long[] values,int chosen,java.util.function.IntFunction<String[]> about,java.util.function.IntConsumer open){
        boolean light=a.isLight();LinearLayout card=titled(content,title);card.setPadding(a.dp(8),a.dp(12),a.dp(8),a.dp(10));
        long max=1;for(long v:values)max=Math.max(max,v);
        LinearLayout bars=new LinearLayout(a);bars.setGravity(Gravity.BOTTOM);card.addView(bars,new LinearLayout.LayoutParams(-1,a.dp(values.length>6?112:128)));
        View rule=new View(a);rule.setBackgroundColor(Tones.line(light));LinearLayout.LayoutParams under=new LinearLayout.LayoutParams(-1,1);under.topMargin=a.dp(12);card.addView(rule,under);
        LinearLayout told=a.column();told.setPadding(a.dp(6),a.dp(10),a.dp(6),0);card.addView(told);
        final View[] drawn=new View[values.length];final int[] picked={chosen};
        Runnable mark=()->{for(int i=0;i<drawn.length;i++)if(drawn[i]!=null)drawn[i].setBackground(Look.shape(a,i==picked[0]?Tones.accent(light):values[i]==0?Tones.line(light):light?0xffc3d3ec:0xff3a4a66,6));told.removeAllViews();String[] t=about.apply(picked[0]);
            pair(told,t[0],t[1],15,Tones.ink(light),Tones.ink(light),true);
            if(t[2]!=null)pair(told,t[2],t[3],13,Tones.muted(light),Tones.muted(light),false);
            if(open!=null&&values[picked[0]]>0){TextView go=cells.text("Open month  ›",13,Tones.accent(light));go.setTypeface(Fonts.medium(a));go.setPadding(0,a.dp(8),0,a.dp(2));told.addView(go);}};
        for(int i=0;i<values.length;i++){final int at=i;LinearLayout column=a.column();column.setGravity(Gravity.CENTER_HORIZONTAL|Gravity.BOTTOM);
            if(values.length<=6){TextView top=cells.text(SpendingCalendarRules.amount(values[i]),12,Tones.muted(light));top.setGravity(Gravity.CENTER);top.setPadding(0,0,0,a.dp(5));column.addView(top);}
            View bar=new View(a);drawn[i]=bar;column.addView(bar,new LinearLayout.LayoutParams(a.dp(values.length>6?16:34),a.dp(Math.max(3,(int)(80*values[i]/max)))));
            TextView name=cells.text(names[i],11,Tones.muted(light));name.setGravity(Gravity.CENTER);name.setPadding(0,a.dp(6),0,0);column.addView(name);
            column.setClickable(true);column.setFocusable(true);String[] said=about.apply(i);column.setContentDescription(said[0]+" "+said[1]);column.setOnClickListener(v->{picked[0]=at;mark.run();});bars.addView(column,new LinearLayout.LayoutParams(0,-1,1));}
        if(open!=null)told.setOnClickListener(v->{if(values[picked[0]]>0)open.accept(picked[0]);});
        mark.run();
    }
    private void weeks(LinearLayout content,Calendar from,List<Entry> paid){
        int last=from.getActualMaximum(Calendar.DAY_OF_MONTH),size=last>28?5:4;long[] total=new long[size],count=new long[size];Entry[] top=new Entry[size];Calendar c=Calendar.getInstance();
        for(Entry e:paid){c.setTimeInMillis(e.date);int week=Math.min(size-1,(c.get(Calendar.DAY_OF_MONTH)-1)/7);total[week]+=e.amount;count[week]++;if(top[week]==null||e.amount>top[week].amount)top[week]=e;}
        String[] names=new String[size];for(int i=0;i<size;i++)names[i]=(i*7+1)+"–"+(i==size-1?last:i*7+7);
        Calendar now=Calendar.getInstance();int chosen=0;if(MonthRules.isCurrent(from,now))chosen=Math.min(size-1,(now.get(Calendar.DAY_OF_MONTH)-1)/7);else for(int i=1;i<size;i++)if(total[i]>total[chosen])chosen=i;
        String month=day(from.getTimeInMillis(),"MMM");
        trend(content,"Week by week",names,total,chosen,i->new String[]{names[i]+" "+month+"  ·  "+times(count[i]),a.whole(total[i]),top[i]==null?null:"Biggest · "+NameRules.show(top[i].title),top[i]==null?null:a.whole(top[i].amount)});
    }
    private void months(LinearLayout content,Calendar from,List<Entry> entries,Actions actions){
        long[] in=new long[12],out=new long[12];Calendar c=Calendar.getInstance();
        for(Entry e:entries){c.setTimeInMillis(e.date);if(e.income)in[c.get(Calendar.MONTH)]+=e.amount;else out[c.get(Calendar.MONTH)]+=e.amount;}
        String[] names=new String[12];for(int i=0;i<12;i++)names[i]="JFMAMJJASOND".substring(i,i+1);
        int chosen=11;while(chosen>0&&out[chosen]==0)chosen--;
        chart(content,"Month by month",names,out,chosen,i->{Calendar m=(Calendar)from.clone();m.set(Calendar.MONTH,i);long net=in[i]-out[i];return new String[]{monthName(m)+"  ·  spent",a.whole(out[i]),net>=0?"Saved":"Overspent",a.whole(Math.abs(net))};},
            i->{Calendar m=(Calendar)from.clone();m.set(Calendar.MONTH,i);actions.month(m);});
    }
    /** A label on the left, its figure lined up on the right. */
    private void pair(LinearLayout into,String label,String value,int size,int labelColor,int valueColor,boolean strong){
        LinearLayout line=new LinearLayout(a);line.setGravity(Gravity.CENTER_VERTICAL);line.setPadding(0,a.dp(2),0,a.dp(2));
        TextView left=cells.text(label,strong?14:13,labelColor);left.setSingleLine(true);left.setEllipsize(android.text.TextUtils.TruncateAt.END);if(strong)left.setTypeface(Fonts.medium(a));line.addView(left,new LinearLayout.LayoutParams(0,-2,1));
        TextView right=cells.amount(value,size,valueColor);right.setPadding(a.dp(10),0,0,0);line.addView(right);into.addView(line);
    }
    private void topCategories(LinearLayout content,List<Map.Entry<String,long[]>> ranked,long spent,Actions actions){
        LinearLayout card=titled(content,"Top categories");
        for(int i=0;i<ranked.size()&&i<4;i++){
            String name=ranked.get(i).getKey();long[] v=ranked.get(i).getValue();
            View row=share(card,name,name,times(v[1])+" · "+Math.round(v[0]*100.0/spent)+"%",v[0],v[0]/(float)spent,CategoryIcons.color(name));
            row.setClickable(true);row.setFocusable(true);row.setOnClickListener(x->{actions.opened(name);actions.section(1);});
        }
        if(ranked.size()>4){View all=cells.row(card,null,"See all "+ranked.size()+" categories",null,cells.text("›",18,Tones.muted(a.isLight())));all.setClickable(true);all.setFocusable(true);all.setOnClickListener(x->actions.section(1));}
    }
    private void moneyIn(LinearLayout content,List<Entry> entries,long received){
        Map<String,long[]> totals=new HashMap<>();Map<String,String> names=new HashMap<>(),kinds=new HashMap<>();
        for(Entry e:entries){if(!e.income)continue;String key=PayeeParser.normalize(e.title);add(totals,key,e.amount);names.put(key,e.title);kinds.put(key,e.category);}
        if(totals.isEmpty())return;LinearLayout card=titled(content,"Where money came from");List<Map.Entry<String,long[]>> list=ranked(totals);
        for(int i=0;i<list.size()&&i<4;i++){String key=list.get(i).getKey();long[] v=list.get(i).getValue();cells.row(card,kinds.get(key),NameRules.show(names.get(key)),times(v[1])+" · "+Math.round(v[0]*100.0/received)+"%",cells.amount(a.whole(v[0]),15,Tones.ink(a.isLight())));}
    }
    /** Every category with its share; tap one for what is inside it. */
    private void categoryList(LinearLayout content,Calendar month,boolean year,List<Map.Entry<String,long[]>> ranked,List<Entry> paid,long spent,Set<Long> own,String opened,Actions actions){
        boolean light=a.isLight();Map<String,Long> moved=new HashMap<>();if(!year)for(Change x:changes(store,month,own))moved.put(x.category,x.difference());
        Calendar before=(Calendar)month.clone();before.add(Calendar.MONTH,-1);
        LinearLayout card=titled(content,"Tap a category to see inside");
        for(Map.Entry<String,long[]> e:ranked){
            String name=e.getKey();long amount=e.getValue()[0];
            View row=share(card,name,name,times(e.getValue()[1])+" · "+Math.round(amount*100.0/spent)+"%",amount,amount/(float)spent,CategoryIcons.color(name));
            LinearLayout inside=a.column();inside.setBackgroundColor(Tones.raised(light));inside.setPadding(a.dp(14),a.dp(6),a.dp(14),a.dp(8));card.addView(inside);
            Runnable fill=()->{
                inside.removeAllViews();List<Entry> mine=new ArrayList<>();Map<String,long[]> to=new HashMap<>();Map<String,String> shown=new HashMap<>();
                for(Entry x:paid)if(x.category.equals(name)){mine.add(x);String key=PayeeParser.normalize(x.title);add(to,key,x.amount);shown.put(key,x.title);}
                Long d=moved.get(name);if(d!=null)fact(inside,(d>0?"↑ ":"↓ ")+a.whole(Math.abs(d))+(d>0?" more":" less")+" than "+monthName(before),a.accentColor(d>0?0xffff858c:0xff70dba8));
                Map.Entry<String,long[]> top=ranked(to).get(0);fact(inside,"Most to "+NameRules.show(shown.get(top.getKey()))+": "+a.whole(top.getValue()[0])+" in "+times(top.getValue()[1]),Tones.ink(light));
                for(int i=0;i<mine.size()&&i<8;i++){Entry x=mine.get(i);LinearLayout line=new LinearLayout(a);line.setGravity(Gravity.CENTER_VERTICAL);
                    TextView who=cells.text(NameRules.show(x.title)+" · "+day(x.date,"d MMM"),14,Tones.muted(light));who.setSingleLine(true);who.setEllipsize(android.text.TextUtils.TruncateAt.END);line.addView(who,new LinearLayout.LayoutParams(0,-2,1));
                    TextView much=cells.amount(a.money(x.amount),14,Tones.ink(light));much.setPadding(a.dp(8),0,0,0);line.addView(much);line.setClickable(true);line.setFocusable(true);line.setOnClickListener(v->a.edit(x.id));inside.addView(line,new LinearLayout.LayoutParams(-1,a.dp(40)));}
                if(mine.size()>8)fact(inside,"and "+(mine.size()-8)+" more, in Transaction",Tones.muted(light));
            };
            boolean open=name.equals(opened);if(open)fill.run();inside.setVisibility(open?View.VISIBLE:View.GONE);
            row.setClickable(true);row.setFocusable(true);row.setOnClickListener(v->{boolean show=inside.getVisibility()!=View.VISIBLE;if(show)fill.run();inside.setVisibility(show?View.VISIBLE:View.GONE);actions.opened(show?name:null);});
        }
    }
    private void fact(LinearLayout into,String words,int color){TextView t=cells.text(words,13,color);t.setTypeface(Fonts.medium(a));t.setPadding(0,a.dp(5),0,a.dp(3));into.addView(t);}
    /** A row with a bar that shows its part of the whole. */
    private View share(LinearLayout card,String category,String title,String detail,long amount,float part,int color){
        View row=cells.row(card,category,title,detail,cells.amount(a.whole(amount),15,Tones.ink(a.isLight())));
        LinearLayout words=(LinearLayout)((LinearLayout)row).getChildAt(category==null?0:1);
        ProgressLine line=new ProgressLine(a,Tones.line(a.isLight()),color);line.set(part);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,a.dp(4));p.topMargin=a.dp(7);words.addView(line,p);return row;
    }
    private void payees(LinearLayout content,List<Entry> paid){
        Map<String,long[]> totals=new HashMap<>();Map<String,String> names=new HashMap<>(),kinds=new HashMap<>();
        for(Entry e:paid){String key=PayeeParser.normalize(e.title);if(key.isEmpty()||"SMS transaction".equals(e.title))continue;add(totals,key,e.amount);names.put(key,e.title);kinds.put(key,e.category);}
        if(totals.isEmpty())return;LinearLayout card=titled(content,"Who you paid most");List<Map.Entry<String,long[]>> list=ranked(totals);
        for(int i=0;i<list.size()&&i<5;i++){String key=list.get(i).getKey();long[] v=list.get(i).getValue();cells.row(card,kinds.get(key),NameRules.show(names.get(key)),times(v[1]),cells.amount(a.whole(v[0]),15,Tones.ink(a.isLight())));}
    }
    private void biggest(LinearLayout content,List<Entry> paid){
        if(paid.isEmpty())return;List<Entry> list=new ArrayList<>(paid);Collections.sort(list,(x,y)->Long.compare(y.amount,x.amount));
        LinearLayout card=titled(content,"Biggest payments");
        for(int i=0;i<list.size()&&i<5;i++){Entry e=list.get(i);View row=cells.row(card,e.category,NameRules.show(e.title),e.category+" · "+day(e.date,"d MMM"),cells.amount(a.money(e.amount),15,Tones.ink(a.isLight())));row.setOnClickListener(v->a.edit(e.id));}
    }
    private void banks(LinearLayout content,List<Entry> entries){
        Map<String,long[]> banks=new LinkedHashMap<>();
        for(Entry e:entries){String key=e.bank.isEmpty()?"Bank not set":e.bank;long[] v=banks.get(key);if(v==null){v=new long[2];banks.put(key,v);}v[e.income?0:1]+=e.amount;}
        LinearLayout card=titled(content,"By bank");
        for(Map.Entry<String,long[]> e:banks.entrySet())cells.row(card,null,e.getKey(),"Came in "+a.whole(e.getValue()[0]),cells.amount(a.whole(e.getValue()[1]),15,Tones.ink(a.isLight())));
    }
    private void repeating(LinearLayout content,Set<Long> own){
        List<RepeatRules.Repeat> found=repeats(store,own);if(found.isEmpty())return;
        LinearLayout card=titled(content,"Repeating payments");
        for(RepeatRules.Repeat r:found){
            String due=new SimpleDateFormat("d MMM",Locale.ENGLISH).format(new Date(r.next));
            cells.row(card,"Bills",NameRules.show(r.name),(r.next<System.currentTimeMillis()?"Was expected ":"Next around ")+due,cells.amount(a.whole(r.amount),15,Tones.ink(a.isLight())));
        }
    }
    static List<RepeatRules.Repeat> repeats(Store store,Set<Long> own){
        Calendar from=Calendar.getInstance();from.add(Calendar.MONTH,-6);List<RepeatRules.Payment> payments=new ArrayList<>();
        try(Cursor c=store.getReadableDatabase().rawQuery("SELECT title,amount,date FROM transactions WHERE kind='Expense' AND title!='SMS transaction' AND date>=?"+Transfers.skip(own),new String[]{""+from.getTimeInMillis()})){
            while(c.moveToNext())payments.add(new RepeatRules.Payment(PayeeParser.normalize(c.getString(0)),c.getString(0),c.getLong(1),c.getLong(2)));
        }
        return RepeatRules.find(payments,System.currentTimeMillis());
    }
}
