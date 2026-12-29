package com.suriya.expensetracker;

import java.util.*;

/** Shows every payee name in one style. Display only; the stored name is not changed. */
final class NameRules {
    private static final Set<String> KEEP=new HashSet<>(Arrays.asList("ATM","BBPS","EMI","HDFC","ICICI","IMPS","IOB","LIC","NEFT","RTGS","SBI","SMS","UPI"));

    static String show(String name){
        if(name==null)return "";
        StringBuilder out=new StringBuilder(name.length());
        for(String word:name.split("(?<=[ ])|(?=[ ])")){
            String bare=word.replaceAll("[^A-Za-z]","");
            boolean oneCase=bare.equals(bare.toUpperCase(Locale.ROOT))||bare.equals(bare.toLowerCase(Locale.ROOT));
            if(bare.isEmpty()||!oneCase||word.contains("@")||word.matches(".*[0-9].*")){out.append(word);continue;}
            if(KEEP.contains(bare.toUpperCase(Locale.ROOT))){out.append(word.toUpperCase(Locale.ROOT));continue;}
            boolean start=true;
            for(char c:word.toCharArray()){
                out.append(start?Character.toUpperCase(c):Character.toLowerCase(c));
                if(Character.isLetter(c))start=false;else if(c=='.'||c=='-'||c=='/'||c=='&'||c=='(')start=true;
            }
        }
        return out.toString();
    }
}
