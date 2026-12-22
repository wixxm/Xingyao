package cn.wikjx.xingyao;

import android.content.ClipData;
import android.content.ClipDescription;
import android.content.ClipboardManager;
import android.os.Build;
import android.os.PersistableBundle;
import android.os.SystemClock;
import android.widget.Toast;
import java.util.UUID;

/** Track only a random marker, never the code or account, for best-effort expiry. */
final class CodeClipboard {
    private static final String MARKER="cn.wikjx.xingyao.clip";
    private final Main owner;
    private final ClipboardManager clipboard;
    private final Runnable expire=this::clearExpired;
    private String marker;
    private long deadline;

    CodeClipboard(Main owner){
        this.owner=owner;
        clipboard=owner.getSystemService(ClipboardManager.class);
    }

    void copy(Token token){
        if(owner.away||owner.working||!owner.home||owner.vault==null||!owner.vault.items.contains(token))return;
        try {
            long now=System.currentTimeMillis(),period=token.period*1000L;
            long lifetime=Math.min(30000L,period-now%period);
            ClipData clip=ClipData.newPlainText("星钥验证码",token.code(now/1000));
            String id=UUID.randomUUID().toString();
            PersistableBundle extras=new PersistableBundle();
            extras.putBoolean(ClipDescription.EXTRA_IS_SENSITIVE,true);
            extras.putString(MARKER,id);
            clip.getDescription().setExtras(extras);
            clipboard.setPrimaryClip(clip);
            marker=id;
            deadline=SystemClock.elapsedRealtime()+lifetime;
            owner.handler.removeCallbacks(expire);
            owner.handler.postDelayed(expire,lifetime);
            if(Build.VERSION.SDK_INT<33)Toast.makeText(owner,"验证码已复制",Toast.LENGTH_SHORT).show();
        }catch(Exception unavailable){
            Toast.makeText(owner,"复制失败，请手动输入验证码",Toast.LENGTH_SHORT).show();
        }
    }

    // Android restricts background clipboard access. Retry when the window regains focus.
    void clearExpired(){
        if(marker==null||SystemClock.elapsedRealtime()<deadline||!owner.hasWindowFocus())return;
        try {
            ClipDescription description=clipboard.getPrimaryClipDescription();
            PersistableBundle extras=description==null?null:description.getExtras();
            if(extras!=null&&marker.equals(extras.getString(MARKER))){
                if(Build.VERSION.SDK_INT>=28)clipboard.clearPrimaryClip();
                else clipboard.setPrimaryClip(ClipData.newPlainText("",""));
            }
            marker=null;
        }catch(RuntimeException unavailable){ /* No access on this device. */ }
    }
}
