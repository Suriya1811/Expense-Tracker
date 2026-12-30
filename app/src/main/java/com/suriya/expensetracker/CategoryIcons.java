package com.suriya.expensetracker;

import android.content.Context;
import android.graphics.drawable.*;
import android.widget.TextView;
import java.util.Locale;

/** A white icon on a coloured tile for each category. */
final class CategoryIcons {
    private static final int BLUE=0xff2572e0,GREEN=0xff2b9f49,ORANGE=0xffe0760a,INDIGO=0xff5b59d3,TEAL=0xff14919b,GREY=0xff7b7f8a,RED=0xffdb3b36,PINK=0xffd9457a,PURPLE=0xff8e4ec6,BROWN=0xff9c6b3f;
    private static final class Style{final int icon,color;Style(int i,int c){icon=i;color=c;}}

    private static Style find(String category){
        String name=category.toLowerCase(Locale.ROOT);
        switch(name){
            case "food":return new Style(R.drawable.ic_cat_food,ORANGE);case "snacks":return new Style(R.drawable.ic_cat_snacks,PINK);
            case "groceries":return new Style(R.drawable.ic_cat_groceries,GREEN);case "clothes":return new Style(R.drawable.ic_cat_clothes,INDIGO);
            case "transport":return new Style(R.drawable.ic_cat_transport,BLUE);case "bills":return new Style(R.drawable.ic_cat_bills,PURPLE);
            case "shopping":return new Style(R.drawable.ic_cat_shopping,PINK);case "health":return new Style(R.drawable.ic_cat_health,RED);
            case "entertainment":return new Style(R.drawable.ic_cat_entertainment,INDIGO);case "fuel":return new Style(R.drawable.ic_cat_fuel,ORANGE);
            case "salary":case "credit":return new Style(R.drawable.ic_cat_salary,GREEN);case "transfers":return new Style(R.drawable.ic_cat_transfers,BLUE);
            case "home":return new Style(R.drawable.ic_iq_home,TEAL);case "pg rent":return new Style(R.drawable.ic_cat_rent,BROWN);
            case "bike":return new Style(R.drawable.ic_cat_bike,TEAL);case "other":return new Style(R.drawable.ic_cat_other,GREY);
            case "uncategorized":case "unknown":case "all categories":return new Style(R.drawable.ic_cat_unknown,GREY);
        }
        /* Categories the user created: guess from a word in the name, else a tag. */
        if(name.contains("bike"))return new Style(R.drawable.ic_cat_bike,TEAL);if(name.contains("rent")||name.contains("room"))return new Style(R.drawable.ic_cat_rent,BROWN);
        if(name.contains("gift"))return new Style(R.drawable.ic_cat_gift,RED);if(name.contains("travel")||name.contains("trip"))return new Style(R.drawable.ic_cat_travel,BLUE);
        if(name.contains("recharge")||name.contains("mobile"))return new Style(R.drawable.ic_cat_phone,TEAL);if(name.contains("school")||name.contains("educat")||name.contains("course"))return new Style(R.drawable.ic_cat_school,ORANGE);
        if(name.contains("loan")||name.contains("emi"))return new Style(R.drawable.ic_cat_loan,GREY);return new Style(R.drawable.ic_cat_tag,GREY);
    }
    static int color(String category){return find(category).color;}
    static Drawable tile(Context c,String category,int color,int size){
        Drawable glyph=c.getDrawable(find(category).icon).mutate();glyph.setTint(0xffffffff);
        LayerDrawable tile=new LayerDrawable(new Drawable[]{Look.shape(c,color,size>=28?8:6),glyph});int inset=Look.dp(c,size*0.21f);tile.setLayerInset(1,inset,inset,inset,inset);
        tile.setBounds(0,0,Look.dp(c,size),Look.dp(c,size));return tile;
    }
    /** Puts the small tile before the words. */
    static void before(TextView view,String category){
        Context c=view.getContext();view.setCompoundDrawablesRelative(tile(c,category,color(category),22),null,null,null);view.setCompoundDrawablePadding(Look.dp(c,8));
    }
}
