package cn.wikjx.xingyao;
import com.google.zxing.*;
import com.google.zxing.common.*;
import com.google.zxing.qrcode.decoder.Decoder;

/** Locate the quiet border in a screen capture and sample an axis-aligned symbol. */
final class ScreenGrid {
    static String read(BitMatrix m){
        int w=m.getWidth(), h=m.getHeight(), min=Math.min(w,h);
        int[] rows=new int[h],cols=new int[w];
        for(int y=0;y<h;y+=2)for(int x=0;x<w;x+=2)if(m.get(x,y))rows[y]++;
        int[] yr=span(rows,min/26,2);int top=yr[0],bottom=yr[1];
        if(bottom-top<min/4)return null;
        for(int y=top;y<=bottom;y+=2)for(int x=0;x<w;x++)if(m.get(x,y))cols[x]++;
        int[] xr=span(cols,(bottom-top)/18,1);int left=xr[0],right=xr[1];
        int size=right-left+1, height=bottom-top+1;
        if(size<100||Math.abs(size-height)>size*.09)return null;
        // Estimate the module count from the outer black bars of three corner locators.
        int[] runs=new int[12];int k=0;
        for(int i:new int[]{1,2,3})for(int corner=0;corner<4;corner++){
            int d=(corner&1)==0?1:-1;int x=d==1?left:right;
            int y=corner<2?top+i:bottom-i;
            int n=0;while(n<size/3&&m.get(x+n*d,y))n++;
            if(n>=9&&n<size/3)runs[k++]=n;
        }
        java.util.Arrays.sort(runs,0,k);int guess=k<2?105:Math.round(7f*size/runs[k/2]);
        guess=Math.max(21,Math.min(177,1+4*Math.round((guess-1)/4f)));
        Decoder dec=new Decoder();
        for(int i=0;i<=78;i++){
            int n=guess+((i&1)==0?2*i:-2*(i+1));if(n<21||n>177||size<1.45f*n)continue;
            int errors=0;
            for(int a=0;a<4;a++){
                int faults=0;
                for(int r=0;r<7;r++)for(int c=0;c<7;c++){
                    int x=(a&1)==0?c:n-1-c,y=a<2?r:n-1-r;
                    boolean actual=m.get(left+(2*x+1)*size/(2*n),top+(2*y+1)*height/(2*n));
                    boolean expected=Math.max(Math.abs(r-3),Math.abs(c-3))!=2;
                    if(actual!=expected)faults++;
                }
                if(faults>6)errors++;
            }
            if(errors>1)continue;
            BitMatrix grid=new BitMatrix(n);
            for(int r=0;r<n;r++)for(int c=0;c<n;c++)if(m.get(left+(2*c+1)*size/(2*n),top+(2*r+1)*height/(2*n)))grid.set(c,r);
            for(int turn=0;turn<4;turn++){
                try{return dec.decode(grid.clone()).getText();}catch(ReaderException miss){grid.rotate90();}
            }
        }
        return null;
    }
    static int[] span(int[] counts,int limit,int step){
        int start=0,l=0,r=-1,prev=-10;
        for(int i=0;i<counts.length;i+=step)if(counts[i]>limit){
            if(i-prev>step*2)start=i;
            prev=i;if(i-start>r-l){l=start;r=i;}
        }
        return new int[]{l,r};
    }
}
