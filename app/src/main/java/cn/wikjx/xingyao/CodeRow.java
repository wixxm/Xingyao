package cn.wikjx.xingyao;

import android.graphics.*;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.util.TypedValue;
import android.view.*;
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
        label=a.text(this,title,16,a.WHITE,12);label.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        label.setTextDirection(TEXT_DIRECTION_FIRST_STRONG);label.setMaxLines(2);label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout line=a.column(this,3,false);line.setOrientation(HORIZONTAL);line.setGravity(Gravity.CENTER_VERTICAL);
        line.setPadding(0,0,0,a.dp(10));line.setLayoutDirection(LAYOUT_DIRECTION_LTR);
        digits=new TextView(a);digits.setIncludeFontPadding(false);digits.setMaxLines(1);digits.setHorizontallyScrolling(false);digits.setTextDirection(TEXT_DIRECTION_LTR);
        digits.setTextColor(a.blue);digits.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));digits.setFontFeatureSettings("tnum");
        digits.setLetterSpacing(.024f);digits.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        digits.setAutoSizeTextTypeUniformWithConfiguration(14,item.digits==8?36:40,1,TypedValue.COMPLEX_UNIT_SP);
        line.addView(digits,new LayoutParams(0,a.dp(49),1));
        dial=new Dial(a,item.period);line.addView(dial,a.dp(36),a.dp(36));
    }

    void update(long ms,boolean animate){
        long seconds=ms/1000, next=seconds/token.period;
        int left=token.period-(int)(seconds%token.period);
        int accent=left<=5&&token.period>5?a.AMBER:a.blue;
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
            float mid=getWidth()*.5f, r=getWidth()*.35f;
            paint.setColor(tint);paint.setAlpha(28);c.drawCircle(mid,mid,r,paint);
            boolean smooth=Motion.enabled()&&isShown()&&getLocalVisibleRect(area);
            float fraction=remaining/(float)period;
            if(smooth)fraction=1f-(System.currentTimeMillis()%(1000L*period))/(period*1000f);
            paint.setAlpha(255);c.drawArc(mid-r,mid-r,mid+r,mid+r,-90,-360f*fraction,true,paint);
            if(smooth)postInvalidateDelayed(83);
        }
    }
}
