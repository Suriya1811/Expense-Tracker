package com.suriya.expensetracker;

import android.app.AlertDialog;
import android.database.Cursor;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

/** Tracker list grouped by day. Tap a row to edit it; swipe it left to reveal Delete. */
final class TrackerRows {
    private final MainActivity a;private final Store store;
    private LinearLayout group,openRow;private TextView dayTotal;private String day="";private long spent;Set<Long> own=Collections.emptySet();String note="";
    TrackerRows(MainActivity activity,Store database){a=activity;store=database;}

    private TextView label(String value,int size,int color){TextView t=new TextView(a);t.setText(value);t.setTextSize(size);t.setTextColor(color);t.setTypeface(Fonts.regular(a));t.setIncludeFontPadding(false);return t;}
    private GradientDrawable box(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(a.dp(radius));return d;}

    void add(LinearLayout list,long id,long amount,boolean income,String subtitle,String title,long date,boolean animate){
        boolean light=a.isLight();String key=new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(new Date(date));
        if(!key.equals(day)){
            day=key;spent=0;LinearLayout header=new LinearLayout(a);header.setPadding(a.dp(14),a.dp(10),a.dp(14),a.dp(8));
            TextView name=label(dayName(date),18,Tones.ink(light));name.setTypeface(Fonts.bold(a));name.setLetterSpacing(-0.015f);header.addView(name,new LinearLayout.LayoutParams(0,-2,1));header.setBaselineAligned(true);
            dayTotal=label("",13,Tones.muted(light));dayTotal.setFontFeatureSettings("tnum");header.addView(dayTotal);list.addView(header);
            group=a.column();group.setBackground(box(Tones.surface(light),Look.CARD));group.setClipToOutline(true);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=a.dp(6);list.addView(group,p);
        }
        if(!income&&!own.contains(id)){spent+=amount;}dayTotal.setText(spent>0?"Spent "+a.money(spent):"");

        FrameLayout holder=new FrameLayout(a);
        TextView delete=label("Delete",13,0xffffffff);delete.setGravity(Gravity.CENTER);delete.setBackgroundColor(0xff7a302b);delete.setVisibility(View.INVISIBLE);delete.setOnClickListener(v->confirm(id,title));
        holder.addView(delete,new FrameLayout.LayoutParams(a.dp(86),-1,Gravity.RIGHT));
        LinearLayout row=new LinearLayout(a);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(a.dp(14),a.dp(9),a.dp(12),a.dp(9));row.setMinimumHeight(a.dp(56));row.setBackgroundColor(Tones.surface(light));
        String kind=own.contains(id)?"Transfers":income?"Salary":subtitle.split(" · ")[0];View avatar=new View(a);avatar.setBackground(CategoryIcons.tile(a,kind,CategoryIcons.color(kind),32));avatar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);row.addView(avatar,new LinearLayout.LayoutParams(a.dp(32),a.dp(32)));
        LinearLayout words=a.column();TextView heading=label(NameRules.show(title),15,Tones.ink(light));heading.setTypeface(Fonts.medium(a));heading.setSingleLine(true);heading.setEllipsize(android.text.TextUtils.TruncateAt.END);words.addView(heading);
        TextView detail=label(subtitle,13,Tones.muted(light));detail.setSingleLine(true);detail.setFontFeatureSettings("tnum");detail.setPadding(0,a.dp(4),0,0);detail.setEllipsize(android.text.TextUtils.TruncateAt.END);words.addView(detail);
        if(!note.isEmpty()){TextView memo=label(note,13,Tones.accent(light));memo.setSingleLine(true);memo.setEllipsize(android.text.TextUtils.TruncateAt.END);memo.setPadding(0,a.dp(3),0,0);words.addView(memo);}
        LinearLayout.LayoutParams wordsLp=new LinearLayout.LayoutParams(0,-2,1);wordsLp.leftMargin=a.dp(12);row.addView(words,wordsLp);
        TextView value=label((income?"+":"−")+a.money(amount),15,a.accentColor(income?0xff70dba8:0xffff858c));value.setTypeface(Fonts.semibold(a));value.setSingleLine(true);value.setFontFeatureSettings("tnum");value.setGravity(Gravity.END);LinearLayout.LayoutParams valueLp=new LinearLayout.LayoutParams(-2,-2);valueLp.leftMargin=a.dp(10);row.addView(value,valueLp);
        holder.addView(row,new FrameLayout.LayoutParams(-1,-2));
        row.setClickable(true);row.setFocusable(true);row.setOnClickListener(v->{if(openRow!=null){close();return;}a.edit(id);});
        row.setOnLongClickListener(v->{confirm(id,title);return true;});
        swipe(row,delete);
        if(group.getChildCount()>0){View line=new View(a);line.setBackgroundColor(Tones.line(light));LinearLayout.LayoutParams lineLp=new LinearLayout.LayoutParams(-1,1);lineLp.leftMargin=a.dp(58);lineLp.rightMargin=a.dp(14);group.addView(line,lineLp);}
        group.addView(holder);
    }
    private String dayName(long date){
        Calendar now=Calendar.getInstance(),then=Calendar.getInstance();then.setTimeInMillis(date);String text=new SimpleDateFormat("d MMM",Locale.ENGLISH).format(new Date(date));
        if(same(now,then))return "Today · "+text;now.add(Calendar.DAY_OF_MONTH,-1);if(same(now,then))return "Yesterday · "+text;
        return new SimpleDateFormat("EEE · d MMM",Locale.ENGLISH).format(new Date(date));
    }
    private static boolean same(Calendar x,Calendar y){return x.get(Calendar.YEAR)==y.get(Calendar.YEAR)&&x.get(Calendar.DAY_OF_YEAR)==y.get(Calendar.DAY_OF_YEAR);}
    private void close(){if(openRow!=null){openRow.animate().translationX(0).setDuration(150).start();openRow=null;}}
    private void swipe(LinearLayout row,View delete){
        final float[] from={0,0,0};final boolean[] dragging={false};final int slop=ViewConfiguration.get(a).getScaledTouchSlop(),width=a.dp(86);
        row.setOnTouchListener((v,e)->{
            float dx=e.getRawX()-from[0],dy=e.getRawY()-from[1];
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:from[0]=e.getRawX();from[1]=e.getRawY();from[2]=row.getTranslationX();dragging[0]=false;return false;
                case MotionEvent.ACTION_MOVE:
                    if(!dragging[0]&&Math.abs(dx)>slop&&Math.abs(dx)>Math.abs(dy)*1.5f){dragging[0]=true;if(openRow!=row)close();delete.setVisibility(View.VISIBLE);row.getParent().requestDisallowInterceptTouchEvent(true);row.cancelLongPress();row.setPressed(false);}
                    if(dragging[0]){row.setTranslationX(Math.max(-width,Math.min(0,from[2]+dx)));return true;}return false;
                case MotionEvent.ACTION_UP:case MotionEvent.ACTION_CANCEL:
                    if(!dragging[0])return false;boolean open=row.getTranslationX()<-width/2f;row.animate().translationX(open?-width:0).setDuration(150).start();openRow=open?row:null;row.setPressed(false);return true;
                default:return false;
            }
        });
    }
    private void confirm(long id,String title){
        a.showStyled(new AlertDialog.Builder(a).setTitle("Delete transaction?").setMessage(NameRules.show(title)+" will be removed from your tracker.").setNegativeButton("Cancel",(d,w)->close()).setPositiveButton("Delete",(d,w)->{store.getWritableDatabase().delete("transactions","_id=?",new String[]{""+id});a.refresh();}));
    }
}
