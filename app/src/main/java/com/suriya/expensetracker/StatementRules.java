package com.suriya.expensetracker;

import java.math.BigDecimal;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads the text of a Kotak account statement and decides which rows are already recorded. */
final class StatementRules {
    static final class Row {
        int serial; long date, amount, balance; String kind, title, bank="Kotak";
        final List<String> numbers=new ArrayList<>();
        /** Identity of this statement line, stable across overlapping statements. */
        String rowKey(){return rowKey(0);}
        /** The key this line would have if it were dated some days earlier or later. */
        String rowKey(int shift){Calendar c=Calendar.getInstance();c.setTimeInMillis(date);c.add(Calendar.DAY_OF_MONTH,shift);return "row:"+("Kotak".equals(bank)?"":bank+":")+new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(c.getTime())+"|"+amount+"|"+kind+"|"+balance;}
        List<String> keys(){List<String> keys=new ArrayList<>();keys.add(rowKey());for(String n:numbers)keys.add(refKey(kind,n));return keys;}
    }
    static final class Statement {final List<Row> rows=new ArrayList<>();long from,to;String bank="Kotak";}

    private static final Pattern START=Pattern.compile("^(\\d{1,6})\\s+(\\d{1,2}\\s+[A-Z][a-z]{2}\\s+\\d{4})\\s+(.*)$");
    private static final Pattern END=Pattern.compile("(-?[\\d,]+\\.\\d{2})\\s+(-?[\\d,]+\\.\\d{2})$");
    private static final Pattern PERIOD=Pattern.compile("(\\d{1,2}\\s+[A-Z][a-z]{2}\\s+\\d{4})\\s*-\\s*(\\d{1,2}\\s+[A-Z][a-z]{2}\\s+\\d{4})");
    private static final Pattern PAGE_BREAK=Pattern.compile("^(Statement Generated|Savings Account Transactions|Current Account Transactions|# Date|Account Statement|Page \\d)");
    private static final Pattern NUMBER=Pattern.compile("(?<!\\d)\\d{12}(?!\\d)");

    static String refKey(String kind,String number){return "ref:"+kind+":"+number;}
    static Set<String> numbers(String text){Set<String> out=new LinkedHashSet<>();if(text!=null){Matcher m=NUMBER.matcher(text);while(m.find())out.add(m.group());}return out;}

    private static long paise(String s){return new BigDecimal(s.replace(",","")).movePointRight(2).longValueExact();}
    /** Noon, because the statement gives no time of day. */
    private static long day(String s){
        try{SimpleDateFormat f=new SimpleDateFormat("d MMM yyyy HH",Locale.ENGLISH);f.setLenient(false);return f.parse(s.replaceAll("\\s+"," ")+" 12").getTime();}
        catch(ParseException e){throw new IllegalArgumentException("A date in the statement could not be read.");}
    }

    /** All or nothing: every row must follow on from the previous serial number and balance. */
    static Statement parse(String text){
        Statement out=new Statement();Long balance=null;StringBuilder current=null;int serial=0;String date=null;
        for(String raw:text.split("\\r?\\n")){
            String line=raw.trim().replaceAll("\\s+"," ");
            if(out.from==0){Matcher p=PERIOD.matcher(line);if(p.find()){out.from=day(p.group(1));out.to=day(p.group(2));}}
            if(balance==null&&line.contains("Opening Balance")){String[] parts=line.split(" ");try{balance=paise(parts[parts.length-1]);}catch(Exception ignored){}continue;}
            if(balance==null)continue;
            Matcher start=START.matcher(line);
            if(start.matches()&&Integer.parseInt(start.group(1))==out.rows.size()+1){
                if(current!=null)throw unreadable(serial);
                serial=Integer.parseInt(start.group(1));date=start.group(2);current=new StringBuilder(start.group(3));
            }else if(current!=null){
                if(PAGE_BREAK.matcher(line).find())continue;
                current.append(' ').append(line);
                if(current.length()>600)throw unreadable(serial);
            }else if(start.matches())throw unreadable(out.rows.size()+1);
            else continue;
            Matcher end=END.matcher(current);
            if(end.find()){
                long after=paise(end.group(2));Row row=row(serial,date,current.substring(0,end.start(2)).trim(),after-balance);row.balance=after;
                out.rows.add(row);balance=after;current=null;
            }
        }
        if(current!=null)throw unreadable(serial);
        if(out.rows.isEmpty())throw new IllegalArgumentException("No transactions were found. Choose a Kotak account statement PDF.");
        return out;
    }
    private static IllegalArgumentException unreadable(int serial){return new IllegalArgumentException("Statement row "+serial+" could not be read safely. Nothing was imported.");}

    /** The balance change is authoritative; cashback references can run into the printed amount. */
    private static Row row(int serial,String date,String head,long change){
        long amount=Math.abs(change);String plain=head.replace(",",""),printed=BigDecimal.valueOf(amount,2).toPlainString();
        if(change==0||!plain.endsWith(printed))throw unreadable(serial);
        String rest=plain.substring(0,plain.length()-printed.length()).trim();
        Row r=new Row();r.serial=serial;r.date=day(date);r.amount=amount;r.kind=change>0?"Income":"Expense";
        int cut=rest.lastIndexOf(' ');String description=cut<0?rest:rest.substring(0,cut),reference=cut<0?"":rest.substring(cut+1);
        describe(r,description,reference);
        return r;
    }

    /** Payee name and payment numbers, the same for PDF and CSV rows. */
    static void describe(Row r,String description,String reference){
        String title=description;
        if(description.startsWith("UPI/")){
            String[] parts=description.split("/");if(parts.length>1&&!parts[1].trim().isEmpty())title=parts[1];
            if(parts.length>2){String n=parts[2].replace(" ","");if(n.matches("\\d{12}"))r.numbers.add(n);}
        }
        for(String n:numbers(reference))if(!r.numbers.contains(n))r.numbers.add(n);
        r.title=title.trim().isEmpty()?"Bank transaction":title.trim();
        if(r.title.length()>80)r.title=r.title.substring(0,80);
    }

    /** A transaction already in the app. */
    static final class Entry {
        final long id,amount,date;final String kind,bank;final Set<String> numbers=new HashSet<>();
        Entry(long id,long amount,String kind,long date,String bank){this.id=id;this.amount=amount;this.kind=kind;this.date=date;this.bank=bank==null?"":bank;}
    }
    enum State {NEW,IMPORTED_BEFORE,SAME_REFERENCE,SAME_DAY,NEARBY_DAY}
    static final class Match {final Row row;State state=State.NEW;Entry entry;Match(Row row){this.row=row;}}

    static long dayNumber(long time){Calendar c=Calendar.getInstance();c.setTimeInMillis(time);Calendar utc=Calendar.getInstance(TimeZone.getTimeZone("UTC"));utc.clear();utc.set(c.get(Calendar.YEAR),c.get(Calendar.MONTH),c.get(Calendar.DAY_OF_MONTH));return utc.getTimeInMillis()/86400000L;}

    /**
     * One app entry can account for only one statement row. Strongest evidence is applied to every
     * row before weaker evidence, so a repeated amount cannot take another row's exact match.
     * knownKeys maps statement keys saved by earlier imports to their transaction.
     */
    static List<Match> match(List<Row> rows,List<Entry> entries,Map<String,Long> knownKeys){
        List<Match> out=new ArrayList<>();Set<Long> used=new HashSet<>(knownKeys.values());String bank=rows.isEmpty()?"Kotak":rows.get(0).bank;
        for(Row row:rows){Match m=new Match(row);if(knownKeys.containsKey(row.rowKey()))m.state=State.IMPORTED_BEFORE;out.add(m);}
        /* The PDF can date a payment made around midnight a day earlier than the CSV. Exact keys are
           claimed first, so a neighbouring key can stand for one row only. */
        Set<String> claimed=new HashSet<>();for(Match m:out)if(m.state==State.IMPORTED_BEFORE)claimed.add(m.row.rowKey());
        for(Match m:out){
            if(m.state!=State.NEW)continue;
            for(int shift:new int[]{-1,1}){String key=m.row.rowKey(shift);if(knownKeys.containsKey(key)&&claimed.add(key)){m.state=State.IMPORTED_BEFORE;break;}}
        }
        for(State pass:new State[]{State.SAME_REFERENCE,State.SAME_DAY,State.NEARBY_DAY}){
            Map<String,List<Entry>> byValue=new HashMap<>();
            for(Entry e:entries){if(used.contains(e.id)||!(e.bank.isEmpty()||e.bank.equals(bank)))continue;String k=e.kind+"|"+e.amount;if(!byValue.containsKey(k))byValue.put(k,new ArrayList<>());byValue.get(k).add(e);}
            for(Match m:out){
                if(m.state!=State.NEW)continue;List<Entry> candidates=byValue.get(m.row.kind+"|"+m.row.amount);if(candidates==null)continue;
                for(Entry e:candidates){
                    if(used.contains(e.id))continue;long gap=Math.abs(dayNumber(e.date)-dayNumber(m.row.date));boolean fits;
                    if(pass==State.SAME_REFERENCE){fits=false;for(String n:m.row.numbers)if(e.numbers.contains(n))fits=true;}
                    else fits=gap==(pass==State.SAME_DAY?0:1);
                    if(fits){m.state=pass;m.entry=e;used.add(e.id);break;}
                }
            }
        }
        return out;
    }
}
