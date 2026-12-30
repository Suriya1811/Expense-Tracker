package com.suriya.expensetracker;

import android.view.*;
import android.widget.*;

/** A row of choices with a blue capsule that glides to the chosen one. */
final class Segments {
    private Segments(){}

    /** The blue fill of a chosen item. */
    static android.graphics.drawable.GradientDrawable chosen(MainActivity a){
        android.graphics.drawable.GradientDrawable fill=new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR,new int[]{0xff3f80d0,0xff275796});fill.setCornerRadius(a.dp(100));return fill;
    }

    static View view(MainActivity a,String[] names,int chosen,int previous,int high,int size,java.util.function.IntConsumer pick){
        boolean light=a.isLight();Cells cells=new Cells(a);int count=names.length,pad=a.dp(3);
        FrameLayout track=new FrameLayout(a);android.graphics.drawable.GradientDrawable ground=Look.shape(a,light?0x14767680:0x66303a4e,100);ground.setStroke(1,light?0x14000000:0x1fffffff);track.setBackground(ground);track.setPadding(pad,pad,pad,pad);
        View pill=new View(a);pill.setBackground(chosen(a));Look.lift(pill,3);pill.setVisibility(View.INVISIBLE);
        track.addView(pill,new FrameLayout.LayoutParams(0,a.dp(high-6)));
        LinearLayout items=new LinearLayout(a);
        for(int i=0;i<count;i++){final int at=i;boolean on=i==chosen;TextView t=cells.text(names[i],size,on?0xffffffff:Tones.muted(light));t.setTypeface(on?Fonts.semibold(a):Fonts.medium(a));t.setGravity(Gravity.CENTER);t.setSingleLine(true);t.setClickable(true);t.setFocusable(true);t.setContentDescription(names[i]+(on?", selected":""));t.setOnClickListener(v->{if(!on){v.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);pick.accept(at);}});items.addView(t,new LinearLayout.LayoutParams(0,a.dp(high-6),1));}
        items.setElevation(a.dp(4));track.addView(items,new FrameLayout.LayoutParams(-1,a.dp(high-6)));
        items.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{if(r-l==or-ol)return;items.post(()->{
            int wide=items.getWidth()/count;FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)pill.getLayoutParams();p.width=wide;pill.setLayoutParams(p);
            pill.setTranslationX(wide*Math.min(previous,count-1));pill.setVisibility(View.VISIBLE);pill.animate().translationX(wide*chosen).setDuration(320).setInterpolator(new android.view.animation.PathInterpolator(0.32f,0.72f,0,1)).start();});});
        return track;
    }
}
