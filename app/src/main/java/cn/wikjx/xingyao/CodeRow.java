package cn.wikjx.xingyao;

import android.graphics.*;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.util.TypedValue;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.*;
import java.util.Locale;

/** A flat account row. The digits are replaced before the transition starts. */
final class CodeRow extends LinearLayout {
    final Main a;
    final Token token;
    final TextView digits,label;
    final View separator;
    final Dial dial;
    final String key;
    long cycle=Long.MIN_VALUE;

    CodeRow(Main owner,Token item){
        super(owner);a=owner;token=item;
        setOrientation(VERTICAL);setFocusable(true);setFilterTouchesWhenObscured(true);
        setBackground(new RippleDrawable(ColorStateList.valueOf(a.dark?0x2548b9ff:0x191052b8),null,a.bg(a.PANEL,12)));
        Motion.press(this,.986f);
        separator=new View(a);separator.setBackgroundColor(a.rule);addView(separator,-1,Math.max(1,a.dp(1)/2));
        String title=item.issuer.isEmpty()||item.issuer.equals(item.name)?item.name:item.issuer+": "+item.name;
        key=title.toLowerCase(Locale.ROOT);
        LinearLayout body=a.column(this,0,false);body.setOrientation(HORIZONTAL);body.setGravity(Gravity.CENTER_VERTICAL);
        int side=a.dp(34+a.style.density*3);
        body.addView(new ServiceIcon(a,item),side,side);
        LinearLayout content=a.column(body,0,false);content.setPadding(a.dp(12),0,0,0);
        content.setLayoutParams(new LayoutParams(0,-2,1));
        label=a.text(content,title,a.style.density==0?15:16,a.WHITE,8+a.style.density*3);
        if(item.favorite)label.setContentDescription("常用，"+title);
        label.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        label.setTextDirection(TEXT_DIRECTION_FIRST_STRONG);label.setMaxLines(2);label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout line=a.column(content,3,false);line.setOrientation(HORIZONTAL);line.setGravity(Gravity.CENTER_VERTICAL);
        line.setPadding(0,0,0,a.dp(6+a.style.density*3));line.setLayoutDirection(LAYOUT_DIRECTION_LTR);
        digits=new TextView(a);typography(a,digits,item.digits);digits.setTextColor(a.blue);
        line.addView(digits,new LayoutParams(0,a.dp(a.style.codeHeight()),1));
        dial=new Dial(a,item.period);line.addView(dial,a.dp(a.style.dialWidth()),a.dp(36));
    }
    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info){
        super.onInitializeAccessibilityNodeInfo(info);
        if(isClickable())info.addAction(new AccessibilityNodeInfo.AccessibilityAction(AccessibilityNodeInfo.ACTION_CLICK,"复制验证码"));
        if(isLongClickable())info.addAction(new AccessibilityNodeInfo.AccessibilityAction(AccessibilityNodeInfo.ACTION_LONG_CLICK,"查看账号详情"));
    }
    static void typography(Main a,TextView v,int count){
        v.setIncludeFontPadding(false);v.setMaxLines(1);v.setHorizontallyScrolling(false);v.setTextDirection(TEXT_DIRECTION_LTR);
        v.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));v.setFontFeatureSettings("'tnum' 1, 'lnum' 1");
        v.setLetterSpacing(.032f);v.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        int max=32+a.style.density*6-(count==8?3:0);
        v.setAutoSizeTextTypeUniformWithConfiguration(12,max,1,TypedValue.COMPLEX_UNIT_SP);
    }

    void update(long ms,boolean animate){
        long seconds=ms/1000, next=seconds/token.period;
        int left=token.period-(int)(seconds%token.period);
        int accent=token.period<=5?a.blue:left<=2?a.RED:left<=5?a.AMBER:a.blue;
        if(cycle!=next){
            try{
                String value=token.code(seconds);int split=value.length()/2;
                digits.setText(value.substring(0,split)+" "+value.substring(split));
                if(animate&&cycle!=Long.MIN_VALUE&&getLocalVisibleRect(dial.area))Motion.renew(digits,a.dp(4));
                cycle=next;
            }catch(Exception invalid){digits.setText("不可用");}
        }
        if(digits.getCurrentTextColor()!=accent)digits.setTextColor(accent);
        dial.update(accent,left);
    }

    static final class Dial extends View {
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        final Rect area=new Rect();final int period;
        int tint,remaining;
        Dial(Main a,int period){super(a);this.period=period;}
        void update(int color,int left){
            tint=color;remaining=left;setContentDescription("剩余 "+left+" 秒");invalidate();
        }
        @Override protected void onDraw(Canvas c){
            Main a=(Main)getContext();int type=a.style.dial;
            float x=getWidth()*.5f,y=getHeight()*.5f,r=Math.min(x,y)*.68f;
            paint.setStyle(Paint.Style.FILL);paint.setColor(tint);
            if(type==2){
                paint.setTextAlign(Paint.Align.CENTER);paint.setTypeface(Typeface.create("sans-serif-medium",0));
                String label=remaining+"s";paint.setTextSize(a.dp(16));float measured=paint.measureText(label);
                if(measured>getWidth()-a.dp(2))paint.setTextSize(paint.getTextSize()*(getWidth()-a.dp(2))/measured);
                c.drawText(label,x,y-(paint.descent()+paint.ascent())*.5f,paint);return;
            }
            boolean smooth=Motion.enabled(this)&&isShown()&&!a.away&&getLocalVisibleRect(area);
            float fraction=remaining/(float)period;
            if(smooth)fraction=1f-(System.currentTimeMillis()%(1000L*period))/(period*1000f);
            if(type==3){
                float hh=a.dp(3);paint.setAlpha(42);c.drawRoundRect(0,y-hh,x*2,y+hh,hh,hh,paint);
                paint.setAlpha(255);c.drawRoundRect(0,y-hh,x*2*fraction,y+hh,hh,hh,paint);
            }else{
                if(type==1){paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(a.dp(3));paint.setStrokeCap(Paint.Cap.ROUND);}
                paint.setAlpha(34);c.drawCircle(x,y,r,paint);paint.setAlpha(255);
                c.drawArc(x-r,y-r,x+r,y+r,-90,-360f*fraction,type==0,paint);
            }
            if(smooth)postInvalidateDelayed(100);
        }
    }
}
