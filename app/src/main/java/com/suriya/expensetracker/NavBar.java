package com.suriya.expensetracker;

import android.content.res.ColorStateList;
import android.graphics.Outline;
import android.view.*;
import android.widget.*;

/** The tabs on a floating glass capsule; the open one is picked out in blue. */
final class NavBar {
    private static final int HIGH=54, ROOM=70, WIDE=320;
    
    /** Lays the bar over the page already on screen. {@code page} is the root that was set as content. */
    static void attach(MainActivity a,LinearLayout page,int open,Runnable[] tabs){
        boolean light=a.isLight();
        ((ViewGroup)page.getParent()).removeView(page);page.setBackground(null);page.setOnApplyWindowInsetsListener(null);
        FrameLayout frame=new FrameLayout(a);Backdrop backdrop=new Backdrop(a);backdrop.setBackground(new Wash(a,light));backdrop.addView(page,new FrameLayout.LayoutParams(-1,-1));frame.addView(backdrop,new FrameLayout.LayoutParams(-1,-1));

        LinearLayout line=new LinearLayout(a);line.setClipChildren(false);line.setClipToPadding(false);
        FrameLayout capsule=new FrameLayout(a);capsule.setOutlineProvider(new ViewOutlineProvider(){@Override public void getOutline(View v,Outline o){o.setRoundRect(0,0,v.getWidth(),v.getHeight(),v.getHeight()/2f);}});capsule.setClipToOutline(true);Look.lift(capsule,12);
        capsule.addView(new Glass(a,backdrop,light),new FrameLayout.LayoutParams(-1,-1));
        LinearLayout items=new LinearLayout(a);items.setPadding(a.dp(4),0,a.dp(4),0);
        ScrollView scroll=Scrolling.find(page);
        String[] names={"Home","Transaction","Summary","Profile"};int[] icons={R.drawable.ic_iq_home,R.drawable.ic_iq_sessions,R.drawable.ic_nav_summary,R.drawable.ic_iq_person};
        for(int i=0;i<4;i++){
            final int tab=i;boolean here=i==open;int color=here?Tones.accent(light):Tones.muted(light);
            LinearLayout item=a.column();item.setGravity(Gravity.CENTER);
            ImageView image=new ImageView(a);image.setImageResource(icons[i]);image.setImageTintList(ColorStateList.valueOf(color));item.addView(image,new LinearLayout.LayoutParams(a.dp(22),a.dp(22)));
            TextView word=new TextView(a);word.setText(names[i]);word.setTextSize(11);word.setTypeface(Fonts.medium(a));word.setTextColor(color);word.setPadding(0,a.dp(2),0,0);word.setIncludeFontPadding(false);item.addView(word,new LinearLayout.LayoutParams(-2,-2));
            item.setContentDescription(names[i]+(here?", selected":""));item.setClickable(true);item.setFocusable(true);item.setOnClickListener(v->{v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                /* A second tap on the open tab goes back to the start of its page. */
                if(tab==open&&!a.showingPayees&&scroll!=null&&scroll.getScrollY()>0){scroll.fling(0);scroll.smoothScrollTo(0,0);}else tabs[tab].run();});
            items.addView(item,new LinearLayout.LayoutParams(0,-1,1));
        }
        capsule.addView(items,new FrameLayout.LayoutParams(-1,-1));
        line.addView(capsule,new LinearLayout.LayoutParams(-1,a.dp(HIGH)));

        FrameLayout.LayoutParams foot=new FrameLayout.LayoutParams(a.dp(WIDE),a.dp(HIGH),Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);foot.setMargins(0,0,0,a.dp(6));frame.addView(line,foot);frame.setClipChildren(false);

        FrameLayout top=scroll==null?null:Scrolling.bar(a,frame,scroll,names[open]);if(scroll!=null)Scrolling.soften(scroll);
        frame.setOnApplyWindowInsetsListener((v,insets)->{
            int bottom=insets.getSystemWindowInsetBottom(),status=insets.getSystemWindowInsetTop();
            if(scroll!=null){page.setPadding(0,0,0,0);scroll.setClipToPadding(false);scroll.setPadding(0,status,0,bottom+a.dp(ROOM));Scrolling.height(a,top,status);}else page.setPadding(0,status,0,bottom+a.dp(ROOM));
            foot.bottomMargin=bottom+a.dp(6);line.setLayoutParams(foot);return insets;});
        a.setContentView(frame);
        View decor=a.getWindow().getDecorView();decor.setSystemUiVisibility(decor.getSystemUiVisibility()|View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        a.getWindow().setStatusBarColor(0);a.getWindow().setNavigationBarColor(0);
        frame.requestApplyInsets();
    }
}
