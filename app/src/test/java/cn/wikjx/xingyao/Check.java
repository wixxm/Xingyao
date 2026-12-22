package cn.wikjx.xingyao;
import java.util.*;
import java.net.*;
import java.io.*;
import java.nio.file.*;
import static java.nio.charset.StandardCharsets.UTF_8;
import org.json.*;
import com.google.zxing.*;
import com.google.zxing.common.*;
import com.google.zxing.qrcode.*;
public class Check {
 static void expect(boolean ok){if(!ok) throw new AssertionError();}
 static void str(ByteArrayOutputStream out,int tag,byte[] blob)throws Exception{expect(blob.length<128);out.write(tag);out.write(blob.length);out.write(blob);}
 static String migration(int type)throws Exception{
    ByteArrayOutputStream pg=new ByteArrayOutputStream();
    for(int i=0;i<2;i++){
      ByteArrayOutputStream o=new ByteArrayOutputStream();
      str(o,10,(i==0?"12345678901234567890":"abcdefghijklmnopqrst").getBytes(UTF_8));
      str(o,18,("示例:user"+i+"@example.org").getBytes(UTF_8));str(o,26,"示例".getBytes(UTF_8));
      o.write(new byte[]{32,1,40,(byte)(2-i),48,(byte)type});str(pg,10,o.toByteArray());
    }
    pg.write(new byte[]{16,1,24,3,32,1,40,17});
    return "otpauth-migration://offline?data="+URLEncoder.encode(Base64.getEncoder().encodeToString(pg.toByteArray()),"UTF-8");
 }
 static String qr(String s)throws Exception{
    BitMatrix mat=new QRCodeWriter().encode(s,BarcodeFormat.QR_CODE,800,800);
    byte[] data=new byte[800*800];for(int i=0;i<data.length;i++)data[i]=mat.get(i%800,i/800)?0:(byte)255;
    return new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(new PlanarYUVLuminanceSource(data,800,800,0,0,800,800,false)))).getText();
 }
 public static void main(String[] args)throws Exception{
    long[] times={59,1111111109L,1111111111L,1234567890L,2000000000L,20000000000L};
    String[][] answers={{"94287082","07081804","14050471","89005924","69279037","65353130"},{"46119246","68084774","67062674","91819424","90698825","77737706"},{"90693936","25091201","99943326","93441116","38618901","47863826"}};
    String[] alg={"SHA1","SHA256","SHA512"};int[] len={20,32,64};
    for(int i=0;i<3;i++){
        byte[] key="1234567890123456789012345678901234567890123456789012345678901234".substring(0,len[i]).getBytes(UTF_8);
        Token t=new Token("Issuer","A",key,alg[i],8,30);for(int j=0;j<6;j++)expect(t.code(times[j]).equals(answers[i][j]));
    }
    System.out.println("RFC 6238: 18/18");
    for(int i=1;i<1025;i++){byte[] k=Vault.rand(i);expect(Arrays.equals(k,Token.decode(Token.encode(k))));}
    Token t=Token.parse(qr("otpauth://totp/Example:a+b%40example.org?secret=GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ&issuer=Example")).items.get(0);
    expect(t.name.equals("a+b@example.org")&&t.code(59).equals("287082"));
    Token.Page pg=Token.parse(qr(migration(2)));expect(pg.items.size()==2&&pg.index==1&&pg.count==3&&pg.batch==17);
    expect(pg.items.get(0).code(59).equals("94287082"));expect(pg.items.get(1).name.equals("user1@example.org"));
    try{Token.parse(migration(1));throw new AssertionError();}catch(IllegalArgumentException expected){}
    System.out.println("Base32: 1024/1024, QR TOTP + migration batch + HOTP rejection: OK");
    char[] pw="sample-only-测试-2026".toCharArray();Vault v=Vault.create(pw);v.items.addAll(pg.items);
    Token first=v.items.get(0);JSONObject legacy=first.json();legacy.remove("groups");legacy.remove("favorite");legacy.remove("uuid");
    Token old=Token.from(legacy);expect(!old.favorite&&old.groups.isEmpty()&&old.same(first));
    expect(Groups.read(new JSONArray()).names.size()==2);
    String custom=v.groups.save(null,"运维"),empty=v.groups.save(null,"存档");
    for(String invalid:new String[]{" ","全部","常用","工作","运维","1234567890123456789012345"}){
        try{v.groups.save(null,invalid);throw new AssertionError();}catch(IllegalArgumentException expected){}
    }
    Token marked=first.classified(true,new LinkedHashSet<>(Arrays.asList(Groups.WORK,custom)));
    expect(Groups.matches(marked,Groups.ALL)&&Groups.matches(marked,Groups.STAR)&&Groups.matches(marked,Groups.WORK));
    expect(!Groups.matches(marked,Groups.PERSONAL)&&Groups.matches(marked,custom));
    v.groups.save(custom,"开发");v.items.set(0,marked);
    Groups target=new Groups();String local=target.save(null,"开发");Token merged=target.merge(marked,v.groups);
    expect(merged.favorite&&merged.groups.contains(local)&&merged.groups.contains(Groups.WORK)&&target.names.size()==3);
    Groups renamed=new Groups(v.groups);renamed.save(custom,"技术");expect(renamed.merge(marked,v.groups).groups.contains(custom)&&renamed.names.size()==4);
    byte[] file=v.export(v.items);expect(!new String(file,UTF_8).contains("开发"));expect(!Arrays.equals(file,v.export(v.items)));expect(!new String(file,UTF_8).contains("example.org"));
    Vault copy=Vault.open(file,pw);expect(copy.items.size()==2&&copy.items.get(0).same(pg.items.get(0))&&copy.items.get(1).same(pg.items.get(1)));
    expect(copy.items.get(0).code(59).equals("94287082"));
    Token saved=copy.items.get(0);
    expect(saved.id.equals(first.id)&&saved.favorite&&saved.groups.equals(marked.groups));
    expect(copy.groups.names.equals(v.groups.names)&&copy.groups.names.containsKey(empty));
    expect(!copy.items.get(1).favorite&&copy.items.get(1).groups.isEmpty());
    System.out.println("Groups: legacy, multi-select, favorites, rename, merge, encrypted restore: OK");
    try{Vault.open(file,"wrong".toCharArray());throw new AssertionError();}catch(java.security.GeneralSecurityException expected){}
    JSONObject j=new JSONObject(new String(file,UTF_8));byte[] db=Base64.getDecoder().decode(j.getString("db"));db[8]^=1;j.put("db",Base64.getEncoder().encodeToString(db));
    try{Vault.open(j.toString().getBytes(UTF_8),pw);throw new AssertionError();}catch(java.security.GeneralSecurityException expected){}
    Files.write(Paths.get("sample.json"),file);System.out.println("Encrypted restore, wrong password, corrupted file: OK");
    char[] next="another-新密码-2026".toCharArray();
    try{Vault.changePassword(file,next,pw);throw new AssertionError();}catch(java.security.GeneralSecurityException expected){}
    try{Vault.changePassword(file,pw,pw);throw new AssertionError();}catch(IllegalArgumentException expected){}
    try{Vault.changePassword(j.toString().getBytes(UTF_8),pw,next);throw new AssertionError();}catch(java.security.GeneralSecurityException expected){}
    byte[] changed=Vault.changePassword(file,pw,next);
    try{Vault.open(changed,pw);throw new AssertionError();}catch(java.security.GeneralSecurityException expected){}
    Vault updated=Vault.open(changed,next),original=Vault.open(file,pw);
    expect(updated.items.size()==original.items.size()&&updated.groups.names.equals(original.groups.names));
    for(int i=0;i<updated.items.size();i++){
        Token before=original.items.get(i),after=updated.items.get(i);
        expect(before.same(after)&&before.name.equals(after.name)&&before.issuer.equals(after.issuer));
        expect(before.code(59).equals(after.code(59)));
        expect(before.id.equals(after.id)&&before.favorite==after.favorite&&before.groups.equals(after.groups));
    }
    byte[] backup=updated.export(updated.items);
    expect(Vault.open(backup,next).items.get(0).code(59).equals("94287082"));
    try{Vault.open(backup,pw);throw new AssertionError();}catch(java.security.GeneralSecurityException expected){}
    System.out.println("Password rotation, account preservation, old and new backups: OK");
 }
}
