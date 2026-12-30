package com.suriya.expensetracker;

import java.math.BigDecimal;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;

/** Reads a Kotak account statement CSV. Unlike the PDF it gives the time of each payment. */
final class CsvStatement {
    private CsvStatement(){}

    /** All or nothing: serial numbers, running balance and closing balance must all agree. */
    static StatementRules.Statement parse(String text){
        List<List<String>> table=table(text.startsWith("\uFEFF")?text.substring(1):text);
        int head=-1;for(int i=0;i<table.size()&&head<0;i++)if(table.get(i).contains("Transaction Date")&&table.get(i).contains("Balance"))head=i;
        if(head<0)throw new IllegalArgumentException("This is not a Kotak statement CSV. Nothing was imported.");
        List<String> names=table.get(head);
        int date=names.indexOf("Transaction Date"),description=names.indexOf("Description"),reference=names.indexOf("Chq / Ref No."),amount=names.indexOf("Amount"),balance=names.indexOf("Balance");
        if(reference<0)reference=names.indexOf("Chq /Ref No.");
        if(description<0||reference<0||amount<0)throw new IllegalArgumentException("This CSV has different columns. Nothing was imported.");
        StatementRules.Statement out=new StatementRules.Statement();Long before=null,closing=null;boolean ended=false;
        for(int i=head+1;i<table.size();i++){
            List<String> line=table.get(i);String first=line.isEmpty()?"":line.get(0).trim();
            if(first.startsWith("Closing Balance")){String[] words=first.split("\\s+");closing=paise(words[words.length-1],0);break;}
            if(!first.matches("\\d{1,6}")){ended|=!out.rows.isEmpty();continue;}
            int serial=out.rows.size()+1;
            if(ended||Integer.parseInt(first)!=serial||line.size()<=balance+1)throw unreadable(serial);
            StatementRules.Row row=new StatementRules.Row();row.serial=serial;row.date=time(line.get(date),serial);
            row.amount=paise(line.get(amount),serial);String side=line.get(amount+1).trim().toUpperCase(Locale.ROOT),balanceSide=line.get(balance+1).trim().toUpperCase(Locale.ROOT);
            if(row.amount<=0||!(side.equals("DR")||side.equals("CR"))||!(balanceSide.equals("DR")||balanceSide.equals("CR")))throw unreadable(serial);
            row.kind=side.equals("CR")?"Income":"Expense";row.balance=(balanceSide.equals("DR")?-1:1)*paise(line.get(balance),serial);
            if(before!=null&&row.balance!=before+(side.equals("CR")?row.amount:-row.amount))throw unreadable(serial);
            before=row.balance;
            StatementRules.describe(row,line.get(description).trim(),line.get(reference).trim());
            out.rows.add(row);
        }
        if(out.rows.isEmpty())throw new IllegalArgumentException("No transactions were found in this CSV.");
        if(closing==null||Math.abs(closing)!=Math.abs(before))throw new IllegalArgumentException("The CSV looks incomplete. Nothing was imported.");
        out.from=Long.MAX_VALUE;for(StatementRules.Row row:out.rows){out.from=Math.min(out.from,row.date);out.to=Math.max(out.to,row.date);}
        /* The header's period also covers quiet days at either end. */
        java.util.regex.Matcher period=java.util.regex.Pattern.compile("From (\\d{2}/\\d{2}/\\d{4}) To (\\d{2}/\\d{2}/\\d{4})").matcher(text);
        if(period.find()){out.from=day(period.group(1));out.to=day(period.group(2));}
        return out;
    }

    private static List<List<String>> table(String text){
        List<List<String>> rows=new ArrayList<>();List<String> row=new ArrayList<>();StringBuilder cell=new StringBuilder();boolean quoted=false;
        for(int i=0;i<text.length();i++){
            char c=text.charAt(i);
            if(quoted){if(c!='"')cell.append(c);else if(i+1<text.length()&&text.charAt(i+1)=='"'){cell.append('"');i++;}else quoted=false;}
            else if(c=='"'&&cell.length()==0)quoted=true;
            else if(c==','){row.add(cell.toString());cell.setLength(0);}
            else if(c=='\n'){row.add(cell.toString());cell.setLength(0);rows.add(row);row=new ArrayList<>();}
            else if(c!='\r')cell.append(c);
        }
        if(cell.length()>0||!row.isEmpty()){row.add(cell.toString());rows.add(row);}
        return rows;
    }
    private static long paise(String s,int serial){try{return new BigDecimal(s.trim().replace(",","")).movePointRight(2).longValueExact();}catch(Exception e){throw unreadable(serial);}}
    private static long time(String s,int serial){
        try{SimpleDateFormat f=new SimpleDateFormat("dd-MM-yyyy HH:mm:ss",Locale.US);f.setLenient(false);return f.parse(s.trim()).getTime();}
        catch(ParseException e){throw unreadable(serial);}
    }
    private static long day(String s){
        try{return new SimpleDateFormat("dd/MM/yyyy HH",Locale.US).parse(s+" 12").getTime();}
        catch(ParseException e){throw new IllegalArgumentException("A date in the statement could not be read.");}
    }
    private static IllegalArgumentException unreadable(int serial){return new IllegalArgumentException("Statement row "+serial+" could not be read safely. Nothing was imported.");}
}
