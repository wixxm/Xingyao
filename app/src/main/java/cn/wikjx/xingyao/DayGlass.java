package cn.wikjx.xingyao;

import android.graphics.*;
import android.graphics.drawable.GradientDrawable;

/** Frosted day surfaces. The highlight is drawn behind text, without screen capture. */
final class DayGlass extends GradientDrawable {
    private final int accent;
    private final float radius, stroke;
    private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint reflection = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF frame = new RectF();
    private final Path clip = new Path();

    DayGlass(Main a, int dpRadius, boolean floating) {
        super(Orientation.TL_BR, new int[]{0xfaffffff,
            Studio.alpha(Studio.mix(Color.WHITE,a.blue,.095f),floating?205:220),
            Studio.alpha(Studio.mix(Color.WHITE,a.blue,floating?.16f:.21f),floating?228:246)});
        accent=a.blue;
        radius=a.dp(dpRadius);
        stroke=Math.max(1f,a.getResources().getDisplayMetrics().density*.9f);
        setCornerRadius(radius);
        setStroke(Math.max(1,a.dp(1)),Studio.alpha(accent,48));
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeWidth(stroke);
    }

    @Override protected void onBoundsChange(Rect b) {
        super.onBoundsChange(b);
        if(b.isEmpty())return;
        frame.set(b);frame.inset(stroke*1.3f,stroke*1.3f);
        clip.rewind();clip.addRoundRect(frame,radius,radius,Path.Direction.CW);
        rim.setShader(new LinearGradient(0,b.top,0,b.bottom,
            new int[]{0xffffffff,0x8affffff,Studio.alpha(accent,34),0xbaffffff},
            new float[]{0,.42f,.86f,1},Shader.TileMode.CLAMP));
        reflection.setShader(new LinearGradient(b.left,b.top,b.right,b.top+b.height()*.45f,
            new int[]{0x00ffffff,0x4cffffff,0x09ffffff,0x00ffffff,0x46ffffff,0x00ffffff},
            new float[]{0,.22f,.38f,.50f,.72f,1},Shader.TileMode.CLAMP));
    }

    @Override public void draw(Canvas canvas) {
        super.draw(canvas);
        if(frame.isEmpty())return;
        reflection.setAlpha(getAlpha());rim.setAlpha(getAlpha());
        canvas.drawPath(clip,reflection);
        canvas.drawPath(clip,rim);
    }
}
