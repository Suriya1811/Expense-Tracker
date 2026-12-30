package com.suriya.expensetracker;

import android.app.AlertDialog;
import android.net.Uri;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException;
import com.tom_roush.pdfbox.text.PDFTextStripper;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.*;

/** Picks up a statement PDF or CSV, shows what will change and imports it. The password is kept only if the user asks. */
final class StatementImport {
    private final MainActivity a;private final Store store;
    StatementImport(MainActivity activity,Store database){a=activity;store=database;}

    void read(Uri uri){read(uri,SavedPassword.load(a),false);}
    private void read(Uri uri,String password,boolean remember){
        Toast.makeText(a,"Reading statement…",Toast.LENGTH_SHORT).show();
        new Thread(()->{
            try{
                byte[] bytes;
                try(InputStream in=a.getContentResolver().openInputStream(uri)){java.io.ByteArrayOutputStream all=new java.io.ByteArrayOutputStream();byte[] part=new byte[8192];for(int n;(n=in.read(part))>0;){all.write(part,0,n);if(all.size()>20*1024*1024)throw new IllegalArgumentException("This file is too large to be a statement.");}bytes=all.toByteArray();}
                StatementRules.Statement statement;
                if(bytes.length>4&&bytes[0]=='%'&&bytes[1]=='P'&&bytes[2]=='D'&&bytes[3]=='F'){
                    PDFBoxResourceLoader.init(a.getApplicationContext());String text;
                    try(PDDocument document=PDDocument.load(bytes,password)){PDFTextStripper stripper=new PDFTextStripper();stripper.setSortByPosition(true);text=stripper.getText(document);}
                    if(remember&&!password.isEmpty())SavedPassword.save(a.getApplicationContext(),password);
                    statement=IobStatement.looksLike(text)?IobStatement.parse(text):StatementRules.parse(text);
                }else statement=CsvStatement.parse(new String(bytes,java.nio.charset.StandardCharsets.UTF_8));
                List<StatementRules.Match> matches=store.matchStatement(statement.rows);
                ui(()->preview(statement,matches));
            }catch(InvalidPasswordException e){ui(()->askPassword(uri,!password.isEmpty()));}
            catch(IllegalArgumentException e){ui(()->message("Statement not imported",e.getMessage()));}
            catch(Exception|OutOfMemoryError e){ui(()->message("Statement not imported","This file could not be read. Nothing was imported."));}
        }).start();
    }
    private void ui(Runnable task){a.runOnUiThread(()->{if(!a.isFinishing()&&!a.isDestroyed())task.run();});}
    private void message(String title,String text){a.showStyled(new AlertDialog.Builder(a).setTitle(title).setMessage(text).setPositiveButton("OK",null));}
    private void askPassword(Uri uri,boolean wrong){
        EditText field=new EditText(a);field.setHint("Statement password");a.styleField(field);field.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        LinearLayout box=a.column();box.setPadding(a.dp(22),a.dp(8),a.dp(22),0);box.addView(field);
        android.widget.CheckBox keep=new android.widget.CheckBox(a);keep.setText("Remember this password");keep.setChecked(true);keep.setTextColor(Tones.ink(a.isLight()));box.addView(keep);
        a.showStyled(new AlertDialog.Builder(a).setTitle(wrong?"Wrong password, try again":"This statement is locked").setView(box).setNegativeButton("Cancel",null).setPositiveButton("Open",(d,w)->read(uri,field.getText().toString(),keep.isChecked())));
    }
    private void preview(StatementRules.Statement statement,List<StatementRules.Match> matches){
        int added=0,before=0,same=0;List<StatementRules.Match> near=new ArrayList<>();
        for(StatementRules.Match m:matches){
            if(m.state==StatementRules.State.NEW)added++;else if(m.state==StatementRules.State.IMPORTED_BEFORE)before++;
            else if(m.state==StatementRules.State.NEARBY_DAY)near.add(m);else same++;
        }
        String summary=matches.size()+" transactions in the statement.\n\nNew: "+added+"\nAlready in the app (SMS, alerts or manual): "+same+"\nFrom an earlier statement import: "+before
            +(near.isEmpty()?"":"\nSame amount one day apart: "+near.size()+" (you choose next)");
        final int fresh=added;
        a.showStyled(new AlertDialog.Builder(a).setTitle("Import "+statement.bank+" statement?").setMessage(summary).setNegativeButton("Cancel",null)
            .setPositiveButton(near.isEmpty()?"Import":"Next",(d,w)->{if(near.isEmpty())save(statement,matches,fresh);else choose(statement,matches,near,fresh);}));
    }
    private void choose(StatementRules.Statement statement,List<StatementRules.Match> matches,List<StatementRules.Match> near,int added){
        String[] labels=new String[near.size()];boolean[] separate=new boolean[near.size()];SimpleDateFormat date=new SimpleDateFormat("dd MMM",Locale.ENGLISH);
        for(int i=0;i<labels.length;i++){StatementRules.Match m=near.get(i);labels[i]=date.format(new Date(m.row.date))+" · "+a.money(m.row.amount)+" · "+NameRules.show(m.row.title)+"\nApp has one on "+date.format(new Date(m.entry.date));}
        a.showStyled(new AlertDialog.Builder(a).setTitle("Tick any that are separate payments").setMultiChoiceItems(labels,separate,(d,i,checked)->separate[i]=checked).setNegativeButton("Cancel",null)
            .setPositiveButton("Import",(d,w)->{int extra=0;for(int i=0;i<separate.length;i++)if(separate[i]){near.get(i).state=StatementRules.State.NEW;near.get(i).entry=null;extra++;}save(statement,matches,added+extra);}));
    }
    private void save(StatementRules.Statement statement,List<StatementRules.Match> matches,int added){
        new Thread(()->{
            try{
                store.importStatement(matches);
                android.content.SharedPreferences prefs=a.getSharedPreferences("profile",android.content.Context.MODE_PRIVATE);
                Set<String> months=new HashSet<>(prefs.getStringSet("statement_months",Collections.emptySet()));months.addAll(StatementReminder.covered(statement.from,statement.to));
                /* The monthly reminder asks for the Kotak statement; another bank's does not satisfy it. */
                if("Kotak".equals(statement.bank))prefs.edit().putStringSet("statement_months",months).apply();
                ExpenseWidget.requestUpdate(a);
                ui(()->{a.refresh();message("Statement imported","Added "+added+" transactions. Uncategorized expenses need review.");});
            }catch(Exception e){ui(()->message("Statement not imported","Saving failed. Nothing was imported."));}
        }).start();
    }
}
