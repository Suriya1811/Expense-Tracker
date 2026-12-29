package com.suriya.expensetracker;

import android.content.res.ColorStateList;
import android.graphics.Outline;
import android.view.*;
import android.view.animation.PathInterpolator;
import android.widget.*;

/** The tabs on a floating glass capsule with a soft capsule gliding under the open one,. */
final class NavBar {
    private static final int HIGH=54, ROOM=70, WIDE=248;
    private static int last=-1;

    /** Lays the bar over the page already on screen. {@code page} is the root that was set as content. */
    static void attach(MainActivity a,LinearLayout page,int open,Runnable[] tabs){
        boolean light=a.isLight();
        ((ViewGroup)page.getParent()).removeView(page);page.setBackground(null);page.setOnApplyWindowInsetsListener(null);
        FrameLayout frame=new FrameLayout(a);Backdrop backdrop=new Backdrop(a);backdrop.setBackground(new Wash(a,light));backdrop.addView(page,new FrameLayout.LayoutParams(-1,-1));frame.addView(backdrop,new FrameLayout.LayoutParams(-1,-1));

        LinearLayout line=new LinearLayout(a);line.setClipChildren(false);line.setClipToPadding(false);
        FrameLayout capsule=new FrameLayout(a);capsule.setOutlineProvider(new ViewOutlineProvider(){@Override public void getOutline(View v,Outline o){o.setRoundRect(0,0,v.getWidth(),v.getHeight(),v.getHeight()/2f);}});capsule.setClipToOutline(true);Look.lift(capsule,12);
        capsule.addView(new Glass(a,backdrop,light),new FrameLayout.LayoutParams(-1,-1));
        View pill=new View(a);pill.setBackground(Look.shape(a,light?0x1f1a5eb3:0x335e9ceb,HIGH));pill.setVisibility(View.INVISIBLE);capsule.addView(pill,new FrameLayout.LayoutParams(0,a.dp(HIGH-8),Gravity.CENTER_VERTICAL|Gravity.LEFT));
        LinearLayout items=new LinearLayout(a);items.setPadding(a.dp(4),0,a.dp(4),0);
        String[] names={"Home","Tracker","Profile"};int[] icons={R.drawable.ic_iq_home,R.drawable.ic_iq_sessions,R.drawable.ic_iq_person};
        for(int i=0;i<3;i++){
            final int tab=i;boolean here=i==open;int color=here?Tones.accent(light):Tones.muted(light);
            LinearLayout item=a.column();item.setGravity(Gravity.CENTER);
            ImageView image=new ImageView(a);image.setImageResource(icons[i]);image.setImageTintList(ColorStateList.valueOf(color));item.addView(image,new LinearLayout.LayoutParams(a.dp(22),a.dp(22)));
            TextView word=new TextView(a);word.setText(names[i]);word.setTextSize(11);word.setTypeface(Fonts.medium(a));word.setTextColor(color);word.setPadding(0,a.dp(2),0,0);word.setIncludeFontPadding(false);item.addView(word,new LinearLayout.LayoutParams(-2,-2));
            item.setContentDescription(names[i]+(here?", selected":""));item.setClickable(true);item.setFocusable(true);item.setOnClickListener(v->{v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);tabs[tab].run();});
            items.addView(item,new LinearLayout.LayoutParams(0,-1,1));
        }
        capsule.addView(items,new FrameLayout.LayoutParams(-1,-1));
        items.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{if(r-l==or-ol)return;items.post(()->{
            View item=items.getChildAt(open),from=items.getChildAt(last<0?open:last);FrameLayout.LayoutParams size=(FrameLayout.LayoutParams)pill.getLayoutParams();size.width=item.getWidth();pill.setLayoutParams(size);
            pill.setTranslationX(from.getLeft());pill.setVisibility(View.VISIBLE);pill.animate().translationX(item.getLeft()).setDuration(340).setInterpolator(new PathInterpolator(0.32f,0.72f,0,1)).start();last=open;});});
        line.addView(capsule,new LinearLayout.LayoutParams(-1,a.dp(HIGH)));

        FrameLayout.LayoutParams foot=new FrameLayout.LayoutParams(a.dp(WIDE),a.dp(HIGH),Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);foot.setMargins(0,0,0,a.dp(6));frame.addView(line,foot);frame.setClipChildren(false);

        ScrollView scroll=Scrolling.find(page);
        FrameLayout top=scroll==null?null:Scrolling.bar(a,frame,scroll,names[open]);if(scroll!=null)Scrolling.soften(scroll);
        frame.setOnApplyWindowInsetsListener((v,insets)->{
            int bottom=insets.getSystemWindowInsetBottom(),status=insets.getSystemWindowInsetTop();
            if(scroll!=null){page.setPadding(0,0,0,0);scroll.setClipToPadding(false);scroll.setPadding(0,status,0,bottom+a.dp(ROOM));Scrolling.height(a,top,status);}else page.setPadding(0,status,0,bottom+a.dp(ROOM));
            foot.bottomMargin=bottom+a.dp(6);line.setLayoutParams(foot);return insets;});
        a.setContentView(frame);
        View decor=a.getWindow().getDecorView();decor.setSystemUiVisibility(decor.getSystemUiVisibility()|View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        a.getWindow().setStatusBarColor(0);a.getWindow().setNavigationBarColor(0);
        if(last!=open){backdrop.setAlpha(0.3f);backdrop.animate().alpha(1).setDuration(170).start();}
        frame.requestApplyInsets();
    }
}
