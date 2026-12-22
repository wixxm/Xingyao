package cn.wikjx.xingyao;
import android.os.*;
import android.content.*;
import android.hardware.biometrics.BiometricPrompt;
import android.hardware.fingerprint.FingerprintManager;
import android.security.keystore.*;
import java.security.KeyStore;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import java.util.*;

@SuppressWarnings("deprecation")
final class Quick {
    private static final String ALIAS="xingyao.unlock.1", KS="AndroidKeyStore";
    private final Main a;
    private final SharedPreferences prefs;
    private CancellationSignal pending;
    private boolean enrolling;
    private byte[] box;
    Quick(Main owner){a=owner;prefs=a.getSharedPreferences("device_unlock",0);}
    boolean enabled(){return prefs.contains("box");}
    boolean busy(){return pending!=null;}
    private KeyStore keys() throws Exception {KeyStore k=KeyStore.getInstance(KS);k.load(null);return k;}
    void cancel(){CancellationSignal s=pending;pending=null;if(s!=null)s.cancel();box=null;}
    boolean reset(){
        cancel();boolean removed=prefs.edit().clear().commit();
        try{keys().deleteEntry(ALIAS);removed=true;}catch(Exception ignored){}
        return removed;
    }
    void disable(){
        a.settings(reset()?"已关闭本机指纹解锁":"无法关闭，请重试");
    }
    private SecretKey generate() throws Exception {
        KeyGenerator gen=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,KS);
        KeyGenParameterSpec.Builder b=new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
                .setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setUserAuthenticationRequired(true).setInvalidatedByBiometricEnrollment(true);
        if(Build.VERSION.SDK_INT>=30)b.setUserAuthenticationParameters(0,KeyProperties.AUTH_BIOMETRIC_STRONG);
        else b.setUserAuthenticationValidityDurationSeconds(-1);
        gen.init(b.build());return gen.generateKey();
    }
    void start(boolean enroll){
        if(busy()||a.working||a.away||a.isFinishing()||(a.vault!=null)!=enroll)return;
        enrolling=enroll;
        try{
            Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
            if(enroll)c.init(Cipher.ENCRYPT_MODE,generate());
            else{
                byte[] raw=Base64.getDecoder().decode(prefs.getString("box",""));Token.check(raw.length==60);
                box=Arrays.copyOfRange(raw,12,60);
                c.init(Cipher.DECRYPT_MODE,keys().getKey(ALIAS,null),new GCMParameterSpec(128,raw,0,12));
            }
            pending=new CancellationSignal();
            if(Build.VERSION.SDK_INT>=28)Modern.show(this,c,pending);else legacy(c,pending);
        }catch(Exception e){cancel();a.message(enroll?"无法开启。请先在系统录入指纹，确认设备支持安全生物识别。":"指纹密钥不可用。请用主密码解锁，在设置里关闭后重新开启。");}
    }
    private void fail(CancellationSignal s,String msg){
        if(pending!=s)return;pending=null;box=null;a.message(msg);
    }
    private void done(CancellationSignal s,Cipher c){
        if(pending!=s||a.isDestroyed()||a.away||a.isFinishing())return;
        pending=null;
        try{
            if(enrolling){
                byte[] iv=c.getIV(),sealed=a.vault.wrapForDevice(c);Token.check(iv.length==12&&sealed.length==48);
                byte[] raw=Arrays.copyOf(iv,60);System.arraycopy(sealed,0,raw,12,48);
                boolean ok=prefs.edit().putString("box",Base64.getEncoder().encodeToString(raw)).commit();
                a.settings(ok?"已开启，下次打开会自动请求验证。":"无法保存，请重试");
            }else{
                a.vault=Vault.openOnDevice(a.store.readFully(),c,box);a.dashboard("");
            }
        }catch(Exception ex){a.message(enrolling?"未能开启指纹解锁，请重试":"解锁失败，请使用主密码");}
        finally{box=null;}
    }
    private static final class Modern {
        static void show(Quick q,Cipher c,CancellationSignal s){
            Main a=q.a;
            BiometricPrompt.Builder b=new BiometricPrompt.Builder(a).setTitle(q.enrolling?"开启星钥指纹解锁":"解锁星钥")
                .setSubtitle("请验证本机已登记的生物信息")
                .setNegativeButton(q.enrolling?"取消":"用主密码",a.getMainExecutor(),(dialog,i)->q.fail(s,q.enrolling?"未开启指纹解锁":"请使用主密码解锁"));
            if(Build.VERSION.SDK_INT>=30)b.setAllowedAuthenticators(android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_STRONG);
            b.build().authenticate(new BiometricPrompt.CryptoObject(c),s,a.getMainExecutor(),new BiometricPrompt.AuthenticationCallback(){
                @Override public void onAuthenticationError(int code,CharSequence msg){q.fail(s,msg.toString());}
                @Override public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result){
                    if(result.getCryptoObject()!=null)q.done(s,result.getCryptoObject().getCipher());else q.fail(s,"请使用主密码解锁");
                }
            });
        }
    }
    private void legacy(Cipher c,CancellationSignal s){
        FingerprintManager f=a.getSystemService(FingerprintManager.class);
        Token.check(f!=null&&f.isHardwareDetected()&&f.hasEnrolledFingerprints());
        a.message("请触碰手机指纹传感器，按返回键取消");
        f.authenticate(new FingerprintManager.CryptoObject(c),s,0,new FingerprintManager.AuthenticationCallback(){
            @Override public void onAuthenticationError(int code,CharSequence msg){fail(s,msg.toString());}
            @Override public void onAuthenticationFailed(){if(pending==s)a.message("指纹未匹配，请再试一次");}
            @Override public void onAuthenticationSucceeded(FingerprintManager.AuthenticationResult r){done(s,r.getCryptoObject().getCipher());}
        },a.handler);
    }
}
