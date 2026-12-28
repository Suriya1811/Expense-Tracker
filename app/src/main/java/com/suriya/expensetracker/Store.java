package com.suriya.expensetracker;

import android.content.*;
import android.database.Cursor;
import android.database.sqlite.*;
import android.provider.Telephony;
import java.util.*;
import java.util.regex.*;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.math.BigDecimal;

public final class Store extends SQLiteOpenHelper {
    private final Context appContext;
    public Store(Context c) { super(c, "expenses.db", null, 9); appContext=c.getApplicationContext(); }
    Context context(){return appContext;}
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE transactions (_id INTEGER PRIMARY KEY, amount INTEGER NOT NULL, kind TEXT NOT NULL, category TEXT NOT NULL, title TEXT NOT NULL, date INTEGER NOT NULL, review INTEGER NOT NULL DEFAULT 0, bank TEXT NOT NULL DEFAULT '')");
        db.execSQL("CREATE TABLE processed (fingerprint TEXT PRIMARY KEY)");
        db.execSQL("CREATE TABLE payee_rules (normalized TEXT PRIMARY KEY, name TEXT NOT NULL, category TEXT NOT NULL)");
        createFuelTable(db);
        createEmiTables(db);
        createCommitments(db);
        createBackupTables(db);
        createAlertLinks(db);
        createStatementRefs(db);
    }
    static void createFuelTable(SQLiteDatabase db){db.execSQL("CREATE TABLE fuel_cycles (_id INTEGER PRIMARY KEY, start_date INTEGER NOT NULL, start_m INTEGER NOT NULL, litres_ml INTEGER NOT NULL, price INTEGER NOT NULL, end_date INTEGER, end_m INTEGER, expense_id INTEGER UNIQUE)");}
    static void createEmiTables(SQLiteDatabase db){
        db.execSQL("CREATE TABLE emi_plans (_id INTEGER PRIMARY KEY, product TEXT NOT NULL, amount INTEGER NOT NULL, start_date INTEGER NOT NULL, months INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE emi_payments (_id INTEGER PRIMARY KEY, plan_id INTEGER NOT NULL, installment INTEGER NOT NULL, paid_at INTEGER NOT NULL, expense_id INTEGER UNIQUE, UNIQUE(plan_id, installment))");
    }
    static void createCommitments(SQLiteDatabase db){
        db.execSQL("CREATE TABLE commitments (_id INTEGER PRIMARY KEY, name TEXT NOT NULL, expected_amount INTEGER NOT NULL DEFAULT 0)");
        db.execSQL("CREATE TABLE commitment_links (commitment_id INTEGER NOT NULL, month TEXT NOT NULL, expense_id INTEGER NOT NULL UNIQUE, PRIMARY KEY(commitment_id,month))");
        db.execSQL("CREATE TRIGGER commitment_remove_transaction AFTER DELETE ON transactions BEGIN DELETE FROM commitment_links WHERE expense_id=OLD._id; END");
    }
    static void createBackupTables(SQLiteDatabase db){
        db.execSQL("CREATE TABLE backup_ids (kind TEXT NOT NULL, local_id INTEGER NOT NULL, uid TEXT PRIMARY KEY)");
        db.execSQL("CREATE TABLE sms_links (fingerprint TEXT PRIMARY KEY, transaction_id INTEGER NOT NULL UNIQUE)");
        db.execSQL("CREATE TRIGGER backup_transaction_delete AFTER DELETE ON transactions BEGIN DELETE FROM sms_links WHERE transaction_id=OLD._id; DELETE FROM backup_ids WHERE kind='transactions' AND local_id=OLD._id; END");
        for(String table:new String[]{"fuel_cycles","emi_plans","emi_payments","commitments","commitment_links"})db.execSQL("CREATE TRIGGER backup_"+table+"_delete AFTER DELETE ON "+table+" BEGIN DELETE FROM backup_ids WHERE kind='"+table+"' AND local_id=OLD.rowid; END");
    }
    static void createAlertLinks(SQLiteDatabase db){
        db.execSQL("CREATE TABLE alert_links (source TEXT NOT NULL, fingerprint TEXT NOT NULL, transaction_id INTEGER NOT NULL, account TEXT NOT NULL, payee TEXT NOT NULL, PRIMARY KEY(source,fingerprint), UNIQUE(source,transaction_id))");
        db.execSQL("CREATE INDEX alert_links_transaction ON alert_links(transaction_id)");
        db.execSQL("CREATE TRIGGER alert_transaction_delete AFTER DELETE ON transactions BEGIN DELETE FROM alert_links WHERE transaction_id=OLD._id; END");
    }
    static void createStatementRefs(SQLiteDatabase db){
        db.execSQL("CREATE TABLE statement_refs (ref TEXT PRIMARY KEY, transaction_id INTEGER NOT NULL)");
        db.execSQL("CREATE INDEX statement_refs_transaction ON statement_refs(transaction_id)");
        db.execSQL("CREATE TRIGGER statement_transaction_delete AFTER DELETE ON transactions BEGIN DELETE FROM statement_refs WHERE transaction_id=OLD._id; UPDATE fuel_cycles SET expense_id=NULL WHERE expense_id=OLD._id; UPDATE emi_payments SET expense_id=NULL WHERE expense_id=OLD._id; END");
    }
    /** Drop a category the user no longer wants: its payments go back to Uncategorized and its payee rules are deleted. */
    synchronized int removeCategory(String name){
        SQLiteDatabase db=getWritableDatabase();db.beginTransaction();try{
            ContentValues v=new ContentValues();v.put("category","Uncategorized");v.put("review",1);
            int moved=db.update("transactions",v,"category=? COLLATE NOCASE",new String[]{name});
            db.delete("payee_rules","category=? COLLATE NOCASE",new String[]{name});
            db.setTransactionSuccessful();return moved;
        }finally{db.endTransaction();}
    }
    /** Compare statement rows with what is recorded, using reference numbers from stored SMS where possible. */
    synchronized List<StatementRules.Match> matchStatement(List<StatementRules.Row> rows){
        boolean sms=appContext.checkSelfPermission(android.Manifest.permission.READ_SMS)==android.content.pm.PackageManager.PERMISSION_GRANTED;
        if(sms)try{recoverSmsLinks(appContext);}catch(Exception ignored){}
        SQLiteDatabase db=getReadableDatabase();Map<Long,StatementRules.Entry> entries=new LinkedHashMap<>();
        try(Cursor c=db.rawQuery("SELECT _id,amount,kind,date,bank FROM transactions ORDER BY date,_id",null)){while(c.moveToNext())entries.put(c.getLong(0),new StatementRules.Entry(c.getLong(0),c.getLong(1),c.getString(2),c.getLong(3),c.getString(4)));}
        if(sms)try(Cursor c=appContext.getContentResolver().query(Telephony.Sms.Inbox.CONTENT_URI,new String[]{"address","body","date"},null,null,null)){
            while(c!=null&&c.moveToNext()){
                String sender=c.getString(0),body=c.getString(1);if(body==null||!"Kotak".equals(BankNames.fromSms(sender,body)))continue;
                Set<String> numbers=StatementRules.numbers(body);if(numbers.isEmpty())continue;
                try(Cursor link=db.rawQuery("SELECT transaction_id FROM alert_links WHERE source='sms' AND fingerprint=? UNION SELECT transaction_id FROM sms_links WHERE fingerprint=?",new String[]{fingerprint(sender,body,c.getLong(2)),fingerprint(sender,body,c.getLong(2))})){
                    while(link.moveToNext()){StatementRules.Entry e=entries.get(link.getLong(0));if(e!=null)e.numbers.addAll(numbers);}
                }
            }
        }
        try(Cursor c=db.rawQuery("SELECT transaction_id,fingerprint FROM alert_links WHERE source='mail'",null)){while(c.moveToNext()){StatementRules.Entry e=entries.get(c.getLong(0));String key=c.getString(1);String number=key.substring(key.lastIndexOf(':')+1);if(e!=null&&number.matches("[0-9]{12}"))e.numbers.add(number);}}
        Map<String,Long> known=new HashMap<>();
        try(Cursor c=db.rawQuery("SELECT ref,transaction_id FROM statement_refs",null)){while(c.moveToNext())known.put(c.getString(0),c.getLong(1));}
        return StatementRules.match(rows,new ArrayList<>(entries.values()),known);
    }
    synchronized void importStatement(List<StatementRules.Match> matches){
        SQLiteDatabase db=getWritableDatabase();db.beginTransaction();try{
            long latest=0;
            for(StatementRules.Match m:matches){
                StatementRules.Row row=m.row;latest=Math.max(latest,row.date);
                if(m.state==StatementRules.State.IMPORTED_BEFORE)continue;
                long id;
                if(m.entry==null){
                    ContentValues v=new ContentValues();v.put("amount",row.amount);v.put("kind",row.kind);v.put("title",row.title);String category="Expense".equals(row.kind)?categoryFor(row.title):null;if(category==null)category="Uncategorized";
                    v.put("category",category);v.put("review",ReviewRules.needsReview(row.kind,category)?1:0);v.put("bank","Kotak");v.put("date",row.date);id=db.insertOrThrow("transactions",null,v);
                }else{
                    id=m.entry.id;ContentValues bank=new ContentValues();bank.put("bank","Kotak");db.update("transactions",bank,"_id=? AND bank=''",new String[]{""+id});
                    ContentValues name=new ContentValues();name.put("title",row.title);db.update("transactions",name,"_id=? AND title='SMS transaction'",new String[]{""+id});
                }
                for(String key:row.keys()){ContentValues v=new ContentValues();v.put("ref",key);v.put("transaction_id",id);db.insertWithOnConflict("statement_refs",null,v,SQLiteDatabase.CONFLICT_IGNORE);}
            }
            /* Days before the newest row are complete in the statement; late messages for them are not new. */
            ContentValues through=new ContentValues();through.put("ref","covered:"+latest);through.put("transaction_id",0);db.insertWithOnConflict("statement_refs",null,through,SQLiteDatabase.CONFLICT_IGNORE);
            db.setTransactionSuccessful();
        }finally{db.endTransaction();}
    }
    /** Possible duplicates among the entries dated from start (inclusive) to end (exclusive). */
    List<DuplicateRules.Pair> possibleDuplicates(long start,long end,Set<String> keptBoth){
        SQLiteDatabase db=getReadableDatabase();Map<Long,DuplicateRules.Entry> entries=new LinkedHashMap<>();java.text.SimpleDateFormat clock=new java.text.SimpleDateFormat("HH:mm:ss.SSS",java.util.Locale.US);
        try(Cursor c=db.rawQuery("SELECT _id,amount,kind,date,bank,title FROM transactions WHERE date>=? AND date<?",new String[]{""+start,""+end})){while(c.moveToNext())entries.put(c.getLong(0),new DuplicateRules.Entry(c.getLong(0),c.getLong(1),c.getString(2),c.getLong(3),c.getString(4),c.getString(5),!"12:00:00.000".equals(clock.format(new java.util.Date(c.getLong(3))))));}
        try(Cursor c=db.rawQuery("SELECT transaction_id,source FROM alert_links UNION SELECT transaction_id,'sms' FROM sms_links UNION SELECT transaction_id,'pdf' FROM statement_refs WHERE transaction_id>0",null)){while(c.moveToNext()){DuplicateRules.Entry e=entries.get(c.getLong(0));if(e!=null)e.sources.add(c.getString(1));}}
        return DuplicateRules.find(new ArrayList<>(entries.values()),keptBoth);
    }
    /** Keep one of two entries for the same payment: it takes over the other's source links and any detail it lacks. */
    synchronized void mergeDuplicate(long keep,long drop){
        SQLiteDatabase db=getWritableDatabase();java.text.SimpleDateFormat clock=new java.text.SimpleDateFormat("HH:mm:ss.SSS",java.util.Locale.US);db.beginTransaction();try{
            ContentValues v=new ContentValues();
            try(Cursor k=db.rawQuery("SELECT title,category,date,bank FROM transactions WHERE _id=?",new String[]{""+keep});Cursor o=db.rawQuery("SELECT title,category,date,bank FROM transactions WHERE _id=?",new String[]{""+drop})){
                if(!k.moveToFirst()||!o.moveToFirst())return;
                if("SMS transaction".equals(k.getString(0))&&!"SMS transaction".equals(o.getString(0)))v.put("title",o.getString(0));
                if("Uncategorized".equalsIgnoreCase(k.getString(1))&&!"Uncategorized".equalsIgnoreCase(o.getString(1))){v.put("category",o.getString(1));v.put("review",0);}
                if("12:00:00.000".equals(clock.format(new java.util.Date(k.getLong(2))))&&!"12:00:00.000".equals(clock.format(new java.util.Date(o.getLong(2)))))v.put("date",o.getLong(2));
                if(k.getString(3).isEmpty()&&!o.getString(3).isEmpty())v.put("bank",o.getString(3));
            }
            /* Move the links before deleting, or the delete triggers would drop them. */
            for(String table:new String[]{"alert_links","sms_links","statement_refs"})db.execSQL("UPDATE OR IGNORE "+table+" SET transaction_id=? WHERE transaction_id=?",new Object[]{keep,drop});
            if(v.size()>0)db.update("transactions",v,"_id=?",new String[]{""+keep});
            db.delete("transactions","_id=?",new String[]{""+drop});db.setTransactionSuccessful();
        }finally{db.endTransaction();}
    }
    private static final String NO_MAIL=" AND NOT EXISTS (SELECT 1 FROM alert_links m WHERE m.transaction_id=t._id AND m.source='mail')";
    /** The entry created or confirmed by a mail with this UPI reference, if the given source is not on it yet. */
    private long mailEntry(SQLiteDatabase db,String kind,String number,long amount,String source){
        try(Cursor c=db.rawQuery("SELECT t._id FROM alert_links m JOIN transactions t ON t._id=m.transaction_id WHERE m.source='mail' AND m.fingerprint=? AND t.amount=? AND NOT EXISTS (SELECT 1 FROM alert_links a WHERE a.transaction_id=t._id AND a.source=?)",new String[]{StatementRules.refKey(kind,number),""+amount,source})){return c.moveToFirst()?c.getLong(0):-1;}
    }
    /** UPI references found in stored bank SMS, with the entry each SMS belongs to. Read once per mail sync. */
    Map<String,Long> smsReferences(){
        Map<String,Long> out=new HashMap<>();if(appContext.checkSelfPermission(android.Manifest.permission.READ_SMS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)return out;
        SQLiteDatabase db=getReadableDatabase();
        try(Cursor c=appContext.getContentResolver().query(Telephony.Sms.Inbox.CONTENT_URI,new String[]{"address","body","date"},null,null,null)){
            while(c!=null&&c.moveToNext()){
                String sender=c.getString(0),body=c.getString(1);if(body==null||!"Kotak".equals(BankNames.fromSms(sender,body)))continue;Set<String> numbers=StatementRules.numbers(body);if(numbers.isEmpty())continue;
                String key=fingerprint(sender,body,c.getLong(2));
                try(Cursor link=db.rawQuery("SELECT transaction_id FROM alert_links WHERE source='sms' AND fingerprint=? UNION SELECT transaction_id FROM sms_links WHERE fingerprint=?",new String[]{key,key})){if(link.moveToFirst())for(String number:numbers)out.put(number,link.getLong(0));}
            }
        }
        return out;
    }
    boolean mailSeen(String messageId){try(Cursor c=getReadableDatabase().rawQuery("SELECT 1 FROM processed WHERE fingerprint=?",new String[]{fingerprint("mail",messageId,0)})){return c.moveToFirst();}}
    static final int MAIL_SKIPPED=0,MAIL_ADDED=1,MAIL_MATCHED=2;
    /** Record a bank mail: confirm the entry it describes, or add one. */
    synchronized int importMail(String messageId,MailRules.Result mail,long received,Map<String,Long> smsReferences){
        java.text.SimpleDateFormat dayOnly=new java.text.SimpleDateFormat("yyyy-MM-dd",java.util.Locale.US),clock=new java.text.SimpleDateFormat("HH:mm:ss.SSS",java.util.Locale.US);
        /* The mail's own date is authoritative; use its arrival time only when it arrived that day. */
        long time=mail.time>0?mail.time:dayOnly.format(new java.util.Date(received)).equals(dayOnly.format(new java.util.Date(mail.day)))?received:mail.day;
        String key=StatementRules.refKey(mail.kind,mail.reference),payee=PayeeParser.normalize(mail.payee),amount=Long.toString(mail.amount);
        SQLiteDatabase db=getWritableDatabase();db.beginTransaction();try{
            ContentValues seen=new ContentValues();seen.put("fingerprint",fingerprint("mail",messageId,0));
            if(db.insertWithOnConflict("processed",null,seen,SQLiteDatabase.CONFLICT_IGNORE)==-1||alertSeen(db,"mail",key)){db.setTransactionSuccessful();return MAIL_SKIPPED;}
            long id=-1;
            try(Cursor c=db.rawQuery("SELECT t._id FROM statement_refs s JOIN transactions t ON t._id=s.transaction_id WHERE s.ref=? AND t.amount=?"+NO_MAIL,new String[]{key,amount})){if(c.moveToFirst())id=c.getLong(0);}
            Long sms=smsReferences.get(mail.reference);
            if(id<0&&sms!=null)try(Cursor c=db.rawQuery("SELECT t._id FROM transactions t WHERE t._id=? AND t.amount=? AND t.kind=?"+NO_MAIL,new String[]{""+sms,amount,mail.kind})){if(c.moveToFirst())id=c.getLong(0);}
            if(id<0){
                long window=20L*60*1000;
                try(Cursor c=db.rawQuery("SELECT t._id,a.payee FROM transactions t JOIN alert_links a ON a.transaction_id=t._id WHERE a.source IN ('sms','notification') AND (a.account=? OR a.account='') AND t.amount=? AND t.kind=? AND t.bank='Kotak' AND t.date BETWEEN ? AND ?"+NO_MAIL+" ORDER BY ABS(t.date-?)",new String[]{mail.account,amount,mail.kind,""+(time-window),""+(time+window),""+time})){
                    while(id<0&&c.moveToNext()){String other=c.getString(1);if(other.isEmpty()||payee.isEmpty()||other.startsWith(payee)||payee.startsWith(other))id=c.getLong(0);}
                }
            }
            if(id<0)id=statementEntry(db,"mail",mail.amount,mail.kind,Collections.emptySet(),time);
            /* A NEFT credit has no UPI number; the same amount on the same day is the entry already recorded. */
            if(id<0&&mail.time>0){long half=12L*60*60*1000;try(Cursor c=db.rawQuery("SELECT t._id FROM transactions t WHERE t.amount=? AND t.kind=? AND (t.bank='Kotak' OR t.bank='') AND t.date>=? AND t.date<?"+NO_MAIL,new String[]{amount,mail.kind,""+(mail.day-half),""+(mail.day+half)})){if(c.moveToFirst())id=c.getLong(0);}}
            boolean added=id<0;
            if(added){
                ContentValues v=new ContentValues();v.put("amount",mail.amount);v.put("kind",mail.kind);v.put("title",mail.payee);String category="Expense".equals(mail.kind)?categoryFor(mail.payee):null;if(category==null)category="Uncategorized";
                v.put("category",category);v.put("review",ReviewRules.needsReview(mail.kind,category)?1:0);v.put("bank","Kotak");v.put("date",time);id=db.insertOrThrow("transactions",null,v);
            }else try(Cursor c=db.rawQuery("SELECT date,title,bank FROM transactions WHERE _id=?",new String[]{""+id})){
                if(c.moveToFirst()){ContentValues v=new ContentValues();long stored=c.getLong(0);
                    if(time!=mail.day&&"12:00:00.000".equals(clock.format(new java.util.Date(stored)))&&dayOnly.format(new java.util.Date(stored)).equals(dayOnly.format(new java.util.Date(time))))v.put("date",time);
                    if("SMS transaction".equals(c.getString(1)))v.put("title",mail.payee);if(c.getString(2).isEmpty())v.put("bank","Kotak");
                    if(v.size()>0)db.update("transactions",v,"_id=?",new String[]{""+id});}
            }
            linkAlert(db,"mail",key,id,mail.account,payee);db.setTransactionSuccessful();return added?MAIL_ADDED:MAIL_MATCHED;
        }finally{db.endTransaction();}
    }
    /** The statement-imported transaction that a later SMS or alert describes, or -1. */
    long statementEntry(SQLiteDatabase db,String source,long amount,String kind,Set<String> numbers,long date){
        String free=" AND NOT EXISTS (SELECT 1 FROM alert_links a WHERE a.transaction_id=t._id AND a.source=?)"+("sms".equals(source)?" AND NOT EXISTS (SELECT 1 FROM sms_links l WHERE l.transaction_id=t._id)":"");
        for(String number:numbers)try(Cursor c=db.rawQuery("SELECT t._id FROM statement_refs s JOIN transactions t ON t._id=s.transaction_id WHERE s.ref=? AND t.amount=?"+free,new String[]{StatementRules.refKey(kind,number),""+amount,source})){if(c.moveToFirst())return c.getLong(0);}
        long latest=0;try(Cursor c=db.rawQuery("SELECT ref FROM statement_refs WHERE transaction_id=0",null)){while(c.moveToNext())latest=Math.max(latest,Long.parseLong(c.getString(0).substring("covered:".length())));}
        if(latest==0||StatementRules.dayNumber(date)>=StatementRules.dayNumber(latest))return -1;
        try(Cursor c=db.rawQuery("SELECT t._id,t.date FROM transactions t WHERE t.amount=? AND t.kind=? AND t.bank='Kotak' AND EXISTS (SELECT 1 FROM statement_refs s WHERE s.transaction_id=t._id)"+free+" ORDER BY t.date,t._id",new String[]{""+amount,kind,source})){
            while(c.moveToNext())if(StatementRules.dayNumber(c.getLong(1))==StatementRules.dayNumber(date))return c.getLong(0);
        }
        return -1;
    }
    /** One-to-one cross-source match; missing or ambiguous evidence means keep both records. */
    long matchAlert(SQLiteDatabase db,String incoming,String other,long amount,String kind,String payee,String account,long date){
        if(account.length()<4)return -1;long found=-1;int count=0;boolean fromSms="notification".equals(incoming);
        try(Cursor c=db.rawQuery("SELECT t._id,a.payee,t.date FROM transactions t JOIN alert_links a ON a.transaction_id=t._id WHERE a.source=? AND a.account=? AND t.amount=? AND t.kind=? AND t.bank='Kotak' AND t.date BETWEEN ? AND ? AND NOT EXISTS (SELECT 1 FROM alert_links paired WHERE paired.transaction_id=t._id AND paired.source=?)",new String[]{other,account,Long.toString(amount),kind,Long.toString(date-20L*60*1000),Long.toString(date+20L*60*1000),incoming})){
            while(c.moveToNext()){if(!AlertMatchRules.compatible(kind,fromSms?c.getString(1):payee,fromSms?payee:c.getString(1),Math.abs(date-c.getLong(2))))continue;found=c.getLong(0);count++;}
        }
        return count==1?found:-1;
    }
    /** A notification carries the fuller payee name; use it on an SMS entry not yet categorised. */
    void enrichMatchedSms(SQLiteDatabase db,long id,KotakNotificationRules.Result parsed){
        try(Cursor c=db.rawQuery("SELECT t.title,t.category,a.payee FROM transactions t JOIN alert_links a ON a.transaction_id=t._id WHERE t._id=? AND a.source='sms'",new String[]{Long.toString(id)})){
            if(!c.moveToFirst()||!"Uncategorized".equalsIgnoreCase(c.getString(1)))return;
            String title=c.getString(0),smsPayee=c.getString(2),stored=PayeeParser.normalize(title),full=PayeeParser.normalize(parsed.payee);
            boolean generic="SMS transaction".equals(title)&&smsPayee.isEmpty(),truncated=stored.equals(smsPayee)&&!stored.equals(full)&&full.startsWith(stored);
            if(!generic&&!truncated)return;
            ContentValues v=new ContentValues();v.put("title",parsed.payee);String category="Expense".equals(parsed.kind)?categoryFor(parsed.payee):null;
            if(category!=null){v.put("category",category);v.put("review",ReviewRules.needsReview(parsed.kind,category)?1:0);}
            db.update("transactions",v,"_id=? AND title=? AND category='Uncategorized'",new String[]{Long.toString(id),title});
        }
    }
    void linkAlert(SQLiteDatabase db,String source,String fingerprint,long transaction,String account,String payee){ContentValues v=new ContentValues();v.put("source",source);v.put("fingerprint",fingerprint);v.put("transaction_id",transaction);v.put("account",account);v.put("payee",payee);db.insertOrThrow("alert_links",null,v);}
    boolean alertSeen(SQLiteDatabase db,String source,String key){try(Cursor c=db.rawQuery("SELECT 1 FROM alert_links WHERE source=? AND fingerprint=?",new String[]{source,key})){return c.moveToFirst();}}
    public synchronized boolean importKotakNotification(String notificationKey,String title,String body,long date){
        KotakNotificationRules.Result parsed=KotakNotificationRules.parse(KotakNotificationRules.PACKAGE,title,body);if(parsed==null||notificationKey==null)return false;
        String key=fingerprint("notification:"+notificationKey+":"+date,title+"\n"+body,date),payee=PayeeParser.normalize(parsed.payee);SQLiteDatabase db=getWritableDatabase();
        db.beginTransaction();try{
            ContentValues seen=new ContentValues();seen.put("fingerprint",key);if(db.insertWithOnConflict("processed",null,seen,SQLiteDatabase.CONFLICT_IGNORE)==-1){db.setTransactionSuccessful();return false;}
            long id=statementEntry(db,"notification",parsed.amount,parsed.kind,Collections.emptySet(),date);if(id<0)id=matchAlert(db,"notification","sms",parsed.amount,parsed.kind,payee,parsed.account,date);if(id<0)id=matchAlert(db,"notification","mail",parsed.amount,parsed.kind,payee,parsed.account,date);boolean inserted=id<0;
            if(inserted){ContentValues v=new ContentValues();v.put("amount",parsed.amount);v.put("kind",parsed.kind);v.put("title",parsed.payee);String category=parsed.kind.equals("Expense")?categoryFor(parsed.payee):null;v.put("category",category==null?"Uncategorized":category);v.put("review",ReviewRules.needsReview(parsed.kind,category==null?"Uncategorized":category)?1:0);v.put("bank","Kotak");v.put("date",date);id=db.insertOrThrow("transactions",null,v);}
            if(!inserted)enrichMatchedSms(db,id,parsed);
            linkAlert(db,"notification",key,id,parsed.account,payee);db.setTransactionSuccessful();return inserted;
        }finally{db.endTransaction();}
    }
    public void onUpgrade(SQLiteDatabase db, int oldV, int newV) { if(oldV<2) db.execSQL("CREATE TABLE payee_rules (normalized TEXT PRIMARY KEY, name TEXT NOT NULL, category TEXT NOT NULL)"); if(oldV<3)createFuelTable(db); if(oldV<4)createEmiTables(db); if(oldV<5)createCommitments(db); if(oldV<6)db.execSQL("ALTER TABLE transactions ADD COLUMN bank TEXT NOT NULL DEFAULT ''"); if(oldV<7)createBackupTables(db); if(oldV<8)createAlertLinks(db); if(oldV<9)createStatementRefs(db); }
    public String categoryFor(String name) { String key=PayeeParser.normalize(name); if(key.isEmpty())return null; try(Cursor c=getReadableDatabase().rawQuery("SELECT category FROM payee_rules WHERE normalized=?",new String[]{key})){return c.moveToFirst()?c.getString(0):null;} }
    public void saveRule(String name, String category){String key=PayeeParser.normalize(name);if(key.isEmpty())throw new IllegalArgumentException("Payee name is required");ContentValues v=new ContentValues();v.put("normalized",key);v.put("name",name.trim().replaceAll("\\s+"," "));v.put("category",category);getWritableDatabase().insertWithOnConflict("payee_rules",null,v,SQLiteDatabase.CONFLICT_REPLACE);}
    public void removeRule(String name){getWritableDatabase().delete("payee_rules","normalized=?",new String[]{PayeeParser.normalize(name)});}
    public int categorizeUncategorized(String name,String category){SQLiteDatabase db=getWritableDatabase();String key=PayeeParser.normalize(name);ArrayList<Long> ids=new ArrayList<>();try(Cursor c=db.rawQuery("SELECT _id,title FROM transactions WHERE kind='Expense' AND category='Uncategorized'",null)){while(c.moveToNext())if(key.equals(PayeeParser.normalize(c.getString(1))))ids.add(c.getLong(0));}int count=0;ContentValues v=new ContentValues();v.put("category",category);v.put("review",ReviewRules.needsReview("Expense",category)?1:0);db.beginTransaction();try{for(Long id:ids)count+=db.update("transactions",v,"_id=? AND category='Uncategorized'",new String[]{id.toString()});db.setTransactionSuccessful();}finally{db.endTransaction();}return count;}
    static String fingerprint(String sender, String body, long date) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(((sender == null ? "" : sender.toLowerCase(Locale.ROOT)) + "|" + body.trim() + "|" + new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date(date))).getBytes(StandardCharsets.UTF_8));
            StringBuilder b = new StringBuilder(); for (byte x:bytes) b.append(String.format(Locale.US, "%02x", x & 255)); return b.toString();
        } catch (Exception e) { throw new IllegalStateException(e); }
    }
    static ContentValues parse(String sender,String body,long date){
        SmsRules.Result parsed=SmsRules.parse(sender,body);if(parsed==null)return null;
        ContentValues v=new ContentValues();v.put("amount",parsed.amount);v.put("kind",parsed.kind);v.put("category","Uncategorized");v.put("title","SMS transaction");v.put("date",date);v.put("review",1);return v;
    }
    public synchronized boolean importSms(String sender, String body, long date) {
        ContentValues values = parse(sender,body,date); if(values == null) return false; values.put("bank",BankNames.fromSms(sender,body));
        boolean expense="Expense".equals(values.getAsString("kind"));String name=expense?PayeeParser.extract(body):PayeeParser.extractIncoming(body);if(name!=null){values.put("title",name);if(expense){String category=categoryFor(name);if(category!=null)values.put("category",category);}}values.put("review",ReviewRules.needsReview(values.getAsString("kind"),values.getAsString("category"))?1:0);
        String key = fingerprint(sender,body,date); appContext.getSharedPreferences("profile",Context.MODE_PRIVATE).edit().putString("salary_sms_signature_"+key,SalaryPattern.signature(sender,body)).apply(); SQLiteDatabase db=getWritableDatabase();
        db.beginTransaction(); try {
            ContentValues seen=new ContentValues(); seen.put("fingerprint",key);
            if(db.insertWithOnConflict("processed",null,seen,SQLiteDatabase.CONFLICT_IGNORE)==-1) { db.setTransactionSuccessful(); return false; }
            String account=KotakNotificationRules.account(body),payee=PayeeParser.normalize(values.getAsString("title"));if("sms transaction".equals(payee))payee="";
            boolean kotak="Kotak".equals(values.getAsString("bank"));long id=kotak?statementEntry(db,"sms",values.getAsLong("amount"),values.getAsString("kind"),StatementRules.numbers(body),date):-1;if(id<0&&kotak)for(String number:StatementRules.numbers(body)){id=mailEntry(db,values.getAsString("kind"),number,values.getAsLong("amount"),"sms");if(id>=0)break;}if(id<0&&kotak)id=matchAlert(db,"sms","notification",values.getAsLong("amount"),values.getAsString("kind"),payee,account,date);if(id<0&&kotak)id=matchAlert(db,"sms","mail",values.getAsLong("amount"),values.getAsString("kind"),payee,account,date);boolean inserted=id<0;
            if(inserted)id=db.insertOrThrow("transactions",null,values);ContentValues link=new ContentValues();link.put("fingerprint",key);link.put("transaction_id",id);db.insertOrThrow("sms_links",null,link);linkAlert(db,"sms",key,id,account,payee);db.setTransactionSuccessful(); return inserted;
        } finally { db.endTransaction(); }
    }
    /** Backfill only an unambiguous, previously imported SMS with its original timestamp. */
    public int recoverBanks(Context context){
        SQLiteDatabase db=getWritableDatabase();Map<Long,String> candidates=new LinkedHashMap<>();Map<Long,Integer> appearances=new HashMap<>();Set<String> seenMessages=new HashSet<>();
        try(Cursor sms=context.getContentResolver().query(Telephony.Sms.Inbox.CONTENT_URI,new String[]{"address","body","date"},null,null,null)){
            if(sms==null)throw new IllegalStateException("SMS inbox unavailable");
            while(sms.moveToNext()){
                String sender=sms.getString(0),body=sms.getString(1),bank=BankNames.fromSms(sender,body);long date=sms.getLong(2);if(bank.isEmpty()||body==null)continue;
                ContentValues parsed=parse(sender,body,date);if(parsed==null)continue;String fingerprint=fingerprint(sender,body,date);if(!seenMessages.add(fingerprint))continue;
                try(Cursor recorded=db.rawQuery("SELECT 1 FROM processed WHERE fingerprint=?",new String[]{fingerprint})){if(!recorded.moveToFirst())continue;}
                ArrayList<Long> matches=new ArrayList<>();
                try(Cursor rows=db.rawQuery("SELECT _id FROM transactions WHERE amount=? AND kind=? AND date=?",new String[]{parsed.getAsLong("amount").toString(),parsed.getAsString("kind"),Long.toString(date)})){while(rows.moveToNext())matches.add(rows.getLong(0));}
                for(Long id:matches)appearances.put(id,appearances.getOrDefault(id,0)+1);
                if(matches.size()==1)candidates.put(matches.get(0),bank);
            }
        }
        int updated=0;db.beginTransaction();try{
            for(Map.Entry<Long,String> entry:candidates.entrySet()){
                if(appearances.getOrDefault(entry.getKey(),0)!=1)continue;
                ContentValues values=new ContentValues();values.put("bank",entry.getValue());
                updated+=db.update("transactions",values,"_id=? AND (bank IS NULL OR bank='')",new String[]{entry.getKey().toString()});
            }
            db.setTransactionSuccessful();
        }finally{db.endTransaction();}
        return updated;
    }
    /** Link older imports to their SMS only when both message and stored row match uniquely. */
    synchronized int recoverSmsLinks(Context context){
        SQLiteDatabase db=getWritableDatabase();Map<Long,String> candidates=new LinkedHashMap<>();Map<Long,Integer> counts=new HashMap<>();Set<String> fingerprints=new HashSet<>();
        try(Cursor sms=context.getContentResolver().query(Telephony.Sms.Inbox.CONTENT_URI,new String[]{"address","body","date"},null,null,null)){
            if(sms==null)throw new IllegalStateException("SMS inbox unavailable");while(sms.moveToNext()){
                String sender=sms.getString(0),body=sms.getString(1);long date=sms.getLong(2);ContentValues parsed=parse(sender,body,date);if(parsed==null)continue;String key=fingerprint(sender,body,date);if(!fingerprints.add(key))continue;appContext.getSharedPreferences("profile",Context.MODE_PRIVATE).edit().putString("salary_sms_signature_"+key,SalaryPattern.signature(sender,body)).apply();
                try(Cursor c=db.rawQuery("SELECT 1 FROM processed WHERE fingerprint=?",new String[]{key})){if(!c.moveToFirst())continue;}
                ArrayList<Long> found=new ArrayList<>();try(Cursor c=db.rawQuery("SELECT _id FROM transactions WHERE amount=? AND kind=? AND date=?",new String[]{parsed.getAsLong("amount").toString(),parsed.getAsString("kind"),Long.toString(date)})){while(c.moveToNext())found.add(c.getLong(0));}
                for(Long id:found)counts.put(id,counts.getOrDefault(id,0)+1);if(found.size()==1)candidates.put(found.get(0),key);
            }
        }
        int linked=0;db.beginTransaction();try{for(Map.Entry<Long,String> e:candidates.entrySet()){if(counts.getOrDefault(e.getKey(),0)!=1)continue;ContentValues v=new ContentValues();v.put("fingerprint",e.getValue());v.put("transaction_id",e.getKey());if(db.insertWithOnConflict("sms_links",null,v,SQLiteDatabase.CONFLICT_IGNORE)!=-1)linked++;}db.setTransactionSuccessful();}finally{db.endTransaction();}return linked;
    }
    public int recoverPayees(Context context) {
        SQLiteDatabase db=getWritableDatabase();
        Map<Long, String> uniqueCandidates=new LinkedHashMap<>(); Map<Long, Integer> appearances=new HashMap<>(); Set<String> messages=new HashSet<>();
        long since=System.currentTimeMillis()-90L*24*60*60*1000;
        try(Cursor sms=context.getContentResolver().query(Telephony.Sms.Inbox.CONTENT_URI,new String[]{"address","body","date"},"date >= ?",new String[]{Long.toString(since)},null)){
            if(sms==null)throw new IllegalStateException("SMS inbox unavailable");
            while(sms.moveToNext()){
                String sender=sms.getString(0),body=sms.getString(1);long date=sms.getLong(2);String payee=PayeeParser.extract(body);if(payee==null)continue;
                ContentValues parsed=parse(sender,body,date);if(parsed==null||!"Expense".equals(parsed.getAsString("kind")))continue;
                String fingerprint=fingerprint(sender,body,date);if(!messages.add(fingerprint))continue;
                try(Cursor seen=db.rawQuery("SELECT 1 FROM processed WHERE fingerprint=?",new String[]{fingerprint})){if(!seen.moveToFirst())continue;}
                ArrayList<Long> candidates=new ArrayList<>();
                try(Cursor c=db.rawQuery("SELECT _id FROM transactions WHERE title='SMS transaction' AND category='Uncategorized' AND review=1 AND kind='Expense' AND amount=? AND date BETWEEN ? AND ?",new String[]{parsed.getAsLong("amount").toString(),Long.toString(date-300000),Long.toString(date+300000)})){while(c.moveToNext())candidates.add(c.getLong(0));}
                for(Long id:candidates)appearances.put(id,appearances.getOrDefault(id,0)+1);
                if(candidates.size()==1)uniqueCandidates.put(candidates.get(0),payee);
            }
        }
        int updated=0;db.beginTransaction();try{
            for(Map.Entry<Long,String> candidate:uniqueCandidates.entrySet()){
                if(appearances.getOrDefault(candidate.getKey(),0)!=1)continue;
                ContentValues values=new ContentValues();values.put("title",candidate.getValue());String category=categoryFor(candidate.getValue());if(category!=null){values.put("category",category);values.put("review",ReviewRules.needsReview("Expense",category)?1:0);}
                updated+=db.update("transactions",values,"_id=? AND title='SMS transaction' AND category='Uncategorized' AND review=1",new String[]{candidate.getKey().toString()});
            }
            db.setTransactionSuccessful();
        }finally{db.endTransaction();}
        return updated;
    }
}
