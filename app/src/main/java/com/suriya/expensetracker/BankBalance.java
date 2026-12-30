package com.suriya.expensetracker;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;
import java.math.BigDecimal;

/** The money in each bank: a figure the user typed once, plus everything recorded for that bank since. */
final class BankBalance {
    private BankBalance(){}
    static final String[] BANKS={"Kotak","IOB"};

    private static SharedPreferences prefs(Context c){return c.getSharedPreferences("profile",Context.MODE_PRIVATE);}

    /** In paise, or null until a figure has been entered. Own transfers count here: they do move the money. */
    static Long of(Context context,Store store,String bank){
        SharedPreferences p=prefs(context);if(!p.contains("balance_"+bank))return null;
        long total=p.getLong("balance_"+bank,0),since=p.getLong("balance_"+bank+"_at",0);
        try(Cursor c=store.getReadableDatabase().rawQuery("SELECT COALESCE(SUM(CASE WHEN kind='Income' THEN amount ELSE -amount END),0) FROM transactions WHERE bank=? AND date>?",new String[]{bank,""+since})){if(c.moveToFirst())total+=c.getLong(0);}
        return total;
    }

    static String show(MainActivity a,long paise){return (paise<0?"−":"")+a.money(Math.abs(paise));}

    static String summary(MainActivity a,Store store){
        StringBuilder out=new StringBuilder();
        for(String bank:BANKS){Long value=of(a,store,bank);if(value==null)continue;if(out.length()>0)out.append(" · ");out.append(bank).append(' ').append(show(a,value));}
        return out.length()==0?"Enter once; payments update them":out.toString();
    }

    /** A field left as it was keeps its starting point; a changed one starts again from now. */
    static void edit(MainActivity a,Store store,Runnable saved){
        LinearLayout box=a.column();box.setPadding(a.dp(22),a.dp(8),a.dp(22),0);
        box.addView(a.text("Type what your bank app shows right now. Later payments and credits are added to it.",13,0xff7b879d));
        EditText[] fields=new EditText[BANKS.length];String[] shown=new String[BANKS.length];
        for(int i=0;i<BANKS.length;i++){
            a.space(box,12);box.addView(a.formLabel(BANKS[i]));
            fields[i]=new EditText(a);fields[i].setHint("0.00");a.styleField(fields[i]);fields[i].setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL|InputType.TYPE_NUMBER_FLAG_SIGNED);
            Long value=of(a,store,BANKS[i]);shown[i]=value==null?"":BigDecimal.valueOf(value,2).toPlainString();fields[i].setText(shown[i]);box.addView(fields[i]);
        }
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle("Bank balances").setView(box).setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();
        dialog.setOnShowListener(x->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            SharedPreferences.Editor editor=prefs(a).edit();long now=System.currentTimeMillis();
            for(int i=0;i<BANKS.length;i++){
                String typed=fields[i].getText().toString().trim().replace(",","");if(typed.equals(shown[i]))continue;
                if(typed.isEmpty()){editor.remove("balance_"+BANKS[i]).remove("balance_"+BANKS[i]+"_at");continue;}
                try{editor.putLong("balance_"+BANKS[i],new BigDecimal(typed).movePointRight(2).longValueExact()).putLong("balance_"+BANKS[i]+"_at",now);}
                catch(Exception e){Toast.makeText(a,"Enter the "+BANKS[i]+" balance with up to 2 decimals.",Toast.LENGTH_LONG).show();return;}
            }
            editor.apply();dialog.dismiss();saved.run();
        }));
        a.showStyled(dialog);
    }
}
