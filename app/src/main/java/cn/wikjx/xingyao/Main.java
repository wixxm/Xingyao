package cn.wikjx.xingyao;
import android.app.*;
import android.os.*;
import android.view.*;
import android.view.inputmethod.*;
import android.text.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.util.AtomicFile;
import android.widget.*;
import java.util.*;
import java.io.*;
import java.util.concurrent.*;
import java.text.SimpleDateFormat;

public class Main extends Activity {
    int BG=0xff091522, PANEL=0xff14293b, SOFT=0xff203b50, MINT=0xff66e8c5,
        WHITE=0xfff4f9ff, MUTED=0xffa5bdcf, AMBER=0xffffd293, RED=0xffff9b9b;
    static final int SCAN=11, SAVE=12, LOAD=13, IMAGE=14;
    static final ExecutorService IO=Executors.newSingleThreadExecutor();
    final Handler handler=new Handler(Looper.getMainLooper());
    AtomicFile store; Vault vault; LinearLayout page; ScrollView scroll; TextView status;
    boolean home, away, working; int epoch, request; long until;
        FrameLayout root,overlay;View fab,splash;Quick quick;int mode;boolean dark, autoPrompt;
    DeviceAccess access;
    void passwordSetting(){
        LinearLayout card=column(page,8,true);
        boolean on=!access.automatic();
        Switch toggle=new Switch(this);
        toggle.setText("使用密码");toggle.setTextColor(WHITE);toggle.setTextSize(18);
        toggle.setTypeface(Typeface.DEFAULT_BOLD);toggle.setMinHeight(dp(48));
        toggle.setFilterTouchesWhenObscured(true);toggle.setChecked(on);
        toggle.setTrackTintList(android.content.res.ColorStateList.valueOf(on?MINT:MUTED));
        toggle.setThumbTintList(android.content.res.ColorStateList.valueOf(PANEL));
        add(card,toggle,0);
        text(card,on?"打开星钥时验证主密码或指纹。":"打开星钥时直接显示验证码，指纹验证已暂停。备份仍需主密码。",14,on?MUTED:AMBER,4);
        toggle.setOnCheckedChangeListener((v,checked)->{
            if(checked==on)return;
            toggle.setChecked(on);
            if(working)return;
            quick.cancel();
            style.feel(toggle);changeProtection(on);
        });
    }
    void changeProtection(boolean disable){
        begin(disable?"关闭密码保护？":"开启密码保护","");
        text(page,disable?"任何能打开这部手机的人都能查看验证码。指纹验证将暂停，备份仍使用原主密码。":"请确认你还记得原主密码。开启后，打开星钥时需要主密码或已启用的指纹验证。",15,disable?AMBER:MUTED,14);
        EditText confirm=field("输入原主密码",true);feedback();
        Runnable submit=()->{
            if(working)return;
            if(confirm.length()==0){message("请输入原主密码");return;}
            char[] password=new char[confirm.length()];confirm.getText().getChars(0,password.length,password,0);confirm.setText("");
            int rev=epoch;working=true;message("正在验证…");
            IO.execute(()->{
                Vault temp=null;byte[] contents=null;
                try{contents=store.readFully();temp=Vault.open(contents,password);}
                catch(Exception|OutOfMemoryError ignored){}
                finally{Arrays.fill(password,'\0');}
                final Vault verified=temp;final byte[] data=contents;
                runOnUiThread(()->{
                    try{
                        if(rev!=epoch||isDestroyed()||isFinishing()||vault==null)return;
                        working=false;
                        if(verified==null){message("主密码不正确或保险库不可用，设置未更改");return;}
                        if(disable)access.allow(verified,data);
                        else if(!access.requirePassword()){message("无法保存设置，请重试");return;}
                        settings(disable?"本机已免密，备份仍使用原主密码":"已开启密码保护");
                    }catch(Exception|OutOfMemoryError e){message("无法使用本机安全密钥，请保留密码保护");}
                    finally{if(verified!=null)verified.erase();}
                });
            });
        };
        compact(button(page,disable?"确认关闭":"确认开启",true,submit));
        compact(button(page,"取消",false,()->settings("")));
        confirm.setOnEditorActionListener((v,i,e)->{if(i==EditorInfo.IME_ACTION_DONE)submit.run();return true;});
    }
    void compact(TextView v){
        int available=getResources().getConfiguration().screenWidthDp;
        LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)v.getLayoutParams();
        lp.width=available>360?dp(Math.min(316,available-64)):-1;
        lp.gravity=Gravity.CENTER_HORIZONTAL;lp.topMargin=dp(9);v.setLayoutParams(lp);
        v.setMinHeight(dp(46));v.setTextSize(15);v.setPadding(dp(13),dp(8),dp(13),dp(8));
    }
    void openIfRemembered(){
        if(vault!=null||away||working||isFinishing()||!exists()||!access.automatic())return;
        int rev=epoch;autoPrompt=false;working=true;
        begin("","正在打开保险库…");
        IO.execute(()->{
            Vault temp=null;
            try{temp=access.open(store.readFully());}catch(Exception|OutOfMemoryError ignored){}
            final Vault loaded=temp;
            runOnUiThread(()->{
                if(rev!=epoch||isDestroyed()||isFinishing()||away){if(loaded!=null)loaded.erase();return;}
                working=false;
                if(loaded==null){access.requirePassword();login();message("本机密钥不可用，已恢复密码保护，请用原主密码解锁。");return;}
                vault=loaded;dashboard("");
            });
        });
    }

    void palette(){
        mode=getSharedPreferences("ui",0).getInt("mode",0);
        dark=mode==2||mode==0&&(getResources().getConfiguration().uiMode&48)==32;
        style.apply();
        root.setBackgroundColor(BG);scroll.setBackgroundColor(BG);
        Window w=getWindow();w.setStatusBarColor(BG);w.setNavigationBarColor(BG);
        int flags=View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        View decor=w.getDecorView();int cur=decor.getSystemUiVisibility();decor.setSystemUiVisibility(dark?cur&~flags:cur|flags);
        if(Build.VERSION.SDK_INT>=30&&w.getInsetsController()!=null){int f=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;w.getInsetsController().setSystemBarsAppearance(dark?0:f,f);}
    }
    void appearance(int m){getSharedPreferences("ui",0).edit().putInt("mode",m).apply();palette();if(vault==null)login();else settings("");}
    void action(View v,String desc,Runnable fn){Motion.press(v,.94f);v.setContentDescription(desc);v.setFocusable(true);v.setFilterTouchesWhenObscured(true);v.setOnClickListener(x->{if(!working){style.feel(v);fn.run();}});}
    Art icon(LinearLayout bar,String type,String desc,Runnable fn){
        Art i=new Art(this,type,WHITE);bar.addView(i,dp(46),dp(46));action(i,desc,fn);i.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x337697aa),null,bg(SOFT,24)));return i;
    }
    boolean inStudio;
    void intro(){
        if(!Motion.enabled(root)){handler.post(this::maybePrompt);return;}
        FrameLayout cover=new FrameLayout(this);cover.setBackground(style.glass?new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{BG,Studio.mix(BG,blue,dark?.105f:.075f),BG}):bg(BG,0));cover.setClickable(true);splash=cover;
        LinearLayout b=new LinearLayout(this);b.setOrientation(LinearLayout.VERTICAL);b.setGravity(Gravity.CENTER);
        cover.addView(b,new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER));
        Art mark=new Art(this,"sky",blue);mark.reveal();b.addView(mark,dp(154),dp(154));
        TextView word=text(b,"星 钥",30,WHITE,10);word.setGravity(Gravity.CENTER);Motion.enter(word,0,dp(9),130,240);TextView sub=text(b,"XINGYAO",12,MUTED,9);Motion.enter(sub,0,dp(7),180,240);sub.setLetterSpacing(.22f);sub.setGravity(Gravity.CENTER);
        root.addView(cover,-1,-1);mark.setScaleX(.81f);mark.setScaleY(.81f);mark.animate().scaleX(1).scaleY(1).setDuration(420).start();
        cover.setOnClickListener(x->finishSplash());handler.postDelayed(()->{if(splash==cover)cover.animate().alpha(0).setDuration(170).withEndAction(this::finishSplash).start();},510);
    }
    void finishSplash(){if(splash!=null){View old=splash;splash=null;root.removeView(old);old.animate().cancel();}maybePrompt();}
    void maybePrompt(){if(autoPrompt&&splash==null&&hasWindowFocus()&&!away&&vault==null&&!access.automatic()&&quick.enabled()&&exists()&&!working){autoPrompt=false;quick.start(false);}}
    @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(focus&&quick!=null)maybePrompt();}
    Studio style;
    Runnable panelBack;
    String installed(){
        try{return getPackageManager().getPackageInfo(getPackageName(),0).versionName;}
        catch(android.content.pm.PackageManager.NameNotFoundException missing){return "";}
    }
    void settings(String info){
        begin("设置","");
        style.group("外观与交互");
        style.mode(page);
        LinearLayout display=style.card();
        style.link(display,"样式与动效",Studio.PALETTES[style.theme],()->style.appearance(0));
        style.group("安全与隐私");
        passwordSetting();
        feedback();if(!info.isEmpty())message(info);
        LinearLayout privacy=style.card();
        if(!access.automatic()){
            boolean enabled=quick.enabled();
            style.link(privacy,enabled?"关闭指纹解锁":"开启指纹解锁",enabled?"已开启":"",()->{if(enabled)quick.disable();else quick.start(true);});
            text(privacy,"系统已登记的强生物特征均可能用于解锁。",13,MUTED,0);
        }
        style.toggle(privacy,"禁止截屏","protect_screen",LocalImage.protectedScreen(this),()->{
            LocalImage.apply(this);
            if(!LocalImage.protectedScreen(this))message("已允许截屏与录屏，请注意保护验证码和扫码画面。");
        });
        style.group("数据与应用");
        LinearLayout links=style.card();
        style.link(links,"备份与恢复","",this::backups);
        style.link(links,"关于星钥",installed(),style::about);
    }
    void backPanel(){if(panelBack!=null)panelBack.run();else returnHome();}
    FrameLayout closing;
    boolean detailOpen;
    CodeRow detailRow;
    final Runnable restorePlus=()->{
        if(fab==null||!home||overlay!=null)return;
        fab.setEnabled(true);
        if(Motion.enabled(fab))fab.animate().alpha(1).translationY(0).setDuration(155).setStartDelay(0).start();
        else{fab.setAlpha(1);fab.setTranslationY(0);}
    };
    void onListScroll(int y,int old){
        if(!home||fab==null||overlay!=null||splash!=null||!Motion.enabled(fab))return;
        handler.removeCallbacks(restorePlus);
        if(y<=0||y<old){restorePlus.run();return;}
        if(fab.isEnabled()){
            fab.setEnabled(false);fab.animate().alpha(0).translationY(dp(28)).setDuration(105).setStartDelay(0).start();
        }
        handler.postDelayed(restorePlus,480);
    }
    void showPlus(){
        fab=new Art(this,"plus",dark?0xff081722:0xffffffff);
        fab.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x38ffffff),style.tint(22),null));
        fab.setElevation(dp(5));
        FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(dp(56),dp(56),Gravity.BOTTOM|Gravity.END);
        p.setMargins(0,0,dp(19),dp(20));root.addView(fab,p);
        if(splash!=null){splash.setElevation(dp(12));splash.bringToFront();}
        action(fab,"添加账号",()->{if(overlay!=null)closeMenu();else menu();});
        if(!returning&&splash==null)Motion.enter(fab,0,dp(11),45,210);
    }
    void discardClosing(){
        if(closing!=null){FrameLayout old=closing;closing=null;old.animate().cancel();root.removeView(old);}
    }
    void closeMenu(){dismissMenu(true);}
    void dismissMenu(boolean animate){
        discardClosing();if(overlay==null)return;
        FrameLayout old=overlay;overlay=null;boolean sensitive=detailOpen;
        detailOpen=false;detailRow=null;style.obscure(false);
        shell.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        if(fab!=null){fab.setVisibility(View.VISIBLE);fab.setContentDescription("添加账号");Motion.rotate(fab,0);}
        if(sensitive||!animate||!Motion.enabled(old)){root.removeView(old);return;}
        closing=old;old.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        old.setOnTouchListener((v,e)->true);
        View tray=old.getChildAt(0);tray.animate().cancel();
        tray.animate().translationY(dp(38)).scaleX(.96f).scaleY(.90f).setStartDelay(0).setDuration(150).setInterpolator(Motion.IN).start();
        old.animate().cancel();old.animate().alpha(0).setStartDelay(0).setDuration(160).setInterpolator(Motion.IN)
           .withEndAction(()->{if(closing==old){root.removeView(old);closing=null;}}).start();
    }
    LinearLayout popover(boolean detail){
        discardClosing();handler.removeCallbacks(restorePlus);
        fab.animate().cancel();fab.setEnabled(true);fab.setAlpha(1);fab.setTranslationY(0);
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(scroll.getWindowToken(),0);
        if(searchBox!=null)searchBox.clearFocus();
        shell.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        overlay=new FrameLayout(this);root.addView(overlay,-1,-1);detailOpen=detail;
        if(style.glass&&!dark){
            int shade=Studio.mix(0xff10263b,blue,.29f);
            overlay.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0x4811273d,Studio.alpha(shade,99),Studio.alpha(shade,143)}));
        }else overlay.setBackgroundColor(dark?0x9c030a15:0x6109223c);
        style.obscure(true);
        overlay.setOnClickListener(v->{if(overlay==v)closeMenu();});
        if(detail)fab.setVisibility(View.INVISIBLE);
        else{fab.bringToFront();fab.setContentDescription("关闭添加菜单");Motion.rotate(fab,45);}
        ScrollView tray=new ScrollView(this);tray.setVerticalScrollBarEnabled(false);
        int max=dp(detail?480:235);int available=root.getWidth()-root.getPaddingLeft()-root.getPaddingRight()-dp(32);
        FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(available>0?Math.min(available,max):-1,-2,Gravity.BOTTOM|(detail?Gravity.CENTER_HORIZONTAL:Gravity.END));
        p.setMargins(dp(16),dp(8),dp(16),dp(detail?16:88));overlay.addView(tray,p);
        LinearLayout sheet=new LinearLayout(this);sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setPadding(dp(3),dp(2),dp(3),dp(3));sheet.setClickable(true);tray.addView(sheet);
        if(Motion.enabled(overlay)){
            overlay.setAlpha(0);overlay.animate().alpha(1).setDuration(160).start();
            Motion.enter(tray,0,dp(detail?45:22),0,235);
        }
        return sheet;
    }
    void option(LinearLayout sheet,String symbol,String title,Runnable fn,int order){
        LinearLayout row=column(sheet,9,false);row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(19),dp(8),dp(9),dp(8));row.setElevation(dp(2));
        TextView name=text(row,title,16,WHITE,0);name.setTypeface(Typeface.create("sans-serif-medium",0));
        name.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
        Art img=new Art(this,symbol,blue);img.setBackground(bg(Studio.alpha(blue,dark?37:19),15));row.addView(img,dp(40),dp(40));
        FrameLayout owner=overlay;action(row,title,()->{if(owner==overlay){dismissMenu(false);fn.run();}});
        row.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(Studio.alpha(blue,43)),style.surface(24,true),null));
        Motion.enter(row,dp(9),dp(14),order*32,180);
    }
    void menu(){
        if(!home||overlay!=null||working)return;
        LinearLayout sheet=popover(false);
        option(sheet,"file","从备份导入",this::pick,3);
        option(sheet,"edit","手动添加",this::manual,2);
        option(sheet,"photo","从图片识别",this::pickImage,1);
        option(sheet,"scan","扫码导入",this::scan,0);
    }
    void account(Token t){
        if(!home||overlay!=null||working)return;
        style.feel(root);
        LinearLayout sheet=popover(true);sheet.setBackground(style.surface(27,true));
        sheet.setPadding(dp(20),0,dp(20),dp(20));
        View handle=new View(this);handle.setBackground(bg(Studio.alpha(MUTED,110),4));
        LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(dp(40),dp(5));hp.gravity=Gravity.CENTER;hp.topMargin=dp(13);hp.bottomMargin=dp(6);
        sheet.addView(handle,hp);
        View frame=(View)sheet.getParent();
        sheet.setOnTouchListener(new View.OnTouchListener(){
            float origin;
            public boolean onTouch(View v,MotionEvent ev){
                if(ev.getActionMasked()==MotionEvent.ACTION_DOWN){
                    if(frame.getScrollY()>0)return false;
                    origin=ev.getRawY();frame.animate().cancel();frame.setAlpha(1);
                    if(ev.getY()<dp(44))v.getParent().requestDisallowInterceptTouchEvent(true);
                    return true;
                }
                float delta=Math.max(0,ev.getRawY()-origin);
                if(ev.getActionMasked()==MotionEvent.ACTION_MOVE)frame.setTranslationY(delta);
                else if(ev.getActionMasked()==MotionEvent.ACTION_UP&&delta>dp(52))closeMenu();
                else if(Motion.enabled(frame))frame.animate().translationY(0).setDuration(120).start();else frame.setTranslationY(0);
                return true;
            }
        });
        detailRow=new CodeRow(this,t);detailRow.setFocusable(false);detailRow.label.setMaxLines(8);detailRow.separator.setVisibility(View.GONE);
        detailRow.update(System.currentTimeMillis(),false);sheet.addView(detailRow,-1,-2);
        text(sheet,"TOTP   ·   "+t.algo+"   ·   "+t.digits+" 位   ·   "+t.period+" 秒",14,MUTED,3);
        FrameLayout owner=overlay;
        button(sheet,"账号详细信息",false,()->{if(overlay==owner){dismissMenu(false);detail(t);}});
        button(sheet,"关闭",true,()->{if(overlay==owner)closeMenu();});
    }
    void pickImage(){launch(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*").putExtra(Intent.EXTRA_LOCAL_ONLY,true),IMAGE);}
    void importImage(Uri uri){
        if(vault==null){message("请先解锁，再重新选择图片");return;}
        int rev=epoch;begin("正在识别图片","只在本机读取本次所选图片，完成后请核对账号。");working=true;
        IO.execute(()->{
            String value=null;
            try{value=LocalImage.scan(getContentResolver(),uri);}catch(Exception|OutOfMemoryError ignored){}
            final String code=value;
            runOnUiThread(()->{
                if(rev!=epoch||isDestroyed()||isFinishing()||vault==null)return;
                working=false;
                if(code!=null)importCode(code);
                else{begin("未找到验证器二维码","请选择清晰且只有一个二维码的原图，保留四角和白边。也可以分批导出后直接扫码。");button(page,"重新选图",true,this::pickImage);button(page,"返回验证码",false,()->dashboard(""));}
            });
        });
    }
    void scan(){launch(new Intent(this,Scan.class),SCAN);}

    final Runnable tick=new Runnable(){
        public void run(){
            if(!home||away||rows.isEmpty())return;
            long now=System.currentTimeMillis();
            for(CodeRow row:rows)if(row.getVisibility()==View.VISIBLE)row.update(now,overlay==null);
            if(detailRow!=null)detailRow.update(now,true);
            handler.postDelayed(this,1006-System.currentTimeMillis()%1000);
        }
    };
    final Runnable timeout=()->{if(away)lock();};
    final BroadcastReceiver screen=new BroadcastReceiver(){public void onReceive(Context c,Intent i){ lock(); }};
    int dp(int n){return Math.round(getResources().getDisplayMetrics().density*n);}
    GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    <T extends View> T add(LinearLayout box,T view,int gap){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(gap);box.addView(view,lp);return view;
    }
    LinearLayout column(LinearLayout parent,int gap,boolean card){
        LinearLayout b=new LinearLayout(this);b.setOrientation(LinearLayout.VERTICAL);
        if(card){b.setPadding(dp(18),dp(16),dp(18),dp(16));b.setBackground(bg(PANEL,21));}
        return add(parent,b,gap);
    }
    TextView text(LinearLayout box,String s,int sz,int color,int gap){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(sz);t.setTextColor(color);t.setIncludeFontPadding(false);t.setLineSpacing(dp(4),1);if(sz>=18)t.setTypeface(Typeface.DEFAULT_BOLD);return add(box,t,gap);
    }
    TextView button(LinearLayout b,String s,boolean main,Runnable fn){
        TextView t=text(b,s,16,main?BG:WHITE,12);t.setGravity(Gravity.CENTER);t.setTypeface(Typeface.DEFAULT_BOLD);t.setMinHeight(dp(54));t.setPadding(dp(10),dp(10),dp(10),dp(10));
        t.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x33ffffff),main?style.tint(16):style.surface(16,false),null));
        Motion.press(t,.977f);t.setOnClickListener(v->{if(!working){style.feel(v);fn.run();}});t.setFocusable(true);t.setFilterTouchesWhenObscured(true);return t;
    }
    void pair(LinearLayout b,String a,Runnable x,String z,Runnable y){
        LinearLayout row=column(b,0,false);row.setOrientation(LinearLayout.HORIZONTAL);
        TextView l=button(row,a,false,x),r=button(row,z,false,y);
        LinearLayout.LayoutParams p=(LinearLayout.LayoutParams)l.getLayoutParams();p.width=0;p.weight=1;p.rightMargin=dp(5);
        p=(LinearLayout.LayoutParams)r.getLayoutParams();p.width=0;p.weight=1;p.leftMargin=dp(5);
    }
    EditText field(String hint,boolean secret){
        EditText t=new EditText(this);t.setHint(hint);t.setHintTextColor(MUTED);t.setTextColor(WHITE);t.setTextSize(16);
        t.setBackground(style.surface(15,true));
        t.setOnFocusChangeListener((v,on)->{GradientDrawable bg=style.surface(15,true);if(on)bg.setStroke(Math.max(1,dp(1)),blue);v.setBackground(bg);});t.setMinHeight(dp(56));t.setPadding(dp(16),dp(13),dp(16),dp(13));
        t.setSingleLine();t.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS|(secret?InputType.TYPE_TEXT_VARIATION_PASSWORD:0));
        t.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING|EditorInfo.IME_FLAG_NO_EXTRACT_UI|EditorInfo.IME_ACTION_DONE);
        t.setSaveEnabled(false);t.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        t.setFilters(new InputFilter[]{new InputFilter.LengthFilter(secret?2048:256)});add(page,t,13);if(secret)compact(t);return t;
    }
    void begin(String title,String note){begin(title,note,false);}
    void begin(String title,String note,boolean main){
        if(home&&searchBox!=null&&!main&&vault!=null){previousY=scroll.getScrollY();previousFilter=searchBox.getText().toString();}
        handler.removeCallbacks(restorePlus);panelBack=null;inStudio=false;
        dismissMenu(false);if(fab!=null){fab.animate().cancel();root.removeView(fab);fab=null;}
        if(header!=null){shell.removeView(header);header=null;}
        if(page!=null)page.animate().cancel();
        searchBox=null;accountList=null;emptyResult=null;clearSearch=null;rows.clear();
        if(vault==null){previousFilter="";previousY=0;}
        scroll.setBackgroundColor(main&&!dark?0xffffffff:BG);
        quick.cancel();handler.removeCallbacks(tick);home=false;status=null;
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(scroll.getWindowToken(),0);
        scroll.removeAllViews();page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);
        page.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        page.setPadding(dp(20),dp(14),dp(20),dp(34));scroll.addView(page);scroll.scrollTo(0,0);
        if(main){
            header=new LinearLayout(this);header.setOrientation(LinearLayout.VERTICAL);
            header.setPadding(dp(16),dp(5),dp(16),dp(9));header.setBackgroundColor(dark?BG:0xffffffff);
            header.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
            shell.addView(header,0,new LinearLayout.LayoutParams(-1,-2));
        }
        LinearLayout bar=column(main?header:page,0,false);bar.setOrientation(LinearLayout.HORIZONTAL);bar.setGravity(Gravity.CENTER_VERTICAL);
        if(main)bar.setPadding(dp(4),0,0,0);
        if(vault!=null&&!main)icon(bar,"back","返回验证码",this::backPanel);
        else {bar.addView(new Art(this,"mark",blue),dp(25),dp(25));}
        TextView brand=text(bar,"  星钥",18,WHITE,0);brand.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
        if(vault!=null){
            if(main){
                boolean pending=!vault.items.isEmpty()&&!getSharedPreferences("backup",0).contains("when");
                Art save=icon(bar,pending?"unsaved":"backup","备份与恢复",this::backups);
                save.setTooltipText(pending?"有变更待备份":"备份与恢复");
                if(pending)save.setContentDescription("备份与恢复，待备份");
                icon(bar,"settings","设置",()->settings("")).setTooltipText("设置");
            }
            if(!access.automatic())icon(bar,"lock","锁定",this::lock);
        }else if(!title.equals("恢复保险库"))icon(bar,dark?"sun":"moon",dark?"切换白天":"切换深色",()->appearance(dark?1:2));
        if(vault!=null&&!away&&splash==null){
            Motion.enter(page,main?(returning?-dp(12):0):dp(18),main&&!returning?dp(8):0,0,185);
        }
        if(!title.isEmpty())text(page,title,25,WHITE,17);if(!note.isEmpty())text(page,note,15,MUTED,10);
    }
    void message(String s){if(status!=null){status.setText(s);status.setVisibility(View.VISIBLE);}else Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    void feedback(){status=text(page,"",14,AMBER,12);status.setVisibility(View.GONE);status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);}
    void lock(){
        epoch++;working=false;quick.cancel();autoPrompt=away;if(vault!=null)vault.erase();vault=null; login();
    }
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);LocalImage.apply(this);
        style=new Studio(this);
        access=new DeviceAccess(getSharedPreferences("local_access",0),new DeviceAccess.SystemKeys());
        quick=new Quick(this);root=new FrameLayout(this);shell=new LinearLayout(this);shell.setOrientation(LinearLayout.VERTICAL);
        root.addView(shell,-1,-1);scroll=new ScrollView(this);shell.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        if(Build.VERSION.SDK_INT>=30){getWindow().setDecorFitsSystemWindows(false);root.setOnApplyWindowInsetsListener((v,i)->{
            Insets a=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.ime()|WindowInsets.Type.displayCutout());v.setPadding(a.left,a.top,a.right,a.bottom);return i;});}
        scroll.setOnScrollChangeListener((v,x,y,ox,oy)->onListScroll(y,oy));
        setContentView(root);palette();store=new AtomicFile(new File(getNoBackupFilesDir(),"vault.json"));
        registerReceiver(screen,new IntentFilter(Intent.ACTION_SCREEN_OFF));
        if(!exists()&&access.automatic())access.requirePassword();
        login();autoPrompt=!access.automatic();intro();
    }
    @Override protected void onStop(){super.onStop();away=true;handler.removeCallbacks(tick);
        if(request==0||SystemClock.elapsedRealtime()>=until)lock();else handler.postDelayed(timeout,until-SystemClock.elapsedRealtime());
    }
    @Override protected void onStart(){
        super.onStart();away=false;handler.removeCallbacks(timeout);if(home){handler.removeCallbacks(tick);tick.run();}
        if(request!=0&&SystemClock.elapsedRealtime()>=until)lock();
        handler.post(this::maybePrompt);
    }
    @Override protected void onResume(){super.onResume();openIfRemembered();}
    @Override protected void onDestroy(){quick.cancel();unregisterReceiver(screen);handler.removeCallbacksAndMessages(null);epoch++;if(vault!=null)vault.erase();super.onDestroy();}
    @Override public void onBackPressed(){if(working)return;if(quick.busy()){quick.cancel();message("已取消指纹验证");return;}if(overlay!=null){closeMenu();return;}if(vault!=null&&!home)backPanel();else{lock();finish();}}
    boolean exists(){File f=store.getBaseFile();return f.exists()||new File(f+".bak").exists();}
    void write(byte[] data) throws Exception {
        FileOutputStream out=store.startWrite();
        try{out.write(data);out.getFD().sync();}catch(Exception e){store.failWrite(out);throw e;}
        store.finishWrite(out);if(!Arrays.equals(data,store.readFully()))throw new IOException();
        getSharedPreferences("backup",0).edit().remove("when").apply();
    }
    void login(){
        boolean first=!exists();
        if(!first&&access.automatic()){begin("","");return;}
        boolean bio=!first&&quick.enabled();
        begin(first?"创建离线保险库":"",first?"主密码同时保护本机和备份。请单独妥善保存，忘记后无法找回。":"");
        if(!first){
            Art art=new Art(this,"sky",MINT);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(75),dp(75));lp.gravity=Gravity.CENTER;lp.topMargin=dp(26);page.addView(art,lp);Motion.enter(art,0,dp(7),0,195);
            text(page,"解锁保险库",21,WHITE,8).setGravity(Gravity.CENTER);

        }
        EditText one=field(first?"设置主密码，至少 12 个字符":"输入主密码",true),two=first?field("再输一次主密码",true):null;
        feedback();Runnable go=()->{
            if(working)return;
            if(first&&(one.length()<12||one.getText().toString().trim().isEmpty())){message("请使用至少 12 个字符的独立长密码");return;}
            if(first&&!TextUtils.equals(one.getText(),two.getText())){message("两次密码不一致");return;}
            if(one.length()==0){message("请输入主密码");return;}
            if(first)two.setText("");unlock(one,null,first);
        };
        compact(button(page,first?"创建保险库":"用主密码解锁",true,go));
        if(bio){TextView fp=button(page,"指纹解锁",false,()->quick.start(false));compact(fp);}
        (first?two:one).setOnEditorActionListener((v,a,e)->{if(a==EditorInfo.IME_ACTION_DONE)go.run();return true;});
        if(first){button(page,"从星钥加密备份恢复",false,this::pick);text(page,"先在另一台手机打开 Google 身份验证器的“转移账号”，建库后即可扫码。",14,MUTED,20);}

    }
    void unlock(EditText input,Uri uri,boolean create){
        quick.cancel();autoPrompt=false;char[] pass=new char[input.length()];input.getText().getChars(0,pass.length,pass,0);input.setText("");
        int rev=epoch;boolean merge=vault!=null;working=true;message("正在处理，请稍候…");
        IO.execute(()->{
            Vault temp=null;byte[] raw=null;
            try{
                if(create){temp=Vault.create(pass);raw=temp.export(temp.items);}
                else{raw=uri==null?store.readFully():read(uri); temp=Vault.open(raw,pass);}
            }catch(Exception|OutOfMemoryError ex){if(temp!=null)temp.erase();temp=null;}
            finally{Arrays.fill(pass,'\0');}
            final Vault loaded=temp;final byte[] contents=raw;
            runOnUiThread(()->{
                if(rev!=epoch||isFinishing()||isDestroyed()){if(loaded!=null)loaded.erase();return;}
                working=false;
                if(loaded==null){if(Motion.enabled(input))android.animation.ObjectAnimator.ofFloat(input,View.TRANSLATION_X,0,dp(-6),dp(5),dp(-3),0).setDuration(215).start();message(create?"建库失败，请检查可用内存":"密码有误、文件损坏或格式不受支持。原数据未改动。");return;}
                if(merge){
                    List<Token> fresh=new ArrayList<>(loaded.items);loaded.items.clear();loaded.erase();
                    preview(fresh,"已解密备份，共 "+fresh.size()+" 项。合并会保留原有账号。",null);return;
                }
                if(create||uri!=null)try{if(exists())throw new IOException();write(contents);}catch(Exception e){loaded.erase();login();message("无法写入，请检查存储空间后重试");return;}
                vault=loaded;autoPrompt=false;
                dashboard(uri!=null?"已恢复 "+vault.items.size()+" 项，请核对验证码。":"");
            });
        });
    }
    LinearLayout shell,header,accountList;
    EditText searchBox;
    TextView emptyResult;
    int blue,rule;
    String previousFilter="";
    int previousY;
    boolean returning;
    void dashboard(String info){previousFilter="";previousY=0;dashboard(info,"",0);}
    void returnHome(){
        returning=true;
        dashboard("",previousFilter,previousY);
        returning=false;
    }
    void dashboard(String info,String filter,int position){
        begin("","",true);home=true;page.setPadding(dp(20),0,dp(20),dp(103));showPlus();
        if(!info.isEmpty())text(page,info,14,MINT,12);
        if(vault.items.isEmpty()){
            LinearLayout intro=column(page,22,true);intro.setGravity(Gravity.CENTER_HORIZONTAL);
            intro.addView(new Art(this,"sky",MINT),dp(104),dp(104));
            text(intro,"添加首个账号",20,WHITE,12).setGravity(Gravity.CENTER);
            text(intro,"点右下角 ＋ 扫描二维码、选择图片或手动添加账号。",15,MUTED,12);
            text(intro,"请保留原账号，直到完成核对。",14,AMBER,14);return;
        }
        searchBox=search(filter);
        accountList=column(page,0,false);
        emptyResult=text(page,"没有匹配的账号",15,MUTED,28);emptyResult.setGravity(Gravity.CENTER);
        buildRows();filterRows(filter);
        searchBox.addTextChangedListener(new TextWatcher(){
            public void afterTextChanged(Editable s){if(home&&searchBox!=null&&s==searchBox.getText())filterRows(s.toString());}
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void onTextChanged(CharSequence s,int a,int b,int c){}
        });
        if(position>0){
            page.addOnLayoutChangeListener(new View.OnLayoutChangeListener(){
                public void onLayoutChange(View v,int l,int t,int r,int b,int ol,int ot,int or,int ob){
                    v.removeOnLayoutChangeListener(this);
                    if(page==v&&filter.contentEquals(searchBox.getText()))scroll.scrollTo(0,position);
                }
            });
        }
    }
    View clearSearch;
    EditText search(String filter){
        LinearLayout box=column(header,7,false);box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER_VERTICAL);box.setBackground(style.surface(24,false));
        box.setPadding(dp(5),0,dp(3),0);box.setMinimumHeight(dp(48));
        box.addView(new Art(this,"search",MUTED),dp(40),dp(40));
        EditText input=new EditText(this);input.setBackground(null);input.setPadding(0,dp(8),0,dp(8));
        input.setOnFocusChangeListener((v,on)->{GradientDrawable field=style.surface(24,false);if(on)field.setStroke(Math.max(1,dp(1)),Studio.alpha(blue,165));box.setBackground(field);});
        input.setSingleLine();input.setHint("搜索服务或账号");input.setHintTextColor(MUTED);input.setTextColor(WHITE);
        input.setTextSize(16);input.setText(filter);input.setSelection(filter.length());input.setSaveEnabled(false);
        input.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING|EditorInfo.IME_FLAG_NO_EXTRACT_UI|EditorInfo.IME_ACTION_SEARCH);
        input.setOnEditorActionListener((v,id,e)->{if(id!=EditorInfo.IME_ACTION_SEARCH)return false;
            ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(v.getWindowToken(),0);v.clearFocus();return true;});
        box.addView(input,new LinearLayout.LayoutParams(0,-2,1));
        clearSearch=icon(box,"clear","清除搜索",()->{input.setText("");input.requestFocus();});
        return input;
    }
    final ArrayList<CodeRow> rows=new ArrayList<>();
    void filterRows(String filter){
        String q=filter.trim().toLowerCase(Locale.ROOT);
        clearSearch.setVisibility(filter.isEmpty()?View.GONE:View.VISIBLE);
        scroll.scrollTo(0,0);int matches=0;
        for(CodeRow row:rows){
            boolean visible=row.key.contains(q);
            boolean appeared=visible&&row.getVisibility()!=View.VISIBLE;
            row.setVisibility(visible?View.VISIBLE:View.GONE);
            if(appeared&&matches<8)Motion.enter(row,0,dp(4),0,125);
            if(visible){row.separator.setVisibility(matches++==0?View.GONE:View.VISIBLE);row.update(System.currentTimeMillis(),false);}
        }
        emptyResult.setVisibility(matches==0?View.VISIBLE:View.GONE);
    }
    void buildRows(){
        for(Token item:vault.items){
            CodeRow row=new CodeRow(this,item);rows.add(row);accountList.addView(row,-1,-2);
            row.setOnClickListener(v->{if(!working&&home&&overlay==null&&row.getParent()==accountList)account(item);});
        }
        handler.removeCallbacks(tick);handler.postDelayed(tick,1006-System.currentTimeMillis()%1000);
    }
    void detail(Token t){
        begin(t.issuer.isEmpty()?"账号详情":t.issuer,t.name);
        text(page,"TOTP   /   "+t.algo+"   /   "+t.digits+" 位   /   "+t.period+" 秒",15,MINT,22);
        text(page,"建议开启手机的自动日期与时间。如果验证码不一致，请先检查系统时间和账号。",15,MUTED,16);
        button(page,"返回验证码",true,this::returnHome);
        button(page,"移除此账号",false,()->{
            begin("确认移除？",t.issuer+"  "+t.name);
            text(page,"这只会删除本机的密钥，不会关闭网站的两步验证。请先确认你还有其他登录方式。",16,AMBER,20);
            button(page,"保留账号",true,this::returnHome);
            button(page,"确认从本机移除",false,()->{ArrayList<Token> next=new ArrayList<>(vault.items);next.remove(t);if(commit(next)){Arrays.fill(t.key,(byte)0);dashboard("已移除，请更新备份。");}}).setTextColor(RED);
        }).setTextColor(RED);
    }
    void manual(){
        begin("手动添加","适用于每 30 秒更新的 6 位 SHA1 验证码。其他参数请扫原始二维码。");
        EditText org=field("服务名称（可选）",false),who=field("账号或备注",false),secret=field("设置密钥（Base32）",true);
        feedback();button(page,"检查账号",true,()->{
            try{
                Token t=new Token(org.getText().toString(),who.getText().toString(),Token.decode(secret.getText().toString()),"SHA1",6,30);
                secret.setText("");preview(Collections.singletonList(t),"请核对账号后保存。",null);
            }catch(Exception e){message("请填写账号和有效的 Base32 密钥。不能用动态验证码代替密钥。");}
        });button(page,"取消",false,()->dashboard(""));
    }
    boolean commit(ArrayList<Token> next){
        try{byte[] data=vault.export(next);write(data);vault.items.clear();vault.items.addAll(next);return true;}
        catch(Exception e){message("保存失败，请检查空间和账号数量，暂时保留原验证器。");return false;}
    }
    int lastBatch, lastCount;final Set<Integer> scanned=new HashSet<>();
    void importCode(String s){
        try{
            Token.Page p=Token.parse(s);
            preview(p.items,p.count==1?"已识别 "+p.items.size()+" 项，请核对后保存。":"第 "+(p.index+1)+" / "+p.count+" 张二维码，识别到 "+p.items.size()+" 项。每张需单独确认。",p);
        }catch(Exception e){dashboard("已扫到二维码，但未解析出可用的 TOTP。请在 Google 里分组导出，检查是否包含 HOTP。");}
    }
    boolean contains(List<Token> list,Token t){for(Token x:list)if(x.same(t))return true;return false;}
    void preview(List<Token> data,String info,Token.Page p){
        ArrayList<Token> fresh=new ArrayList<>();int matched=0;
        for(Token t:data){if(contains(vault.items,t)){matched++;continue;}if(!contains(fresh,t))fresh.add(t);}
        boolean backup=p==null&&info.startsWith("已解密");
        begin(backup?"备份核对结果":"确认导入",info);
        if(p!=null){
            if(!p.skipped.isEmpty())text(page,"以下项目不会导入，请在原验证器中保留。\n"+TextUtils.join("、",p.skipped),15,AMBER,12);
            if(p.version!=1)text(page,"此迁移码版本较新，请逐项与原验证器核对。",14,AMBER,10);
        }
        if(backup){
            int missing=0;for(Token t:vault.items)if(!contains(data,t))missing++;
            text(page,missing==0?"备份包含本机全部 "+vault.items.size()+" 个验证码密钥及参数。":"这份备份缺少本机的 "+missing+" 项，建议重新导出。",16,missing==0?MINT:AMBER,16);
        }
        text(page,"新增 "+fresh.size()+" 项   ·   已有或重复 "+(data.size()-fresh.size())+" 项",15,MUTED,12);
        feedback();button(page,fresh.isEmpty()?"完成核对":"保存 "+fresh.size()+" 个新账号",true,()->{
            ArrayList<Token> next=new ArrayList<>(vault.items);next.addAll(fresh);if(!fresh.isEmpty()&&!commit(next))return;
            String msg="已新增 "+fresh.size()+" 项。";
            if(p!=null&&!p.skipped.isEmpty())msg+="有 "+p.skipped.size()+" 项未导入，请保留原验证器。";
            if(p!=null&&p.count>1){
                if(lastBatch!=p.batch||lastCount!=p.count){scanned.clear();lastBatch=p.batch;lastCount=p.count;}
                if(p.skipped.isEmpty())scanned.add(p.index);
                else scanned.remove(p.index);
                List<String> need=new ArrayList<>();for(int i=0;i<p.count;i++)if(!scanned.contains(i))need.add(String.valueOf(i+1));
                if(!need.isEmpty()){
                    begin("本批已完整核对 "+scanned.size()+" / "+p.count+" 张",msg);
                    text(page,"待核对第 "+TextUtils.join("、",need)+" 张",17,MINT,18);
                    text(page,"可按任意顺序扫码。若原码太密，请在 Google 中每次只勾选 3 至 5 个账号再导出。已保存的账号会自动去重。",14,MUTED,12);
                    button(page,"继续扫码",true,this::scan);button(page,"从图片识别",false,this::pickImage);button(page,"返回验证码",false,()->dashboard(""));return;
                }
                msg+="已核对全部 "+p.count+" 张。请对照验证码并导出备份。";
            }else if(!fresh.isEmpty())msg+="请和原验证器核对验证码。";
            dashboard(msg);
        });
        button(page,backup?"只核对，不合并":"取消",false,()->dashboard(""));
        for(Token t:data){LinearLayout card=column(page,12,true);text(card,(contains(vault.items,t)?"已有  ·  ":"")+t.issuer+"  "+t.name,16,WHITE,0);text(card,t.algo+"  /  "+t.digits+" 位  /  "+t.period+" 秒",13,MUTED,6);}
    }
    void backups(){
        begin("备份与恢复","备份通过本机主密码加密。请把文件另存到独立设备，并将密码分开保管。");
        LinearLayout b=column(page,20,true);text(b,"本机共 "+vault.items.size()+" 个账号",18,WHITE,0);
        String when=getSharedPreferences("backup",0).getString("when",null);
        text(b,when==null?"当前版本尚未导出":"最近导出  "+when,14,AMBER,8);
        if(!vault.items.isEmpty())button(page,"导出加密备份",true,()->{
            String file="Xingyao-"+new SimpleDateFormat("yyyyMMdd-HHmmss",Locale.ROOT).format(new Date())+".json";
            launch(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,file),SAVE);
        });
        button(page,"验证备份或合并账号",false,this::pick);
        text(page,"验证时会重新解密并比对密钥和参数。只有点保存才会合并，已有账号不会被覆盖。",14,MUTED,16);
        text(page,"加密格式采用 Aegis Vault v1。卸载应用会删除本机数据，导出文件请在独立位置保留两份。",14,MUTED,14);
        button(page,"返回验证码",false,()->dashboard(""));feedback();
    }
    void pick(){ launch(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),LOAD); }
    void launch(Intent intent,int code){
        quick.cancel();autoPrompt=false;request=code;until=SystemClock.elapsedRealtime()+120000;
        try{startActivityForResult(intent,code);}catch(Exception e){request=0;message("未找到可用的系统组件");}
    }
    byte[] read(Uri uri) throws Exception {
        try(InputStream in=getContentResolver().openInputStream(uri);ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] buf=new byte[8192];int n;while((n=in.read(buf))>0){if(n+out.size()>Vault.MAX)throw new IOException();out.write(buf,0,n);}return out.toByteArray();
        }
    }
    void save(Uri uri){
        final byte[] data;try{data=vault.export(vault.items);}catch(Exception e){message("加密失败，请重试");return;}
        int rev=epoch;working=true;message("正在保存并回读文件…");
        IO.execute(()->{
            int state=0;
            try{
                try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){out.write(data);out.flush();}
                state=1;if(Arrays.equals(data,read(uri)))state=2;
            }catch(Exception ignored){}
            final int result=state;
            runOnUiThread(()->{
                if(epoch!=rev||isDestroyed())return;working=false;
                if(result==2){String when=new SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.ROOT).format(new Date());
                    getSharedPreferences("backup",0).edit().putString("when",when).apply();backups();message("已导出，文件回读一致。请点“验证备份或合并账号”试一次解密。");}
                else message(result==0?"写入失败，请选择其他存储位置":"未通过回读核对，请另存到本地并验证备份。");
            });
        });
    }
    @Override protected void onActivityResult(int req,int result,Intent data){
        super.onActivityResult(req,result,data);request=0;handler.removeCallbacks(timeout);
        if(SystemClock.elapsedRealtime()>=until&&vault!=null)lock();
        if(result!=RESULT_OK||data==null)return;
        if(req==SCAN){style.feel(root);String qr=data.getStringExtra("qr");if(vault!=null)importCode(qr);else message("已自动锁定，请解锁后重新扫码");return;}
        Uri uri=data.getData();if(uri==null||!"content".equals(uri.getScheme())){message("请选择系统文件管理器中的文件");return;}
        if(req==IMAGE){importImage(uri);return;}
        if(req==SAVE){if(vault!=null)save(uri);else message("已锁定，导出未完成，请重新操作");}
        if(req==LOAD){
            if(vault==null&&exists()){message("请先解锁，再选择备份");return;}
            boolean restore=vault==null;
            begin(restore?"恢复保险库":"验证备份",restore?"输入导出时的主密码。恢复后仍使用此密码解锁。":"请输入该文件的备份密码。核对不会改动本机账号。");
            EditText pass=field("备份密码",true);feedback();
            button(page,restore?"解密并恢复":"解密并核对",true,()->{if(pass.length()>0)unlock(pass,uri,false);else message("请输入密码");});
            button(page,"取消",false,()->{if(restore)login();else backups();});
        }
    }
}
