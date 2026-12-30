package com.suriya.expensetracker;

import android.view.*;
import android.widget.*;

/** Grouped rows shared by the summary, search, loan and bill pages. */
final class Cells {
    private final MainActivity a;
    Cells(MainActivity activity){a=activity;}

    TextView text(String value,int size,int color){TextView t=new TextView(a);t.setText(value);t.setTextSize(size);t.setTextColor(color);t.setTypeface(Fonts.regular(a));return t;}
    TextView amount(String value,int size,int color){TextView t=text(value,size,color);t.setTypeface(Fonts.semibold(a));t.setFontFeatureSettings("tnum");t.setSingleLine(true);return t;}
    /** A change shown in a small tinted capsule. */
    TextView chip(String value,int color){TextView t=amount(value,13,color);t.setPadding(a.dp(10),a.dp(4),a.dp(10),a.dp(4));t.setBackground(Look.shape(a,color&0x00ffffff|0x1f000000,100));return t;}
    LinearLayout card(LinearLayout content,String title){
        a.space(content,title==null?8:20);
        if(title!=null){TextView heading=text(title,13,Tones.muted(a.isLight()));heading.setTypeface(Fonts.medium(a));heading.setPadding(a.dp(16),0,0,a.dp(8));content.addView(heading);}
        LinearLayout box=a.column();box.setBackground(Look.shape(a,Tones.surface(a.isLight()),Look.CARD));box.setClipToOutline(true);content.addView(box);return box;
    }
    View row(LinearLayout card,String category,String title,String detail,View trailing){
        boolean light=a.isLight();
        if(card.getChildCount()>0){View line=new View(a);line.setBackgroundColor(Tones.line(light));LinearLayout.LayoutParams thin=new LinearLayout.LayoutParams(-1,1);thin.leftMargin=a.dp(category==null?16:58);card.addView(line,thin);}
        LinearLayout row=new LinearLayout(a);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(a.dp(14),a.dp(10),a.dp(14),a.dp(10));row.setMinimumHeight(a.dp(56));
        if(category!=null){View icon=new View(a);icon.setBackground(CategoryIcons.tile(a,category,CategoryIcons.color(category),32));icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);LinearLayout.LayoutParams at=new LinearLayout.LayoutParams(a.dp(32),a.dp(32));at.rightMargin=a.dp(12);row.addView(icon,at);}
        LinearLayout words=a.column();TextView name=text(title,15,Tones.ink(light));name.setTypeface(Fonts.medium(a));words.addView(name);
        if(detail!=null){TextView more=text(detail,13,Tones.muted(light));more.setPadding(0,a.dp(3),0,0);words.addView(more);}
        row.addView(words,new LinearLayout.LayoutParams(0,-2,1));
        if(trailing!=null){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,-2);p.leftMargin=a.dp(10);row.addView(trailing,p);}
        card.addView(row);return row;
    }
}
