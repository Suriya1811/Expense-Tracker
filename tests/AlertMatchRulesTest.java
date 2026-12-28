package com.suriya.expensetracker;
/** Synthetic names only. */
public class AlertMatchRulesTest {
    static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);}
    public static void main(String[] args){
        long minute=60000;
        check(AlertMatchRules.compatible("Expense","Demo Shop","demo  shop",20*minute),"same payee");
        check(!AlertMatchRules.compatible("Expense","Demo Shop","Demo Shop",21*minute),"too late");
        check(!AlertMatchRules.compatible("Expense","Demo Shop","Other Shop",minute),"different payee");
        check(AlertMatchRules.compatible("Expense","Demo Grocery Store A","Demo Grocery Store Anna Nagar",5*minute),"cut-off name");
        check(!AlertMatchRules.compatible("Expense","Demo","Demo Shop",minute),"short prefix");
        check(AlertMatchRules.compatible("Income","","Demo Person",2*minute),"credit without a name");
        check(!AlertMatchRules.compatible("Income","","Demo Person",3*minute),"credit too late");
        String credit="Received Rs.100.09 in your Kotak Bank AC 1234 from A PERSON on 25-11-26.UPI Ref:123456789012";
        check("A PERSON".equals(PayeeParser.extractIncoming(credit)),"credit payee");
        check("1234".equals(KotakNotificationRules.account(credit)),"AC without a slash");
        System.out.println("SMS and notification matching checks passed");
    }
}
