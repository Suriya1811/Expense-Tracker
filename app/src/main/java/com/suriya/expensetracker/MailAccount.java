package com.suriya.expensetracker;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import com.google.android.gms.auth.api.identity.AuthorizationRequest;
import com.google.android.gms.auth.api.identity.AuthorizationResult;
import com.google.android.gms.auth.api.identity.ClearTokenRequest;
import com.google.android.gms.auth.api.identity.Identity;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.common.api.Scope;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;
import android.util.Base64;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;

/** Read-only Gmail connection through Google's own sign-in screen. The app never sees the password and stores no token. */
final class MailAccount {
    static final int REQUEST=29;
    private static final String SCOPE="https://www.googleapis.com/auth/gmail.readonly",ADDRESS="mail_address",SYNCED="mail_synced_at_2",API="https://gmail.googleapis.com/gmail/v1/users/me/";
    private static volatile boolean syncing;private static long lastTry;
    private final MainActivity a;private final Runnable changed;
    MailAccount(MainActivity activity,Runnable onChanged){a=activity;changed=onChanged;}

    static long lastChecked(Context context){return address(context).isEmpty()?0:context.getSharedPreferences("profile",Context.MODE_PRIVATE).getLong(SYNCED,0);}
    /** "Mail last checked today, 10:38 PM", or null before the first check. */
    static String lastCheckedText(Context context){
        long last=lastChecked(context);if(last<=0)return null;
        java.util.Calendar now=java.util.Calendar.getInstance(),at=java.util.Calendar.getInstance();at.setTimeInMillis(last);
        boolean today=at.get(java.util.Calendar.YEAR)==now.get(java.util.Calendar.YEAR)&&at.get(java.util.Calendar.DAY_OF_YEAR)==now.get(java.util.Calendar.DAY_OF_YEAR);
        java.util.Date when=new java.util.Date(last);
        return "Mail last checked "+(today?"today":new java.text.SimpleDateFormat("d MMM",java.util.Locale.ENGLISH).format(when))+", "+new java.text.SimpleDateFormat("h:mm a",java.util.Locale.ENGLISH).format(when);
    }
    static String address(Context context){return context.getSharedPreferences("profile",Context.MODE_PRIVATE).getString(ADDRESS,"");}
    private interface Use{void token(String token);}

    private void authorize(boolean mayAsk,Use use){
        AuthorizationRequest request=AuthorizationRequest.builder().setRequestedScopes(Collections.singletonList(new Scope(SCOPE))).build();
        Identity.getAuthorizationClient((Activity)a).authorize(request).addOnSuccessListener(result->{
            if(!result.hasResolution()){use.token(result.getAccessToken());return;}
            if(!mayAsk){use.token(null);return;}
            try{a.startIntentSenderForResult(result.getPendingIntent().getIntentSender(),REQUEST,null,0,0,0);}catch(Exception e){fail("The Google sign-in screen could not be opened.");}
        }).addOnFailureListener(e->{if(mayAsk)explain(e);else use.token(null);});
    }
    void connect(){retried=false;authorize(true,this::confirm);}
    private boolean retried;
    /** Google's library caches tokens, also ones already revoked; drop a dead one so the next request is fresh. */
    private void forget(String token,Runnable then){Identity.getAuthorizationClient((Activity)a).clearToken(ClearTokenRequest.builder().setToken(token).build()).addOnCompleteListener(task->then.run());}
    /** Result of Google's consent screen. */
    void onResult(int resultCode,Intent data){
        /* Google returns "cancelled" for a rejected app too, so say something instead of doing nothing. */
        if(data==null){if(resultCode!=Activity.RESULT_OK)fail("Google sign-in was not completed. If you picked your account and came back here, check the Android client ID (package name and SHA-1).");return;}
        try{AuthorizationResult result=Identity.getAuthorizationClient((Activity)a).getAuthorizationResultFromIntent(data);confirm(result.getAccessToken());}
        catch(ApiException e){explain(e);}
    }
    private void explain(Exception e){
        int code=e instanceof ApiException?((ApiException)e).getStatusCode():-1;
        fail(code==10||code==8?"Google setup for this app is not finished. Check the Android client ID (package name and SHA-1) and that the Gmail API is enabled.":"Could not sign in to Google"+(code<0?".":" (code "+code+")."));
    }
    /** Prove the access works by asking Gmail for the address. */
    private void confirm(String token){
        new Thread(()->{
            String address=null,problem=null;
            try{
                HttpURLConnection c=(HttpURLConnection)new URL("https://gmail.googleapis.com/gmail/v1/users/me/profile").openConnection();c.setRequestProperty("Authorization","Bearer "+token);c.setConnectTimeout(15000);c.setReadTimeout(15000);
                if(c.getResponseCode()==401&&!retried){retried=true;c.disconnect();a.runOnUiThread(()->forget(token,()->authorize(true,this::confirm)));return;}
                if(c.getResponseCode()==200)address=new JSONObject(read(c.getInputStream())).optString("emailAddress");
                else problem=c.getResponseCode()==403?"Google refused access. Enable the Gmail API in your Google Cloud project.":"Gmail did not answer (code "+c.getResponseCode()+").";
                c.disconnect();
            }catch(Exception e){problem="Could not reach Gmail. Check the internet connection.";}
            final String found=address,error=problem;
            a.runOnUiThread(()->{if(a.isFinishing()||a.isDestroyed())return;if(found==null||found.isEmpty()){fail(error==null?"Gmail did not return an address.":error);return;}prefs().edit().putString(ADDRESS,found).apply();changed.run();});
        }).start();
    }
    /** Withdraw the permission at Google, then forget the address. */
    void disconnect(){
        authorize(false,token->new Thread(()->{
            boolean done=false;
            if(token!=null)
            try{
                HttpURLConnection c=(HttpURLConnection)new URL("https://oauth2.googleapis.com/revoke").openConnection();c.setRequestMethod("POST");c.setDoOutput(true);c.setRequestProperty("Content-Type","application/x-www-form-urlencoded");c.setConnectTimeout(15000);c.setReadTimeout(15000);
                try(OutputStream out=c.getOutputStream()){out.write(("token="+java.net.URLEncoder.encode(token,"UTF-8")).getBytes(StandardCharsets.UTF_8));}
                done=c.getResponseCode()==200;c.disconnect();
            }catch(Exception ignored){}
            final boolean ok=done;
            if(token!=null)a.runOnUiThread(()->forget(token,()->{}));
            a.runOnUiThread(()->{if(a.isFinishing()||a.isDestroyed())return;prefs().edit().remove(ADDRESS).remove(SYNCED).apply();changed.run();if(!ok)fail("Removed from this app, but Google did not confirm. You can remove access at myaccount.google.com under Security.");});
        }).start());
    }
    /** Fetch new bank mails. The first time only the user starts it; after that it also runs when the app opens. */
    void sync(boolean manual){
        long now=System.currentTimeMillis();
        if(manual&&syncing){Toast.makeText(a,"Already reading bank mails…",Toast.LENGTH_SHORT).show();return;}
        if(address(a).isEmpty()||syncing||!manual&&(!prefs().contains(SYNCED)||now-lastTry<10*60*1000L))return;
        lastTry=now;if(manual)Toast.makeText(a,"Reading bank mails…",Toast.LENGTH_SHORT).show();
        authorize(manual,token->{if(token!=null&&!syncing){syncing=true;new Thread(()->fetch(token,manual)).start();}});
    }
    private void fetch(String token,boolean manual){
        int added=0,matched=0,unread=0,before=0;String problem=null;long started=System.currentTimeMillis();Context context=a.getApplicationContext();
        try(Store store=new Store(context)){
            Calendar from=Calendar.getInstance();long last=context.getSharedPreferences("profile",Context.MODE_PRIVATE).getLong(SYNCED,0);
            if(last>0)from.setTimeInMillis(last-3L*24*60*60*1000);else{from.set(Calendar.DAY_OF_MONTH,1);from.add(Calendar.MONTH,-1);from.set(Calendar.HOUR_OF_DAY,0);from.set(Calendar.MINUTE,0);}
            String query=java.net.URLEncoder.encode("from:"+MailRules.SENDER+" after:"+(from.getTimeInMillis()/1000),"UTF-8"),page="";
            List<String> ids=new ArrayList<>();
            do{JSONObject list=get(token,"messages?maxResults=200&q="+query+(page.isEmpty()?"":"&pageToken="+page));JSONArray found=list.optJSONArray("messages");if(found!=null)for(int i=0;i<found.length();i++)ids.add(found.getJSONObject(i).getString("id"));page=list.optString("nextPageToken","");}while(!page.isEmpty()&&ids.size()<5000);
            Collections.reverse(ids);Map<String,Long> sms=store.smsReferences();
            for(String id:ids){
                if(store.mailSeen(id)){before++;continue;}
                JSONObject message=get(token,"messages/"+id+"?format=full"),payload=message.getJSONObject("payload");
                MailRules.Result result=MailRules.trusted(header(payload,"From"),header(payload,"Authentication-Results"))?parse(payload):null;
                if(result==null){unread++;continue;}
                int outcome=store.importMail(id,result,message.getLong("internalDate"),sms);if(outcome==Store.MAIL_ADDED)added++;else if(outcome==Store.MAIL_MATCHED)matched++;
            }
            context.getSharedPreferences("profile",Context.MODE_PRIVATE).edit().putLong(SYNCED,started).apply();
        }catch(Exception e){
            if("Gmail 401".equals(e.getMessage())){a.runOnUiThread(()->forget(token,()->{}));problem="Gmail access has ended. Tap Sync again to sign in.";}
            else problem="Reading stopped before the end. Nothing is lost; try Sync again.";
        }
        finally{syncing=false;}
        final int newOnes=added,same=matched,other=unread,old=before;final String error=problem;
        ExpenseWidget.requestUpdate(context);
        a.runOnUiThread(()->{
            if(a.isFinishing()||a.isDestroyed())return;if(error==null||newOnes+same>0)a.refresh();
            if(manual)fail(error!=null?error:"Added "+newOnes+" new transactions.\nMatched "+same+" already in your tracker."+(old>0?"\n"+old+" mails were read earlier.":"")+(other>0?"\n"+other+" mails had no transaction to read.":""));
            else if(newOnes>0)Toast.makeText(a,"Added "+newOnes+" from bank mail",Toast.LENGTH_SHORT).show();
        });
    }
    private static JSONObject get(String token,String path) throws Exception{
        HttpURLConnection c=(HttpURLConnection)new URL(API+path).openConnection();c.setRequestProperty("Authorization","Bearer "+token);c.setConnectTimeout(15000);c.setReadTimeout(20000);
        try{if(c.getResponseCode()!=200)throw new IOException("Gmail "+c.getResponseCode());return new JSONObject(read(c.getInputStream()));}finally{c.disconnect();}
    }
    /** The first header of that name: Gmail puts its own verification result above any the sender wrote. */
    private static String header(JSONObject payload,String name){
        JSONArray all=payload.optJSONArray("headers");if(all==null)return null;
        for(int i=0;i<all.length();i++){JSONObject h=all.optJSONObject(i);if(h!=null&&name.equalsIgnoreCase(h.optString("name")))return h.optString("value");}
        return null;
    }
    private static MailRules.Result parse(JSONObject part){
        String type=part.optString("mimeType"),data=part.optJSONObject("body")==null?"":part.optJSONObject("body").optString("data");
        if(type.startsWith("text/")&&!data.isEmpty()){try{MailRules.Result r=MailRules.parse(new String(Base64.decode(data,Base64.URL_SAFE),StandardCharsets.UTF_8));if(r!=null)return r;}catch(IllegalArgumentException ignored){}}
        JSONArray parts=part.optJSONArray("parts");if(parts!=null)for(int i=0;i<parts.length();i++){JSONObject child=parts.optJSONObject(i);if(child==null)continue;MailRules.Result r=parse(child);if(r!=null)return r;}
        return null;
    }
    private SharedPreferences prefs(){return a.getSharedPreferences("profile",Context.MODE_PRIVATE);}
    private static String read(InputStream in) throws IOException{try(InputStream s=in;ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[4096];int n;while((n=s.read(b))>0)out.write(b,0,n);return out.toString("UTF-8");}}
    private void fail(String message){if(!a.isFinishing())a.showStyled(new AlertDialog.Builder(a).setTitle("Gmail").setMessage(message).setPositiveButton("OK",null));}
}
