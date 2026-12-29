package com.suriya.expensetracker;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;

/** The ground of every main page: grey with a blue light falling from the top. */
final class Wash extends Drawable {
    private final Paint paint=new Paint(Paint.DITHER_FLAG);private final int top,ground,reach;
    Wash(Context c,boolean light){top=light?0xffcfdff7:0xff0d1a2e;ground=light?0xfff2f2f7:0xff000000;reach=Look.dp(c,300);}
    @Override protected void onBoundsChange(Rect at){paint.setShader(new LinearGradient(0,0,0,reach,top,ground,Shader.TileMode.CLAMP));}
    @Override public void draw(Canvas canvas){canvas.drawRect(getBounds(),paint);}
    @Override public void setAlpha(int alpha){paint.setAlpha(alpha);}
    @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);}
    @Override public int getOpacity(){return PixelFormat.OPAQUE;}
}
