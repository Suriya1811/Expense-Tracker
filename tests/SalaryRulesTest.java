package com.suriya.expensetracker;
import java.util.*;
import com.suriya.expensetracker.SalaryRules.Credit;
public class SalaryRulesTest {
    static void expect(Object expected,Object actual){if(!Objects.equals(expected,actual))throw new AssertionError(expected+" != "+actual);}
    static long match(long amount,String payer,Credit... credits){return SalaryRules.match(Arrays.asList(credits),amount,payer);}
    public static void main(String[] args){
        Set<String> keys=new HashSet<>(Arrays.asList("salary_mode_2026-11","salary_mode_2027-01","salary_mode_invalid","salary_mode_2026-00"));
        expect(null,SalaryRules.mostRecentPeriod(keys,"2026-10"));expect("2026-11",SalaryRules.mostRecentPeriod(keys,"2026-12"));expect("2027-01",SalaryRules.mostRecentPeriod(keys,"2027-02"));
        expect("neft demo company",SalaryRules.payer("NEFT CITIN12345 Demo Company"));expect("",SalaryRules.payer("SMS transaction"));
        expect(2L,match(5000,"demo company",new Credit(1,5000,false,""),new Credit(2,5000,true,"")));
        expect(1L,match(5000,"demo company",new Credit(1,5000,false,""),new Credit(2,100,false,"")));
        expect(-1L,match(5000,"demo company",new Credit(1,5000,false,""),new Credit(2,5000,false,"")));
        expect(3L,match(5000,"demo company",new Credit(3,5500,false,"demo company")));
        expect(-1L,match(5000,"demo company",new Credit(3,500,false,"demo company")));
        expect(-1L,match(5000,"",new Credit(3,5500,false,"")));
        System.out.println("Salary start and matching checks passed");
    }
}
