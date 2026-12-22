package cn.wikjx.xingyao;

import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.View;
import java.util.Locale;

/** Only the issuer is used for matching. Account email domains can be unrelated. */
final class ServiceIcon extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Drawable logo;
    private final String initial;
    private final int ink,background,surface;
    private final boolean star;
    ServiceIcon(Main a,Token t){
        super(a);
        String name=t.issuer.isEmpty()?t.name:t.issuer;
        String key=name.toLowerCase(Locale.ROOT).replaceAll("[ ._\\-]","");
        int res=resource(key);
        logo=res==0?null:a.getDrawable(res);
        initial=name.substring(0,name.offsetByCodePoints(0,1)).toUpperCase(Locale.ROOT);
        int index=Math.floorMod(key.hashCode(),Studio.DAY.length);
        ink=(a.dark?Studio.NIGHT:Studio.DAY)[index];
        surface=a.dark?a.BG:Color.WHITE;
        background=logo==null?Studio.mix(surface,ink,a.dark?.18f:.11f):a.dark?0xfff1f5fa:0xfff2f5fa;
        star=t.favorite;
        paint.setTypeface(Typeface.create("sans-serif-medium",0));paint.setTextAlign(Paint.Align.CENTER);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    @Override protected void onDraw(Canvas c){
        float size=getWidth(),mid=size/2f;
        paint.setColor(background);c.drawRoundRect(0,0,size,size,size*.31f,size*.31f,paint);
        if(logo!=null){
            int inset=Math.round(size*.205f);logo.setBounds(inset,inset,getWidth()-inset,getHeight()-inset);logo.draw(c);
        }else drawCentered(c,initial,mid,mid,size*.49f,ink);
        if(star){
            float p=size*.82f;
            paint.setColor(surface);c.drawCircle(p,p,size*.212f,paint);
            paint.setColor(0xffad6000);c.drawCircle(p,p,size*.18f,paint);
            drawCentered(c,"★",p,p,size*.26f,Color.WHITE);
        }
    }
    private void drawCentered(Canvas c,String s,float x,float y,float px,int color){
        paint.setTextSize(px);paint.setColor(color);c.drawText(s,x,y-(paint.ascent()+paint.descent())/2,paint);
    }
    static int resource(String key){
        switch(key){
            case "google":case "googlecom":case "谷歌":case "googleaccount":return R.drawable.service_google;
            case "github":case "githubcom":return R.drawable.service_github;
            case "gitlab":case "gitlabcom":return R.drawable.service_gitlab;
            case "openai":case "chatgpt":case "openaicom":return R.drawable.service_openai;
            case "steam":case "steamguard":return R.drawable.service_steam;
            case "discord":return R.drawable.service_discord;
            case "telegram":return R.drawable.service_telegram;
            case "gmail":return R.drawable.service_gmail;
            case "googledrive":return R.drawable.service_googledrive;
            case "aws":case "amazonwebservices":case "亚马逊云":return R.drawable.service_amazonwebservices;
            case "amazon":case "亚马逊":return R.drawable.service_amazon;
            case "alibabacloud":case "aliyun":case "阿里云":return R.drawable.service_alibabacloud;
            case "cloudflare":case "cloudflarecom":return R.drawable.service_cloudflare;
            case "apple":case "appleid":return R.drawable.service_apple;
            case "icloud":return R.drawable.service_icloud;
            case "dropbox":return R.drawable.service_dropbox;
            case "bitwarden":return R.drawable.service_bitwarden;
            case "1password":return R.drawable.service_1password;
            case "protonmail":case "proton":return R.drawable.service_proton;
            case "facebook":return R.drawable.service_facebook;
            case "instagram":return R.drawable.service_instagram;
            case "twitter":case "x":case "xcom":return R.drawable.service_x;
            case "reddit":return R.drawable.service_reddit;
            case "docker":case "dockerhub":return R.drawable.service_docker;
            case "epic":case "epicgames":return R.drawable.service_epicgames;
            case "synology":case "群晖":return R.drawable.service_synology;
            case "nextcloud":return R.drawable.service_nextcloud;
            case "paypal":return R.drawable.service_paypal;
            case "binance":case "币安":return R.drawable.service_binance;
            case "bilibili":case "哔哩哔哩":return R.drawable.service_bilibili;
            case "qq":case "腾讯qq":return R.drawable.service_tencentqq;
            case "微信":case "wechat":return R.drawable.service_wechat;
            case "notion":return R.drawable.service_notion;
            case "slack":return R.drawable.service_slack;
            case "twitch":return R.drawable.service_twitch;
            case "linkedin":return R.drawable.service_linkedin;
            case "atlassian":case "jira":return R.drawable.service_atlassian;
            case "stripe":return R.drawable.service_stripe;
            case "tiktok":return R.drawable.service_tiktok;
            case "ubuntu":return R.drawable.service_ubuntu;
            case "baidu":case "百度":return R.drawable.service_baidu;
            case "zoom":return R.drawable.service_zoom;
            case "coinbase":return R.drawable.service_coinbase;
            default:return 0;
        }
    }
}
