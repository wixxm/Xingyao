package cn.wikjx.xingyao;
import android.os.*;
import android.content.*;
import android.view.*;
import android.widget.*;
import java.util.concurrent.*;
import java.util.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class)
@Config(sdk=35, manifest=Config.NONE,packageName="cn.wikjx.xingyao")
@GraphicsMode(GraphicsMode.Mode.LEGACY)
public class Ui {
 Main a;
 void fill(String value){for(int i=0;i<a.page.getChildCount();i++)if(a.page.getChildAt(i) instanceof EditText)((EditText)a.page.getChildAt(i)).setText(value);}
 boolean hit(View v,String s){if(v.isClickable()&&(s.contentEquals(v.getContentDescription()==null?"":v.getContentDescription())||(v instanceof TextView&&s.contentEquals(((TextView)v).getText())))){v.performClick();return true;} if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=g.getChildCount()-1;i>=0;i--)if(hit(g.getChildAt(i),s))return true;}return false;}
 void click(String match){assertTrue(match,hit(a.root,match));}
 void idle() throws Exception{Main.IO.submit(()->{}).get(60,TimeUnit.SECONDS);Shadows.shadowOf(Looper.getMainLooper()).idle();}
 @Test public void main() throws Exception{
  var c=Robolectric.buildActivity(Main.class).setup();a=c.get();assertTrue(!a.exists());
  a.finishSplash();assertNull(a.splash);fill("simulation-only");click("创建保险库");idle();assertNotNull(a.vault);assertTrue(a.home);
  assertTrue((a.getWindow().getAttributes().flags&WindowManager.LayoutParams.FLAG_SECURE)!=0);
  click("设置");click("禁止截屏");assertFalse(LocalImage.protectedScreen(a));assertEquals(0,a.getWindow().getAttributes().flags&WindowManager.LayoutParams.FLAG_SECURE);
  click("深色");assertFalse(LocalImage.protectedScreen(a));click("禁止截屏");assertTrue(LocalImage.protectedScreen(a));assertTrue((a.getWindow().getAttributes().flags&WindowManager.LayoutParams.FLAG_SECURE)!=0);assertTrue(a.dark);click("白天");assertFalse(a.dark);click("跟随系统");assertEquals(0,a.mode);click("返回验证码");
  click("添加账号");assertNotNull(a.overlay);a.onBackPressed();assertNull(a.overlay);
  click("添加账号");click("从图片识别");assertEquals(Main.IMAGE,a.request);a.onActivityResult(Main.IMAGE,0,null);assertNotNull(a.vault);
  click("添加账号");click("手动添加");a.onBackPressed();click("添加账号");click("扫码导入");c.pause().stop();c.restart().start().resume();
  a.onActivityResult(Main.SCAN,-1,new Intent().putExtra("qr",Check.migration(2)));click("保存 2 个新账号");assertEquals(2,a.vault.items.size());
  assertEquals(1,a.scanned.size());click("继续扫码");a.onActivityResult(Main.SCAN,-1,new Intent().putExtra("qr",Check.migration(2)));click("完成核对");assertEquals(2,a.vault.items.size());assertEquals(1,a.scanned.size());
  click("返回验证码");a.backups();a.dashboard("");a.detail(a.vault.items.get(0));click("返回验证码");
  c.pause().stop();assertNull(a.vault);c.restart().start().resume();fill("simulation-only");click("用主密码解锁");idle();assertEquals(2,a.vault.items.size());
  c.pause().stop().destroy();
 }
}
