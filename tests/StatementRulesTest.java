package com.suriya.expensetracker;
import java.util.*;
import com.suriya.expensetracker.StatementRules.*;

/** Synthetic statement text only; no real account data. */
public class StatementRulesTest {
    static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);}
    static final String TEXT="Account Statement\n01 Nov 2026 - 30 Nov 2026\n- - Opening Balance - - - 1,000.00\n"
        +"1 02 Nov 2026 UPI/Demo Shop/111111111111/UPI UPI-222222222222 20.00 980.00\n"
        +"2 02 Nov 2026 UPI/Demo Shop/333333333333/Paid via\nSuperM\nUPI-444444444444 20.00 960.00\n"
        +"Statement Generated on 01 Dec 2026, 10:00 Page 1 of 2\nSavings Account Transactions\n# Date Description Chq/Ref. No. Withdrawal (Dr.) Deposit (Cr.) Balance\n"
        +"3 05 Nov 2026 CASHBACK EARNED ONBFab129.50 969.50\n"
        +"4 09 Nov 2026 UPI/Demo Person/555555555555/UPI UPI-666666666666 1,500.00 2,469.50\n";
    static Entry entry(long id,long amount,String kind,long date,String bank,String... numbers){Entry e=new Entry(id,amount,kind,date,bank);e.numbers.addAll(Arrays.asList(numbers));return e;}
    static Calendar date(int m,int d){Calendar c=Calendar.getInstance();c.clear();c.set(2026,m-1,d,12,0);return c;}
    static void rejected(String text){try{StatementRules.parse(text);throw new AssertionError("Accepted: "+text);}catch(IllegalArgumentException expected){}}
    public static void main(String[] args){
        Statement s=StatementRules.parse(TEXT);check(s.rows.size()==4,"rows");
        Row first=s.rows.get(0),second=s.rows.get(1),cashback=s.rows.get(2),credit=s.rows.get(3);
        check(first.amount==2000&&first.kind.equals("Expense")&&first.title.equals("Demo Shop"),"debit");
        check(first.numbers.equals(Arrays.asList("111111111111","222222222222")),"both references");
        check(second.numbers.contains("444444444444")&&second.title.equals("Demo Shop"),"wrapped row");
        check(cashback.amount==950&&cashback.kind.equals("Income"),"cashback amount from balance");
        check(credit.amount==150000&&credit.kind.equals("Income"),"thousands separator");
        rejected(TEXT.replace("2,469.50\n","2,400.00\n"));rejected(TEXT.replace("3 05 Nov","7 05 Nov").replace("4 09 Nov","8 09 Nov").replace("969.50\n","\n"));rejected("Not a statement");

        long day=first.date;Map<String,Long> none=new HashMap<>();
        // The reference match wins over order: this SMS belongs to the second row.
        List<Match> m=StatementRules.match(s.rows,Arrays.asList(entry(1,2000,"Expense",day,"Kotak","333333333333")),none);
        check(m.get(0).state==State.NEW&&m.get(1).state==State.SAME_REFERENCE,"reference before amount");
        // One recorded payment cannot hide two statement rows.
        m=StatementRules.match(s.rows,Arrays.asList(entry(2,2000,"Expense",day,"")),none);
        check(m.get(0).state==State.SAME_DAY&&m.get(1).state==State.NEW,"one to one");
        m=StatementRules.match(s.rows,Arrays.asList(entry(3,150000,"Income",date(11,10).getTimeInMillis(),"Kotak")),none);
        check(m.get(3).state==State.NEARBY_DAY,"next day");
        m=StatementRules.match(s.rows,Arrays.asList(entry(4,2000,"Expense",day,"IOB"),entry(5,150000,"Expense",credit.date,"Kotak"),entry(6,950,"Income",date(11,8).getTimeInMillis(),"Kotak")),none);
        for(Match x:m)check(x.state==State.NEW,"other bank, other type and distant date stay separate");
        Map<String,Long> known=new HashMap<>();for(Row r:s.rows)known.put(r.rowKey(),(long)r.serial);
        for(Match x:StatementRules.match(s.rows,new ArrayList<>(),known))check(x.state==State.IMPORTED_BEFORE,"re-import");

        check(StatementReminder.covered(s.from,s.to).equals(Collections.singleton("2026-11")),"whole month covered");
        check(StatementReminder.covered(date(11,5).getTimeInMillis(),date(11,30).getTimeInMillis()).isEmpty(),"part month not covered");
        Set<String> empty=new HashSet<>();
        check(!StatementReminder.due(date(12,1),empty,""),"not on the 1st");
        check(StatementReminder.due(date(12,2),empty,""),"due on the 2nd");
        check(StatementReminder.due(date(12,20),empty,"2026-12-19"),"still due later");
        check(!StatementReminder.due(date(12,2),empty,"2026-12-02"),"once a day");
        check(!StatementReminder.due(date(12,2),Collections.singleton("2026-11"),""),"stops after import");
        System.out.println("Statement parsing, matching and reminder checks passed");
    }
}
