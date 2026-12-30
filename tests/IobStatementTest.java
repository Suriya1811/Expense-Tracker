package com.suriya.expensetracker;
import java.util.*;

/** Synthetic text in the layout of an IOB statement; no real account data. */
public class IobStatementTest {
    static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);}
    static final String TEXT="STATEMENT OF THE ACCOUNT FOR THE PERIOD OF : 2026-01-01 to 2026-12-29\n"
        +"Date) Particulars Type Debit(Rs) Credit(Rs) Balance(Rs)\n"
        +"05-Dec-26 UPI/111111111111/DR/DEMO SHOP S10000001 Transfer 20.00 - 1,480.00\n(05-Dec-26) OWNER/ICI/UPI\n"
        +"04-Dec-26 9999 Transfer 500.00 - 1,500.00\n(04-Dec-26) UPI/222222222222/DR/ DEMO PERSON/IOB/UPI\n"
        +"Page 1 of 2\n"
        +"03-Dec-26 UPI/333333333333/CR/ DEMO S10000003 Transfer - 1,000.00 2,000.00\n(03-Dec-26) /SBI/UPI\n"
        +"02-Jan-26\n(02-Jan-26) Debit card fee-1234 S10000004 Charges 0.50 - 1,000.00\n"
        +"520.50 1,000.00\nEffective available balance as on 29-12-2026 is INR 1,480.00\n";
    static void rejected(String text){try{IobStatement.parse(text);throw new AssertionError("Accepted");}catch(IllegalArgumentException expected){}}
    public static void main(String[] args){
        check(IobStatement.looksLike(TEXT),"recognised");
        StatementRules.Statement s=IobStatement.parse(TEXT);check(s.rows.size()==4&&s.bank.equals("IOB"),"rows");
        StatementRules.Row fee=s.rows.get(0),credit=s.rows.get(1),split=s.rows.get(2),shop=s.rows.get(3);
        check(fee.kind.equals("Expense")&&fee.amount==50&&fee.title.equals("Debit card fee-1234"),"fee: "+fee.title);
        check(credit.kind.equals("Income")&&credit.amount==100000&&credit.title.equals("DEMO"),"credit: "+credit.title);
        check(split.title.equals("DEMO PERSON")&&split.numbers.contains("222222222222"),"particulars on the second line: "+split.title);
        check(shop.title.equals("DEMO SHOP OWNER")&&shop.amount==2000,"wrapped name: "+shop.title);
        check(shop.rowKey().startsWith("row:IOB:"),"own key");
        /* A Kotak entry of the same amount and day is not the IOB payment. */
        StatementRules.Entry other=new StatementRules.Entry(1,2000,"Expense",shop.date,"Kotak"),own=new StatementRules.Entry(2,2000,"Expense",shop.date,"IOB");
        List<StatementRules.Match> m=StatementRules.match(s.rows,Arrays.asList(other,own),new HashMap<>());
        check(m.get(3).entry==own,"same bank only");
        Map<String,Long> known=new HashMap<>();long id=1;for(StatementRules.Row r:s.rows){for(String k:r.keys())known.put(k,id);id++;}
        for(StatementRules.Match again:StatementRules.match(s.rows,new ArrayList<>(),known))check(again.state==StatementRules.State.IMPORTED_BEFORE,"imported before");
        rejected(TEXT.replace("- 1,500.00","- 1,400.00"));
        rejected(TEXT.substring(0,TEXT.indexOf("520.50")));
        System.out.println("IOB statement checks passed");
    }
}
