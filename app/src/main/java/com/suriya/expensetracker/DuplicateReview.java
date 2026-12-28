package com.suriya.expensetracker;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

/** Shows one pair of look-alike entries at a time. Nothing is removed without the user's choice. */
final class DuplicateReview {
    static final String KEPT="kept_duplicates";
    private final MainActivity a;private final Store store;private LinearLayout content;private long start,end;
    DuplicateReview(MainActivity activity,Store database){a=activity;store=database;}

    static List<DuplicateRules.Pair> find(Context context,Store store,Calendar month){
        Calendar next=(Calendar)month.clone();next.add(Calendar.MONTH,1);
        return store.possibleDuplicates(month.getTimeInMillis(),next.getTimeInMillis(),context.getSharedPreferences("profile",Context.MODE_PRIVATE).getStringSet(KEPT,Collections.emptySet()));
    }
    private TextView label(String value,int size,int color){TextView t=new TextView(a);t.setText(value);t.setTextSize(size);t.setTextColor(color);return t;}
    private GradientDrawable box(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(a.dp(radius));return d;}
    void show(LinearLayout into,Calendar month){content=into;start=month.getTimeInMillis();draw(month);}
    private void draw(Calendar month){
        boolean light=a.isLight();int ink=Tones.ink(light),muted=Tones.muted(light),accent=Tones.accent(light);content.removeAllViews();
        LinearLayout header=new LinearLayout(a);header.setGravity(Gravity.CENTER_VERTICAL);TextView heading=label("Duplicates",34,ink);heading.setTypeface(Fonts.bold(a));header.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
        TextView done=label("Close",15,accent);done.setPadding(a.dp(14),a.dp(12),0,a.dp(12));done.setOnClickListener(v->a.showHome());header.addView(done);content.addView(header);a.space(content,12);
        List<DuplicateRules.Pair> pairs=find(a,store,month);
        if(pairs.isEmpty()){a.space(content,60);TextView none=label("Nothing left to check",20,ink);none.setGravity(Gravity.CENTER);content.addView(none);return;}
        DuplicateRules.Pair pair=pairs.get(0);
        TextView step=label(pairs.size()+(pairs.size()==1?" pair":" pairs")+" to check. Is this one payment or two?",14,muted);content.addView(step);a.space(content,12);
        content.addView(card(pair.first));a.space(content,8);content.addView(card(pair.second));a.space(content,18);
        TextView one=button("One payment, keep one",accent,0xffffffff);content.addView(one,new LinearLayout.LayoutParams(-1,a.dp(50)));a.space(content,8);
        TextView two=button("Two payments, keep both",Tones.raised(light),accent);content.addView(two,new LinearLayout.LayoutParams(-1,a.dp(50)));a.space(content,10);
        TextView note=label("Keeping one removes the other entry. Its category and time are carried over if the kept one has none.",12,muted);note.setGravity(Gravity.CENTER);content.addView(note);
        one.setOnClickListener(v->{merge(pair,month);ExpenseWidget.requestUpdate(a);draw(month);});
        two.setOnClickListener(v->{SharedPreferences prefs=a.getSharedPreferences("profile",Context.MODE_PRIVATE);Set<String> kept=new HashSet<>(prefs.getStringSet(KEPT,Collections.emptySet()));kept.add(pair.key());prefs.edit().putStringSet(KEPT,kept).apply();draw(month);});
    }
    private TextView button(String value,int fill,int color){TextView t=label(value,16,color);t.setTypeface(Fonts.semibold(a));t.setGravity(Gravity.CENTER);t.setBackground(box(fill,100));t.setClickable(true);t.setFocusable(true);return t;}
    /** The salary entry is kept; otherwise the categorized one, then the one with a real time. */
    private void merge(DuplicateRules.Pair pair,Calendar month){
        DuplicateRules.Entry keep=pair.first,drop=pair.second;long salary=new SalarySettings(a,store).linkedId(SalarySettings.period(month));
        if(salary==drop.id||salary!=keep.id&&(categorized(drop)&&!categorized(keep)||categorized(drop)==categorized(keep)&&drop.timed&&!keep.timed)){keep=pair.second;drop=pair.first;}
        store.mergeDuplicate(keep.id,drop.id);
    }
    private boolean categorized(DuplicateRules.Entry e){try(Cursor c=store.getReadableDatabase().rawQuery("SELECT category FROM transactions WHERE _id=?",new String[]{""+e.id})){return c.moveToFirst()&&!"Uncategorized".equalsIgnoreCase(c.getString(0));}}
    private View card(DuplicateRules.Entry e){
        boolean light=a.isLight();int ink=Tones.ink(light),muted=Tones.muted(light);LinearLayout card=a.column();card.setPadding(a.dp(16),a.dp(14),a.dp(16),a.dp(14));card.setBackground(box(Tones.surface(light),18));
        LinearLayout top=new LinearLayout(a);TextView title=label(e.title,16,ink);title.setSingleLine(true);title.setEllipsize(android.text.TextUtils.TruncateAt.END);top.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        TextView amount=label(a.money(e.amount),17,ink);amount.setTypeface(Fonts.semibold(a));amount.setPadding(a.dp(10),0,0,0);top.addView(amount);card.addView(top);
        Date date=new Date(e.date);String when=new SimpleDateFormat("EEE, d MMM",Locale.ENGLISH).format(date)+(e.timed?" · "+new SimpleDateFormat("h:mm a",Locale.ENGLISH).format(date):"");
        card.addView(label(when,13,muted));
        List<String> from=new ArrayList<>();for(String source:e.sources)from.add("sms".equals(source)?"Bank SMS":"notification".equals(source)?"App notification":"pdf".equals(source)?"PDF statement":"Mail");
        card.addView(label("From: "+(from.isEmpty()?"added by hand":android.text.TextUtils.join(", ",from)),13,muted));return card;
    }
}
