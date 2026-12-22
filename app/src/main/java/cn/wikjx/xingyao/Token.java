package cn.wikjx.xingyao;
import java.net.*;
import java.util.*;
import java.io.*;
import java.nio.*;
import static java.nio.charset.StandardCharsets.UTF_8;
import javax.crypto.*;
import javax.crypto.spec.*;
import org.json.*;

final class Token {
    final String name, issuer, algo, id;
    final int digits, period;
    final boolean favorite;
    final Set<String> groups;
    final byte[] key;
    static final String B32="ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    static void check(boolean ok) { if(!ok) throw new IllegalArgumentException(); }
    static byte[] decode(String text) {
        String s=text.replace(" ","").replace("-","").replaceAll("=+$","").toUpperCase(Locale.ROOT);
        check(s.length()>0 && s.length()<=1640);
        ByteArrayOutputStream out=new ByteArrayOutputStream(); int v=0,n=0;
        for(char c:s.toCharArray()) {
            int x=B32.indexOf(c); check(x>=0); v=v<<5|x; n+=5;
            if(n>=8) { n-=8; out.write(v>>>n); }
        }
        check(n<5 && (v&((1<<n)-1))==0); return out.toByteArray();
    }
    static String encode(byte[] raw) {
        StringBuilder b=new StringBuilder(); int v=0,n=0;
        for(byte x:raw) {
            v=v<<8|(x&255); n+=8;
            while(n>=5) {n-=5; b.append(B32.charAt((v>>>n)&31));}
        }
        if(n>0)b.append(B32.charAt((v<<(5-n))&31)); return b.toString();
    }
    static String label(String s) {return s.replaceAll("[\\p{Cc}\\p{Cf}]","").trim();}
    Token(String org,String who,byte[] k,String a,int d,int p) {
        this(org,who,k,a,d,p,UUID.randomUUID().toString(),false,Collections.emptySet());
    }
    private Token(String org,String who,byte[] k,String a,int d,int p,String uuid,boolean star,Set<String> membership) {
        id=uuid;favorite=star;groups=Collections.unmodifiableSet(new LinkedHashSet<>(membership));
        issuer=label(org); who=label(who);
        if(!issuer.isEmpty() && who.startsWith(issuer+":"))who=who.substring(issuer.length()+1).trim();
        name=who.isEmpty()?issuer:who; key=k; digits=d; period=p; algo=a.toUpperCase(Locale.ROOT).replace("-","");
        check(name.length()>0 && name.length()<=256 && issuer.length()<=256 && k.length>0 && k.length<=1024);
        check(algo.matches("SHA(1|256|512)") && (d==6||d==8) && p>=1 && p<=86400);
    }
    private Token(Token t,boolean star,Set<String> membership){
        id=t.id;issuer=t.issuer;name=t.name;algo=t.algo;digits=t.digits;period=t.period;key=t.key;
        favorite=star;groups=Collections.unmodifiableSet(new LinkedHashSet<>(membership));
    }
    Token classified(boolean star,Set<String> membership){return new Token(this,star,membership);}
    boolean same(Token t){return Arrays.equals(key,t.key)&&algo.equals(t.algo)&&digits==t.digits&&period==t.period;}
    String code(long seconds) throws Exception {
        Mac m=Mac.getInstance("Hmac"+algo); m.init(new SecretKeySpec(key,m.getAlgorithm()));
        byte[] b=m.doFinal(ByteBuffer.allocate(8).putLong(seconds/period).array());
        int val=ByteBuffer.wrap(b).getInt(b[b.length-1]&15)&0x7fffffff;
        return String.format(Locale.ROOT,"%0"+digits+"d",val%(digits==6?1000000:100000000));
    }
    JSONObject json() throws Exception {
        JSONObject info=new JSONObject().put("secret",encode(key)).put("algo",algo).put("period",period).put("digits",digits);
        return new JSONObject().put("type","totp").put("uuid",id).put("name",name).put("issuer",issuer)
            .put("note","").put("favorite",favorite).put("groups",new JSONArray(groups)).put("icon",JSONObject.NULL)
            .put("icon_mime",JSONObject.NULL).put("icon_hash",JSONObject.NULL).put("info",info);
    }
    static Token from(JSONObject o) throws Exception {
        check(o.getString("type").equals("totp")); JSONObject i=o.getJSONObject("info");
        Set<String> membership=new LinkedHashSet<>();JSONArray list=o.optJSONArray("groups");
        if(list!=null)for(int j=0;j<list.length();j++)membership.add(list.getString(j));
        String uuid=o.optString("uuid","");
        if(uuid.isEmpty())uuid=UUID.randomUUID().toString();
        return new Token(o.getString("issuer"),o.getString("name"),decode(i.getString("secret")),i.getString("algo"),i.getInt("digits"),i.getInt("period"),uuid,o.optBoolean("favorite",false),membership);
    }
    static String url(String s) throws Exception {return URLDecoder.decode(s.replace("+","%2B"),"UTF-8");}
    static final class Page {
        final List<Token> items=new ArrayList<>();int index=0,count=1,batch=0,version=1;
        final List<String> skipped=new ArrayList<>();
        void add(byte[] entry){
            int pos=items.size()+skipped.size()+1; check(pos<=200);
            try{items.add(new Proto(entry).entry());}
            catch(RuntimeException e){skipped.add("第 "+pos+" 项"+(e instanceof UnsupportedOperationException?"（计数型 HOTP）":"（格式或参数不支持）"));}
        }
    }
    static Page parse(String raw) throws Exception {
        check(raw.length()<=32768); URI u=new URI(raw.trim().replace(" ","%20"));
        Map<String,String> q=new HashMap<>(); Page page=new Page();
        for(String part:u.getRawQuery().split("&")) {
            int i=part.indexOf('='); if(i<=0)continue;
            String field=url(part.substring(0,i)).toLowerCase(Locale.ROOT);
            check(q.put(field,url(part.substring(i+1)))==null);
        }
        if("otpauth".equalsIgnoreCase(u.getScheme()) && "totp".equalsIgnoreCase(u.getAuthority())) {
            String label=url(u.getRawPath().substring(1)); int colon=label.indexOf(':');
            String org=q.getOrDefault("issuer",colon>0?label.substring(0,colon):"");
            page.items.add(new Token(org,label,decode(q.get("secret")),q.getOrDefault("algorithm","SHA1"),
                Integer.parseInt(q.getOrDefault("digits","6")),Integer.parseInt(q.getOrDefault("period","30"))));
        } else {
            check("otpauth-migration".equalsIgnoreCase(u.getScheme()) && "offline".equalsIgnoreCase(u.getAuthority()));
            String data=q.get("data").replace('-','+').replace('_','/').replace(' ','+').replace("\n","").replace("\r","");
            Proto r=new Proto(Base64.getDecoder().decode(data));
            while(r.more()) {
                int tag=r.var(); switch(tag) {
                    case 10:page.add(r.blob());break;
                    case 16:page.version=r.var();break;
                    case 24:page.count=r.var();break;
                    case 32:page.index=r.var();break;
                    case 40:page.batch=r.var();break;
                    default:r.skip(tag);
                }
            }
            check(!page.items.isEmpty() && page.index>=0 && page.index<page.count && page.count<=1000);
        }
        return page;
    }
    private static final class Proto {
        final ByteBuffer b;
        Proto(byte[] data){b=ByteBuffer.wrap(data);}
        boolean more(){return b.hasRemaining();}
        int var(){long x=0;for(int i=0;i<64;i+=7){int c=b.get()&255;x|=(long)(c&127)<<i;if(c<128)return (int)x;}throw new IllegalArgumentException();}
        byte[] blob(){int n=var();check(n>=0&&n<=b.remaining());byte[] data=new byte[n];b.get(data);return data;}
        void skip(int tag){switch(tag&7){case 0:var();break;case 1:b.getLong();break;case 2:blob();break;case 5:b.getInt();break;default:throw new IllegalArgumentException();}}
        Token entry(){
            byte[] key=null;String name="",org="";int a=0,d=0,t=0;
            while(more()){
                int tag=var();switch(tag){
                    case 10:key=blob();break;
                    case 18:name=new String(blob(),UTF_8);break;
                    case 26:org=new String(blob(),UTF_8);break;
                    case 32:a=var();break;
                    case 40:d=var();break;
                    case 48:t=var();break;
                    default:skip(tag);
                }
            }
            if(t==1)throw new UnsupportedOperationException();
            check((t==2||t==0)&&a>=0&&a<=3&&d>=0&&d<=2);
            if(label(name).isEmpty()&&label(org).isEmpty())name="未命名账号";
            return new Token(org,name,key,a==3?"SHA512":a==2?"SHA256":"SHA1",d==2?8:6,30);
        }
    }
}
