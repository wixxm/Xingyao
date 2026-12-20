package cn.wikjx.xingyao;
import java.security.SecureRandom;
import java.util.*;
import java.nio.*;
import static java.nio.charset.StandardCharsets.UTF_8;
import javax.crypto.*;
import javax.crypto.spec.*;
import org.json.*;
import com.lambdaworks.crypto.SCrypt;
import static cn.wikjx.xingyao.Token.check;

final class Vault {
    static final int MAX=2*1024*1024;
    private static final SecureRandom random=new SecureRandom();
    private static final String DIGITS="0123456789abcdef";
    private final JSONObject slot;
    private final byte[] master;
    final ArrayList<Token> items=new ArrayList<>();
    private Vault(JSONObject slot,byte[] key){ this.slot=slot; master=key; }
    void erase(){Arrays.fill(master,(byte)0);for(Token t:items)Arrays.fill(t.key,(byte)0);items.clear();}
    static byte[] rand(int n){byte[] b=new byte[n]; random.nextBytes(b); return b;}
    private static String hex(byte[] b){
        StringBuilder s=new StringBuilder();for(byte x:b)s.append(DIGITS.charAt((x&255)>>>4)).append(DIGITS.charAt(x&15));return s.toString();
    }
    private static byte[] bytes(String s,int n){
        check(s.length()==2*n); byte[] b=new byte[n];
        for(int j=0;j<n;j++){int a=Character.digit(s.charAt(j*2),16),c=Character.digit(s.charAt(j*2+1),16);check(a>=0&&c>=0);b[j]=(byte)(a*16+c);}return b;
    }
    private static byte[] derive(char[] pass, byte[] salt) throws Exception {
        ByteBuffer buf=UTF_8.encode(CharBuffer.wrap(pass));byte[] raw=new byte[buf.remaining()];buf.get(raw);
        try {
            System.setProperty("com.lambdaworks.jni.loader","nil");
            return SCrypt.scryptJ(raw,salt,32768,8,1,32);
        } finally {Arrays.fill(raw,(byte)0);if(buf.hasArray()) Arrays.fill(buf.array(),(byte)0);}
    }
    private static byte[] seal(byte[] plain,byte[] key,JSONObject params) throws Exception {
        byte[] iv=rand(12); Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,iv));
        byte[] all=c.doFinal(plain); int n=all.length-16;
        params.put("nonce",hex(iv)).put("tag",hex(Arrays.copyOfRange(all,n,n+16)));
        return Arrays.copyOf(all,n);
    }
    private static byte[] unseal(byte[] enc,byte[] key,JSONObject params) throws Exception {
        byte[] iv=bytes(params.getString("nonce"),12), tag=bytes(params.getString("tag"),16);
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,iv));
        byte[] all=Arrays.copyOf(enc,enc.length+16); System.arraycopy(tag,0,all,enc.length,16);return c.doFinal(all);
    }
    static Vault create(char[] pass) throws Exception {
        byte[] salt=rand(32),master=rand(32),k=derive(pass,salt);
        try {
            JSONObject p=new JSONObject(); String wrapped=hex(seal(master,k,p));
            JSONObject s=new JSONObject().put("type",1).put("uuid",UUID.randomUUID().toString()).put("key",wrapped)
                .put("key_params",p).put("n",32768).put("r",8).put("p",1).put("salt",hex(salt)).put("repaired",true).put("is_backup",false);
            return new Vault(s,master);
        } finally {Arrays.fill(k,(byte)0);}
    }
    byte[] export(List<Token> src) throws Exception {
        check(src.size()<=1000);
        JSONArray entries=new JSONArray();for(Token t:src)entries.put(t.json());
        byte[] plain=new JSONObject().put("version",3).put("entries",entries).put("groups",new JSONArray()).toString().getBytes(UTF_8);
        try {
            JSONObject p=new JSONObject(); String db=Base64.getEncoder().encodeToString(seal(plain,master,p));
            JSONObject h=new JSONObject().put("slots",new JSONArray().put(slot)).put("params",p);
            byte[] data=new JSONObject().put("version",1).put("header",h).put("db",db).toString().getBytes(UTF_8);
            check(data.length<=MAX); return data;
        } finally {Arrays.fill(plain,(byte)0);}
    }
    // Device-bound wrapping is deliberately separate from portable backups.
    byte[] wrapForDevice(Cipher cipher) throws Exception {
        return cipher.doFinal(master);
    }
    static Vault open(byte[] data,char[] pass) throws Exception {
        return read(data,pass,null,null);
    }
    static Vault openOnDevice(byte[] data,Cipher cipher,byte[] wrapped) throws Exception {
        check(cipher!=null && wrapped.length==48);
        return read(data,null,cipher,wrapped);
    }
    private static Vault read(byte[] data,char[] pass,Cipher cipher,byte[] wrapped) throws Exception {
        check(data.length<=MAX);JSONObject o=new JSONObject(new String(data,UTF_8));check(o.getInt("version")==1);
        JSONObject h=o.getJSONObject("header");JSONArray slots=h.getJSONArray("slots");check(slots.length()==1);
        JSONObject s=slots.getJSONObject(0);check(s.getInt("type")==1&&s.getInt("n")==32768&&s.getInt("r")==8&&s.getInt("p")==1);
        byte[] k=cipher==null?derive(pass,bytes(s.getString("salt"),32)):new byte[0],master=null,plain=null;
        try {
            master=cipher==null?unseal(bytes(s.getString("key"),32),k,s.getJSONObject("key_params")):cipher.doFinal(wrapped);
            check(master.length==32);
            plain=unseal(Base64.getDecoder().decode(o.getString("db")),master,h.getJSONObject("params"));
            JSONObject db=new JSONObject(new String(plain,UTF_8));check(db.getInt("version")==3);
            JSONArray arr=db.getJSONArray("entries");check(arr.length()<=1000);
            Vault v=new Vault(s,master); for(int i=0;i<arr.length();i++)v.items.add(Token.from(arr.getJSONObject(i)));
            master=null;return v;
        }finally{Arrays.fill(k,(byte)0);if(master!=null)Arrays.fill(master,(byte)0);if(plain!=null)Arrays.fill(plain,(byte)0);}
    }
}
