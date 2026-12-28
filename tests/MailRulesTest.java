package com.suriya.expensetracker;
/** Synthetic names and numbers only. */
public class MailRulesTest {
    static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);}
    public static void main(String[] args){
        String debit="<html><style>p{x:1}</style><body><p>Dear Customer,</p><p>Rs.22.00 has been successfully debited from your Kotak Bank Account ending <b>1234</b><br> on 27-12-26 to Demo Shop under UPI Reference Number (RRN) 123456789012.</p></body></html>";
        MailRules.Result d=MailRules.parse(debit);
        check(d!=null&&d.amount==2200&&d.kind.equals("Expense")&&d.account.equals("1234")&&d.payee.equals("Demo Shop")&&d.reference.equals("123456789012"),"debit");
        MailRules.Result c=MailRules.parse("Rs.2,086.01 has been successfully credited to your Kotak Bank Account ending 1234 on 26-12-26 from DEMO&nbsp;&nbsp;PERSON  S under UPI Reference Number (RRN) 210987654321.");
        check(c!=null&&c.amount==208601&&c.kind.equals("Income")&&c.payee.equals("DEMO PERSON S"),"credit");
        MailRules.Result n=MailRules.parse("<p>Rs. 12500 has been credited to your Kotak Bank a/c XX1234 on 28-NOV-2026 09:15:30 via NEFT transaction from DEMO WORKS PVT. LTD. Your Unique Transaction Reference Number (UTR) is: <b>DEMON26112800001</b>.</p>");
        check(n!=null&&n.amount==1250000&&n.kind.equals("Income")&&n.account.equals("1234")&&n.payee.equals("DEMO WORKS PVT. LTD")&&n.reference.equals("DEMON26112800001")&&n.time==n.day-(2*3600+44*60+30)*1000L,"NEFT credit");
        check(MailRules.parse("Your OTP is 123456")==null,"unrelated mail");
        String auth="mx.google.com;       dkim=pass header.i=@kotak.bank.in header.s=a header.b=x; spf=pass";
        check(MailRules.trusted("Kotak Bank <bankalerts@kotak.bank.in>",auth),"signed by the bank");
        check(!MailRules.trusted("Kotak Bank <bankalerts@kotak.bank.in.example.com>",auth),"look-alike address");
        check(!MailRules.trusted("bankalerts@kotak.bank.in","mx.google.com; dkim=pass header.i=@evilkotak.bank.in; spf=pass"),"look-alike signer");
        check(!MailRules.trusted("bankalerts@kotak.bank.in","mx.google.com; dkim=fail header.i=@kotak.bank.in"),"failed signature");
        check(!MailRules.trusted("bankalerts@kotak.bank.in",null),"no verification");
        System.out.println("Mail alert checks passed");
    }
}
