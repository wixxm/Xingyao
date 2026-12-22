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
  click("设置");click("样式与动效");assertTrue(a.inStudio);click("深色");click("OLED 纯黑背景");assertEquals(0xff000000,a.BG);
  click("极光薄荷");assertEquals(1,a.style.theme);click("紧凑");assertEquals(0,a.style.density);
  click("数字");assertEquals(2,a.style.dial);click("进度条");assertEquals(3,a.style.dial);click("圆环");assertEquals(1,a.style.dial);
  click("玻璃效果");assertFalse(a.style.glass);click("玻璃效果");assertTrue(a.style.glass);
  click("界面动效");assertFalse(Motion.enabled(a.page));click("界面动效");click("触感反馈");assertFalse(a.style.haptics);
  click("白天");click("返回设置");click("关于星钥");a.onBackPressed();click("返回验证码");
  click("添加账号");assertNotNull(a.overlay);a.onBackPressed();assertNull(a.overlay);
  click("添加账号");click("从图片识别");assertEquals(Main.IMAGE,a.request);a.onActivityResult(Main.IMAGE,0,null);assertNotNull(a.vault);
  click("添加账号");click("手动添加");a.onBackPressed();click("添加账号");click("扫码导入");c.pause().stop();c.restart().start().resume();
  a.onActivityResult(Main.SCAN,-1,new Intent().putExtra("qr",Check.migration(2)));click("保存 2 个新账号");assertEquals(2,a.vault.items.size());
  assertEquals(1,a.scanned.size());click("继续扫码");a.onActivityResult(Main.SCAN,-1,new Intent().putExtra("qr",Check.migration(2)));click("完成核对");assertEquals(2,a.vault.items.size());assertEquals(1,a.scanned.size());
  click("返回验证码");click("备份与恢复，待备份");click("返回验证码");
  assertEquals(2,a.rows.size());assertSame(a.shell,a.header.getParent());
  CodeRow first=a.rows.get(0),second=a.rows.get(1);
  assertEquals("示例: user0@example.org",first.label.getText().toString());
  first.update(59000L,false);assertEquals("9428 7082",first.digits.getText().toString());
  assertEquals(1,first.dial.remaining);assertEquals(a.RED,first.digits.getCurrentTextColor());
  first.update(60000L,true);assertEquals(30,first.dial.remaining);assertEquals(a.blue,first.digits.getCurrentTextColor());
  assertEquals(first.token.code(60),first.digits.getText().toString().replace(" ",""));
  assertTrue(second.digits.getText().toString().matches("[0-9]{3} [0-9]{3}"));
  ClipboardManager clipboard=a.getSystemService(ClipboardManager.class);
  long start=System.currentTimeMillis()/1000;
  assertTrue(first.performClick());assertTrue(a.home);assertNull(a.overlay);
  String copied=clipboard.getPrimaryClip().getItemAt(0).getText().toString();
  assertTrue(copied.equals(first.token.code(start))||copied.equals(first.token.code(System.currentTimeMillis()/1000)));
  assertTrue(clipboard.getPrimaryClipDescription().getExtras().getBoolean(ClipDescription.EXTRA_IS_SENSITIVE));
  assertTrue(a.fab.isEnabled());assertEquals(1f,a.fab.getAlpha(),.01f);
  first.update(55000L,false);assertEquals(a.AMBER,first.digits.getCurrentTextColor());
  a.searchBox.setText("USER1");assertEquals(View.GONE,first.getVisibility());assertEquals(View.VISIBLE,second.getVisibility());
  clipboard.setPrimaryClip(ClipData.newPlainText("test","unchanged"));
  a.onListScroll(180,20);assertTrue(second.performLongClick());assertFalse(a.home);assertNull(a.overlay);
  assertEquals("unchanged",clipboard.getPrimaryClip().getItemAt(0).getText().toString());
  click("返回验证码");assertEquals("USER1",a.searchBox.getText().toString());assertTrue(a.fab.isEnabled());
  a.searchBox.setText("missing");assertEquals(View.VISIBLE,a.emptyResult.getVisibility());click("清除搜索");
  assertEquals(View.GONE,a.emptyResult.getVisibility());assertEquals(2,a.rows.size());
  for(int i=0;i<3;i++){click("添加账号");assertNotNull(a.overlay);click("关闭添加菜单");assertNull(a.overlay);}
  a.detail(a.vault.items.get(0));click("返回验证码");
  assertTrue(a.rows.get(0).performLongClick());click("工作");click("常用");click("新建分组");fill("开发");click("保存并返回");
  click("开发");assertEquals(View.VISIBLE,a.rows.get(0).getVisibility());assertEquals(View.GONE,a.rows.get(1).getVisibility());
  a.searchBox.setText("user1");assertEquals(View.VISIBLE,a.emptyResult.getVisibility());click("清除搜索");
  click("管理分组");click("开发");fill("团队");click("保存名称");click("返回验证码");
  assertEquals("团队",a.vault.groups.names.get(a.groups.selected));
  click("管理分组");click("团队");click("删除分组");click("确认删除分组");click("返回验证码");
  assertEquals(2,a.vault.items.size());assertEquals(Groups.ALL,a.groups.selected);
  assertEquals(Collections.singleton(Groups.WORK),a.vault.items.get(0).groups);
  click("常用");assertEquals(View.GONE,a.rows.get(1).getVisibility());click("个人");assertEquals(View.VISIBLE,a.emptyResult.getVisibility());click("全部");
  for(int i=0;i<a.page.getChildCount();i++)if(a.page.getChildAt(i) instanceof TextView){
   String label=((TextView)a.page.getChildAt(i)).getText().toString();
   assertFalse(label.contains("我的验证码")||label.contains("个账号"));
  }
  // Synthetic long list only in memory. The persisted vault still has two items.
  for(int j=0;j<12;j++)a.vault.items.add(new Token("Demo","entry-"+j,Vault.rand(20),"SHA1",8,30));
  a.dashboard("");int width=a.dp(320),height=a.dp(560);
  for(int pass=0;pass<2;pass++){
   a.shell.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(height,View.MeasureSpec.EXACTLY));
   a.shell.layout(0,0,width,height);
   CodeRow sample=a.rows.get(0);assertTrue(sample.digits.getWidth()>0);assertEquals(1,sample.digits.getLineCount());
   assertEquals(9,sample.digits.getLayout().getLineEnd(0));assertEquals(0,sample.digits.getLayout().getEllipsisCount(0));
   if(pass==0){a.scroll.scrollTo(0,a.dp(220));assertEquals(a.dp(220),a.scroll.getScrollY());assertTrue(a.rows.get(4).performLongClick());assertFalse(a.home);click("返回验证码");}
   else assertEquals(a.dp(220),a.scroll.getScrollY());
  }
  a.vault.items.subList(2,14).clear();a.dashboard("");
  class MemoryKeys implements DeviceAccess.Keys {
   javax.crypto.SecretKey key;
   public javax.crypto.SecretKey create(){return key=new javax.crypto.spec.SecretKeySpec(Vault.rand(32),"AES");}
   public javax.crypto.SecretKey get(){return key;}
   public void remove(){key=null;}
  }
  MemoryKeys keys=new MemoryKeys();
  a.access=new DeviceAccess(a.getSharedPreferences("local_access",0),keys);
  assertFalse(a.access.automatic());byte[] old=a.store.readFully();
  click("设置");click("使用密码");click("取消");assertFalse(a.access.automatic());
  click("使用密码");fill("invalid");click("确认关闭");idle();assertFalse(a.access.automatic());assertNull(keys.key);
  fill("simulation-only");click("确认关闭");idle();assertTrue(a.access.automatic());assertNotNull(keys.key);
  assertArrayEquals(old,a.store.readFully());
  c.pause().stop();assertNull(a.vault);c.restart().start().resume();idle();assertTrue(a.home);assertEquals(2,a.vault.items.size());
  click("设置");click("使用密码");fill("simulation-only");click("确认开启");idle();assertFalse(a.access.automatic());assertNull(keys.key);
  assertArrayEquals(old,a.store.readFully());click("返回验证码");
  c.pause().stop();assertNull(a.vault);c.restart().start().resume();fill("simulation-only");click("用主密码解锁");idle();assertEquals(2,a.vault.items.size());
  assertTrue(a.rows.get(0).performLongClick());assertFalse(a.home);
  a.screen.onReceive(a,new Intent(Intent.ACTION_SCREEN_OFF));
  assertNull(a.vault);assertNull(a.overlay);assertTrue(a.rows.isEmpty());
  c.pause().stop().destroy();
 }
}
