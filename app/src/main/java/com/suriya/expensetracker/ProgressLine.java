package com.suriya.expensetracker;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** A thin rounded progress bar with its own colours. */
final class ProgressLine extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);private final int track,fill;private float share;
    ProgressLine(Context context,int trackColor,int fillColor){super(context);track=trackColor;fill=fillColor;}
    void set(float value){share=Math.max(0,Math.min(1,value));invalidate();}
    @Override protected void onDraw(Canvas canvas){float h=getHeight(),r=h/2;paint.setColor(track);canvas.drawRoundRect(0,0,getWidth(),h,r,r,paint);if(share<=0)return;paint.setColor(fill);canvas.drawRoundRect(0,0,Math.max(h,getWidth()*share),h,r,r,paint);}
}
