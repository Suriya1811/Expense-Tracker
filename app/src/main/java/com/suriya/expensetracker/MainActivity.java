package com.suriya.expensetracker;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Telephony;
import android.view.*;
import android.widget.*;
import java.math.BigDecimal;
import java.text.*;
import java.util.*;
import java.io.*;

public class MainActivity extends Activity {
    Store store; LinearLayout root, list, chartContent; private TextView monthLabel, monthPrevButton, monthNextButton, profileName, salaryInfo, salaryMethod, salaryDetail; private HomeScreen home; private String trackerQuery=""; private boolean trackerAnimate; private Calendar month=Calendar.getInstance(); boolean showingHome=true, trackerPage=false; private android.content.SharedPreferences prefs;
        
    boolean showingPayees=false, scanningPayees=false;
    private String trackerCategory=null; private String trackerBank=null,chartBank=null; private int trackerType=0; private Long trackerDay=null;
    private TextView categoryFilter,typeFilter,dateFilter,bankFilter,trackerFilterToggle; TextView chartBankFilter,overviewMonth,overviewYear;
    private boolean homeFollowLatest=true; private Calendar calendarMonthSeen; private final android.os.Handler monthHandler=new android.os.Handler(android.os.Looper.getMainLooper()); private Runnable monthRollover;
    private LinearLayout trackerFiltersPanel; private boolean trackerFiltersExpanded=false; private View trackerActionsButton; private TextView trackerActionsBadge,trackerMonthButton,trackerYearButton;
    private boolean trackerCalendarView=false; private Long calendarSelectedDay=null; private String calendarSelectionMonth=""; private LinearLayout trackerCalendarSection;
    private boolean widgetAddPending=false, appInitialized=false, lockActivityOpen=false; private DeviceAuthenticator authenticator;
    private BroadcastReceiver screenOffReceiver;
    private final android.os.Handler appearanceHandler=new android.os.Handler(android.os.Looper.getMainLooper()); private boolean appliedLight;
    private final Runnable lockListener=()->lockIfNeeded();
    private final ArrayList<PendingActivityResult> pendingActivityResults=new ArrayList<>();
    private final ArrayList<Integer> pendingPermissionResults=new ArrayList<>();
    private static final class PendingActivityResult {final int request,result;final Intent data;PendingActivityResult(int request,int result,Intent data){this.request=request;this.result=result;this.data=data;}}
    private android.window.OnBackInvokedCallback systemBackCallback;
    private boolean systemBackRegistered=false;
    private static final int SMS_PERMISSION=21, EXPORT=22, PAYEE_SMS_PERMISSION=23, BACKUP_FOLDER=24, BACKUP_RESTORE=25, APP_LOCK=27, STATEMENT=28;
    private MailAccount mail;
    @Override public void onCreate(Bundle b) {
        appliedLight=isLight();setTheme(getResources().getIdentifier(appliedLight?"AppLightTheme":"AppTheme","style",getPackageName()));super.onCreate(b);
        store=new Store(this);if(!getSharedPreferences("profile",MODE_PRIVATE).getBoolean("removed_flower_seat_cover",false)){int moved=store.removeCategory("Flower")+store.removeCategory("Seat Cover");android.util.Log.i("ExpenseTracker","Removed categories, payments moved: "+moved);getSharedPreferences("profile",MODE_PRIVATE).edit().putBoolean("removed_flower_seat_cover",true).apply();}prefs=getSharedPreferences("profile",MODE_PRIVATE);authenticator=new DeviceAuthenticator(this);AppLock.startMonitor(this);
        screenOffReceiver=new BroadcastReceiver(){@Override public void onReceive(Context context,Intent intent){if(Intent.ACTION_SCREEN_OFF.equals(intent.getAction())){authenticator.cancel();if(AppLock.enabled(MainActivity.this))AppLock.ended();}}};
        registerReceiver(screenOffReceiver,new IntentFilter(Intent.ACTION_SCREEN_OFF));
        month.set(Calendar.DAY_OF_MONTH,1);month.set(Calendar.HOUR_OF_DAY,0);month.set(Calendar.MINUTE,0);month.set(Calendar.SECOND,0);month.set(Calendar.MILLISECOND,0);calendarMonthSeen=(Calendar)month.clone();applyWindowTheme();
        if(AppLock.requiresUnlock(this))showLockPlaceholder();else initializeApp();
    }
    void initializeApp(){if(appInitialized)return;appInitialized=true;if(getIntent().getBooleanExtra("show_profile_after_theme",false)){getIntent().removeExtra("show_profile_after_theme");showProfile();}else showHome();consumeWidgetIntent(getIntent());BackupManager.schedule(this);Reminders.schedule(this);if(!prefs.getBoolean("payee_scan_v6_done",false)&&checkSelfPermission(Manifest.permission.READ_SMS)==PackageManager.PERMISSION_GRANTED)runPayeeScan(false);}
    @Override public void onDestroy(){if(screenOffReceiver!=null)unregisterReceiver(screenOffReceiver);if(authenticator!=null)authenticator.cancel();store.close();super.onDestroy();}
    void consumeWidgetIntent(Intent intent){if(intent==null)return;String action=intent.getAction();if(ExpenseWidget.ACTION_ADD.equals(action)){widgetAddPending=true;intent.setAction(null);}else if(ExpenseWidget.ACTION_HOME.equals(action)){if(!showingHome||trackerPage)showHome();intent.setAction(null);}else if(Reminders.ACTION_SORT.equals(action)){month=currentMonth();showQuickSort();intent.setAction(null);}else if(Reminders.ACTION_SUMMARY.equals(action)){month=currentMonth();openSummary();intent.setAction(null);}}
    private Calendar currentMonth(){Calendar now=Calendar.getInstance();now.set(Calendar.DAY_OF_MONTH,1);now.set(Calendar.HOUR_OF_DAY,0);now.set(Calendar.MINUTE,0);now.set(Calendar.SECOND,0);now.set(Calendar.MILLISECOND,0);return now;}
    @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);if(appInitialized&&!AppLock.requiresUnlock(this))consumeWidgetIntent(intent);}
    void showStartupReminders(){if(!isFinishing()&&!isDestroyed())new android.os.Handler().post(()->remindStatementImport());}
    @Override protected void onResume(){super.onResume();if(store!=null&&!MailAccount.address(this).isEmpty())mailAccount().sync(false);AppLock.setLockListener(lockListener);
        if(appliedLight!=isLight()){recreate();return;}scheduleAppearanceChange();
        if(AppLock.requiresUnlock(this)){lockIfNeeded();return;}
        if(!appInitialized)initializeApp();else consumeWidgetIntent(getIntent());
        deliverPendingResults();continueAfterUnlock();
    }
    void lockIfNeeded(){if(AppLock.requiresUnlock(this)&&!lockActivityOpen&&!isFinishing()&&!isDestroyed()){lockActivityOpen=true;startActivityForResult(new Intent(this,LockActivity.class),APP_LOCK);}}
    void deliverPendingResults(){if(!appInitialized||AppLock.requiresUnlock(this))return;ArrayList<PendingActivityResult> activities=new ArrayList<>(pendingActivityResults);pendingActivityResults.clear();for(PendingActivityResult pending:activities)handleActivityResult(pending.request,pending.result,pending.data);ArrayList<Integer> permissions=new ArrayList<>(pendingPermissionResults);pendingPermissionResults.clear();for(int request:permissions)handlePermissionResult(request);}
    void continueAfterUnlock(){syncCalendarMonth();scheduleMonthRollover();BackupManager.checkOnOpen(this);ExpenseWidget.requestUpdate(this);if(maybePromptBackup())return;if(widgetAddPending){widgetAddPending=false;showTracker();getWindow().getDecorView().post(()->{if(!isFinishing()&&!isDestroyed())edit(-1,()->showStartupReminders());});return;}if(showingHome && list!=null)refresh();showStartupReminders();}
    void showLockPlaceholder(){LinearLayout placeholder=column();placeholder.setBackgroundColor(bg(0xfff6f7fb));placeholder.setGravity(Gravity.CENTER);placeholder.addView(bold("Paylog",22,Color.WHITE));setContentView(placeholder);}

    @Override protected void onPause(){AppLock.clearLockListener(lockListener);appearanceHandler.removeCallbacksAndMessages(null);monthHandler.removeCallbacksAndMessages(null);super.onPause();}
    void syncCalendarMonth(){Calendar now=Calendar.getInstance();if(calendarMonthSeen!=null&&MonthRules.changed(calendarMonthSeen,now)){calendarMonthSeen=(Calendar)now.clone();latestOverviewMonth();homeFollowLatest=true;trackerDay=null;updateSalaryCard();}}
    void scheduleMonthRollover(){monthHandler.removeCallbacksAndMessages(null);Calendar next=Calendar.getInstance();next.set(Calendar.HOUR_OF_DAY,0);next.set(Calendar.MINUTE,0);next.set(Calendar.SECOND,0);next.set(Calendar.MILLISECOND,0);next.add(Calendar.DAY_OF_MONTH,1);long delay=Math.max(1000,next.getTimeInMillis()-System.currentTimeMillis());monthRollover=()->{syncCalendarMonth();if(showingHome&&list!=null)refresh();scheduleMonthRollover();};monthHandler.postDelayed(monthRollover,delay);}
    boolean isLight(){return Appearance.isLight(getSharedPreferences("profile",MODE_PRIVATE),Calendar.getInstance());}
    void scheduleAppearanceChange(){appearanceHandler.removeCallbacksAndMessages(null);if(!Appearance.isAutomatic(prefs))return;long delay=Appearance.nextChange(Calendar.getInstance()).getTimeInMillis()-System.currentTimeMillis();appearanceHandler.postDelayed(()->{if(appliedLight!=isLight()){if(!showingHome)getIntent().putExtra("show_profile_after_theme",true);recreate();}else scheduleAppearanceChange();},Math.max(1000,delay));}
    int accentColor(int color){boolean light=isLight();switch(color){case Color.WHITE:return Tones.ink(light);case 0xffbcbcbc:return Tones.muted(light);case 0xff70dba8:return light?0xff248a3d:Tones.INCOME;case 0xffff858c:return light?0xffd70015:Tones.EXPENSE;case 0xff65bceb:return Tones.accent(light);case 0xffb69af5:return light?0xff8944ab:0xffbf5af2;case 0xffe8b76b:return light?0xffc93400:Tones.ORANGE;default:return color;}}
    int bg(int color){boolean light=isLight();switch(color){
        case 0xfff6f7fb:case 0xff000000:return light?0xfff2f2f7:0xff000000;
        case Color.WHITE:case 0xff322c70:return Tones.surface(light);
        case 0xfff3f4fa:case 0xfff5f5fb:case 0xff303030:case 0xff383838:case 0xff423a85:case 0xffefedff:case 0xfff3f1ff:case 0xfff4f2ff:case 0xffe9eafa:case 0xffe9eaf2:case 0xff6656df:return Tones.raised(light);
        case 0xffd0d0d0:return light?Look.NAVY:Tones.accent(light);case 0xff65bceb:return Tones.accent(light);
        default:return color;
    }}
    int fg(int color){if(Color.alpha(color)==0)return color;boolean light=isLight();switch(color){case 0xff12886b:return accentColor(0xff70dba8);case 0xffb64c60:return accentColor(0xffff858c);case 0xff8490a4:case 0xff7f8ba1:case 0xff7b879d:case 0xff65738a:case 0xff53617a:case 0xffc9c5f3:return Tones.muted(light);default:return Tones.ink(light);}}
    void applyWindowTheme(){getWindow().getDecorView().setSystemUiVisibility(isLight()?View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR:0);getWindow().setStatusBarColor(bg(0xfff6f7fb));getWindow().setNavigationBarColor(bg(0xfff6f7fb));}
    int dp(int n){ return (int)(n*getResources().getDisplayMetrics().density+0.5f); }
    class PaletteText extends TextView {
        final int baseColor;
        PaletteText(int color){super(MainActivity.this);baseColor=fg(color);}
        @Override protected void onAttachedToWindow(){super.onAttachedToWindow();int surface=0;View current=this;
            while(current!=null){android.graphics.drawable.Drawable d=current.getBackground();int value=Color.TRANSPARENT;
                if(d instanceof android.graphics.drawable.GradientDrawable){android.content.res.ColorStateList c=((android.graphics.drawable.GradientDrawable)d).getColor();if(c!=null)value=c.getDefaultColor();}
                else if(d instanceof android.graphics.drawable.ColorDrawable)value=((android.graphics.drawable.ColorDrawable)d).getColor();
                if(Color.alpha(value)>0){surface=value;break;}android.view.ViewParent parent=current.getParent();current=parent instanceof View?(View)parent:null;
            }
            int brightness=(Color.red(surface)*299+Color.green(surface)*587+Color.blue(surface)*114)/1000;
            setTextColor(surface==Tones.accent(isLight())?Color.WHITE:isLight()?(Color.alpha(baseColor)==0?0xff000000:baseColor):(Color.alpha(surface)>0&&brightness>130?0xff111111:baseColor));
        }
    }
    TextView text(String s,int size,int color){TextView t=new PaletteText(color);t.setText(s);t.setTextSize(size);t.setTextColor(fg(color));return t;}
    GradientDrawable background(int color,int radius){GradientDrawable d=new GradientDrawable(); d.setColor(bg(color)); d.setCornerRadius(dp(radius>=100?100:radius>=20?22:radius>=16?18:radius>=12?14:radius)); return d;}
    void styleDialog(AlertDialog dialog){Popups.style(this,dialog);}
    void showStyled(AlertDialog dialog){dialog.show();styleDialog(dialog);}
    void showStyled(AlertDialog.Builder builder){showStyled(builder.create());}
    void styleField(EditText field){field.setSingleLine(true);field.setPadding(dp(14),dp(12),dp(14),dp(12));field.setBackground(background(0xfff3f4fa,12));field.setTextColor(fg(0xff1f2a41));field.setHintTextColor(isLight()?0xff777777:0xffb0b0b0);}
    TextView formLabel(String name){TextView label=bold(name,12,0xff65738a);label.setPadding(0,dp(2),0,dp(6));return label;}
    LinearLayout dropdownBox(Spinner spinner){LinearLayout box=new LinearLayout(this);box.setGravity(Gravity.CENTER_VERTICAL);box.setBackground(background(0xfff3f4fa,12));spinner.setPadding(dp(12),0,0,0);spinner.setBackgroundColor(Color.TRANSPARENT);box.addView(spinner,new LinearLayout.LayoutParams(0,dp(49),1));TextView arrow=bold("⌄",19,0xff756bd2);arrow.setGravity(Gravity.CENTER);box.addView(arrow,new LinearLayout.LayoutParams(dp(38),dp(49)));arrow.setOnClickListener(v->spinner.performClick());return box;}
    TextView bold(String s,int size,int color){TextView t=text(s,size,color);t.setTypeface(Fonts.bold(MainActivity.this));return t;}
    void space(LinearLayout parent,int height){View v=new View(this);parent.addView(v,new LinearLayout.LayoutParams(1,dp(height)));}
    LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
    LinearLayout card(int color,int padding){LinearLayout l=column();l.setPadding(dp(padding),dp(padding),dp(padding),dp(padding));l.setBackground(background(color,22));return l;}
    TextView action(String s,int backgroundColor,int foregroundColor){TextView b=pill(s,0xffffffff);b.setBackground(background(0xffd0d0d0,100));return b;}
    TextView pill(String s,int color){TextView b=new TextView(this);b.setText(s);b.setTextSize(16);b.setTypeface(Fonts.semibold(this));b.setTextColor(color);b.setGravity(Gravity.CENTER);b.setPadding(dp(16),dp(12),dp(16),dp(12));return b;}
    TextView accentText(String value,int size,int color,boolean strong){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(accentColor(color));if(strong)t.setTypeface(Fonts.bold(MainActivity.this));return t;}
    TextView accentAction(String value,int color){TextView t=action(value,0,0);t.setBackground(background(color,14));return t;}
    TextView secondaryAction(String value){TextView t=pill(value,Tones.accent(isLight()));t.setBackground(Look.shape(this,isLight()?Look.SOFT:Tones.raised(false),100));return t;}
    TextView backButton(String description){TextView b=bold("‹",28,0xff26324a);b.setGravity(Gravity.CENTER);b.setIncludeFontPadding(false);b.setBackground(background(0xff303030,100));b.setContentDescription(description);return b;}
    Button button(String s){ Button b=new Button(this); b.setText(s); b.setAllCaps(false); return b; }
    String key(Calendar m){return new SimpleDateFormat("yyyy-MM",Locale.US).format(m.getTime());}
    String amt(long n){return String.format(Locale.US,"%d.%02d",n/100,n%100);}
    long parseAmount(String s){if(s.trim().isEmpty())return 0; long n=new BigDecimal(s.trim()).movePointRight(2).longValueExact();if(n<0||n>=100000000000L)throw new IllegalArgumentException();return n;}
    Calendar selectedMonth(){return (Calendar)month.clone();}
    /** A new entry starts on the day or month being looked at, not always on today. */
    long newEntryDate(){
        Calendar now=Calendar.getInstance();Long picked=trackerCalendarView&&calendarSelectedDay!=null?calendarSelectedDay:trackerDay;
        Calendar day=(Calendar)month.clone();
        if(picked!=null){Calendar chosen=Calendar.getInstance();chosen.setTimeInMillis(picked);if(MonthRules.isCurrent(month,chosen))day=chosen;else picked=null;}
        if(picked==null){if(MonthRules.isCurrent(month,now))return now.getTimeInMillis();day.set(Calendar.DAY_OF_MONTH,day.getActualMaximum(Calendar.DAY_OF_MONTH));}
        day.set(Calendar.HOUR_OF_DAY,now.get(Calendar.HOUR_OF_DAY));day.set(Calendar.MINUTE,now.get(Calendar.MINUTE));
        return Math.min(day.getTimeInMillis(),now.getTimeInMillis());
    }
    boolean canGoNextMonth(){return MonthRules.step(monthsWithTransactions(),month,1)!=null;}
    boolean canGoPreviousMonth(){return MonthRules.step(monthsWithTransactions(),month,-1)!=null;}
    void stepMonth(int direction){Calendar selected=MonthRules.step(monthsWithTransactions(),month,direction);if(selected!=null)applyOverviewMonth(selected.get(Calendar.YEAR),selected.get(Calendar.MONTH));}
    void updateMonthNavigation(){
        if(monthPrevButton!=null){boolean enabled=canGoPreviousMonth();monthPrevButton.setEnabled(enabled);monthPrevButton.setAlpha(enabled?1f:0.3f);monthPrevButton.setContentDescription(enabled?"Previous month":"No earlier transactions");}
        if(monthNextButton!=null){boolean enabled=canGoNextMonth();monthNextButton.setEnabled(enabled);monthNextButton.setAlpha(enabled?1f:0.3f);monthNextButton.setContentDescription(enabled?"Next month":"Current month, no later month available");}
    }
    void clampFutureMonth(){Calendar now=Calendar.getInstance();int selected=month.get(Calendar.YEAR)*12+month.get(Calendar.MONTH),current=now.get(Calendar.YEAR)*12+now.get(Calendar.MONTH);if(selected>current){month.setTimeInMillis(now.getTimeInMillis());month.set(Calendar.DAY_OF_MONTH,1);month.set(Calendar.HOUR_OF_DAY,0);month.set(Calendar.MINUTE,0);month.set(Calendar.SECOND,0);month.set(Calendar.MILLISECOND,0);trackerDay=null;}}
    long endOfCurrentMonth(){Calendar end=Calendar.getInstance();end.set(Calendar.DAY_OF_MONTH,1);end.set(Calendar.HOUR_OF_DAY,0);end.set(Calendar.MINUTE,0);end.set(Calendar.SECOND,0);end.set(Calendar.MILLISECOND,0);end.add(Calendar.MONTH,1);return end.getTimeInMillis()-1;}
    // Past months with transactions and the current calendar month are available.
    TreeMap<Integer,TreeSet<Integer>> monthsWithTransactions(){TreeMap<Integer,TreeSet<Integer>> periods=new TreeMap<>();Calendar date=Calendar.getInstance();long lastAllowed=endOfCurrentMonth();try(Cursor c=store.getReadableDatabase().rawQuery("SELECT DISTINCT date FROM transactions WHERE date<=?",new String[]{Long.toString(lastAllowed)})){while(c.moveToNext()){date.setTimeInMillis(c.getLong(0));int year=date.get(Calendar.YEAR),value=date.get(Calendar.MONTH);if(!periods.containsKey(year))periods.put(year,new TreeSet<>());periods.get(year).add(value);}}MonthRules.includeCurrent(periods,Calendar.getInstance());return periods;}
    void applyOverviewMonth(int year,int value){month.clear();month.set(year,value,1,0,0,0);trackerDay=null;homeFollowLatest=MonthRules.isCurrent(month,Calendar.getInstance());refresh();}
    void latestOverviewMonth(){Calendar now=Calendar.getInstance();month.clear();month.set(now.get(Calendar.YEAR),now.get(Calendar.MONTH),1,0,0,0);}
    void chooseOverviewYear(){TreeMap<Integer,TreeSet<Integer>> periods=monthsWithTransactions();if(periods.isEmpty())return;ArrayList<Integer> years=new ArrayList<>(periods.descendingKeySet());String[] labels=new String[years.size()];for(int i=0;i<years.size();i++)labels[i]=years.get(i).toString();aShowChoice("Choose year",labels,years.indexOf(month.get(Calendar.YEAR)),which->{int year=years.get(which);TreeSet<Integer> available=monthsWithTransactions().get(year);if(available!=null&&!available.isEmpty())applyOverviewMonth(year,available.last());});}
    void chooseOverviewMonth(){TreeMap<Integer,TreeSet<Integer>> periods=monthsWithTransactions();int year=month.get(Calendar.YEAR);TreeSet<Integer> available=periods.get(year);if(available==null||available.isEmpty())return;ArrayList<Integer> months=new ArrayList<>(available);String[] labels=new String[months.size()];Calendar date=Calendar.getInstance();for(int i=0;i<months.size();i++){date.set(year,months.get(i),1);labels[i]=new SimpleDateFormat("MMMM",Locale.ENGLISH).format(date.getTime());}aShowChoice("Choose month",labels,months.indexOf(month.get(Calendar.MONTH)),which->applyOverviewMonth(year,months.get(which)));}
    void updateOverviewPeriod(){if(overviewMonth==null||overviewYear==null)return;TreeMap<Integer,TreeSet<Integer>> periods=monthsWithTransactions();boolean hasData=!periods.isEmpty();overviewMonth.setText(new SimpleDateFormat("MMMM",Locale.ENGLISH).format(month.getTime())+(hasData?" ▾":""));overviewYear.setText(new SimpleDateFormat("yyyy",Locale.ENGLISH).format(month.getTime())+(hasData?" ▾":""));overviewMonth.setEnabled(hasData);overviewYear.setEnabled(hasData);overviewMonth.setContentDescription(hasData?"Choose month":"No transactions yet");overviewYear.setContentDescription(hasData?"Choose year":"No transactions yet");}
    void showHome(){summaryTab=false;pageBack=null;pageAgain=null;
        TreeMap<Integer,TreeSet<Integer>> available=monthsWithTransactions();TreeSet<Integer> selectedMonths=available.get(month.get(Calendar.YEAR));if(homeFollowLatest||(!available.isEmpty()&&(selectedMonths==null||!selectedMonths.contains(month.get(Calendar.MONTH))))){latestOverviewMonth();homeFollowLatest=true;}monthPrevButton=null;monthNextButton=null;monthLabel=null;
        showingHome=true;showingPayees=false;trackerPage=false; updateSystemBack(); root=column();root.setBackgroundColor(bg(0xfff6f7fb));root.setOnApplyWindowInsetsListener((v,insets)->{v.setPadding(0,insets.getSystemWindowInsetTop(),0,insets.getSystemWindowInsetBottom());return insets;});setContentView(root);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setClipToPadding(false);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));LinearLayout content=column();content.setPadding(dp(20),dp(18),dp(20),dp(32));scroll.addView(content);
        home=new HomeScreen(this,store);home.build(content);
        list=column();addNavigation(false);refresh();
    }
    String money(long p){ return "₹"+SpendingCalendarRules.indian(p); }
    String whole(long p){ return "₹"+SpendingCalendarRules.whole(p); }
    void refresh(){
        ExpenseWidget.requestUpdate(this);
        if(!showingHome&&pageAgain!=null){pageAgain.run();return;}
        if(!showingHome || list==null)return; clampFutureMonth();updateMonthNavigation(); if(trackerPage){refreshTracker();return;} if(homeFollowLatest)latestOverviewMonth();updateOverviewPeriod(); Calendar end=(Calendar)month.clone(); end.add(Calendar.MONTH,1);
        if(home!=null)home.update(month,chartBank);
    }
    MailAccount mailAccount(){if(mail==null)mail=new MailAccount(this,()->{if(!showingHome&&!showingPayees&&!summaryTab)showProfile();else if(summaryTab)showSummary();});return mail;}
    void showDuplicates(){summaryTab=false;pageBack=null;pageAgain=null;
        showingHome=false;showingPayees=false;trackerPage=false;updateSystemBack();list=null;root=column();root.setBackground(new Wash(this,isLight()));root.setOnApplyWindowInsetsListener((v,insets)->{v.setPadding(0,insets.getSystemWindowInsetTop(),0,insets.getSystemWindowInsetBottom());return insets;});setContentView(root);
        ScrollView scroll=new ScrollView(this);root.addView(scroll,new LinearLayout.LayoutParams(-1,-1));LinearLayout content=column();content.setPadding(dp(16),dp(12),dp(16),dp(24));scroll.addView(content);new DuplicateReview(this,store).show(content,month);Scrolling.page(this,root,"Duplicates",this::showHome);
    }
    /** A page without tabs. It is rebuilt after an edit, and Back returns to where it was opened from. */
    private interface Body{void build(LinearLayout content);}
    private Runnable pageBack,pageAgain;private boolean summaryYear;private String searchText="";
    private void openPage(String title,Runnable back,Runnable again,Body body){
        summaryTab=false;
        showingHome=false;showingPayees=false;trackerPage=false;list=null;pageBack=back;pageAgain=again;updateSystemBack();root=column();root.setBackground(new Wash(this,isLight()));
        ScrollView scroll=new ScrollView(this);root.addView(scroll,new LinearLayout.LayoutParams(-1,-1));LinearLayout content=column();content.setPadding(dp(16),dp(12),dp(16),dp(24));scroll.addView(content);setContentView(root);body.build(content);Scrolling.page(this,root,title,back);
    }
    /** The Summary tab keeps its own month, so looking back does not move Home. */
    private Calendar summaryMonth;private boolean summaryTab;private int summaryAt,summarySection;private String summaryOpen;private ScrollView summaryScroll;
    void openCategories(){summaryMonth=(Calendar)month.clone();summaryYear=false;summarySection=1;summaryOpen=null;summaryAt=0;showSummary();}
    void openSummary(){summaryMonth=(Calendar)month.clone();summaryYear=false;summarySection=0;summaryOpen=null;summaryAt=0;showSummary();}
    void showSummary(){
        if(summaryTab&&summaryScroll!=null)summaryAt=summaryScroll.getScrollY();
        if(summaryMonth==null)summaryMonth=(Calendar)month.clone();
        showingHome=false;showingPayees=false;trackerPage=false;summaryTab=true;list=null;pageBack=null;pageAgain=this::showSummary;updateSystemBack();
        root=column();root.setBackground(new Wash(this,isLight()));setContentView(root);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);root.addView(scroll,new LinearLayout.LayoutParams(-1,-1));summaryScroll=scroll;
        LinearLayout content=column();content.setPadding(dp(16),dp(12),dp(16),dp(12));scroll.addView(content);
        new SummaryPage(this,store).show(content,summaryMonth,summaryYear,summarySection,summaryOpen,new SummaryPage.Actions(){
            public void section(int chosen){summarySection=chosen;summaryAt=0;summaryTab=false;showSummary();}
            public void opened(String category){summaryOpen=category;}
            public void view(boolean year){summaryYear=year;summaryAt=0;summaryTab=false;showSummary();}
            public void step(int by){summaryMonth.add(summaryYear?Calendar.YEAR:Calendar.MONTH,by);Calendar now=Calendar.getInstance();if(summaryMonth.after(now)){summaryMonth=(Calendar)now.clone();summaryMonth.set(Calendar.DAY_OF_MONTH,1);summaryMonth.set(Calendar.HOUR_OF_DAY,0);summaryMonth.set(Calendar.MINUTE,0);summaryMonth.set(Calendar.SECOND,0);summaryMonth.set(Calendar.MILLISECOND,0);}summaryAt=0;summaryTab=false;showSummary();}
            public void month(Calendar chosen){summaryMonth=(Calendar)chosen.clone();summaryYear=false;summaryAt=0;summaryTab=false;showSummary();}
            public void sort(){month=(Calendar)summaryMonth.clone();showQuickSort();}
        });
        addNavigation(false);
        final int at=summaryAt;if(at>0)scroll.post(()->scroll.scrollTo(0,at));
    }
    void showSearch(String query){searchText=query;openPage("Search",this::showTracker,()->showSearch(searchText),content->new SearchPage(this,store).show(content,searchText,typed->searchText=typed));}
    void showCategories(){openPage("Categories",this::showProfile,this::showCategories,content->new CategoryPage(this,store).show(content));}
    void showLoans(){openPage("Lent and borrowed",this::showProfile,this::showLoans,content->new LoanPage(this,store).show(content));}
    void showReminders(){openPage("Reminders",this::showProfile,this::showReminders,content->new ReminderPage(this).show(content));}
    void showQuickSort(){summaryTab=false;pageBack=null;pageAgain=null;
        showingHome=false;showingPayees=false;trackerPage=false;updateSystemBack();list=null;root=column();root.setBackground(new Wash(this,isLight()));root.setOnApplyWindowInsetsListener((v,insets)->{v.setPadding(0,insets.getSystemWindowInsetTop(),0,insets.getSystemWindowInsetBottom());return insets;});setContentView(root);
        ScrollView scroll=new ScrollView(this);root.addView(scroll,new LinearLayout.LayoutParams(-1,-1));LinearLayout content=column();content.setPadding(dp(16),dp(12),dp(16),dp(24));scroll.addView(content);new QuickSort(this,store).show(content,month);Scrolling.page(this,root,"Quick sort",this::showHome);
    }
    android.graphics.drawable.Drawable navigationIcon(String type,int color){return new android.graphics.drawable.Drawable(){
        final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);public void draw(Canvas canvas){
            android.graphics.Rect bounds=getBounds();canvas.save();canvas.translate(bounds.left,bounds.top);canvas.scale(bounds.width()/24f,bounds.height()/24f);
            pen.setColor(color);pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(1.8f);pen.setStrokeCap(Paint.Cap.ROUND);pen.setStrokeJoin(Paint.Join.ROUND);
            android.graphics.Path path=new android.graphics.Path();
            if(type.equals("settings")){
                for(int i=0;i<32;i++){double angle=i*Math.PI/16;float radius=(i%4==1||i%4==2)?9.3f:7.2f;float x=12f+(float)Math.cos(angle)*radius,y=12f+(float)Math.sin(angle)*radius;if(i==0)path.moveTo(x,y);else path.lineTo(x,y);}path.close();canvas.drawPath(path,pen);canvas.drawCircle(12f,12f,2.8f,pen);
            }else if(type.equals("home")){
                path.moveTo(3.5f,10.7f);path.lineTo(12f,3.5f);path.lineTo(20.5f,10.7f);canvas.drawPath(path,pen);
                path.reset();path.moveTo(5.5f,9.5f);path.lineTo(5.5f,19.5f);path.lineTo(18.5f,19.5f);path.lineTo(18.5f,9.5f);canvas.drawPath(path,pen);
                canvas.drawRoundRect(10f,13.5f,14f,19.5f,0.8f,0.8f,pen);
            }else if(type.equals("tracker")){
                for(int i=0;i<3;i++){float y=6f+i*6f;canvas.drawRoundRect(3.5f,y-1.1f,5.7f,y+1.1f,.5f,.5f,pen);canvas.drawLine(9f,y,20.5f,y,pen);}
            }else if(type.equals("profile")){
                canvas.drawCircle(12f,7.4f,3.4f,pen);path.moveTo(5.2f,20f);path.cubicTo(5.2f,16.2f,7.7f,14.4f,12f,14.4f);path.cubicTo(16.3f,14.4f,18.8f,16.2f,18.8f,20f);canvas.drawPath(path,pen);
            }canvas.restore();
        }public void setAlpha(int alpha){pen.setAlpha(alpha);}public void setColorFilter(android.graphics.ColorFilter filter){pen.setColorFilter(filter);}public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}
    };}
    void addNavigation(boolean tracker){
        int open=tracker?1:showingHome?0:summaryTab?2:3;
        NavBar.attach(this,root,open,new Runnable[]{()->{if(!showingHome||trackerPage)showHome();},()->{if(!trackerPage)showTracker();},()->{if(!summaryTab){summaryMonth=null;summaryYear=false;summarySection=0;summaryOpen=null;summaryAt=0;showSummary();}},()->{if(showingHome||showingPayees||summaryTab)showProfile();}});
    }
    TextView trackerButton(String label,boolean primary){TextView b=bold(label,15,Color.WHITE);b.setTypeface(Fonts.semibold(this));b.setGravity(Gravity.CENTER);b.setSingleLine(true);b.setEllipsize(android.text.TextUtils.TruncateAt.END);b.setPadding(dp(8),0,dp(8),0);b.setBackground(background(primary?0xffd0d0d0:0xff303030,100));return b;}
    TextView filterButton(String label){TextView b=trackerButton(label,false);b.setTextSize(12);return b;}
    void updateFilterLabels(){
        if(categoryFilter!=null)categoryFilter.setText((trackerCategory==null?"Category: All":trackerCategory)+"  ▾");
        if(typeFilter!=null)typeFilter.setText((trackerType==1?"Credit":trackerType==2?"Debit":"Type: All")+"  ▾");
        if(dateFilter!=null)dateFilter.setText((trackerDay==null?"Date: All":new SimpleDateFormat("dd MMM yyyy",Locale.ENGLISH).format(new Date(trackerDay)))+"  ▾");
        if(bankFilter!=null)bankFilter.setText("Bank: "+(trackerBank==null?"All":trackerBank.isEmpty()?"Unassigned":trackerBank)+"  ▾");
        int active=(trackerCategory==null?0:1)+(trackerType==0?0:1)+(trackerDay==null?0:1)+(trackerBank==null?0:1);if(trackerFilterToggle!=null){trackerFilterToggle.setText("Filters"+(active>0?" "+active:"")+(trackerFiltersExpanded?" ▴":" ▾"));trackerFilterToggle.setContentDescription("Filters, "+active+" active, "+(trackerFiltersExpanded?"expanded":"collapsed"));}if(trackerActionsButton!=null)trackerActionsButton.setContentDescription("Transaction actions, "+active+" active filters");if(trackerActionsBadge!=null){trackerActionsBadge.setText(Integer.toString(active));trackerActionsBadge.setVisibility(active>0?View.VISIBLE:View.GONE);}
    }
    ArrayList<String> savedBankNames(){ArrayList<String> names=new ArrayList<>();try(Cursor c=store.getReadableDatabase().rawQuery("SELECT DISTINCT bank FROM transactions WHERE bank IS NOT NULL AND bank != '' ORDER BY bank COLLATE NOCASE",null)){while(c.moveToNext())names.add(c.getString(0));}return names;}
    void chooseBankFilter(boolean chart){ArrayList<String> banks=savedBankNames();ArrayList<String> labels=new ArrayList<>();labels.add("All banks");labels.addAll(banks);labels.add("Unassigned");String selected=chart?chartBank:trackerBank;int checked=selected==null?0:selected.isEmpty()?labels.size()-1:labels.indexOf(selected);aShowChoice("Bank",labels.toArray(new String[0]),checked,which->{String value=which==0?null:which==labels.size()-1?"":labels.get(which);if(chart){chartBank=value;if(home!=null)home.update(month,chartBank);}else{trackerBank=value;refreshTracker();}});}
    /** The user's categories, with the two the app manages itself. */
    String[] categoryList(){ArrayList<String> names=new ArrayList<>();names.add("Uncategorized");names.addAll(Categories.list(this));names.add("Unknown");return names.toArray(new String[0]);}
    void chooseCategory(){
        TreeSet<String> names=new TreeSet<>(String.CASE_INSENSITIVE_ORDER);Collections.addAll(names,categoryList());
        try(Cursor c=store.getReadableDatabase().rawQuery("SELECT DISTINCT category FROM transactions WHERE category IS NOT NULL AND category != ''",null)){while(c.moveToNext())names.add(c.getString(0));}
        ArrayList<String> options=new ArrayList<>();options.add("All categories");options.addAll(names);
        aCategoryDialog(options);
    }
    void aCategoryDialog(ArrayList<String> options){String[] labels=options.toArray(new String[0]);aShowChoice("Category",labels,trackerCategory==null?0:Math.max(0,options.indexOf(trackerCategory)),which->{trackerCategory=which==0?null:options.get(which);refreshTracker();});}
    interface FilterChoice{void select(int which);}
    void aShowChoice(String title,String[] options,int checked,FilterChoice onSelect){
        if(title.equals("Choose a category")||title.equals("Category")){showCategoryGrid(title,options,checked,onSelect);return;}
        AlertDialog d=new AlertDialog.Builder(this).setTitle(title).setSingleChoiceItems(options,checked,(dialog,which)->{dialog.dismiss();onSelect.select(which);}).setNegativeButton("Cancel",null).create();showStyled(d);
    }
    void showCategoryGrid(String title,String[] options,int checked,FilterChoice onSelect){
        ArrayList<Integer> order=new ArrayList<>();for(int i=0;i<options.length;i++)order.add(i);
        /* Most used first, the same order as the other category pickers. */
        final java.util.HashMap<String,Integer> used=new java.util.HashMap<>();
        try(Cursor c=store.getReadableDatabase().rawQuery("SELECT category,COUNT(*) FROM transactions GROUP BY category",null)){while(c.moveToNext())if(!c.isNull(0))used.put(c.getString(0),c.getInt(1));}
        Collections.sort(order,(x,y)->{if(options[x].equals("All categories"))return options[y].equals("All categories")?0:-1;if(options[y].equals("All categories"))return 1;int most=Integer.compare(used.getOrDefault(options[y],0),used.getOrDefault(options[x],0));return most!=0?most:String.CASE_INSENSITIVE_ORDER.compare(options[x],options[y]);});
        LinearLayout content=column();content.setPadding(dp(16),dp(6),dp(16),dp(4));ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);
        int maxHeight=Math.min(dp(400),(int)(getResources().getDisplayMetrics().heightPixels*0.45f));content.addView(scroll,new LinearLayout.LayoutParams(-1,maxHeight));LinearLayout rows=column();scroll.addView(rows);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(title).setView(content).setNegativeButton("Cancel",null).create();
        rows.post(()->{
            if(!dialog.isShowing())return;
            int width=rows.getWidth();if(width<=0)return;int slot=width/3;ArrayList<LinearLayout> gridRows=new ArrayList<>();ArrayList<Integer> rowUsage=new ArrayList<>();
            for(int selected:order){
                boolean active=selected==checked;TextView name=accentText(options[selected],13,active?Tones.ON_ACCENT:(isLight()?0xff171717:Color.WHITE),true);
                int span=1;
                int rowIndex=0;while(rowIndex<gridRows.size()&&rowUsage.get(rowIndex)+span>3)rowIndex++;if(rowIndex==gridRows.size()){LinearLayout newRow=new LinearLayout(this);gridRows.add(newRow);rowUsage.add(0);rows.addView(newRow,new LinearLayout.LayoutParams(-1,-2));}LinearLayout row=gridRows.get(rowIndex);rowUsage.set(rowIndex,rowUsage.get(rowIndex)+span);
                LinearLayout chip=new LinearLayout(this);chip.setGravity(Gravity.CENTER_VERTICAL);chip.setPadding(dp(8),0,dp(8),0);chip.setBackground(background(active?0xff65bceb:0xff383838,14));
                View icon=new View(this);icon.setBackground(CategoryIcons.tile(this,options[selected],CategoryIcons.color(options[selected]),22));LinearLayout.LayoutParams iconLp=new LinearLayout.LayoutParams(dp(22),dp(22));iconLp.rightMargin=dp(6);chip.addView(icon,iconLp);
                name.setSingleLine(true);name.setEllipsize(android.text.TextUtils.TruncateAt.END);chip.addView(name,new LinearLayout.LayoutParams(0,-2,1));
                if(active){TextView check=accentText("✓",15,Tones.ON_ACCENT,true);chip.addView(check);}
                chip.setContentDescription(options[selected]+(active?", selected":""));chip.setSelected(active);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(Math.max(1,slot*span-dp(8)),dp(48));lp.setMargins(dp(4),dp(4),dp(4),dp(4));row.addView(chip,lp);chip.setOnClickListener(v->{dialog.dismiss();onSelect.select(selected);});
            }
            LinearLayout.LayoutParams scrollLp=(LinearLayout.LayoutParams)scroll.getLayoutParams();scrollLp.height=Math.min(maxHeight,dp(gridRows.size()*56+8));scroll.setLayoutParams(scrollLp);
        });
        showStyled(dialog);
    }
    void chooseTrackerDate(){
        aShowChoice("Filter by date",new String[]{"All dates", "Choose a date…"},trackerDay==null?0:-1,which->{
            if(which==0){trackerDay=null;refreshTracker();return;}
            Calendar chosen=Calendar.getInstance();if(trackerDay!=null)chosen.setTimeInMillis(trackerDay);else chosen.setTimeInMillis(month.getTimeInMillis());
            DatePickerDialog picker=new DatePickerDialog(this,(v,y,m,d)->{if(y!=month.get(Calendar.YEAR)||m!=month.get(Calendar.MONTH))return;Calendar selected=Calendar.getInstance();selected.clear();selected.set(y,m,d);trackerDay=selected.getTimeInMillis();refreshTracker();},chosen.get(Calendar.YEAR),chosen.get(Calendar.MONTH),chosen.get(Calendar.DAY_OF_MONTH));Calendar rangeStart=(Calendar)month.clone(),rangeEnd=(Calendar)month.clone();rangeEnd.add(Calendar.MONTH,1);picker.getDatePicker().setMinDate(rangeStart.getTimeInMillis());picker.getDatePicker().setMaxDate(Math.min(rangeEnd.getTimeInMillis()-1,endOfCurrentMonth()));showStyled(picker);
        });
    }
    private int lastKind=0;
    void showTracker(){summaryTab=false;pageBack=null;pageAgain=null;
        if(trackerDay!=null){Calendar selectedMonth=Calendar.getInstance();selectedMonth.setTimeInMillis(trackerDay);if(selectedMonth.get(Calendar.YEAR)!=month.get(Calendar.YEAR)||selectedMonth.get(Calendar.MONTH)!=month.get(Calendar.MONTH))trackerDay=null;}
        showingHome=true;showingPayees=false;trackerPage=true;updateSystemBack();root=column();root.setBackgroundColor(bg(0xfff6f7fb));root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(0,i.getSystemWindowInsetTop(),0,i.getSystemWindowInsetBottom());return i;});setContentView(root);
        android.widget.FrameLayout stage=new android.widget.FrameLayout(this);root.addView(stage,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout content=column();content.setPadding(dp(16),0,dp(16),0);stage.addView(content,new android.widget.FrameLayout.LayoutParams(-1,-1));
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);content.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));LinearLayout trackerBody=column();trackerBody.setPadding(0,dp(12),0,0);scroll.addView(trackerBody);
        LinearLayout trackerHeader=new LinearLayout(this);trackerHeader.setGravity(Gravity.CENTER_VERTICAL);TextView trackerTitle=text("Transaction",32,Color.WHITE);trackerTitle.setTypeface(Fonts.display(MainActivity.this));trackerTitle.setLetterSpacing(-0.02f);trackerTitle.setSingleLine(true);trackerTitle.setAutoSizeTextTypeUniformWithConfiguration(22,32,1,android.util.TypedValue.COMPLEX_UNIT_SP);trackerHeader.addView(trackerTitle,new LinearLayout.LayoutParams(0,dp(48),1));
        trackerMonthButton=trackerButton("",false);trackerYearButton=trackerButton("",false);trackerMonthButton.setTextSize(12);trackerYearButton.setTextSize(12);trackerHeader.addView(trackerMonthButton,new LinearLayout.LayoutParams(dp(58),dp(36)));LinearLayout.LayoutParams yearButtonLp=new LinearLayout.LayoutParams(dp(62),dp(36));yearButtonLp.leftMargin=dp(6);trackerHeader.addView(trackerYearButton,yearButtonLp);
        android.widget.FrameLayout actionsButton=new android.widget.FrameLayout(this);actionsButton.setBackground(background(0xff303030,100));actionsButton.setClickable(true);actionsButton.setFocusable(true);ImageView gear=new ImageView(this);gear.setImageDrawable(navigationIcon("settings",Tones.ink(isLight())));gear.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);actionsButton.addView(gear,new android.widget.FrameLayout.LayoutParams(dp(18),dp(18),Gravity.CENTER));trackerActionsBadge=accentText("",10,Tones.ON_ACCENT,true);trackerActionsBadge.setGravity(Gravity.CENTER);trackerActionsBadge.setBackground(background(0xff65bceb,8));trackerActionsBadge.setVisibility(View.GONE);actionsButton.addView(trackerActionsBadge,new android.widget.FrameLayout.LayoutParams(dp(16),dp(16),Gravity.TOP|Gravity.RIGHT));trackerActionsButton=actionsButton;actionsButton.setOnClickListener(v->showTrackerActions());LinearLayout.LayoutParams gearLp=new LinearLayout.LayoutParams(dp(36),dp(36));gearLp.leftMargin=dp(8);trackerHeader.addView(actionsButton,gearLp);
        trackerMonthButton.setOnClickListener(v->chooseOverviewMonth());trackerYearButton.setOnClickListener(v->chooseOverviewYear());trackerBody.addView(trackerHeader);space(trackerBody,12);
        monthPrevButton=null;monthNextButton=null;monthLabel=null;
        EditText search=new EditText(this);search.setHint("Search payee, category or bank");search.setText(trackerQuery);search.setTextSize(15);styleField(search);GradientDrawable field=new GradientDrawable();field.setColor(Tones.surface(isLight()));field.setCornerRadius(dp(12));search.setBackground(field);search.setPadding(dp(12),dp(6),dp(12),dp(6));search.setCompoundDrawablesRelative(magnifier(),null,null,null);search.setCompoundDrawablePadding(dp(8));search.setSingleLine(true);trackerBody.addView(search,new LinearLayout.LayoutParams(-1,dp(44)));space(trackerBody,10);
        search.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence c,int x,int y,int z){}public void onTextChanged(CharSequence c,int x,int y,int z){}public void afterTextChanged(android.text.Editable e){String next=e.toString().trim();if(!next.equals(trackerQuery)){trackerQuery=next;refreshTracker();}}});
        LinearLayout controls=new LinearLayout(this);int[] types={0,2,1};int shown=trackerType==2?1:trackerType==1?2:0;
        controls.addView(Segments.view(this,new String[]{"All","Spent","Received"},shown,lastKind,42,14,at->{trackerType=types[at];showTracker();}),new LinearLayout.LayoutParams(0,-2,1));lastKind=shown;
        TextView calendar=segment("Calendar",trackerCalendarView,Tones.accent(isLight()));
        if(trackerCalendarView){calendar.setBackground(Segments.chosen(this));calendar.setTextColor(0xffffffff);}else{GradientDrawable idle=new GradientDrawable();idle.setColor(Tones.surface(isLight()));idle.setCornerRadius(dp(100));calendar.setBackground(idle);}calendar.setContentDescription("Calendar view"+(trackerCalendarView?", selected":""));LinearLayout.LayoutParams calendarLp=new LinearLayout.LayoutParams(dp(92),dp(42));calendarLp.leftMargin=dp(8);controls.addView(calendar,calendarLp);calendar.setOnClickListener(v->{trackerCalendarView=!trackerCalendarView;showTracker();});trackerBody.addView(controls);space(trackerBody,8);
        trackerFilterToggle=null;categoryFilter=null;typeFilter=null;dateFilter=null;bankFilter=null;
        trackerCalendarSection=column();trackerBody.addView(trackerCalendarSection);list=column();trackerBody.addView(list);
        addNavigation(true);trackerAnimate=true;refresh();trackerAnimate=false;
    }
    private TextView segment(String value,boolean selected,int fill){TextView t=new TextView(this);t.setText(value);t.setTextSize(14);t.setTypeface(selected?Fonts.semibold(this):Fonts.medium(this));t.setTextColor(selected&&fill==Tones.accent(isLight())?0xffffffff:Tones.ink(isLight()));t.setGravity(Gravity.CENTER);t.setSingleLine(true);if(selected){GradientDrawable chosen=new GradientDrawable();chosen.setColor(fill);chosen.setCornerRadius(dp(100));t.setBackground(chosen);if(isLight())t.setElevation(dp(1));}t.setClickable(true);t.setFocusable(true);return t;}
    private android.graphics.drawable.Drawable magnifier(){
        final int size=dp(16);final android.graphics.Paint paint=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);paint.setStyle(android.graphics.Paint.Style.STROKE);paint.setStrokeWidth(dp(2));paint.setStrokeCap(android.graphics.Paint.Cap.ROUND);paint.setColor(Tones.muted(isLight()));
        android.graphics.drawable.Drawable icon=new android.graphics.drawable.Drawable(){
            @Override public void draw(android.graphics.Canvas c){float unit=getBounds().width()/16f;c.drawCircle(getBounds().left+6.5f*unit,getBounds().top+6.5f*unit,5f*unit,paint);c.drawLine(getBounds().left+10.5f*unit,getBounds().top+10.5f*unit,getBounds().left+14.5f*unit,getBounds().top+14.5f*unit,paint);}
            @Override public void setAlpha(int alpha){paint.setAlpha(alpha);}
            @Override public void setColorFilter(android.graphics.ColorFilter filter){paint.setColorFilter(filter);}
            @Override public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}
        };
        icon.setBounds(0,0,size,size);return icon;
    }
    void showTrackerActions(){
        trackerFiltersExpanded=false;LinearLayout body=column();body.setPadding(dp(20),dp(4),dp(20),dp(8));TextView add=secondaryAction("+ Add transaction"),toggle=secondaryAction("Filters ▾");body.addView(add,new LinearLayout.LayoutParams(-1,dp(48)));space(body,8);body.addView(toggle,new LinearLayout.LayoutParams(-1,dp(48)));trackerFilterToggle=toggle;
        LinearLayout filters=column();trackerFiltersPanel=filters;filters.setVisibility(View.GONE);space(filters,8);LinearLayout first=new LinearLayout(this),second=new LinearLayout(this);categoryFilter=filterButton("");typeFilter=filterButton("");dateFilter=filterButton("");bankFilter=filterButton("");first.addView(categoryFilter,new LinearLayout.LayoutParams(0,dp(48),1));LinearLayout.LayoutParams right=new LinearLayout.LayoutParams(0,dp(48),1);right.leftMargin=dp(8);first.addView(typeFilter,right);filters.addView(first);space(filters,8);second.addView(dateFilter,new LinearLayout.LayoutParams(0,dp(48),1));LinearLayout.LayoutParams right2=new LinearLayout.LayoutParams(0,dp(48),1);right2.leftMargin=dp(8);second.addView(bankFilter,right2);filters.addView(second);body.addView(filters);
        ScrollView scroll=new ScrollView(this);scroll.addView(body);AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Transaction actions").setView(scroll).setNegativeButton("Close",null).create();add.setOnClickListener(v->{dialog.dismiss();edit(-1);});toggle.setOnClickListener(v->{trackerFiltersExpanded=!trackerFiltersExpanded;filters.setVisibility(trackerFiltersExpanded?View.VISIBLE:View.GONE);updateFilterLabels();});categoryFilter.setOnClickListener(v->chooseCategory());typeFilter.setOnClickListener(v->aShowChoice("Transaction type",new String[]{"All types","Credit","Debit"},trackerType,which->{trackerType=which;refreshTracker();}));dateFilter.setOnClickListener(v->chooseTrackerDate());bankFilter.setOnClickListener(v->chooseBankFilter(false));dialog.setOnDismissListener(v->{trackerFilterToggle=null;trackerFiltersPanel=null;categoryFilter=null;typeFilter=null;dateFilter=null;bankFilter=null;trackerFiltersExpanded=false;});updateFilterLabels();showStyled(dialog);
    }
    private int trackerPass;
    private static final int FIRST_ROWS=14,NEXT_ROWS=20;
    /** Adds the rows from {@code from} on. A newer list, or leaving the page, stops the earlier one. */
    private void addRows(java.util.List<Runnable> rows,int from,int count,LinearLayout into,int pass){
        if(pass!=trackerPass||into!=list)return;
        int to=Math.min(rows.size(),from+count);for(int i=from;i<to;i++)rows.get(i).run();
        if(to<rows.size())into.postDelayed(()->addRows(rows,to,NEXT_ROWS,into,pass),16);
    }
    void refreshTracker(){
        final java.util.ArrayList<Runnable> pending=new java.util.ArrayList<>();
        updateFilterLabels();if(trackerMonthButton!=null){trackerMonthButton.setText(new SimpleDateFormat("MMM",Locale.ENGLISH).format(month.getTime())+" ▾");trackerMonthButton.setContentDescription("Choose month, "+new SimpleDateFormat("MMMM",Locale.ENGLISH).format(month.getTime()));}if(trackerYearButton!=null){trackerYearButton.setText(new SimpleDateFormat("yyyy",Locale.ENGLISH).format(month.getTime())+" ▾");trackerYearButton.setContentDescription("Choose year, "+new SimpleDateFormat("yyyy",Locale.ENGLISH).format(month.getTime()));}Calendar end=(Calendar)month.clone();end.add(Calendar.MONTH,1);list.removeAllViews();
        if(trackerCalendarSection!=null){trackerCalendarSection.removeAllViews();if(trackerCalendarView)renderSpendingCalendar(end);}
        Calendar nextDay=null;if(trackerDay!=null){nextDay=Calendar.getInstance();nextDay.setTimeInMillis(trackerDay);nextDay.add(Calendar.DAY_OF_MONTH,1);}long until=nextDay==null?0:nextDay.getTimeInMillis();Long chosenDay=trackerCalendarView?calendarSelectedDay:null;long chosenEnd=0;if(chosenDay!=null){Calendar after=Calendar.getInstance();after.setTimeInMillis(chosenDay);after.add(Calendar.DAY_OF_MONTH,1);chosenEnd=after.getTimeInMillis();}boolean monthHasTransactions=false;SalarySettings monthSalary=new SalarySettings(this,store);String monthSalaryKey=SalarySettings.period(month);long salaryTransaction=monthSalary.linkedId(monthSalaryKey);TrackerRows rows=new TrackerRows(this,store);Set<Long> own=Transfers.ids(this,store);rows.own=own;String query=trackerQuery.toLowerCase(Locale.ROOT);
        try(Cursor c=store.getReadableDatabase().rawQuery("SELECT _id,amount,kind,category,title,date,review,bank,note FROM transactions WHERE date>=? AND date<? ORDER BY date DESC,_id DESC",new String[]{""+month.getTimeInMillis(),""+end.getTimeInMillis()})){
            while(c.moveToNext()){
                monthHasTransactions=true;long id=c.getLong(0),amount=c.getLong(1),transactionDate=c.getLong(5);boolean in=c.getString(2).equals("Income");
                String bank=c.getString(7);if(trackerBank!=null&&!trackerBank.equals(bank))continue;
                if((trackerType==1&&!in)||(trackerType==2&&in)||(trackerCategory!=null&&(in||!trackerCategory.equalsIgnoreCase(c.getString(3))))||(trackerDay!=null&&(transactionDate<trackerDay||transactionDate>=until))||(trackerCalendarView&&(chosenDay==null||transactionDate<chosenDay||transactionDate>=chosenEnd)))continue;
                if(!query.isEmpty()&&!(c.getString(4)+" "+c.getString(3)+" "+bank+" "+c.getString(8)).toLowerCase(Locale.ROOT).contains(query))continue;
                String detail=(own.contains(id)?"Own transfer":in?(id==salaryTransaction?"Salary":"Credit"):c.getString(3))+(new SimpleDateFormat("HH:mm",Locale.US).format(new Date(transactionDate)).equals("12:00")?"":" · "+new SimpleDateFormat("h:mm a",Locale.ENGLISH).format(new Date(transactionDate)))+(bank.isEmpty()?"":" · "+bank);
                final String memo=c.getString(8),title=c.getString(4);final LinearLayout into=list;final boolean animate=trackerAnimate;
                pending.add(()->{rows.note=memo;rows.add(into,id,amount,in,detail,title,transactionDate,animate);});
            }
        }

        /* Opening the page draws a screenful at once and the rest just after. A rebuild after an edit draws everything, so the scroll position holds. */
        addRows(pending,0,trackerAnimate?FIRST_ROWS:pending.size(),list,++trackerPass);
        if(!trackerQuery.isEmpty()){TextView all=secondaryAction("Search all months");all.setOnClickListener(v->showSearch(trackerQuery));LinearLayout.LayoutParams at=new LinearLayout.LayoutParams(-1,dp(44));at.bottomMargin=dp(8);list.addView(all,0,at);}
        boolean filtered=trackerCategory!=null||trackerType!=0||trackerDay!=null||trackerBank!=null||!trackerQuery.isEmpty();if(trackerCalendarView&&chosenDay==null){LinearLayout empty=card(Color.WHITE,18);empty.addView(bold("Select a date",15,0xff27334a));space(empty,5);empty.addView(text("Tap a day to see its transactions.",12,0xff8490a4));list.addView(empty);}else if(list.getChildCount()==(trackerQuery.isEmpty()?0:1)||(!monthHasTransactions&&!filtered&&!trackerCalendarView)){LinearLayout empty=card(Color.WHITE,18);empty.addView(bold(trackerCalendarView?(filtered?"No matching transactions":"No transactions on this date"):(filtered?"No matching transactions":"No transactions yet for this month"),15,0xff27334a));space(empty,6);empty.addView(text(trackerCalendarView?(filtered?"Try changing your filters.":"Choose another day or add a transaction in List view."):(filtered?"Try changing a filter or the selected month.":"Add one or import your bank SMS."),13,0xff8490a4));list.addView(empty);}
    }
    void renderSpendingCalendar(Calendar end){
        String period=key(month);if(!period.equals(calendarSelectionMonth)){calendarSelectionMonth=period;calendarSelectedDay=null;Calendar now=Calendar.getInstance();if(MonthRules.isCurrent(month,now)){now.set(Calendar.HOUR_OF_DAY,0);now.set(Calendar.MINUTE,0);now.set(Calendar.SECOND,0);now.set(Calendar.MILLISECOND,0);calendarSelectedDay=now.getTimeInMillis();}}
        long[] dayTotals=new long[32];try(Cursor c=store.getReadableDatabase().rawQuery("SELECT amount,kind,category,date,bank FROM transactions WHERE date>=? AND date<?"+Transfers.skip(Transfers.ids(this,store)),new String[]{Long.toString(month.getTimeInMillis()),Long.toString(end.getTimeInMillis())})){
            while(c.moveToNext()){long when=c.getLong(3);long filterEnd=0;if(trackerDay!=null){Calendar next=Calendar.getInstance();next.setTimeInMillis(trackerDay);next.add(Calendar.DAY_OF_MONTH,1);filterEnd=next.getTimeInMillis();}if(!SpendingCalendarRules.includeDebit(c.getString(1),c.getString(2),c.getString(4),when,trackerType,trackerCategory,trackerBank,trackerDay,filterEnd))continue;Calendar day=Calendar.getInstance();day.setTimeInMillis(when);dayTotals[day.get(Calendar.DAY_OF_MONTH)]+=c.getLong(0);}
        }
        LinearLayout card=card(Color.WHITE,12);LinearLayout weekdays=new LinearLayout(this);String[] labels={"Mon","Tue","Wed","Thu","Fri","Sat","Sun"};for(String label:labels){TextView heading=text(label,10,0xff8490a4);heading.setGravity(Gravity.CENTER);weekdays.addView(heading,new LinearLayout.LayoutParams(0,dp(27),1));}card.addView(weekdays);space(card,3);
        Calendar first=(Calendar)month.clone();first.set(Calendar.DAY_OF_MONTH,1);int offset=SpendingCalendarRules.mondayOffset(first),days=first.getActualMaximum(Calendar.DAY_OF_MONTH),cells=((offset+days+6)/7)*7;Calendar today=Calendar.getInstance();int rowCount=cells/7;
        for(int week=0;week<rowCount;week++){LinearLayout row=new LinearLayout(this);for(int weekday=0;weekday<7;weekday++){int number=week*7+weekday-offset+1;LinearLayout.LayoutParams cellLp=new LinearLayout.LayoutParams(0,dp(51),1);cellLp.setMargins(dp(1),dp(2),dp(1),dp(2));if(number<1||number>days){row.addView(new View(this),cellLp);continue;}
            Calendar day=(Calendar)first.clone();day.set(Calendar.DAY_OF_MONTH,number);long dayTime=day.getTimeInMillis();boolean future=SpendingCalendarRules.isFuture(day,today);if(future&&calendarSelectedDay!=null&&calendarSelectedDay==dayTime)calendarSelectedDay=null;boolean selected=calendarSelectedDay!=null&&calendarSelectedDay==dayTime;boolean isToday=day.get(Calendar.YEAR)==today.get(Calendar.YEAR)&&day.get(Calendar.DAY_OF_YEAR)==today.get(Calendar.DAY_OF_YEAR);LinearLayout cell=column();cell.setGravity(Gravity.CENTER);if(selected)cell.setBackground(background(0xffd0d0d0,12));else if(isToday){GradientDrawable outline=background(Color.TRANSPARENT,12);outline.setStroke(dp(1),isLight()?0xff777777:0xff9a9a9a);cell.setBackground(outline);}TextView dayNumber=accentText(Integer.toString(number),13,selected?Tones.ON_ACCENT:(future?(isLight()?0xffa5a5a5:0xff626262):(isLight()?0xff171717:Color.WHITE)),true);dayNumber.setGravity(Gravity.CENTER);cell.addView(dayNumber);TextView amount=accentText(!future&&dayTotals[number]>0?SpendingCalendarRules.amount(dayTotals[number]):"",10,selected?Tones.ON_ACCENT:(isLight()?0xff555555:0xffbdbdbd),false);amount.setGravity(Gravity.CENTER);amount.setSingleLine(true);amount.setAutoSizeTextTypeUniformWithConfiguration(8,10,1,android.util.TypedValue.COMPLEX_UNIT_SP);cell.addView(amount,new LinearLayout.LayoutParams(-1,dp(16)));cell.setContentDescription(new SimpleDateFormat("dd MMMM yyyy",Locale.ENGLISH).format(day.getTime())+(future?", unavailable":dayTotals[number]>0?", spending "+money(dayTotals[number]):", no spending")+(selected?", selected":""));if(!future)cell.setOnClickListener(v->{calendarSelectedDay=dayTime;refreshTracker();});else cell.setEnabled(false);row.addView(cell,cellLp);
        }card.addView(row);}trackerCalendarSection.addView(card);space(trackerCalendarSection,12);
        if(calendarSelectedDay!=null){Calendar chosen=Calendar.getInstance();chosen.setTimeInMillis(calendarSelectedDay);LinearLayout heading=new LinearLayout(this);heading.setGravity(Gravity.CENTER_VERTICAL);heading.addView(bold(new SimpleDateFormat("d MMMM yyyy",Locale.ENGLISH).format(chosen.getTime()),16,0xff202b40),new LinearLayout.LayoutParams(0,-2,1));heading.addView(text("Debit  "+money(dayTotals[chosen.get(Calendar.DAY_OF_MONTH)]),12,0xff8490a4));trackerCalendarSection.addView(heading);space(trackerCalendarSection,10);}
    }
    static class PayeeItem {String name,category;int count;PayeeItem(String n){name=n;}}
    void showPayees(){summaryTab=false;pageBack=null;pageAgain=null;showingHome=false;showingPayees=true;updateSystemBack();list=null;root=column();root.setBackground(new Wash(this,isLight()));root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(0,i.getSystemWindowInsetTop(),0,i.getSystemWindowInsetBottom());return i;});setContentView(root);ScrollView scroll=new ScrollView(this);root.addView(scroll);LinearLayout content=column();content.setPadding(dp(16),dp(12),dp(16),dp(24));scroll.addView(content);pageHeader(content,"Regular payees",this::showProfile);Scrolling.page(this,root,"Regular payees",this::showProfile);content.addView(text("Save a category for a payee. Matching future debits use it automatically.",14,0xff7b879d));space(content,18);TextView add=action("+ Add payee",0xff6656df,Color.WHITE);content.addView(add,new LinearLayout.LayoutParams(-1,dp(48)));add.setOnClickListener(v->editPayee(null,null));space(content,14);
        LinkedHashMap<String,PayeeItem> items=new LinkedHashMap<>();try(Cursor c=store.getReadableDatabase().rawQuery("SELECT title,COUNT(*) FROM transactions WHERE kind='Expense' AND title!='SMS transaction' GROUP BY title ORDER BY COUNT(*) DESC,title",null)){while(c.moveToNext()){String name=c.getString(0),key=PayeeParser.normalize(name);if(key.isEmpty())continue;PayeeItem item=items.get(key);if(item==null){item=new PayeeItem(name);items.put(key,item);}item.count+=c.getInt(1);}}
        try(Cursor c=store.getReadableDatabase().rawQuery("SELECT name,category FROM payee_rules ORDER BY name COLLATE NOCASE",null)){while(c.moveToNext()){String name=c.getString(0),key=PayeeParser.normalize(name);PayeeItem item=items.get(key);if(item==null){item=new PayeeItem(name);items.put(key,item);}item.category=c.getString(1);}}
        if(items.isEmpty()){LinearLayout empty=card(Color.WHITE,18);empty.addView(bold("No payees yet",16,0xff27334a));space(empty,6);empty.addView(text("Add a payee to create a rule.",13,0xff8490a4));space(content,12);content.addView(empty);return;}
        LinearLayout rows=group(content,null);
        for(PayeeItem item:items.values()){String shown=NameRules.show(item.name);row(rows,disc(shown,14),36,shown,(item.category==null?"No category rule":item.category)+" · "+item.count+" debit"+(item.count==1?"":"s"),()->editPayee(item.name,item.category));}
    }
    void editPayee(String existingName,String oldCategory){final String[] categories=categoryList();LinearLayout form=column();form.setPadding(dp(24),dp(6),dp(24),0);EditText name=new EditText(this);name.setHint("Payee name as shown in SMS");styleField(name);if(existingName!=null){name.setText(existingName);name.setEnabled(false);}form.addView(name);space(form,12);int index=Arrays.asList(categories).indexOf(oldCategory);final int[] selectedCategory={Math.max(index,0)};TextView category=secondaryAction(categories[selectedCategory[0]]+"  ▾");CategoryIcons.before(category,categories[selectedCategory[0]]);category.setGravity(Gravity.LEFT|Gravity.CENTER_VERTICAL);form.addView(category,new LinearLayout.LayoutParams(-1,dp(49)));category.setOnClickListener(v->aShowChoice("Choose a category",categories,selectedCategory[0],which->{selectedCategory[0]=which;category.setText(categories[which]+"  ▾");CategoryIcons.before(category,categories[which]);}));space(form,10);EditText custom=new EditText(this);custom.setHint("Custom category (optional)");styleField(custom);if(oldCategory!=null&&index<0)custom.setText(oldCategory);form.addView(custom);space(form,8);form.addView(text("Existing uncategorized debits for this exact payee will also be categorized.",12,0xff7b879d));AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle(existingName==null?"Add payee rule":"Payee category").setView(form).setNegativeButton("Cancel",null).setPositiveButton("Save",null);if(oldCategory!=null)b.setNeutralButton("Remove rule",(d,w)->{store.removeRule(existingName);showPayees();});AlertDialog dialog=b.create();dialog.setOnShowListener(x->dialog.getButton(-1).setOnClickListener(v->{String n=name.getText().toString().trim();String categoryName=custom.getText().toString().trim();if(categoryName.isEmpty())categoryName=categories[selectedCategory[0]];if(n.isEmpty()){name.setError("Enter the payee name");return;}if(categoryName.equalsIgnoreCase("Uncategorized")){Toast.makeText(this,"Choose a category",Toast.LENGTH_SHORT).show();return;}store.saveRule(n,categoryName);int updated=store.categorizeUncategorized(n,categoryName);dialog.dismiss();showPayees();Toast.makeText(this,"Rule saved • "+updated+" existing debits categorized",Toast.LENGTH_LONG).show();}));showStyled(dialog);}
    void runPayeeScan(boolean manual){if(scanningPayees){if(manual)Toast.makeText(this,"A scan is already in progress",Toast.LENGTH_SHORT).show();return;}scanningPayees=true;if(manual)Toast.makeText(this,"Scanning past SMS…",Toast.LENGTH_SHORT).show();Context context=getApplicationContext();new Thread(()->{int count=0;boolean success=true;try(Store backgroundStore=new Store(context)){count=backgroundStore.recoverPayees(context);}catch(Exception e){success=false;}final int found=count;final boolean ok=success;runOnUiThread(()->{scanningPayees=false;if(ok)prefs.edit().putBoolean("payee_scan_v6_done",true).apply();if(isFinishing()||isDestroyed())return;if(showingPayees)showPayees();else refresh();if(manual||found>0)Toast.makeText(this,ok?"Payees found for "+found+" existing transactions":"Could not scan SMS. Check permission and try again.",Toast.LENGTH_LONG).show();});}).start();}
    void showProfile(){summaryTab=false;pageBack=null;pageAgain=null;
        showingHome=false;showingPayees=false;trackerPage=false;updateSystemBack();list=null;
        root=column();root.setBackgroundColor(bg(0xfff6f7fb));
        root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(0,i.getSystemWindowInsetTop(),0,i.getSystemWindowInsetBottom());return i;});setContentView(root);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout content=column();content.setPadding(dp(16),dp(12),dp(16),dp(12));scroll.addView(content);
        content.addView(largeTitle("Profile"));space(content,12);
        header(content);

        String address=MailAccount.address(this);
        LinearLayout tiles=new LinearLayout(this);space(content,12);content.addView(tiles,new LinearLayout.LayoutParams(-1,-2));
        tile(tiles,R.drawable.ic_iq_mail,"Sync Gmail",()->{if(address.isEmpty())mailAccount().connect();else mailAccount().sync(true);});
        tile(tiles,R.drawable.ic_row_sms,"Import SMS",this::scanSms);
        tile(tiles,R.drawable.ic_iq_docs,"Statement",this::chooseStatement);
        String checkedAt=MailAccount.lastCheckedText(this);if(checkedAt!=null){TextView note=new TextView(this);note.setText(checkedAt);note.setTextSize(12);note.setTextColor(Tones.muted(isLight()));note.setGravity(Gravity.CENTER);space(content,8);content.addView(note,new LinearLayout.LayoutParams(-1,-2));}

        LinearLayout sources=group(content,"Bank sources");
        row(sources,R.drawable.ic_iq_mail,0xff2572e0,"Gmail",address.isEmpty()?"Not connected":address,()->{if(address.isEmpty())mailAccount().connect();else menu("Gmail",new String[]{"Disconnect"},which->mailAccount().disconnect());});
        TextView[] secretRow=new TextView[1];secretRow[0]=row(sources,R.drawable.ic_iq_key,0xff7b7f8a,"Statement password",SavedPassword.exists(this)?"Saved on this phone":"Not saved",()->editStatementPassword(secretRow[0]));

        LinearLayout money=group(content,"Money");
        salaryMethod=row(money,R.drawable.ic_iq_wallet,0xff2b9f49,"Monthly salary","",()->new SalaryPage(this,store).edit(()->updateSalaryCard()));
        salaryDetail=text("",13,0xff7b879d);((LinearLayout)salaryMethod.getParent()).addView(salaryDetail);updateSalaryCard();
        TextView[] balances={null};balances[0]=row(money,R.drawable.ic_row_rupee,0xff1f6fd1,"Bank balances",BankBalance.summary(this,store),()->BankBalance.edit(this,store,()->balances[0].setText(BankBalance.summary(this,store))));
        row(money,R.drawable.ic_iq_layers,0xffd9467c,"Categories","Add or delete categories",this::showCategories);
        row(money,R.drawable.ic_iq_people,0xff5b59d3,"Regular payees","Categorize familiar payments",this::showPayees);
        long owed=LoanPage.total(store,"get"),owing=LoanPage.total(store,"give");
        row(money,R.drawable.ic_iq_wallet,0xff14919b,"Lent and borrowed",owed==0&&owing==0?"Nothing open":money(owed)+" to get · "+money(owing)+" to give",this::showLoans);

        LinearLayout app=group(content,"App");
        row(app,R.drawable.ic_iq_settings,0xff14919b,"Appearance",Appearance.label(prefs),()->aShowChoice("Appearance",new String[]{"Dark mode","Light mode","Automatic"},Appearance.selection(prefs),which->{if(which!=Appearance.selection(prefs)){prefs.edit().putString("appearance_mode",which==2?"automatic":which==1?"light":"dark").putBoolean("light_mode",which==1).apply();getIntent().putExtra("show_profile_after_theme",true);recreate();}}));
        TextView[] lockRow=new TextView[1];lockRow[0]=row(app,R.drawable.ic_iq_lock,0xffe0760a,"App lock",AppLock.enabled(this)?"On · Locks when the phone screen turns off":"Off · Use fingerprint, face or phone screen lock",()->changeAppLock(lockRow[0],new TextView(this)));

        row(app,R.drawable.ic_row_bell,0xffdb3b36,"Reminders",Reminders.on(this)?"On · 9 PM every day":"Off",this::showReminders);

        LinearLayout data=group(content,"Data");
        boolean chosen=BackupManager.tree(this)!=null;
        String backupState=!chosen?"Choose a folder to start":(BackupManager.prefs(this).getBoolean(BackupManager.ARMED,false)?"Daily backup is on":"Backup setup needs attention");
        if(chosen){String folderName;try{folderName=android.provider.DocumentsContract.getTreeDocumentId(BackupManager.tree(this));int sep=folderName.lastIndexOf(':');if(sep>=0)folderName=folderName.substring(sep+1);}catch(Exception ignored){folderName="Selected folder";}backupState+=" · "+folderName;}
        row(data,R.drawable.ic_row_cloud,0xff2572e0,"Backup",backupState,()->menu("Backup",new String[]{chosen?"Change backup folder":"Choose backup folder","Import backup"},which->{if(which==0)chooseBackupFolder();else importBackup();}));
        TextView storageDetail=text("",12,0xff7b879d);TextView[] storageRow=new TextView[1];
        storageRow[0]=row(data,R.drawable.ic_iq_layers,0xff7b7f8a,"Storage","Calculating…",()->showStyled(new AlertDialog.Builder(this).setTitle("Storage · "+storageRow[0].getText()).setMessage(storageDetail.getText()+"\n\nDatabase: "+getDatabasePath("expenses.db").getAbsolutePath()+"\nPrivate app storage; ordinary file managers cannot open it.").setPositiveButton("OK",null)));
        loadStorageUsage(storageRow[0],storageDetail);
        addNavigation(false);
    }
    /** A titled card that holds rows. */
    private LinearLayout group(LinearLayout content,String title){
        space(content,title==null?12:20);
        if(title!=null){TextView heading=text(title,13,0xff7b879d);heading.setTypeface(Fonts.medium(this));heading.setPadding(dp(16),0,0,dp(8));content.addView(heading);}
        LinearLayout box=column();box.setBackground(Look.shape(this,Tones.surface(isLight()),Look.CARD));box.setClipToOutline(true);content.addView(box);return box;
    }
    private void hairline(LinearLayout group,int inset){
        if(group.getChildCount()==0)return;View line=new View(this);line.setBackgroundColor(Tones.line(isLight()));LinearLayout.LayoutParams thin=new LinearLayout.LayoutParams(-1,Math.max(1,dp(1)*2/3));thin.leftMargin=dp(inset);group.addView(line,thin);
    }
    /** One setting: title, its current state, and the whole row is the button. Returns the state line. */
    private TextView row(LinearLayout group,int glyph,int tint,String title,String state,Runnable open){
        ImageView mark=new ImageView(this);mark.setImageResource(glyph);mark.setImageTintList(android.content.res.ColorStateList.valueOf(0xffffffff));mark.setPadding(dp(6),dp(6),dp(6),dp(6));mark.setBackground(Look.shape(this,tint,8));
        return row(group,mark,30,title,state,open);
    }
    private TextView row(LinearLayout group,View mark,int size,String title,String state,Runnable open){
        hairline(group,size+26);
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(14),dp(9),dp(12),dp(9));row.setMinimumHeight(dp(56));
        LinearLayout.LayoutParams at=new LinearLayout.LayoutParams(dp(size),dp(size));at.rightMargin=dp(12);row.addView(mark,at);
        LinearLayout words=column();TextView name=text(title,16,0xff202b40);name.setTypeface(Fonts.medium(this));words.addView(name);TextView detail=text(state,13,0xff7b879d);detail.setPadding(0,dp(2),0,0);words.addView(detail);row.addView(words,new LinearLayout.LayoutParams(0,-2,1));
        ImageView chevron=new ImageView(this);chevron.setImageResource(R.drawable.ic_iq_chevron);chevron.setImageTintList(android.content.res.ColorStateList.valueOf(isLight()?0xffb3b9c5:0xff5a5a5e));row.addView(chevron,new LinearLayout.LayoutParams(dp(16),dp(16)));
        pressable(row,open);
        group.addView(row);return detail;
    }
    /** Rows turn grey while held. */
    private void pressable(View view,Runnable open){
        view.setClickable(true);view.setFocusable(true);android.graphics.drawable.StateListDrawable held=new android.graphics.drawable.StateListDrawable();held.addState(new int[]{android.R.attr.state_pressed},new android.graphics.drawable.ColorDrawable(0x1f3c3c43));held.setExitFadeDuration(260);view.setForeground(held);view.setOnClickListener(v->open.run());
    }
    /** One of the three sync and import actions. */
    private void tile(LinearLayout tiles,int glyph,String title,Runnable run){
        LinearLayout box=column();box.setGravity(Gravity.CENTER);box.setBackground(Look.shape(this,Tones.surface(isLight()),Look.CARD));
        ImageView mark=new ImageView(this);mark.setImageResource(glyph);mark.setImageTintList(android.content.res.ColorStateList.valueOf(Tones.accent(isLight())));box.addView(mark,new LinearLayout.LayoutParams(dp(24),dp(24)));
        TextView name=text(title,12,0xff202b40);name.setTypeface(Fonts.medium(this));name.setGravity(Gravity.CENTER);name.setPadding(0,dp(8),0,0);box.addView(name,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout.LayoutParams place=new LinearLayout.LayoutParams(0,dp(78),1);if(tiles.getChildCount()>0)place.leftMargin=dp(8);tiles.addView(box,place);Look.pressable(box,run);
    }
    /** Initials on a blue disc, for people without a photo. */
    private TextView disc(String name,int size){
        StringBuilder initials=new StringBuilder();for(String part:name.trim().split("\\s+"))if(!part.isEmpty()&&initials.length()<2)initials.append(part.substring(0,1).toUpperCase(Locale.ROOT));
        TextView t=new TextView(this);t.setText(initials.length()==0?"?":initials.toString());t.setTextSize(size);t.setTypeface(Fonts.semibold(this));t.setTextColor(0xffffffff);t.setGravity(Gravity.CENTER);t.setIncludeFontPadding(false);t.setBackground(Look.shape(this,0xff5a7fb8,100));return t;
    }
    /** The user's initials and name; tap to change it. */
    private void header(LinearLayout content){
        LinearLayout you=group(content,null);
        Runnable[] show={null};TextView initial=disc("",17);
        TextView detail=row(you,initial,48,"","Edit name",()->editName(show[0]));
        TextView name=(TextView)((LinearLayout)detail.getParent()).getChildAt(0);name.setTextSize(18);name.setTypeface(Fonts.semibold(this));
        show[0]=()->{String value=prefs.getString("name","").trim();name.setText(value.isEmpty()?"Add your name":value);initial.setText(disc(value,17).getText());};show[0].run();
    }
    TextView largeTitle(String words){TextView t=text(words,32,0xff202b40);t.setTypeface(Fonts.display(this));t.setLetterSpacing(-0.02f);t.setIncludeFontPadding(false);return t;}
    /** The head of a page without tabs: a round white back button, then the large title. */
    void pageHeader(LinearLayout content,String title,Runnable back){
        space(content,44);content.addView(largeTitle(title));space(content,8);
    }
    private interface Picked{void pick(int which);}
    private void menu(String title,String[] items,Picked picked){showStyled(new AlertDialog.Builder(this).setTitle(title).setItems(items,(d,which)->picked.pick(which)));}
    private void editName(Runnable changed){
        EditText name=new EditText(this);name.setHint("Your name");name.setText(prefs.getString("name",""));styleField(name);LinearLayout box=column();box.setPadding(dp(20),dp(8),dp(20),0);box.addView(name);
        showStyled(new AlertDialog.Builder(this).setTitle("Your name").setView(box).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{prefs.edit().putString("name",name.getText().toString().trim()).apply();changed.run();}));
    }
    private void editStatementPassword(TextView shown){
        EditText field=new EditText(this);field.setHint(SavedPassword.exists(this)?"Enter a new password":"Statement password");styleField(field);field.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        LinearLayout box=column();box.setPadding(dp(20),dp(8),dp(20),0);box.addView(field);
        AlertDialog.Builder dialog=new AlertDialog.Builder(this).setTitle("Statement password").setView(box).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{
            String value=field.getText().toString();if(value.isEmpty())return;
            if(SavedPassword.save(this,value))shown.setText("Saved on this phone");else Toast.makeText(this,"Could not save the password",Toast.LENGTH_LONG).show();});
        if(SavedPassword.exists(this))dialog.setNeutralButton("Remove",(d,w)->{SavedPassword.clear(this);shown.setText("Not saved");});
        showStyled(dialog);
    }
    private void importBackup(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("*/*");i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{BackupManager.MIME,"application/octet-stream"});i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivityForResult(i,BACKUP_RESTORE);}
    void changeAppLock(TextView status,TextView action){
        if(authenticator.isBusy())return;final boolean enable=!AppLock.enabled(this);DeviceAuthenticator.Callback result=(success,message)->{if(isFinishing()||isDestroyed())return;if(success){boolean saved=enable?AppLock.enable(this):AppLock.disable(this);if(saved){status.setText(enable?"On · Locks when the phone screen turns off":"Off · Use fingerprint, face or phone screen lock");action.setText(enable?"Turn off":"Turn on");Toast.makeText(this,enable?"App lock is on":"App lock is off",Toast.LENGTH_SHORT).show();}else Toast.makeText(this,"Could not save app lock setting",Toast.LENGTH_LONG).show();}else if(message!=null&&!message.isEmpty()){if(android.os.Build.VERSION.SDK_INT<29&&authenticator.isDeviceSecure())showStyled(new AlertDialog.Builder(this).setTitle("Authentication not completed").setMessage(message).setNegativeButton("Cancel",null).setPositiveButton("Use screen lock",(d,w)->authenticator.authenticateWithCredential((ok,why)->{if(ok){boolean saved=enable?AppLock.enable(this):AppLock.disable(this);if(saved){status.setText(enable?"On · Locks when the phone screen turns off":"Off · Use fingerprint, face or phone screen lock");action.setText(enable?"Turn off":"Turn on");}else Toast.makeText(this,"Could not save app lock setting",Toast.LENGTH_LONG).show();}else if(why!=null&&!why.isEmpty())Toast.makeText(this,why,Toast.LENGTH_LONG).show();})));else Toast.makeText(this,message,Toast.LENGTH_LONG).show();}};authenticator.authenticate(result);
    }
    void updateSalaryCard(){if(salaryMethod==null||salaryDetail==null)return;String period=SalarySettings.period(Calendar.getInstance());SalarySettings setting=new SalarySettings(this,store);String start=setting.start();if(start==null){salaryMethod.setText("Not set");salaryDetail.setText("Tap Edit and choose the month your salary starts from.");return;}long id=setting.linkedId(period);salaryMethod.setText("From Transaction · Starts "+SalaryPage.name(start));salaryDetail.setText(id>=0?SalaryPage.name(period)+" · "+money(setting.linkedAmount(period)):SalaryPage.name(period)+" · No matching credit yet");}
    void loadStorageUsage(TextView total,TextView detail){
        new Thread(()->{
            try{
                android.os.storage.StorageManager volumes=(android.os.storage.StorageManager)getSystemService(Context.STORAGE_SERVICE);
                java.util.UUID uuid=volumes.getUuidForPath(getFilesDir());
                android.app.usage.StorageStatsManager manager=(android.app.usage.StorageStatsManager)getSystemService(Context.STORAGE_STATS_SERVICE);
                android.app.usage.StorageStats stats=manager.queryStatsForPackage(uuid,getPackageName(),android.os.Process.myUserHandle());
                String all=android.text.format.Formatter.formatFileSize(this,stats.getAppBytes()+stats.getDataBytes());
                String breakdown="App "+android.text.format.Formatter.formatFileSize(this,stats.getAppBytes())+"  •  Data "+android.text.format.Formatter.formatFileSize(this,stats.getDataBytes())+" (includes cache)";
                runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()&&total.isAttachedToWindow()){total.setText(all);detail.setText(breakdown);}});
            }catch(Exception e){runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()&&total.isAttachedToWindow()){total.setText("Unavailable");detail.setText("Storage information could not be loaded.");}});}
        }).start();
    }
    void handleBack(){if(pageBack!=null&&!showingHome){pageBack.run();return;}if(showingPayees)showProfile();else if(!showingHome || trackerPage)showHome();else super.onBackPressed();}
    void updateSystemBack(){
        if(android.os.Build.VERSION.SDK_INT<33)return;
        boolean intercept=showingPayees || !showingHome || trackerPage;
        if(intercept && !systemBackRegistered){if(systemBackCallback==null)systemBackCallback=()->handleBack();getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,systemBackCallback);systemBackRegistered=true;}
        else if(!intercept && systemBackRegistered){getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(systemBackCallback);systemBackRegistered=false;}
    }
    @Override public void onBackPressed(){handleBack();}
    void edit(long id){edit(id,null);}
    void edit(long id,Runnable onClosed){new TransactionSheet(this,store).show(id,onClosed);}
    void scanSms(){if(checkSelfPermission(Manifest.permission.READ_SMS)!=PackageManager.PERMISSION_GRANTED||checkSelfPermission(Manifest.permission.RECEIVE_SMS)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.READ_SMS,Manifest.permission.RECEIVE_SMS},SMS_PERMISSION);else importSms();}
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] grants){super.onRequestPermissionsResult(request,permissions,grants);if(!appInitialized||AppLock.requiresUnlock(this)){pendingPermissionResults.add(request);return;}handlePermissionResult(request);}
    void handlePermissionResult(int request){ if(request==SMS_PERMISSION){ if(checkSelfPermission(Manifest.permission.READ_SMS)==PackageManager.PERMISSION_GRANTED){importSms();if(!prefs.getBoolean("payee_scan_v6_done",false))runPayeeScan(false);} else Toast.makeText(this,"SMS access was not granted. Manual entry still works.",Toast.LENGTH_LONG).show(); } else if(request==PAYEE_SMS_PERMISSION){if(checkSelfPermission(Manifest.permission.READ_SMS)==PackageManager.PERMISSION_GRANTED)runPayeeScan(true);else Toast.makeText(this,"SMS access was not granted",Toast.LENGTH_SHORT).show();} }
    void importSms(){Toast.makeText(this,"Scanning SMS history…",Toast.LENGTH_SHORT).show();new Thread(()->{
        int count=0,updated=0;String error=null;
        try(Cursor c=getContentResolver().query(Telephony.Sms.Inbox.CONTENT_URI,new String[]{"address","body","date"},null,null,"date DESC")){
            if(c==null)throw new IllegalStateException("SMS inbox unavailable");
            while(c.moveToNext())if(store.importSms(c.getString(0),c.getString(1),c.getLong(2)))count++;
            updated=store.recoverBanks(this);
        }catch(Exception e){error="The scan could not finish. Some transactions may already have been imported; you can try again.";}
        final int added=count,backfilled=updated;final String msg=error;
        runOnUiThread(()->{if(!isFinishing()){refresh();showStyled(new AlertDialog.Builder(this).setTitle("SMS import").setMessage(msg!=null?msg:"Imported "+added+" likely transactions and updated "+backfilled+" existing bank names. Unclear matches remain unassigned. Please review imported transactions.").setPositiveButton("OK",null));}});
    }).start();}
    void chooseStatement(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("*/*");i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"application/pdf","text/csv","text/comma-separated-values","application/csv"});startActivityForResult(i,STATEMENT);}
    /** From the 2nd of each month, once a day, until last month's statement is imported. */
    void remindStatementImport(){
        if(isFinishing()||isDestroyed())return;Calendar now=Calendar.getInstance();String today=new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(now.getTime());
        if(!StatementReminder.due(now,prefs.getStringSet("statement_months",Collections.emptySet()),prefs.getString("statement_reminded","")))return;
        prefs.edit().putString("statement_reminded",today).apply();Calendar last=(Calendar)now.clone();last.set(Calendar.DAY_OF_MONTH,1);last.add(Calendar.MONTH,-1);
        showStyled(new AlertDialog.Builder(this).setTitle("Import last month's statement").setMessage("Please import your "+new SimpleDateFormat("MMMM yyyy",Locale.ENGLISH).format(last.getTime())+" bank statement (CSV or PDF) for more accurate tracking. Payments already added from SMS are skipped.").setNegativeButton("Later",null).setPositiveButton("Import",(d,w)->chooseStatement()));
    }
    void exportCsv(){ Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT); i.addCategory(Intent.CATEGORY_OPENABLE); i.setType("text/csv"); i.putExtra(Intent.EXTRA_TITLE,"my-expenses.csv"); startActivityForResult(i,EXPORT); }
    static String csv(String s){return "\""+(s==null?"":s.replace("\"","\"\"")).replace("\r"," ").replace("\n"," ")+"\"";}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);
        if(request==APP_LOCK){lockActivityOpen=false;if(result!=RESULT_OK||AppLock.requiresUnlock(this))finish();return;}
        if(authenticator!=null&&authenticator.onActivityResult(request,result))return;
        if(request==MailAccount.REQUEST){mailAccount().onResult(result,data);return;}
        if(!appInitialized||AppLock.requiresUnlock(this)){pendingActivityResults.add(new PendingActivityResult(request,result,data));return;}
        handleActivityResult(request,result,data);
    }
    void handleActivityResult(int request,int result,Intent data){if(result!=RESULT_OK||data==null||data.getData()==null)return; if(request==BACKUP_FOLDER){selectBackupFolder(data);return;}if(request==BACKUP_RESTORE){previewBackup(data.getData());return;}if(request==STATEMENT){new StatementImport(this,store).read(data.getData());return;}if(request!=EXPORT)return; try(OutputStream os=getContentResolver().openOutputStream(data.getData()); Writer w=new OutputStreamWriter(os,"UTF-8"); Cursor c=store.getReadableDatabase().rawQuery("SELECT date,kind,amount,category,title,review,bank FROM transactions ORDER BY date DESC",null)){ w.write("Date,Type,Amount,Category,Description,Needs review,Bank\n"); while(c.moveToNext()){String date=new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(new Date(c.getLong(0))); w.write(csv(date)+","+csv(c.getString(1))+","+String.format(Locale.US,"%d.%02d",c.getLong(2)/100,c.getLong(2)%100)+","+csv(c.getString(3))+","+csv(c.getString(4))+","+(c.getInt(5)==1?"Yes":"No")+","+csv(c.getString(6))+"\n");} Toast.makeText(this,"Exported successfully",Toast.LENGTH_SHORT).show(); }catch(Exception e){Toast.makeText(this,"Export failed",Toast.LENGTH_LONG).show();} }
    void chooseBackupFolder(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(i,BACKUP_FOLDER);}
    boolean maybePromptBackup(){
        if(BackupManager.tree(this)!=null){if(!BackupManager.prefs(this).getBoolean(BackupManager.ARMED,false)&&!BackupManager.prefs(this).getBoolean("setup_attempted",false))setupAutomaticBackup(BackupManager.tree(this));return false;}
        if(BackupManager.prefs(this).getBoolean("folder_prompted",false))return false;
        BackupManager.prefs(this).edit().putBoolean("folder_prompted",true).apply();
        AlertDialog backup=new android.app.AlertDialog.Builder(this).setTitle("Set up automatic backup").setMessage("Choose your Expenses Tracker folder once. The app will create an Excel backup automatically and update it the first time you open the app each day.").setNegativeButton("Later",(d,w)->showStartupReminders()).setPositiveButton("Choose folder",(d,w)->chooseBackupFolder()).create();showStyled(backup);return true;
    }
    void selectBackupFolder(Intent data){
        try{android.net.Uri folder=data.getData();int flags=data.getFlags()&(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);if((flags&Intent.FLAG_GRANT_WRITE_URI_PERMISSION)==0||(flags&Intent.FLAG_GRANT_READ_URI_PERMISSION)==0)throw new Exception("Read and write access is required");getContentResolver().takePersistableUriPermission(folder,flags);BackupManager.prefs(this).edit().putString(BackupManager.TREE,folder.toString()).putBoolean(BackupManager.ARMED,false).apply();setupAutomaticBackup(folder);}catch(Exception e){new android.app.AlertDialog.Builder(this).setMessage("Could not access that folder. Please choose another folder.").setPositiveButton("OK",null).show();}
    }
    void setupAutomaticBackup(android.net.Uri folder){
        BackupManager.prefs(this).edit().putBoolean("setup_attempted",true).apply();
        Toast.makeText(this,"Setting up automatic backup…",Toast.LENGTH_SHORT).show();new Thread(()->{try{synchronized(BackupManager.LOCK){
            android.net.Uri existing=BackupManager.find(this,folder,BackupManager.FILE);if(existing!=null){runOnUiThread(()->{if(!isFinishing())new android.app.AlertDialog.Builder(this).setTitle("Existing backup found").setMessage("Restore this backup first to keep its older data. Automatic updates will then resume.").setNegativeButton("Later",(d,w)->showProfile()).setPositiveButton("Restore",(d,w)->previewBackup(existing,true)).show();});return;}
            BackupManager.write(getApplicationContext(),true);BackupManager.prefs(this).edit().putBoolean(BackupManager.ARMED,true).apply();
        }runOnUiThread(()->{if(!isFinishing()){Toast.makeText(this,"Automatic backup is ready",Toast.LENGTH_LONG).show();if(!showingHome)showProfile();}});}catch(Exception e){runOnUiThread(()->{if(!isFinishing())new android.app.AlertDialog.Builder(this).setTitle("Backup setup failed").setMessage("Choose the folder again and check its permissions.\n\n"+e.getMessage()).setPositiveButton("OK",null).show();});}}).start();
    }
    void previewBackup(android.net.Uri uri){previewBackup(uri,false);}
    void previewBackup(android.net.Uri uri,boolean enableAfterRestore){Toast.makeText(this,"Checking backup…",Toast.LENGTH_SHORT).show();new Thread(()->{java.io.File f=null;try{f=BackupManager.copySelected(this,uri);BackupSnapshot.Parsed parsed=BackupSnapshot.validate(WorkbookIO.readMeta(f));runOnUiThread(()->{if(!isFinishing())new android.app.AlertDialog.Builder(this).setTitle("Import Excel backup?").setMessage("This backup contains "+parsed.transactions+" transactions. Import adds missing records and keeps existing records, including newer transactions. If a match is uncertain, import stops without changing your data.").setNegativeButton("Cancel",null).setPositiveButton("Import",(d,w)->restoreBackup(parsed,enableAfterRestore)).show();});}catch(Exception e){runOnUiThread(()->{if(!isFinishing())new android.app.AlertDialog.Builder(this).setTitle("Cannot read backup").setMessage("Choose a valid Paylog Excel backup.\n\n"+e.getMessage()).setPositiveButton("OK",null).show();});}finally{if(f!=null)f.delete();}}).start();}
    void restoreBackup(BackupSnapshot.Parsed parsed,boolean enableAfterRestore){Toast.makeText(this,"Importing backup…",Toast.LENGTH_SHORT).show();new Thread(()->{try{int added; synchronized(BackupManager.LOCK){try(Store isolated=new Store(getApplicationContext())){added=new BackupSnapshot(getApplicationContext(),isolated).merge(parsed);}}final int count=added;String backupResult="";if(enableAfterRestore){try{BackupManager.write(getApplicationContext(),true);BackupManager.prefs(this).edit().putBoolean(BackupManager.ARMED,true).apply();backupResult=" Automatic backup is on.";}catch(Exception failure){backupResult=" Restore succeeded, but automatic backup could not start. Choose the folder again to retry.";}}final String result=backupResult;ExpenseWidget.requestUpdate(this);runOnUiThread(()->{if(!isFinishing())new android.app.AlertDialog.Builder(this).setTitle("Import complete").setMessage("Added "+count+" records. Existing records were kept."+result).setPositiveButton("OK",(d,w)->showProfile()).show();});}catch(Exception e){runOnUiThread(()->{if(!isFinishing())new android.app.AlertDialog.Builder(this).setTitle("Import stopped").setMessage("No database records were imported. "+e.getMessage()).setPositiveButton("OK",null).show();});}}).start();}

}
