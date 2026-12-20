package cn.wikjx.xingyao;

import android.os.Looper;
import android.os.SystemClock;
import android.view.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;

/** Dispatch through the row so child views cannot silently swallow a real finger tap. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=35,manifest=Config.NONE,packageName="cn.wikjx.xingyao")
@GraphicsMode(GraphicsMode.Mode.LEGACY)
public class PaletteTouch {
    private void tap(Main a,int index,boolean edge) {
        String name=Studio.PALETTES[index];
        View target=a.page.findViewWithTag(name);
        if(target==null)target=byDescription(a.page,name);
        assertNotNull(name,target);
        ViewGroup row=(ViewGroup)target.getParent();
        int exact=View.MeasureSpec.EXACTLY;
        row.measure(View.MeasureSpec.makeMeasureSpec(a.dp(280),exact),View.MeasureSpec.makeMeasureSpec(a.dp(48),exact));
        row.layout(0,0,a.dp(280),a.dp(48));
        float x=target.getLeft()+(edge?a.dp(3):target.getWidth()/2f), y=target.getTop()+target.getHeight()/2f;
        long start=SystemClock.uptimeMillis();
        for(int action:new int[]{MotionEvent.ACTION_DOWN,MotionEvent.ACTION_UP}){
            MotionEvent event=MotionEvent.obtain(start,start+action*45,action,x,y,0);
            event.setSource(InputDevice.SOURCE_TOUCHSCREEN);
            assertTrue(row.dispatchTouchEvent(event));event.recycle();
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertEquals(name+(edge?" edge":" center"),index,a.style.theme);
        assertEquals(index,a.style.prefs.getInt("tone",-1));
        assertEquals(a.style.accent(index),a.blue);
    }
    private View byDescription(View v,String name){
        if(name.equals(v.getContentDescription()))return v;
        if(v instanceof ViewGroup){ViewGroup group=(ViewGroup)v;
            for(int i=0;i<group.getChildCount();i++){
                View found=byDescription(group.getChildAt(i),name);if(found!=null)return found;
            }
        }
        return null;
    }
    @Test public void touchPalette(){
        var controller=Robolectric.buildActivity(Main.class).setup();Main a=controller.get();a.finishSplash();
        a.style.prefs.edit().putInt("mode",1).putBoolean("motion",false).apply();a.palette();a.style.appearance(0);
        for(int mode:new int[]{1,2}){
            a.style.select("mode",mode);
            for(boolean edge:new boolean[]{false,true})for(int i:new int[]{1,2,3,4,5,0})tap(a,i,edge);
        }
        a.style.prefs.edit().putBoolean("motion",true).apply();a.palette();a.style.appearance(0);
        tap(a,3,false);tap(a,1,false);a.palette();assertEquals(1,a.style.theme);
        controller.pause().stop().destroy();
    }
}
