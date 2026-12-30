package com.suriya.expensetracker;

import java.math.BigDecimal;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads the text of an Indian Overseas Bank account statement PDF, which lists the newest payment first. */
final class IobStatement {
    private IobStatement(){}
    private static final Pattern START=Pattern.compile("^(\\d\\d-[A-Z][a-z]{2}-\\d\\d)(?:\\s+(.*))?$");
    private static final Pattern VALUE_DATE=Pattern.compile("^\\(\\d\\d-[A-Z][a-z]{2}-\\d\\d\\)\\s*");
    private static final Pattern AMOUNTS=Pattern.compile("(?:^|\\s)(-|[\\d,]+\\.\\d\\d)\\s+(-|[\\d,]+\\.\\d\\d)\\s+(-?[\\d,]+\\.\\d\\d)$");
    /** The reference and transaction type columns that sit before the amounts. */
    private static final Pattern COLUMNS=Pattern.compile("(?:^|\\s+)[A-Z]?\\d{3,}\\s+[A-Za-z][A-Za-z .]*$");
    private static final Pattern TOTALS=Pattern.compile("^[\\d,]+\\.\\d\\d\\s+[\\d,]+\\.\\d\\d$");
    private static final Pattern PERIOD=Pattern.compile("PERIOD OF\\s*:\\s*(\\d{4}-\\d\\d-\\d\\d)\\s+to\\s+(\\d{4}-\\d\\d-\\d\\d)");

    static boolean looksLike(String text){return text.contains("Balance(Rs)")&&PERIOD.matcher(text).find();}

    /** All or nothing: every dated entry must be read and the running balance must join up. */
    static StatementRules.Statement parse(String text){
        List<List<String>> records=new ArrayList<>();List<String> record=null;boolean finished=false;
        for(String raw:text.split("\\r?\\n")){
            String line=raw.trim().replaceAll("\\s+"," ");if(line.isEmpty()||line.matches("Page \\d+ of \\d+"))continue;
            if(!records.isEmpty()&&TOTALS.matcher(line).matches()){finished=true;break;}
            Matcher start=START.matcher(line);
            if(start.matches()){record=new ArrayList<>();records.add(record);}
            if(record!=null)record.add(line);
        }
        if(records.isEmpty()||!finished)throw new IllegalArgumentException("The IOB statement looks incomplete. Nothing was imported.");
        StatementRules.Statement out=new StatementRules.Statement();out.bank="IOB";Long before=null;
        for(int i=records.size()-1;i>=0;i--){
            int serial=records.size()-i;StatementRules.Row row=row(records.get(i),serial);
            long change=row.kind.equals("Income")?row.amount:-row.amount;
            if(before!=null&&row.balance!=before+change)throw unreadable(serial);
            before=row.balance;out.rows.add(row);
        }
        Matcher period=PERIOD.matcher(text);
        if(period.find()){out.from=day(period.group(1),"yyyy-MM-dd");out.to=day(period.group(2),"yyyy-MM-dd");}
        else{out.from=out.rows.get(0).date;out.to=out.rows.get(out.rows.size()-1).date;}
        return out;
    }

    private static StatementRules.Row row(List<String> lines,int serial){
        Matcher start=START.matcher(lines.get(0));start.matches();
        StringBuilder particulars=new StringBuilder();Matcher amounts=null;
        for(int i=0;i<lines.size();i++){
            String line=i==0?(start.group(2)==null?"":start.group(2)):VALUE_DATE.matcher(lines.get(i)).replaceFirst("");
            if(amounts==null){Matcher m=AMOUNTS.matcher(line);if(m.find()){amounts=m;line=COLUMNS.matcher(line.substring(0,m.start())).replaceFirst("");}}
            line=line.trim();if(line.isEmpty())continue;
            if(particulars.length()>0&&!line.startsWith("/")&&particulars.charAt(particulars.length()-1)!='/')particulars.append(' ');
            particulars.append(line);
            if(particulars.length()>600)throw unreadable(serial);
        }
        if(amounts==null||amounts.group(1).equals("-")==amounts.group(2).equals("-"))throw unreadable(serial);
        StatementRules.Row r=new StatementRules.Row();r.serial=serial;r.bank="IOB";r.date=day(start.group(1),"dd-MMM-yy");
        boolean credit=amounts.group(1).equals("-");r.kind=credit?"Income":"Expense";r.amount=paise(amounts.group(credit?2:1));r.balance=paise(amounts.group(3));
        String all=particulars.toString();r.numbers.addAll(StatementRules.numbers(all));
        String[] parts=all.split("/");String title=all;
        if(all.startsWith("UPI/")&&parts.length>3)title=parts[3];else if(all.startsWith("IMPS/")&&parts.length>2)title=parts[2];
        title=title.trim();if(title.isEmpty())title="Bank transaction";
        r.title=title.length()>80?title.substring(0,80):title;
        return r;
    }
    private static long paise(String s){return new BigDecimal(s.replace(",","")).movePointRight(2).longValueExact();}
    /** Noon, because the statement gives no time of day. */
    private static long day(String s,String pattern){
        try{SimpleDateFormat f=new SimpleDateFormat(pattern+" HH",Locale.ENGLISH);f.setLenient(false);return f.parse(s+" 12").getTime();}
        catch(ParseException e){throw new IllegalArgumentException("A date in the statement could not be read.");}
    }
    private static IllegalArgumentException unreadable(int serial){return new IllegalArgumentException("IOB statement entry "+serial+" could not be read safely. Nothing was imported.");}
}
