package com.suriya.expensetracker;

import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.provider.Settings;
import android.view.*;
import android.view.animation.PathInterpolator;
import android.widget.*;

/** The small title bar that takes over from the large title, and the soft stretch at the ends of a page. */
final class Scrolling {
    /** The title row, and the soft edge below it where the page fades out. */
    static final int BAR=52,FADE=18;

    /** A bar over the top of {@code frame}: clear at rest; its ground and title appear as the page scrolls under it. */
    static FrameLayout bar(MainActivity a,FrameLayout frame,ScrollView scroll,String title){
        boolean light=a.isLight();int low=light?0xffd8e3f7:0xff0a1322;
        FrameLayout bar=new FrameLayout(a);View ground=new View(a);
        /* Solid behind the title, or words would run into words; only the strip below it fades. */
        android.graphics.drawable.LayerDrawable fade=new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{new android.graphics.drawable.ColorDrawable(low),new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{low,low&0x00ffffff})});
        fade.setLayerInsetBottom(0,a.dp(FADE));fade.setLayerGravity(1,Gravity.BOTTOM);fade.setLayerHeight(1,a.dp(FADE));ground.setBackground(fade);ground.setAlpha(0);bar.addView(ground,new FrameLayout.LayoutParams(-1,-1));
        TextView name=new TextView(a);name.setText(title);name.setTextSize(17);name.setTypeface(Fonts.semibold(a));name.setTextColor(Tones.ink(light));name.setGravity(Gravity.CENTER);name.setAlpha(0);name.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        bar.addView(name,new FrameLayout.LayoutParams(-1,a.dp(BAR),Gravity.BOTTOM));((FrameLayout.LayoutParams)name.getLayoutParams()).bottomMargin=a.dp(FADE);
        frame.addView(bar,new FrameLayout.LayoutParams(-1,a.dp(BAR+FADE),Gravity.TOP));
        scroll.setOnScrollChangeListener((v,x,y,ox,oy)->{ground.setAlpha(Math.max(0,Math.min(1,y/(float)a.dp(20))));name.setAlpha(Math.max(0,Math.min(1,(y-a.dp(36))/(float)a.dp(20))));});
        return bar;
    }

    static void height(MainActivity a,View bar,int statusBar){
        ViewGroup.LayoutParams p=bar.getLayoutParams();p.height=statusBar+a.dp(BAR+FADE);bar.setLayoutParams(p);
    }

    /** A page without tabs: the back button stays floating while the page runs under it. */
    static void page(MainActivity a,LinearLayout page,String title,Runnable back){
        boolean light=a.isLight();ScrollView scroll=find(page);if(scroll==null)return;
        ((ViewGroup)page.getParent()).removeView(page);page.setBackground(null);page.setOnApplyWindowInsetsListener(null);
        FrameLayout frame=new FrameLayout(a);frame.setBackground(new Wash(a,light));frame.addView(page,new FrameLayout.LayoutParams(-1,-1));
        FrameLayout bar=bar(a,frame,scroll,title);soften(scroll);
        ImageView button=new ImageView(a);button.setImageResource(R.drawable.ic_iq_back);button.setImageTintList(ColorStateList.valueOf(Tones.ink(light)));button.setPadding(a.dp(9),a.dp(9),a.dp(9),a.dp(9));button.setBackground(Look.shape(a,Tones.surface(light),100));button.setContentDescription("Back");Look.lift(button,2);Look.pressable(button,back);
        FrameLayout.LayoutParams at=new FrameLayout.LayoutParams(a.dp(40),a.dp(40),Gravity.BOTTOM|Gravity.LEFT);at.setMargins(a.dp(Look.SIDE),0,0,a.dp(FADE+6));bar.addView(button,at);
        frame.setOnApplyWindowInsetsListener((v,insets)->{
            int status=insets.getSystemWindowInsetTop();scroll.setClipToPadding(false);scroll.setPadding(0,status,0,insets.getSystemWindowInsetBottom());height(a,bar,status);return insets;});
        a.setContentView(frame);frame.requestApplyInsets();
    }

    /** Pulling past an end stretches the page, ever harder, and it glides back when let go. */
    static void soften(ScrollView scroll){
        scroll.setVerticalScrollBarEnabled(false);
        if(Settings.Global.getFloat(scroll.getContext().getContentResolver(),Settings.Global.ANIMATOR_DURATION_SCALE,1)==0)return;
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        final float[] last={0},pull={0};final boolean[] tracking={false};
        scroll.setOnTouchListener((v,e)->{
            View page=scroll.getChildAt(0);if(page==null)return false;
            int action=e.getActionMasked();
            if(action==MotionEvent.ACTION_DOWN){page.animate().cancel();pull[0]=0;page.setTranslationY(0);last[0]=e.getRawY();tracking[0]=true;return false;}
            if(action==MotionEvent.ACTION_MOVE){
                float y=e.getRawY(),step=tracking[0]?y-last[0]:0;last[0]=y;tracking[0]=true;
                if(pull[0]==0&&!(step>0&&!scroll.canScrollVertically(-1))&&!(step<0&&!scroll.canScrollVertically(1)))return false;
                float next=pull[0]+step;if(pull[0]!=0&&Math.signum(next)!=Math.signum(pull[0]))next=0;pull[0]=next;
                float room=Math.max(1,scroll.getHeight());page.setTranslationY(Math.signum(next)*room*(1-1/(Math.abs(next)*0.55f/room+1)));return true;
            }
            if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
                tracking[0]=false;if(pull[0]!=0||page.getTranslationY()!=0){pull[0]=0;page.animate().translationY(0).setDuration(380).setInterpolator(new PathInterpolator(0.32f,0.72f,0,1)).start();}
            }
            return false;
        });
    }

    static ScrollView find(View view){
        if(view instanceof ScrollView)return (ScrollView)view;
        if(view instanceof ViewGroup)for(int i=0;i<((ViewGroup)view).getChildCount();i++){ScrollView found=find(((ViewGroup)view).getChildAt(i));if(found!=null)return found;}
        return null;
    }
}
