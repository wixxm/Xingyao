package cn.wikjx.xingyao;
import android.graphics.*;
import android.view.View;
import android.widget.TextView;
import android.view.Gravity;

final class Art extends View {
    final Main a;final String what;final int color;
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    Art(Main a,String icon,int color){super(a);this.a=a;what=icon;this.color=color;}
    void line(Canvas c,float x,float y,float z,float w){c.drawLine(x,y,z,w,p);}
    void sparkle(Canvas c,float x,float y,float r){
        Path s=new Path();s.moveTo(x,y-r);s.quadTo(x,y,x+r,y);s.quadTo(x,y,x,y+r);s.quadTo(x,y,x-r,y);s.quadTo(x,y,x,y-r);c.drawPath(s,p);
    }
    @Override protected void onDraw(Canvas c){
        int d=Math.min(getWidth(),getHeight());c.translate(getWidth()/2f,getHeight()/2f);
        float z=d/(what.equals("sky")?110f:44f);c.scale(z,z);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.9f);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);p.setColor(color);
        switch(what){
            case "sky":
                p.setStrokeWidth(.65f);p.setAlpha(65);c.drawCircle(0,0,43,p);c.drawCircle(0,0,32,p);
                c.rotate(-29);c.drawOval(-54,-22,54,22,p);c.rotate(29);p.setStyle(Paint.Style.FILL);p.setAlpha(255);
                c.drawCircle(35,-25,2,p);c.drawCircle(-27,17,2.6f,p);sparkle(c,0,0,32);sparkle(c,28,22,7);p.setColor(a.AMBER);sparkle(c,-30,-28,8);break;
            case "plus":p.setStrokeWidth(2.4f);line(c,-9,0,9,0);line(c,0,-9,0,9);break;
            case "lock":c.drawRoundRect(-8,-2,8,10,3,3,p);c.drawArc(-5,-11,5,4,180,180,false,p);line(c,0,3,0,5);break;
            case "back":line(c,-8,0,0,-8);line(c,-8,0,0,8);line(c,-8,0,10,0);break;
            case "unsaved":
            case "backup":
                c.drawRoundRect(-9,-6,9,10,3,3,p);c.drawRoundRect(-11,-10,11,-6,1.8f,1.8f,p);
                line(c,0,6,0,-2);line(c,0,-2,-3,1);line(c,0,-2,3,1);
                if(what.equals("unsaved")){
                    p.setStyle(Paint.Style.FILL);p.setColor(a.BG);c.drawCircle(10,-9,5,p);
                    p.setColor(a.AMBER);c.drawCircle(10,-9,3.5f,p);
                }
                break;
            case "settings":
                for(int i=0;i<3;i++){int y=(i-1)*7,x=i==1?4:-4;line(c,-10,y,x-3,y);line(c,x+3,y,10,y);c.drawCircle(x,y,2.5f,p);}break;
            case "scan":for(int i=0;i<4;i++){line(c,-9,-4,-9,-9);line(c,-9,-9,-4,-9);c.rotate(90);}line(c,-7,0,7,0);break;
            case "photo":c.drawRoundRect(-10,-9,10,9,2,2,p);c.drawCircle(-4,-3,1.4f,p);line(c,-9,6,-3,1);line(c,-3,1,0,4);line(c,0,4,5,-2);line(c,5,-2,10,3);break;
            case "edit":c.rotate(43);c.drawRoundRect(-3,-11,3,6,1,1,p);line(c,-3,6,0,11);line(c,3,6,0,11);line(c,-3,-7,3,-7);break;
            case "file":c.drawRoundRect(-8,-10,8,10,2,2,p);line(c,-4,-5,4,-5);line(c,-4,0,4,0);line(c,-4,5,0,5);break;
            case "moon":c.drawArc(-10,-10,10,10,-5,277,false,p);c.drawArc(-1,-17,17,1,84,104,false,p);break;
            case "sun":c.drawCircle(0,0,5,p);for(int i=0;i<8;i++){line(c,0,-9,0,-11);c.rotate(45);}break;
            case "print":
                for(int i=0;i<3;i++){float r=4+i*3.4f;c.drawArc(-r,-r,r,r,184,170,false,p);}
                for(int i=-2;i<=2;i++){Path path=new Path();float x=i*3.5f;path.moveTo(x,1);path.quadTo(x,6,x-2,11-Math.abs(i)*1.6f);c.drawPath(path,p);}break;
        }
    }
    static final class Timer extends TextView {
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);float fraction;
        Timer(Main a){super(a);setGravity(Gravity.CENTER);setTextSize(13);setTypeface(Typeface.DEFAULT_BOLD);setIncludeFontPadding(false);p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(a.dp(3));}
        void show(int left,int period,int tint){fraction=left/(float)period;setTextColor(tint);setText(left>99?"…":Integer.toString(left));setContentDescription("剩余 "+left+" 秒");invalidate();}
        @Override protected void onDraw(Canvas c){float d=getWidth()/2f,r=d-p.getStrokeWidth();p.setColor(getCurrentTextColor());p.setAlpha(42);c.drawCircle(d,d,r,p);p.setAlpha(255);c.drawArc(d-r,d-r,d+r,d+r,-90,360*fraction,false,p);super.onDraw(c);}
    }
}
