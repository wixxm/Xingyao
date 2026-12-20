package cn.wikjx.xingyao;
import com.google.zxing.*;
import com.google.zxing.common.*;
import com.google.zxing.qrcode.decoder.Decoder;
import com.google.zxing.qrcode.detector.Detector;
import java.util.*;

/** Retry dense screen codes when one-pixel rounding changes the estimated version. */
final class DenseGrid extends Detector {
    private final BitMatrix image;
    private final Decoder decoder=new Decoder();
    DenseGrid(BitMatrix image){super(image);this.image=image;}
    String read(Map<DecodeHintType,?> hints){
        try{
            DetectorResult located=detect(hints);
            ResultPoint[] points=located.getPoints();
            ResultPoint bl=points[0],tl=points[1],tr=points[2];
            int estimated=located.getBits().getWidth();
            if(estimated<53)return null;
            float ax=tl.getX(),ay=tl.getY(),bx=tr.getX(),by=tr.getY(),cx=bl.getX(),cy=bl.getY();
            float dx=bx+cx-ax,dy=by+cy-ay;
            for(int offset:new int[]{0,-4,4,-8,8,-12,12}){
                int n=estimated+offset;if(n<45||n>177)continue;
                float edge=n-3.5f;
                // A front-facing phone screen is often flatter than a spurious alignment estimate.
                String flat=sample(n,ax,ay,bx,by,cx,cy,dx,dy,edge);
                if(flat!=null)return flat;
                if(offset!=0&&points.length>=4){
                    String aligned=sample(n,ax,ay,bx,by,cx,cy,points[3].getX(),points[3].getY(),edge-3);
                    if(aligned!=null)return aligned;
                }
            }
        }catch(ReaderException|RuntimeException miss){}
        return null;
    }
    private String sample(int n,float ax,float ay,float bx,float by,float cx,float cy,float dx,float dy,float last){
        float e=n-3.5f;
        try{
            BitMatrix bits=GridSampler.getInstance().sampleGrid(image,n,n,3.5f,3.5f,e,3.5f,last,last,3.5f,e,ax,ay,bx,by,dx,dy,cx,cy);
            // The timing patterns eliminate most invalid dimensions before decoding.
            int bad=0;
            for(int i=9;i<n-9;i++){
                if(bits.get(i,6)!=((i&1)==0))bad++;
                if(bits.get(6,i)!=((i&1)==0))bad++;
            }
            if(bad>(n-18)*.48f)return null;
            return decoder.decode(bits).getText();
        }catch(ReaderException|RuntimeException miss){return null;}
    }
}
