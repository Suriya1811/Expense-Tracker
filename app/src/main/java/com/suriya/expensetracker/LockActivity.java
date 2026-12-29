package com.suriya.expensetracker;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** Covers the app until the system reports a successful device authentication. */
public final class LockActivity extends Activity {
    private DeviceAuthenticator authenticator;
    private BroadcastReceiver screenOffReceiver;
    private boolean promptAttempted;

    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        authenticator=new DeviceAuthenticator(this);
        screenOffReceiver=new BroadcastReceiver(){@Override public void onReceive(Context context,Intent intent){if(Intent.ACTION_SCREEN_OFF.equals(intent.getAction())){authenticator.cancel();promptAttempted=false;}}};
        registerReceiver(screenOffReceiver,new IntentFilter(Intent.ACTION_SCREEN_OFF));
        boolean light=Appearance.isLight(getSharedPreferences("profile",MODE_PRIVATE),java.util.Calendar.getInstance());
        int fg=Tones.ink(light);
        LinearLayout page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);page.setGravity(Gravity.CENTER);page.setPadding(dp(28),dp(28),dp(28),dp(28));page.setBackground(new Wash(this,light));
        android.widget.ImageView logo=new android.widget.ImageView(this);logo.setImageResource(R.drawable.app_logo_premium);logo.setBackground(Look.shape(this,Look.NAVY,18));logo.setClipToOutline(true);LinearLayout.LayoutParams mark=new LinearLayout.LayoutParams(dp(72),dp(72));mark.bottomMargin=dp(20);page.addView(logo,mark);
        TextView title=label("Expense Tracker",28,fg);title.setTypeface(Fonts.display(this));title.setLetterSpacing(-0.02f);page.addView(title);
        TextView subtitle=label("Unlock to continue",15,Tones.muted(light));LinearLayout.LayoutParams sub=new LinearLayout.LayoutParams(-1,-2);sub.topMargin=dp(10);page.addView(subtitle,sub);
        TextView unlock=button("Unlock",light?Look.NAVY:0xff2f5f9e,0xffffffff);LinearLayout.LayoutParams primary=new LinearLayout.LayoutParams(-1,dp(52));primary.topMargin=dp(24);page.addView(unlock,primary);
        TextView fallback=button("Use phone screen lock",light?Look.SOFT:Tones.raised(false),Tones.accent(light));LinearLayout.LayoutParams secondary=new LinearLayout.LayoutParams(-1,dp(52));secondary.topMargin=dp(8);page.addView(fallback,secondary);
        unlock.setOnClickListener(v->requestUnlock(false));fallback.setOnClickListener(v->requestUnlock(true));setContentView(page);
    }
    @Override protected void onResume(){super.onResume();if(!promptAttempted&&!authenticator.isBusy()){promptAttempted=true;requestUnlock(false);}}
    private void requestUnlock(boolean screenLock){
        if(authenticator.isBusy())return;
        DeviceAuthenticator.Callback result=(success,message)->{
            if(isFinishing()||isDestroyed())return;
            if(success){AppLock.unlocked();setResult(RESULT_OK);finish();}
            else if(message!=null&&!message.isEmpty())Toast.makeText(this,message,Toast.LENGTH_LONG).show();
        };
        if(screenLock)authenticator.authenticateWithCredential(result);else authenticator.authenticate(result);
    }
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);authenticator.onActivityResult(request,result);}
    @Override public void onBackPressed(){setResult(RESULT_CANCELED);finish();}
    @Override protected void onDestroy(){if(screenOffReceiver!=null)unregisterReceiver(screenOffReceiver);if(authenticator!=null)authenticator.cancel();super.onDestroy();}
    private int dp(float value){return Math.round(value*getResources().getDisplayMetrics().density);}
    private TextView label(String value,int size,int color){TextView text=new TextView(this);text.setText(value);text.setTextSize(size);text.setTextColor(color);text.setGravity(Gravity.CENTER);return text;}
    private TextView button(String value,int bg,int color){TextView text=label(value,16,color);text.setTypeface(Fonts.semibold(this));GradientDrawable shape=new GradientDrawable();shape.setColor(bg);shape.setCornerRadius(dp(100));text.setBackground(shape);return text;}
}
