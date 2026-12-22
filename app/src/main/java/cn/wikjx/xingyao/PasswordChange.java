package cn.wikjx.xingyao;

import android.text.TextUtils;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import java.util.Arrays;

final class PasswordChange {
    private final Main a;
    private final EditText current,next,repeat;
    private final int revision;

    PasswordChange(Main owner){
        a=owner;
        revision=a.epoch;
        a.begin("修改主密码","修改后，请用新密码解锁并重新导出备份。旧备份仍需导出时的密码。");
        a.panelBack=()->a.settings("");
        if(a.access.automatic()||a.quick.enabled()){
            a.text(a.page,"修改后将恢复主密码保护。如需指纹或免密解锁，请重新开启。",14,a.AMBER,12);
        }
        current=a.field("当前主密码",true);
        next=a.field("新主密码，至少 12 个字符",true);
        repeat=a.field("再次输入新主密码",true);
        for(EditText input:new EditText[]{current,next}){
            input.setImeOptions((input.getImeOptions()&~EditorInfo.IME_MASK_ACTION)|EditorInfo.IME_ACTION_NEXT);
        }
        a.feedback();
        a.compact(a.button(a.page,"确认修改",true,this::submit));
        a.compact(a.button(a.page,"取消",false,a::backPanel));
        repeat.setOnEditorActionListener((v,action,e)->{
            if(action==EditorInfo.IME_ACTION_DONE)submit();
            return true;
        });
    }

    private void submit(){
        if(a.working||a.away||a.vault==null||a.epoch!=revision||current.getParent()!=a.page)return;
        if(current.length()==0){a.message("请输入当前主密码");return;}
        if(!Main.validPassword(next.getText())){a.message("请使用至少 12 个字符的独立长密码");return;}
        if(!TextUtils.equals(next.getText(),repeat.getText())){a.message("两次新密码不一致");return;}
        if(TextUtils.equals(current.getText(),next.getText())){a.message("新主密码不能与当前密码相同");return;}
        char[] oldPassword=Main.takePassword(current),newPassword=Main.takePassword(next);
        repeat.setText("");
        a.working=true;
        a.message("正在验证并重新加密，请留在此页面…");
        Main.IO.execute(()->prepare(oldPassword,newPassword));
    }

    private void prepare(char[] oldPassword,char[] newPassword){
        byte[] encrypted;
        Vault checked;
        try {
            encrypted=Vault.changePassword(a.store.readFully(),oldPassword,newPassword);
            checked=Vault.open(encrypted,newPassword);
        }catch(Exception|OutOfMemoryError e){
            a.runOnUiThread(()->{
                if(!active())return;
                a.working=false;
                a.message("当前主密码有误或保险库不可用，未修改主密码。请重新输入。");
                current.requestFocus();
            });
            return;
        }finally{
            Arrays.fill(oldPassword,'\0');Arrays.fill(newPassword,'\0');
        }
        a.runOnUiThread(()->commit(encrypted,checked));
    }

    private boolean active(){
        return revision==a.epoch&&!a.away&&!a.isDestroyed()&&!a.isFinishing()&&a.vault!=null;
    }

    private void commit(byte[] encrypted,Vault checked){
        // Serialize the final AtomicFile write with lock() and other UI commits.
        if(!active()){checked.erase();return;}
        a.working=false;
        try {
            a.write(encrypted);
        }catch(Exception|OutOfMemoryError failure){
            checked.erase();
            // A read-back error can occur after the rename. Never keep using a stale key.
            a.lock();
            a.openIfRemembered();
            a.message("未能确认保存结果，请检查存储空间并尝试用新密码或原密码解锁。");
            return;
        }
        a.vault.erase();
        a.vault=checked;
        boolean cleared=true;
        if(a.access.automatic())cleared=a.access.requirePassword();
        if(a.quick.enabled())cleared&=a.quick.reset();
        a.settings("主密码已修改，请重新导出并核验备份。旧备份仍需原密码。"+(cleared?"":"请检查本机解锁设置。"));
    }
}
