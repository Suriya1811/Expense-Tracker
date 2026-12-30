package com.suriya.expensetracker;
import java.util.*;

/** Synthetic CSV only; no real account data. */
public class CsvStatementTest {
    static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);}
    static final String CSV=",,Account Statement\nx,,,,Period,From 01/11/2026 To 30/11/2026\n\n"
        +"Sl. No.,Transaction Date,Value Date,Description,Chq /Ref No.,Amount,Dr / Cr,Balance,Dr / Cr\n"
        +"1,02-11-2026 09:15:00,02-11-2026,UPI/Demo Shop/111111111111/UPI,UPI-222222222222,20.00,DR,980.00,CR\n"
        +"2,02-11-2026 18:30:00,02-11-2026,\"UPI/Demo Shop/333333333333/Paid, later\",UPI-444444444444,20.00,DR,960.00,CR\n"
        +"3,09-11-2026 10:00:00,09-11-2026,CASHBACK EARNED,,\"1,500.00\",CR,\"2,460.00\",CR\n"
        +"Closing Balance as on 30/11/2026 INR 2460.00\n\nImportant:\n";
    static void rejected(String text){try{CsvStatement.parse(text);throw new AssertionError("Accepted");}catch(IllegalArgumentException expected){}}
    public static void main(String[] args){
        StatementRules.Statement s=CsvStatement.parse(CSV);check(s.rows.size()==3,"rows");
        StatementRules.Row a=s.rows.get(0),b=s.rows.get(1),c=s.rows.get(2);
        check(a.title.equals("Demo Shop")&&a.amount==2000&&a.kind.equals("Expense"),"debit");
        check(a.numbers.contains("111111111111")&&a.numbers.contains("222222222222"),"numbers");
        check(c.kind.equals("Income")&&c.amount==150000&&c.title.equals("CASHBACK EARNED"),"credit");
        check(b.date-a.date==(9*60+15)*60000L,"time kept");
        /* The same payment read from a PDF has the same identity. */
        String pdf="01 Nov 2026 - 30 Nov 2026\n- - Opening Balance - - - 1,000.00\n1 02 Nov 2026 UPI/Demo Shop/111111111111/UPI UPI-222222222222 20.00 980.00\n";
        check(StatementRules.parse(pdf).rows.get(0).rowKey().equals(a.rowKey()),"same key as PDF");
        /* A payment the PDF dates a day earlier is still the same line; two days is not. */
        for(int days=1;days<=2;days++){
            Map<String,Long> known=new HashMap<>();long id=1;for(StatementRules.Row row:s.rows){known.put(row.rowKey(-days),id);id++;}
            for(StatementRules.Match m:StatementRules.match(s.rows,new ArrayList<>(),known))check((m.state==StatementRules.State.IMPORTED_BEFORE)==(days==1),days+" day apart");
        }
        /* One saved line cannot account for two rows. */
        Map<String,Long> one=new HashMap<>();one.put(a.rowKey(),1L);StatementRules.Row twin=CsvStatement.parse(CSV).rows.get(0);twin.date+=86400000L;
        List<StatementRules.Match> pair=StatementRules.match(Arrays.asList(a,twin),new ArrayList<>(),one);
        check(pair.get(0).state==StatementRules.State.IMPORTED_BEFORE&&pair.get(1).state==StatementRules.State.NEW,"claimed once");
        rejected(CSV.replace("960.00,CR","950.00,CR"));
        rejected(CSV.substring(0,CSV.indexOf("3,09")));
        rejected(CSV.replace("\n2,02-11","\n5,02-11"));
        rejected("a,b,c\n1,2,3\n");
        System.out.println("CSV statement checks passed");
    }
}
