package cn.wikjx.xingyao;
import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.view.WindowManager;
import java.io.*;
import java.util.Arrays;

final class LocalImage {
    static boolean protectedScreen(Activity a){return a.getSharedPreferences("ui",0).getBoolean("protect_screen",true);}
    static void apply(Activity a){
        int secure=WindowManager.LayoutParams.FLAG_SECURE;
        if(protectedScreen(a))a.getWindow().addFlags(secure);else a.getWindow().clearFlags(secure);
        if(android.os.Build.VERSION.SDK_INT>=33)a.setRecentsScreenshotEnabled(false);
    }
    static String scan(ContentResolver resolver,Uri uri)throws IOException {
        BitmapFactory.Options opt=new BitmapFactory.Options();opt.inJustDecodeBounds=true;
        try(InputStream in=resolver.openInputStream(uri)){BitmapFactory.decodeStream(in,null,opt);}
        if(opt.outWidth<40||opt.outHeight<40||opt.outWidth>32768||opt.outHeight>32768)throw new IOException();
        opt.inJustDecodeBounds=false;opt.inPreferredConfig=Bitmap.Config.ARGB_8888;opt.inSampleSize=1;
        while((long)opt.outWidth*opt.outHeight/opt.inSampleSize/opt.inSampleSize>4900000||Math.max(opt.outWidth,opt.outHeight)/opt.inSampleSize>4500)opt.inSampleSize*=2;
        Bitmap bmp;
        try(InputStream in=resolver.openInputStream(uri)){bmp=BitmapFactory.decodeStream(in,null,opt);}
        if(bmp==null)throw new IOException();
        byte[] gray=null;int[] row=null;FrameDecoder reader=new FrameDecoder();
        try{
            int w=bmp.getWidth(),h=bmp.getHeight();if((long)w*h>5200000)throw new IOException();
            gray=new byte[w*h];row=new int[w];
            for(int y=0,i=0;y<h;y++){
                bmp.getPixels(row,0,w,0,y,w,1);
                for(int px:row){int lum=(Color.red(px)+2*Color.green(px)+Color.blue(px))/4;gray[i++]=(byte)(255-(255-lum)*Color.alpha(px)/255);}
            }
            for(int i=0;i<8;i++){
                String s=reader.decode(gray,w,h,Math.min(w,h));
                if(s!=null&&(s.regionMatches(true,0,"otpauth://",0,10)||s.regionMatches(true,0,"otpauth-migration://",0,20)))return s;
            }
            return null;
        }finally{
            reader.clear();if(gray!=null)Arrays.fill(gray,(byte)0);if(row!=null)Arrays.fill(row,0);bmp.recycle();
        }
    }
}
