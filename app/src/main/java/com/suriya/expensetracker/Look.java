package com.suriya.expensetracker;

import android.animation.AnimatorInflater;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.View;

/** Shared shapes, sizes and motion. */
final class Look {
    static final int SIDE=16, GAP=12, CARD=20, FEATURE=24;
    static final int NAVY=0xff17365d, ON_NAVY_SOFT=0xffbbcbe4, ON_NAVY_GOOD=0xff7ee2a8, ON_NAVY_BAD=0xffff9aa0, SOFT=0xffe3ecfa;

    static int dp(Context c,float value){return (int)(value*c.getResources().getDisplayMetrics().density+0.5f);}
    static GradientDrawable shape(Context c,int color,float radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(c,radius));return d;}
    /** The navy of the one feature card on a page. */
    static GradientDrawable feature(Context c){
        GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff27558f,NAVY,0xff0c1d3a});d.setCornerRadius(dp(c,FEATURE));return d;
    }
    static void lift(View view,float height){
        view.setElevation(dp(view.getContext(),height));
        if(Build.VERSION.SDK_INT>=28){view.setOutlineAmbientShadowColor(0x4017365d);view.setOutlineSpotShadowColor(0x5517365d);}
    }
    /** Shrinks a little while held. */
    static void pressable(View view,Runnable tap){
        view.setClickable(true);view.setFocusable(true);view.setStateListAnimator(AnimatorInflater.loadStateListAnimator(view.getContext(),R.animator.press));view.setOnClickListener(v->tap.run());
    }
}
