package com.suriya.expensetracker;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.CancellationSignal;

/** Requests device-owned authentication; no biometric data is handled by the app. */
final class DeviceAuthenticator {
    static final int REQUEST_DEVICE_CREDENTIAL=26;
    interface Callback { void completed(boolean success,String message); }
    private final Activity activity;
    private Callback callback;
    private CancellationSignal cancellation;
    private boolean waitingForCredential;
    private long generation;
    DeviceAuthenticator(Activity activity){this.activity=activity;}
    boolean isBusy(){return callback!=null;}
    boolean isDeviceSecure(){KeyguardManager manager=(KeyguardManager)activity.getSystemService(Context.KEYGUARD_SERVICE);return manager!=null&&manager.isDeviceSecure();}
    void authenticate(Callback result){
        if(isBusy())return;
        long request=++generation;callback=result;
        if(!isDeviceSecure()){complete(request,false,"Set a screen lock on this phone first.");return;}
        if(Build.VERSION.SDK_INT<28){showCredential(request);return;}
        try{Api28.show(this,request);}catch(Exception error){complete(request,false,"Authentication is unavailable. Try your phone's screen lock.");}
    }
    void authenticateWithCredential(Callback result){
        if(isBusy())return;
        long request=++generation;callback=result;
        if(!isDeviceSecure()){complete(request,false,"Set a screen lock on this phone first.");return;}
        showCredential(request);
    }
    private void showCredential(long request){
        try{KeyguardManager manager=(KeyguardManager)activity.getSystemService(Context.KEYGUARD_SERVICE);Intent intent=manager.createConfirmDeviceCredentialIntent("Expense Tracker","Confirm your phone's screen lock");if(intent==null){complete(request,false,"Phone screen lock is unavailable.");return;}waitingForCredential=true;activity.startActivityForResult(intent,REQUEST_DEVICE_CREDENTIAL);}
        catch(Exception error){waitingForCredential=false;complete(request,false,"Phone screen lock is unavailable.");}
    }
    boolean onActivityResult(int request,int result){if(request!=REQUEST_DEVICE_CREDENTIAL)return false;if(waitingForCredential){waitingForCredential=false;complete(generation,result==Activity.RESULT_OK,result==Activity.RESULT_OK?"":"Authentication cancelled.");}return true;}
    void cancel(){generation++;callback=null;waitingForCredential=false;CancellationSignal signal=cancellation;cancellation=null;if(signal!=null)signal.cancel();}
    private void complete(long request,boolean success,String message){if(request!=generation)return;Callback result=callback;callback=null;cancellation=null;if(result!=null)result.completed(success,message);}
    private static final class Api28 {
        static void show(DeviceAuthenticator owner,long request){
            android.hardware.biometrics.BiometricPrompt.Builder builder=new android.hardware.biometrics.BiometricPrompt.Builder(owner.activity).setTitle("Unlock Expense Tracker").setSubtitle("Use your phone's authentication");
            if(Build.VERSION.SDK_INT>=30)Api30.configure(builder);
            else if(Build.VERSION.SDK_INT>=29)Api29.configure(builder);
            else builder.setNegativeButton("Cancel",owner.activity.getMainExecutor(),(dialog,which)->owner.complete(request,false,"Authentication cancelled."));
            owner.cancellation=new CancellationSignal();
            builder.build().authenticate(owner.cancellation,owner.activity.getMainExecutor(),new android.hardware.biometrics.BiometricPrompt.AuthenticationCallback(){
                @Override public void onAuthenticationSucceeded(android.hardware.biometrics.BiometricPrompt.AuthenticationResult result){owner.complete(request,true,"");}
                @Override public void onAuthenticationError(int code,CharSequence message){owner.complete(request,false,message==null?"Authentication unavailable.":message.toString());}
            });
        }
    }
    private static final class Api29 { @SuppressWarnings("deprecation") static void configure(android.hardware.biometrics.BiometricPrompt.Builder builder){builder.setDeviceCredentialAllowed(true);} }
    private static final class Api30 { static void configure(android.hardware.biometrics.BiometricPrompt.Builder builder){builder.setAllowedAuthenticators(android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_WEAK|android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL);} }
}
