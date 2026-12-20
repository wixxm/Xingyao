package cn.wikjx.xingyao;

import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import java.security.KeyStore;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** Optional local access. The portable vault and the biometric alias never change. */
final class DeviceAccess {
    private static final String BOX = "local_box_v1";
    private static final String ALIAS = "xingyao.local.1";
    private static final String KS = "AndroidKeyStore";
    private final SharedPreferences prefs;
    private final Keys keys;

    interface Keys {
        SecretKey create() throws Exception;
        SecretKey get() throws Exception;
        void remove() throws Exception;
    }

    static final class SystemKeys implements Keys {
        private KeyStore store() throws Exception {
            KeyStore k = KeyStore.getInstance(KS);
            k.load(null);
            return k;
        }
        public SecretKey create() throws Exception {
            KeyGenerator gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,KS);
            gen.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setUserAuthenticationRequired(false).build());
            return gen.generateKey();
        }
        public SecretKey get() throws Exception {return (SecretKey) store().getKey(ALIAS,null);}
        public void remove() throws Exception {store().deleteEntry(ALIAS);}
    }

    DeviceAccess(SharedPreferences prefs,Keys keys){ this.prefs=prefs; this.keys=keys; }
    boolean automatic(){return prefs.contains(BOX);}

    void allow(Vault checked,byte[] contents) throws Exception {
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE,keys.create());
        byte[] nonce=c.getIV(), sealed=checked.wrapForDevice(c);
        Token.check(nonce.length==12 && sealed.length==48);
        byte[] box=Arrays.copyOf(nonce,60);
        System.arraycopy(sealed,0,box,12,48);
        // Require a successful round trip before committing a change of mode.
        read(contents,box).erase();
        if(!prefs.edit().putString(BOX,Base64.getEncoder().encodeToString(box)).commit()){
            requirePassword();
            throw new java.io.IOException();
        }
    }
    Vault open(byte[] contents) throws Exception {
        return read(contents,Base64.getDecoder().decode(prefs.getString(BOX,"")));
    }
    private Vault read(byte[] contents,byte[] box) throws Exception {
        Token.check(box.length==60);
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE,keys.get(),new GCMParameterSpec(128,box,0,12));
        return Vault.openOnDevice(contents,c,Arrays.copyOfRange(box,12,60));
    }
    boolean requirePassword(){
        boolean cleared=prefs.edit().remove(BOX).commit();
        try {keys.remove();return true;}catch(Exception unavailable){return cleared;}
    }
}
