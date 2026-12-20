package cn.wikjx.xingyao;

import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.Build;
import android.view.*;
import android.widget.*;
import static android.view.Gravity.*;

/** UI preferences never enter the encrypted account database. */
final class Studio {
    final Main a;
    final SharedPreferences prefs;
    static final String[] PALETTES={"星海蓝","极光薄荷","星云紫","日落橙","玫瑰红","系统取色"};
    static final String[] DENSITIES={"紧凑","标准","舒适"};
    static final String[] DIALS={"扇形","圆环","数字","进度条"};
    static final int[] DAY={0xff185bcc,0xff007662,0xff6844c6,0xffad4d12,0xffb52d60};
    static final int[] NIGHT={0xff8ac3ff,0xff68e5c4,0xffbfa6ff,0xffffb47b,0xffff9abc};
    int theme,density,dial;
    boolean oled,glass,motion,haptics;
    Studio(Main owner){a=owner;prefs=a.getSharedPreferences("ui",0);}
    int read(String key,int def,int count){int v=prefs.getInt(key,def);return v>=0&&v<count?v:def;}
    int accent(int index){
        if(index==5 && Build.VERSION.SDK_INT>=31){
            try{return a.getColor(a.dark?android.R.color.system_accent1_200:android.R.color.system_accent1_700);}
            catch(RuntimeException ignored){}
        }
        return (a.dark?NIGHT:DAY)[index==5?0:index];
    }
    static int mix(int base,int tint,float fraction){
        float keep=1-fraction;
        return Color.rgb(Math.round(Color.red(base)*keep+Color.red(tint)*fraction),
            Math.round(Color.green(base)*keep+Color.green(tint)*fraction),
            Math.round(Color.blue(base)*keep+Color.blue(tint)*fraction));
    }
    static int alpha(int color,int amount){return (color&0xffffff)|(amount<<24);}
    void apply(){
        theme=read("tone",0,Build.VERSION.SDK_INT>=31?6:5);
        density=read("spacing",1,3);dial=read("dial",0,4);
        oled=prefs.getBoolean("oled",false);glass=prefs.getBoolean("glass",true);
        motion=prefs.getBoolean("motion",true);haptics=prefs.getBoolean("haptics",true);
        a.blue=accent(theme);a.MINT=a.blue;
        if(a.dark){
            a.BG=oled?Color.BLACK:mix(0xff08121e,a.blue,.024f);
            a.PANEL=oled?0xff111316:mix(0xff111e2a,a.blue,.061f);
            a.SOFT=mix(a.PANEL,a.blue,.12f);a.rule=mix(a.BG,0xffaec2db,.15f);
            a.WHITE=0xfff0f5fc;a.MUTED=0xffb0c1d1;a.AMBER=0xffffc375;a.RED=0xffff8b84;
        }else{
            a.BG=mix(Color.WHITE,a.blue,.044f);a.PANEL=Color.WHITE;
            a.SOFT=mix(Color.WHITE,a.blue,.084f);a.rule=0xffe1e7ed;
            a.WHITE=0xff152639;a.MUTED=0xff53677a;a.AMBER=0xffa55005;a.RED=0xffc1333b;
        }
    }
    GradientDrawable surface(int radius,boolean floating){
        if(!glass)return a.bg(floating?a.PANEL:a.SOFT,radius);
        int base=floating?a.PANEL:(a.dark?a.PANEL:a.SOFT);
        int top=mix(base,0xffffffff,a.dark?.08f:.62f);
        int end=mix(base,a.blue,a.dark?.085f:.075f);
        GradientDrawable layer=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{alpha(top,245),alpha(base, floating?238:219),alpha(end,237)});
        layer.setCornerRadius(a.dp(radius));
        layer.setStroke(Math.max(1,a.dp(1)),a.dark?0x35ffffff:alpha(a.blue,34));return layer;
    }
    GradientDrawable tint(int radius){
        if(!glass)return a.bg(a.blue,radius);
        GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{mix(a.blue,Color.WHITE,a.dark?.21f:.095f),a.blue,mix(a.blue,0xff143857,.10f)});
        d.setCornerRadius(a.dp(radius));d.setStroke(Math.max(1,a.dp(1)),0x5cffffff);return d;
    }
    private static final class Blur {
        static void set(View v,float radius){
            v.setRenderEffect(radius>0?RenderEffect.createBlurEffect(radius,radius,Shader.TileMode.CLAMP):null);
        }
    }
    void obscure(boolean visible){
        if(Build.VERSION.SDK_INT>=31 && a.shell.isHardwareAccelerated()){
            try{Blur.set(a.shell,visible&&glass?Math.min(24,a.dp(6)):0);}catch(RuntimeException ignored){}
        }
    }
    void feel(View v){if(haptics&&!a.away)v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);}
    void group(String name){a.text(a.page,name,13,a.blue,20).setTypeface(Typeface.create("sans-serif-medium",0));}
    LinearLayout card(){return a.column(a.page,8,true);}
    void toggle(LinearLayout box,String label,String id,boolean value,Runnable after){
        Switch sw=new Switch(a);sw.setText(label);sw.setTextColor(a.WHITE);sw.setTextSize(16);sw.setMinHeight(a.dp(49));
        sw.setFilterTouchesWhenObscured(true);sw.setChecked(value);a.add(box,sw,0);
        sw.setTrackTintList(new ColorStateList(new int[][]{{android.R.attr.state_checked},{}},new int[]{a.blue,a.MUTED}));
        sw.setThumbTintList(ColorStateList.valueOf(a.PANEL));
        sw.setOnCheckedChangeListener((b,on)->{
            prefs.edit().putBoolean(id,on).apply();if(!id.equals("haptics")||on)feel(sw);after.run();
        });
    }
    void link(LinearLayout parent,String name,String value,Runnable fn){
        LinearLayout line=a.column(parent,0,false);line.setOrientation(LinearLayout.HORIZONTAL);line.setGravity(CENTER_VERTICAL);
        line.setMinimumHeight(a.dp(52));line.setPadding(a.dp(2),0,a.dp(2),0);
        TextView label=a.text(line,name,16,a.WHITE,0);label.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
        TextView tip=a.text(line,value+"  ›",14,a.MUTED,0);tip.setLayoutParams(new LinearLayout.LayoutParams(-2,-2));
        line.setBackground(new RippleDrawable(ColorStateList.valueOf(alpha(a.blue,38)),null,a.bg(a.PANEL,12)));
        a.action(line,name,fn);
    }
    void select(String key,int value){
        int y=a.scroll.getScrollY();prefs.edit().putInt(key,value).apply();a.palette();if(key.equals("mode")&&!a.inStudio)a.settings("");else appearance(y);
    }
    private void selectAt(View view,String key,int value){
        int[] at=new int[2];view.getLocationInWindow(at);
        int x=at[0]+view.getWidth()/2,y=at[1]+view.getHeight()/2;
        select(key,value);
        View screen=a.page;
        if(!Motion.enabled(screen)||!a.root.isHardwareAccelerated())return;
        screen.animate().cancel();screen.setTranslationX(0);screen.setTranslationY(0);screen.setAlpha(1);
        screen.post(()->{
            if(a.page!=screen||!screen.isAttachedToWindow()||screen.getWidth()==0||a.away)return;
            int[] offset=new int[2];screen.getLocationInWindow(offset);
            int cx=x-offset[0],cy=y-offset[1];
            float radius=(float)Math.hypot(Math.max(cx,screen.getWidth()-cx),Math.max(cy,screen.getHeight()-cy));
            android.animation.Animator reveal=ViewAnimationUtils.createCircularReveal(screen,cx,cy,a.dp(48),radius);
            reveal.setDuration(280);reveal.setInterpolator(Motion.OUT);reveal.start();
        });
    }
    void segments(LinearLayout parent,String key,String[] values,int current){
        LinearLayout strip=a.column(parent,9,false);strip.setOrientation(LinearLayout.HORIZONTAL);strip.setBackground(a.bg(a.SOFT,16));
        strip.setPadding(a.dp(3),a.dp(3),a.dp(3),a.dp(3));
        for(int i=0;i<values.length;i++){
            final int selected=i;
            TextView item=a.text(strip,values[i],14,i==current?(a.dark?a.BG:Color.WHITE):a.WHITE,0);
            item.setGravity(CENTER);item.setMinHeight(a.dp(42));item.setPadding(a.dp(2),a.dp(4),a.dp(2),a.dp(4));
            item.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));item.setSelected(i==current);
            if(i==current)item.setBackground(tint(13));
            a.action(item,values[i],()->{
                if(selected==current)return;
                if(key.equals("mode"))selectAt(item,key,selected);else select(key,selected);
            });
        }
    }
    void mode(LinearLayout parent){segments(parent,"mode",new String[]{"跟随系统","白天","深色"},a.mode);}
    void appearance(int position){
        a.begin("外观与交互","");a.inStudio=true;a.panelBack=()->a.settings("");
        LinearLayout preview=card();preview.setBackground(surface(22,true));
        a.text(preview,"样式预览  ·  示例账号",14,a.MUTED,0);
        LinearLayout sample=a.column(preview,0,false);sample.setOrientation(LinearLayout.HORIZONTAL);sample.setGravity(CENTER_VERTICAL);
        TextView digits=new TextView(a);digits.setText("368 592");CodeRow.typography(a,digits,6);digits.setTextColor(a.blue);
        sample.addView(digits,new LinearLayout.LayoutParams(0,a.dp(codeHeight()),1));
        CodeRow.Dial timer=new CodeRow.Dial(a,30);sample.addView(timer,a.dp(dialWidth()),a.dp(40));timer.update(a.blue,20);
        group("显示模式");mode(a.page);
        group("主题颜色   ·   "+PALETTES[theme]);
        LinearLayout colors=a.column(a.page,6,false);colors.setOrientation(LinearLayout.HORIZONTAL);
        for(int i=0;i<(Build.VERSION.SDK_INT>=31?6:5);i++){
            final int index=i;TextView dot=new TextView(a);dot.setGravity(CENTER);dot.setTextSize(16);
            dot.setTextColor(a.dark?a.BG:Color.WHITE);dot.setText(i==theme?"✓":(i==5?"◈":""));dot.setSelected(i==theme);
            dot.setTypeface(Typeface.DEFAULT_BOLD);dot.setTooltipText(PALETTES[i]);
            FrameLayout wrap=new FrameLayout(a);colors.addView(wrap,new LinearLayout.LayoutParams(0,a.dp(48),1));
            GradientDrawable circle=a.bg(accent(i),22);if(i==theme)circle.setStroke(a.dp(2),alpha(a.WHITE,65));
            dot.setBackground(circle);wrap.addView(dot,new FrameLayout.LayoutParams(a.dp(35),a.dp(35),CENTER));
            a.action(wrap,PALETTES[i],()->{if(index!=theme)selectAt(wrap,"tone",index);});
        }
        group("验证码布局");segments(a.page,"spacing",DENSITIES,density);
        group("倒计时样式");segments(a.page,"dial",DIALS,dial);
        LinearLayout options=card();
        toggle(options,"玻璃效果","glass",glass,()->select("tone",theme));
        toggle(options,"OLED 纯黑背景","oled",oled,()->select("tone",theme));
        a.text(options,"纯黑背景仅在深色模式下生效。",13,a.MUTED,0);
        toggle(options,"界面动效","motion",motion,()->select("tone",theme));
        toggle(options,"触感反馈","haptics",haptics,()->{haptics=prefs.getBoolean("haptics",true);});
        a.button(a.page,"返回设置",false,a.panelBack);
        LinearLayout screen=a.page;
        if(position>0)screen.addOnLayoutChangeListener(new View.OnLayoutChangeListener(){
            public void onLayoutChange(View v,int l,int t,int r,int b,int ol,int ot,int or,int ob){v.removeOnLayoutChangeListener(this);if(screen==a.page)a.scroll.scrollTo(0,position);}
        });
    }
    int codeHeight(){return density==0?41:density==2?56:47;}
    int dialWidth(){return dial==3?54:dial==2?50:36;}
    void about(){
        a.begin("关于星钥","");a.panelBack=()->a.settings("");
        LinearLayout panel=card();panel.setGravity(CENTER_HORIZONTAL);panel.setBackground(surface(22,true));
        panel.addView(new Art(a,"sky",a.blue),a.dp(90),a.dp(90));
        a.text(panel,"星钥  " + a.installed(),20,a.WHITE,5).setGravity(CENTER);
        a.text(panel,"离线两步验证器  ·  无联网权限",14,a.MUTED,10).setGravity(CENTER);
        group("安全与备份");
        a.text(a.page,"验证码由本机时间和密钥生成。请保留原验证器与恢复码，定期导出并验证加密备份。迁移二维码包含密钥，请勿发给他人。",15,a.WHITE,8);
        LinearLayout more=card();
        link(more,"版本与更新","浏览器",()->visit("releases"));link(more,"使用指南","浏览器",()->visit("blob/main/Guide.md"));
        link(more,"GitHub 仓库","浏览器",()->visit(""));
        a.text(a.page,"外部链接由浏览器打开，私有仓库需登录有权限的 GitHub 账号。",13,a.MUTED,9);
        group("开源组件");a.text(a.page,"ZXing Core 3.5.3 · scrypt 1.4.0\nApache License 2.0",14,a.MUTED,10);
        a.button(a.page,"查看第三方许可",false,this::licenses);
    }
    void licenses(){
        a.begin("第三方许可","");a.panelBack=this::about;
        for(String f:new String[]{"ZXing-LICENSE.txt","scrypt-LICENSE.txt"}){
            try(java.util.Scanner s=new java.util.Scanner(a.getAssets().open(f),"UTF-8")){
                group(f);a.text(a.page,s.useDelimiter("\\A").next(),13,a.WHITE,12);
            }catch(Exception e){a.text(a.page,"许可文件无法打开",14,a.MUTED,9);}
        }
    }
    void visit(String path){
        try{a.startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://github.com/wixxm/Xingyao/"+path)));}
        catch(ActivityNotFoundException e){a.message("未找到浏览器");}
    }
}
