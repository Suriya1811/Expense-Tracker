package com.suriya.expensetracker;
public class KotakNotificationRulesTest {
 static void yes(String t,String b,long amount,String kind,String payee,String account){KotakNotificationRules.Result r=KotakNotificationRules.parse(KotakNotificationRules.PACKAGE,t,b);if(r==null||r.amount!=amount||!r.kind.equals(kind)||!r.payee.equals(payee)||!r.account.equals(account))throw new AssertionError("Expected transaction: "+t);}
 static void no(String pkg,String t,String b){if(KotakNotificationRules.parse(pkg,t,b)!=null)throw new AssertionError("Unexpected transaction: "+t);}
 public static void main(String[] args){
  yes("₹1,037.23 paid to SURYODAY SMALL FINANCE BANK LIMITED","Amount debited from XX7852. Check out details.",103723,"Expense","SURYODAY SMALL FINANCE BANK LIMITED","7852");
  yes("Rs. 22.00 paid to Demo Person","Amount debited from X1234",2200,"Expense","Demo Person","1234");
  yes("₹100.09 received from Demo Person","Amount credited to XX1234",10009,"Income","Demo Person","1234");
  no("other.app","₹22 paid to Demo Person","Amount debited from X1234");
  no(KotakNotificationRules.PACKAGE,"₹22 paid to Demo Person","Payment failed; amount not debited from X1234");
  no(KotakNotificationRules.PACKAGE,"₹22 paid to Demo Person","Your OTP is 1234, amount debited from X1234");
  no(KotakNotificationRules.PACKAGE,"₹22 paid to Demo Person","Amount will be debited from X1234");
  no(KotakNotificationRules.PACKAGE,"₹22 paid to Demo Person","Amount credited to X1234");
  no(KotakNotificationRules.PACKAGE,"Win ₹22 coupon","Amount debited from X1234");
  if(!"1234".equals(KotakNotificationRules.account("Sent Rs.22 from Kotak Bank A/c X1234 to Demo Person")))throw new AssertionError("SMS account");
  System.out.println("Notification parsing checks passed");
 }
}
