package com.suriya.expensetracker;

import android.app.AlertDialog;
import android.view.View;
import android.widget.*;
import org.json.*;

/** The switch for the evening reminder, and the bills the user wants to be told about. */
final class ReminderPage {
    private final MainActivity a;private final Cells cells;
    ReminderPage(MainActivity activity){a=activity;cells=new Cells(activity);}

    void show(LinearLayout content){
        a.pageHeader(content,"Reminders",null);
        LinearLayout first=cells.card(content,null);
        Switch on=new Switch(a);on.setChecked(Reminders.on(a));on.setContentDescription("Evening reminder");
        cells.row(first,null,"Evening reminder","At 9 PM: payments to sort and bills due tomorrow",on);
        on.setOnCheckedChangeListener((v,checked)->{a.getSharedPreferences("profile",android.content.Context.MODE_PRIVATE).edit().putBoolean(Reminders.ON,checked).apply();
            if(checked&&android.os.Build.VERSION.SDK_INT>=33&&a.checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=android.content.pm.PackageManager.PERMISSION_GRANTED)a.requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},7301);
            Reminders.schedule(a);});
        LinearLayout list=cells.card(content,"My bills");JSONArray bills=Reminders.bills(a);
        for(int i=0;i<bills.length();i++){final int at=i;JSONObject bill=bills.optJSONObject(i);if(bill==null)continue;
            View row=cells.row(list,"Bills",bill.optString("name"),"Day "+bill.optInt("day")+" of every month",null);
            row.setOnClickListener(v->a.showStyled(new AlertDialog.Builder(a).setTitle("Remove "+bill.optString("name")+"?").setNegativeButton("Cancel",null).setPositiveButton("Remove",(d,w)->{JSONArray all=Reminders.bills(a);all.remove(at);Reminders.saveBills(a,all);a.refresh();})));}
        View add=cells.row(list,null,"Add a bill","Rent, recharge, subscription",cells.text("＋",20,Tones.accent(a.isLight())));add.setOnClickListener(v->add());
    }
    private void add(){
        EditText name=new EditText(a);name.setHint("Name, such as Rent");a.styleField(name);EditText day=new EditText(a);day.setHint("Day of month, 1 to 31");day.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);a.styleField(day);
        LinearLayout box=a.column();box.setPadding(a.dp(20),a.dp(8),a.dp(20),0);box.addView(name);a.space(box,10);box.addView(day);
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle("Add a bill").setView(box).setNegativeButton("Cancel",null).setPositiveButton("Add",null).create();
        dialog.setOnShowListener(x->dialog.getButton(-1).setOnClickListener(w->{
            String what=name.getText().toString().trim();int when;try{when=Integer.parseInt(day.getText().toString().trim());}catch(NumberFormatException e){when=0;}
            if(what.isEmpty()||what.length()>40){name.setError("Enter a name");return;}if(when<1||when>31){day.setError("Enter 1 to 31");return;}
            try{JSONArray all=Reminders.bills(a);all.put(new JSONObject().put("name",what).put("day",when));Reminders.saveBills(a,all);}catch(JSONException e){return;}
            dialog.dismiss();a.refresh();
        }));
        a.showStyled(dialog);
    }
}
