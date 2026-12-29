package com.suriya.expensetracker;

public final class NameRulesTest {
    private static void expect(String want,String name){if(!want.equals(NameRules.show(name)))throw new AssertionError(name+" -> "+NameRules.show(name));}
    public static void main(String[] args){
        expect("Demo Shop","DEMO SHOP");expect("Bigbasket","bigbasket");expect("A Person S","A PERSON S");expect("N Kumar","N Kumar");
        expect("SMS Transaction","SMS transaction");expect("DemoPay","DemoPay");expect("Demo Works Pvt. Ltd","DEMO WORKS PVT. LTD");
        expect("demo@upi","demo@upi");expect("AB12CD","AB12CD");expect("Demo-Mart","DEMO-MART");expect("IOB","iob");expect("","");
        System.out.println("NameRulesTest passed");
    }
}
