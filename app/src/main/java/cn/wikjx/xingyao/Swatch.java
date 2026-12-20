package cn.wikjx.xingyao;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.RadioButton;

/** The whole cell handles taps, tooltips, keyboard and accessibility actions. */
final class Swatch extends View {
    private final Main owner;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path check = new Path();
    private final int color;
    private final boolean system;

    Swatch(Main a, int index) {
        super(a);
        owner = a;
        color = a.style.accent(index);
        system = index == 5;
        setSelected(a.style.theme == index);
        setTooltipText(Studio.PALETTES[index]);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName(RadioButton.class.getName());
        info.setCheckable(true);
        info.setChecked(isSelected());
    }

    @Override protected void onDraw(Canvas c) {
        float half = Math.min(getWidth(), getHeight()) * .5f;
        if (half < 1) return;
        c.translate(getWidth()*.5f, getHeight()*.5f);
        float s = Math.min(half / 24f, getResources().getDisplayMetrics().density);
        c.scale(s,s);
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        c.drawCircle(0,0,16,p);
        p.setStrokeWidth(2);
        p.setStyle(Paint.Style.STROKE);
        if(isSelected() || isFocused()) c.drawCircle(0,0,20,p);
        p.setColor(owner.dark ? owner.BG : 0xffffffff);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        if(isSelected()) {
            p.setStrokeWidth(2.6f);
            check.rewind();check.moveTo(-6,0);check.lineTo(-1.6f,4.4f);check.lineTo(6,-4);
            c.drawPath(check,p);
        } else if(system) {
            c.rotate(45);c.drawRoundRect(-6,-6,6,6,2,2,p);c.drawCircle(0,0,1.4f,p);
        }
    }
}
