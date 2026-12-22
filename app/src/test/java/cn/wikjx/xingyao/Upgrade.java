package cn.wikjx.xingyao;
import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.*;
import com.google.zxing.*;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import static java.nio.charset.StandardCharsets.UTF_8;
import static cn.wikjx.xingyao.Check.expect;
public class Upgrade {
 static String page(int idx,boolean mixed)throws Exception {
    ByteArrayOutputStream out=new ByteArrayOutputStream();
    for(int i=0;i<(idx==0?10:2);i++){
        ByteArrayOutputStream e=new ByteArrayOutputStream();byte[] key=new byte[20];new Random(5+i+idx*10).nextBytes(key);
        Check.str(e,10,key);Check.str(e,18,("Example:sample-test-"+(i+idx*10)+"@example.org").getBytes(UTF_8));Check.str(e,26,"Example".getBytes(UTF_8));
        e.write(new byte[]{32,1,40,1});if(i>0)e.write(new byte[]{48,(byte)(mixed&&i==3?1:2)});
        Check.str(out,10,e.toByteArray());
    }
    out.write(new byte[]{16,1,24,2});if(idx!=0)out.write(new byte[]{32,(byte)idx});out.write(new byte[]{40,(byte)255,(byte)255,(byte)255,(byte)255,15});
    return "otpauth-migration://offline?data="+URLEncoder.encode(Base64.getEncoder().encodeToString(out.toByteArray()),"UTF-8");
 }
 static String scan(String raw)throws Exception{
    int w=1920,h=1080;BitMatrix mat=new QRCodeWriter().encode(raw,BarcodeFormat.QR_CODE,920,920);mat.rotate(90);
    byte[] data=new byte[w*h];Arrays.fill(data,(byte)233);
    for(int y=0;y<920;y++)for(int x=0;x<920;x++)if(mat.get(x,y))data[(y+80)*w+x+590]=20;
    FrameDecoder decoder=new FrameDecoder();String result=null;for(int i=0;i<8&&result==null;i++)result=decoder.decode(data,w,h,780);expect(raw.equals(result));return result;
 }
 public static void main(String[] args)throws Exception {
    Token.Page b=Token.parse(scan(page(1,false))),a=Token.parse(scan(page(0,false))),m=Token.parse(scan(page(0,true)));
    expect(a.index==0&&a.items.size()==10&&b.items.size()==2&&b.index==1&&a.batch==b.batch&&a.count==2);
    expect(m.skipped.size()==1&&m.items.size()==9);
    System.out.println("Two-page Google migration via FrameDecoder 10+2, reverse order, offset rotated, mixed HOTP skipped: PASS");
    byte[] old=Files.readAllBytes(Paths.get(args[0]));char[] pw="sample-only-测试-2026".toCharArray();Vault v=Vault.open(old,pw);expect(v.items.size()==2);
    SecretKeySpec k=new SecretKeySpec(Vault.rand(32),"AES");Cipher enc=Cipher.getInstance("AES/GCM/NoPadding");enc.init(Cipher.ENCRYPT_MODE,k);
    byte[] wrapped=v.wrapForDevice(enc);v.items.addAll(a.items);v.items.addAll(b.items);byte[] latest=v.export(v.items);v.erase();
    Cipher dec=Cipher.getInstance("AES/GCM/NoPadding");dec.init(Cipher.DECRYPT_MODE,k,new GCMParameterSpec(128,enc.getIV()));Vault back=Vault.openOnDevice(latest,dec,wrapped);
    expect(back.items.size()==14);expect(back.items.get(0).code(59).equals("94287082"));expect(Vault.open(back.export(back.items),pw).items.size()==14);
    char[] replacement="new-test-password".toCharArray();
    byte[] rotated=Vault.changePassword(latest,pw,replacement);
    expect(Vault.open(rotated,replacement).items.size()==14);
    dec.init(Cipher.DECRYPT_MODE,k,new GCMParameterSpec(128,enc.getIV()));
    try{Vault.openOnDevice(rotated,dec,wrapped);throw new AssertionError();}catch(AEADBadTagException expected){}
    System.out.println("Password change preserves 14 accounts and invalidates previous device access: PASS");
    wrapped[1]^=1;try{dec.init(Cipher.DECRYPT_MODE,k,new GCMParameterSpec(128,enc.getIV()));Vault.openOnDevice(latest,dec,wrapped);throw new AssertionError();}catch(AEADBadTagException expected){}
    System.out.println("1.0 file -> new accounts -> simulated device key -> password backup, altered wrapper rejected: PASS");
 }
}
