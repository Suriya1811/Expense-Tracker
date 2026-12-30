package com.suriya.expensetracker;

import java.util.*;

public final class TransferRepeatRulesTest {
    private static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);}
    private static long at(int month,int day,int hour,int minute){Calendar c=Calendar.getInstance();c.clear();c.set(2026,month,day,hour,minute);return c.getTimeInMillis();}
    private static TransferRules.Entry e(long id,long amount,boolean in,String bank,String title,long date,boolean timed){return new TransferRules.Entry(id,amount,in,bank,title,date,timed);}
    private static Set<Long> match(TransferRules.Entry... entries){return TransferRules.match(Arrays.asList(entries),"Demo Person");}
    private static RepeatRules.Payment p(String name,long amount,long date){return new RepeatRules.Payment(name,name,amount,date);}
    public static void main(String[] args){
        long noon=at(5,10,12,0),t=at(5,10,23,20);
        check(match(e(1,500,false,"IOB","DEMO PERS",t,true),e(2,500,true,"Kotak","Demo Person S",t+60000,true)).equals(new HashSet<>(Arrays.asList(1L,2L))),"pair");
        check(match(e(1,500,false,"Kotak","Some Shop",t,true),e(2,500,true,"IOB","Other Payer",t,true)).isEmpty(),"no own name");
        check(match(e(1,500,false,"Kotak","Demo Person",t,true),e(2,500,true,"Kotak","Demo Person",t,true)).isEmpty(),"same bank");
        check(match(e(1,500,false,"Kotak","Demo Person",t,true),e(2,600,true,"IOB","Demo Person",t,true)).isEmpty(),"amounts differ");
        check(match(e(1,500,false,"Kotak","Demo Person",at(5,10,8,0),true),e(2,500,true,"IOB","Demo Person",at(5,10,18,0),true)).isEmpty(),"hours apart");
        check(match(e(1,500,false,"Kotak","Demo Person",noon,false),e(2,500,true,"IOB","SMS transaction",at(5,10,18,0),true)).size()==2,"date only, same day");
        check(match(e(1,500,false,"Kotak","Demo Person",t,true),e(2,500,false,"Kotak","Demo Person",t,true),e(3,500,true,"IOB","x",t,true)).size()==2,"one credit, used once");
        check(TransferRules.match(Arrays.asList(e(1,500,false,"Kotak","Demo",t,true),e(2,500,true,"IOB","Demo",t,true)),"").isEmpty(),"no owner");

        long now=at(5,20,10,0);
        List<RepeatRules.Repeat> found=RepeatRules.find(Arrays.asList(p("Rent",800000,at(3,5,9,0)),p("Rent",800000,at(4,6,9,0)),p("Rent",800000,at(5,5,9,0))),now);
        Calendar next=Calendar.getInstance();next.setTimeInMillis(found.get(0).next);
        check(found.size()==1&&next.get(Calendar.MONTH)==6&&next.get(Calendar.DAY_OF_MONTH)==5,"rent");
        check(RepeatRules.find(Arrays.asList(p("Phone",29900,at(4,6,9,0)),p("Phone",29900,at(5,5,9,0))),now).isEmpty(),"two months only");
        List<RepeatRules.Payment> coffee=new ArrayList<>();for(int month=3;month<6;month++)for(int day=1;day<20;day+=2)coffee.add(p("Cafe",2000,at(month,day,9,0)));
        check(RepeatRules.find(coffee,now).isEmpty(),"daily habit");
        check(RepeatRules.find(Arrays.asList(p("Old",5000,at(0,5,9,0)),p("Old",5000,at(1,5,9,0)),p("Old",5000,at(2,5,9,0))),now).isEmpty(),"stopped");
        List<RepeatRules.Payment> shop=new ArrayList<>(Arrays.asList(p("Shop",2200,at(3,5,9,0)),p("Shop",2200,at(4,5,9,0)),p("Shop",2200,at(5,5,9,0))));
        for(int i=1;i<=8;i++)shop.add(p("Shop",5000*i,at(4,i*3,9,0)));
        check(RepeatRules.find(shop,now).isEmpty(),"chance repeat at a busy shop");
        Calendar eve=Calendar.getInstance();eve.clear();eve.set(2026,1,27,21,0);
        check(BillRules.dueTomorrow(28,eve)&&BillRules.dueTomorrow(31,eve)&&!BillRules.dueTomorrow(27,eve),"bill day");
        check(RepeatRules.find(Arrays.asList(p("Tea",2200,at(3,5,9,0)),p("Tea",2200,at(4,5,9,0)),p("Tea",2200,at(5,5,9,0))),now).isEmpty(),"small habit");
        System.out.println("TransferRepeatRulesTest passed");
    }
}
