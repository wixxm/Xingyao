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
    byte[] file=v.export(v.items);expect(!Arrays.equals(file,v.export(v.items)));expect(!new String(file,UTF_8).contains("example.org"));
    Vault copy=Vault.open(file,pw);expect(copy.items.size()==2&&copy.items.get(0).same(pg.items.get(0))&&copy.items.get(1).same(pg.items.get(1)));
    expect(copy.items.get(0).code(59).equals("94287082"));
    try{Vault.open(file,"wrong".toCharArray());throw new AssertionError();}catch(java.security.GeneralSecurityException expected){}
    JSONObject j=new JSONObject(new String(file,UTF_8));byte[] db=Base64.getDecoder().decode(j.getString("db"));db[8]^=1;j.put("db",Base64.getEncoder().encodeToString(db));
    try{Vault.open(j.toString().getBytes(UTF_8),pw);throw new AssertionError();}catch(java.security.GeneralSecurityException expected){}
    Files.write(Paths.get("sample.json"),file);System.out.println("Encrypted restore, wrong password, corrupted file: OK");
 }
}
