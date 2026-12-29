package com.suriya.expensetracker;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import java.util.*;

/** Alerts are centred and narrow; choices and forms float up from the bottom as sheets. */
final class Popups {
    static void style(MainActivity a,AlertDialog dialog){
        Window window=dialog.getWindow();if(window==null||dialog instanceof DatePickerDialog)return;
        boolean light=a.isLight();ViewGroup custom=dialog.findViewById(android.R.id.custom);boolean sheet=dialog.getListView()!=null||(custom!=null&&custom.getChildCount()>0);
        GradientDrawable surface=Look.shape(a,Tones.surface(light),32);
        if(sheet){
            GradientDrawable grip=Look.shape(a,light?0xffc9ccd4:0xff545458,3);LayerDrawable withGrip=new LayerDrawable(new Drawable[]{surface,grip});
            withGrip.setLayerGravity(1,Gravity.TOP|Gravity.CENTER_HORIZONTAL);withGrip.setLayerSize(1,a.dp(36),a.dp(5));withGrip.setLayerInsetTop(1,a.dp(8));
            window.setBackgroundDrawable(new InsetDrawable(withGrip,a.dp(8)));window.setGravity(Gravity.BOTTOM);window.getAttributes().windowAnimations=R.style.SheetAnimation;window.setLayout(-1,-2);
        }else{
            window.setBackgroundDrawable(surface);window.getAttributes().windowAnimations=R.style.AlertAnimation;window.setLayout(Math.min(a.dp(320),a.getResources().getDisplayMetrics().widthPixels-a.dp(48)),-2);
        }
        window.setAttributes(window.getAttributes());

        TextView title=dialog.findViewById(a.getResources().getIdentifier("alertTitle","id","android"));
        if(title!=null){
            title.setTypeface(sheet?Fonts.bold(a):Fonts.semibold(a));title.setTextSize(sheet?20:17);title.setTextColor(Tones.ink(light));
            if(!sheet){title.setGravity(Gravity.CENTER);title.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);ViewGroup.LayoutParams p=title.getLayoutParams();p.width=-1;title.setLayoutParams(p);}
            View top=(View)title.getParent();top.setPadding(top.getPaddingLeft(),top.getPaddingTop()+a.dp(sheet?10:4),top.getPaddingRight(),top.getPaddingBottom());
            if(sheet)pullToClose(a,top,window,dialog);
        }
        TextView message=dialog.findViewById(android.R.id.message);
        if(message!=null){message.setTextColor(Tones.muted(light));message.setTextSize(15);message.setTypeface(Fonts.regular(a));if(!sheet)message.setGravity(Gravity.CENTER_HORIZONTAL);}
        buttons(a,dialog,sheet);
    }
    private static void buttons(MainActivity a,AlertDialog dialog,boolean sheet){
        boolean light=a.isLight();List<Button> shown=new ArrayList<>();boolean wordy=false;
        Button yes=dialog.getButton(AlertDialog.BUTTON_POSITIVE),other=dialog.getButton(AlertDialog.BUTTON_NEUTRAL),no=dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
        for(Button b:new Button[]{no,other,yes})if(b!=null&&b.getVisibility()==View.VISIBLE){shown.add(b);if(b.getText().length()>13)wordy=true;}
        if(shown.isEmpty())return;
        LinearLayout bar=(LinearLayout)shown.get(0).getParent();boolean stacked=shown.size()>2||(shown.size()==2&&wordy);
        for(int i=0;i<bar.getChildCount();i++)if(!(bar.getChildAt(i) instanceof Button))bar.getChildAt(i).setVisibility(View.GONE);
        if(stacked){Collections.reverse(shown);for(Button b:shown)bar.removeView(b);for(Button b:shown)bar.addView(b);}
        bar.setOrientation(stacked?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
        /* The system row lines buttons up by their words and from the bottom, which cuts the tops off taller ones. */
        bar.setBaselineAligned(false);bar.setGravity(Gravity.TOP);bar.setPadding(a.dp(sheet?20:12),a.dp(8),a.dp(sheet?20:12),a.dp(sheet?20:12));
        for(Button b:shown){
            String words=b.getText().toString().toLowerCase(Locale.ROOT);boolean danger=words.contains("delete")||words.contains("remove"),main=b==yes;
            int fill=danger?(light?0xfffde8e9:0xff3a1c1e):main?(light?Look.NAVY:0xff2f5f9e):(light?Look.SOFT:0xff2c2c2e);
            int ink=danger?(light?0xffc9252d:0xffff6961):main?0xffffffff:Tones.accent(light);
            b.setAllCaps(false);b.setStateListAnimator(null);b.setBackground(Look.shape(a,fill,100));b.setTextColor(ink);b.setTextSize(15);b.setTypeface(Fonts.semibold(a));b.setGravity(Gravity.CENTER);b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(a.dp(10),0,a.dp(10),0);
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(stacked?-1:0,a.dp(48),stacked?0:1);p.setMargins(a.dp(4),a.dp(4),a.dp(4),a.dp(4));b.setLayoutParams(p);
        }
    }
    private static void pullToClose(MainActivity a,View grip,Window window,AlertDialog dialog){
        final float[] start={0};View decor=window.getDecorView();
        grip.setOnTouchListener((v,e)->{
            float moved=Math.max(0,e.getRawY()-start[0]);
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:start[0]=e.getRawY();return true;
                case MotionEvent.ACTION_MOVE:decor.setTranslationY(moved);return true;
                case MotionEvent.ACTION_UP:if(moved>a.dp(90)){dialog.cancel();return true;}
                case MotionEvent.ACTION_CANCEL:decor.animate().translationY(0).setDuration(200).start();return true;
                default:return false;
            }
        });
    }
}
