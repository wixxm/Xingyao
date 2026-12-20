package cn.wikjx.xingyao;

import android.animation.*;
import android.view.View;
import android.view.animation.PathInterpolator;

/** All transitions are cosmetic. Navigation, locking and code replacement are immediate. */
final class Motion {
    static final PathInterpolator OUT = new PathInterpolator(.2f, .82f, .22f, 1f);
    static final PathInterpolator IN = new PathInterpolator(.42f, 0, .8f, .5f);
    static boolean enabled(View view) {
        return ValueAnimator.areAnimatorsEnabled() && (!(view.getContext() instanceof Main)
            || ((Main)view.getContext()).style.motion);
    }

    static void press(View view, float amount) {
        if (!enabled(view)) return;
        StateListAnimator states = new StateListAnimator();
        states.addState(new int[]{android.R.attr.state_pressed}, scale(view,amount,76));
        states.addState(new int[]{}, scale(view,1,145));
        view.setStateListAnimator(states);
    }
    private static Animator scale(View v,float to,int duration) {
        ObjectAnimator a = ObjectAnimator.ofPropertyValuesHolder(v,
            PropertyValuesHolder.ofFloat(View.SCALE_X,to),PropertyValuesHolder.ofFloat(View.SCALE_Y,to));
        a.setDuration(duration);a.setInterpolator(OUT);return a;
    }
    static void enter(View v,int x,int y,int delay,int duration) {
        if (!enabled(v)) return;
        v.animate().cancel();v.setAlpha(.24f);v.setTranslationX(x);v.setTranslationY(y);
        v.animate().alpha(1).translationX(0).translationY(0).setStartDelay(delay)
            .setInterpolator(OUT).setDuration(duration).start();
    }
    static void renew(View digits,int distance) {
        if (!enabled(digits) || !digits.isShown()) return;
        digits.animate().cancel();digits.setAlpha(.68f);digits.setTranslationY(distance);
        digits.animate().translationY(0).alpha(1).setStartDelay(0).setDuration(165).setInterpolator(OUT).start();
    }
    static void rotate(View v,float angle) {
        v.animate().cancel();
        if (!enabled(v)) {v.setRotation(angle);return;}
        v.animate().rotation(angle).setStartDelay(0).setDuration(210).setInterpolator(OUT).start();
    }
}
