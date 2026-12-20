package cn.wikjx.xingyao;

import com.google.zxing.*;
import com.google.zxing.common.GlobalHistogramBinarizer;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import java.util.Collections;
import java.util.Map;

/** Single camera worker, one binarization per frame. Input is the unrotated NV21 Y plane. */
final class FrameDecoder {
    private static final Map<DecodeHintType, Boolean> HINTS =
            Collections.singletonMap(DecodeHintType.TRY_HARDER, Boolean.TRUE);
    private final QRCodeReader reader = new QRCodeReader();
    private byte[] scratch = new byte[0];
    private int step;

    String decode(byte[] y, int width, int height, int region) {
        if (y == null || width < 40 || height < 40 || (long) width * height > y.length) return null;
        int phase = step++ & 7;
        int side = Math.min(Math.min(width, height), Math.max(40, region));
        boolean full = phase == 1 || phase == 3 || phase == 5 || phase == 7;
        boolean negative = phase == 2 || phase == 3;
        boolean global = phase == 5;
        if ((phase == 2 || phase == 4 || phase == 7) && side >= 520) {
            int area = phase == 2 ? Math.min(width, height) : side;
            String scaled = retryScale(y, width, height, area, phase == 2 ? 442 : phase == 4 ? 389 : 508);
            if (scaled != null) return scaled;
        }
        int w = full ? width : side, h = full ? height : side;
        byte[] pixels;
        if (phase == 7) {
            // Average 2x2 blocks for large codes and screen pixel interference.
            w /= 2;
            h /= 2;
            pixels = buffer(w * h);
            for (int r = 0, k = 0; r < h; r++) {
                int i = r * 2 * width;
                for (int c = 0; c < w; c++, i += 2) {
                    pixels[k++] = (byte) (((y[i] & 255) + (y[i+1] & 255) +
                            (y[i+width] & 255) + (y[i+width+1] & 255) + 2) >> 2);
                }
            }
        } else if (phase == 6) {
            // Give small, distant patterns more scan lines without scaling the whole frame.
            int n = Math.min(640, side);
            w = h = n * 2;
            pixels = buffer(w * h);
            for (int r = 0; r < n; r++) {
                int i = ((height - n) / 2 + r) * width + (width - n) / 2;
                int out = 2 * r * w;
                for (int c = 0; c < n; c++) {
                    byte v = y[i+c];
                    pixels[out] = pixels[out+1] = pixels[out+w] = pixels[out+w+1] = v;
                    out += 2;
                }
            }
        } else if (!negative && full) {
            pixels = y;
        } else {
            pixels = buffer(w * h);
            int start = (height - h) / 2 * width + (width - w) / 2;
            for (int r = 0; r < h; r++) {
                System.arraycopy(y, start + r * width, pixels, r * w, w);
            }
            // Invert before local thresholding so dark backgrounds are handled correctly.
            if (negative) for (int i = 0; i < w * h; i++) pixels[i] = (byte) ~pixels[i];
        }
        LuminanceSource source = new PlanarYUVLuminanceSource(pixels, w, h, 0, 0, w, h, false);
        BinaryBitmap image = new BinaryBitmap(global ? new GlobalHistogramBinarizer(source)
                : new HybridBinarizer(source));
        try {
            // Vary finder search direction on dense patterns, leaving camera data intact.
            if (phase == 4 || phase == 3 || phase == 5) image.getBlackMatrix().rotate180();
            try {
                return reader.decode(image, HINTS).getText();
            } catch (ReaderException miss) {
                if (phase == 1 || phase == 0) {
                    String flat = ScreenGrid.read(image.getBlackMatrix());
                    if (flat != null) return flat;
                }
                if (phase == 0 || phase == 1 || phase == 5) {
                    String recovered = new DenseGrid(image.getBlackMatrix()).read(HINTS);
                    if (recovered != null) return recovered;
                }
                if (!global && phase != 6 && phase != 7) return null;
                image.getBlackMatrix().flip();
                return reader.decode(image, HINTS).getText();
            }
        } catch (ReaderException miss) {
            return null;
        } finally {
            reader.reset();
        }
    }

    // Re-sample pixel centers to break interference between the display and camera grids.
    private String retryScale(byte[] y, int width, int height, int side, int n) {
        byte[] dst=buffer(n*n);
        int dx=(width-side)/2, dy=(height-side)/2;
        int[] pos=new int[n],weight=new int[n];
        for(int i=0;i<n;i++){
            int u=((2*i+1)*side*128/n)-128;
            pos[i]=Math.min(side-2,u>>8);weight[i]=u&255;
        }
        for(int r=0,k=0;r<n;r++){
            int base=(dy+pos[r])*width+dx, v=weight[r];
            for(int x=0;x<n;x++){
                int i=base+pos[x],u=weight[x];
                int a=(y[i]&255)*(256-u)+(y[i+1]&255)*u;
                int b=(y[i+width]&255)*(256-u)+(y[i+width+1]&255)*u;
                dst[k++]=(byte)((a*(256-v)+b*v+32768)>>>16);
            }
        }
        BinaryBitmap bb=new BinaryBitmap(new HybridBinarizer(new PlanarYUVLuminanceSource(dst,n,n,0,0,n,n,false)));
        try{return reader.decode(bb,HINTS).getText();}
        catch(ReaderException miss){
            try{return new DenseGrid(bb.getBlackMatrix()).read(HINTS);}catch(ReaderException e){return null;}
        } finally {reader.reset();}
    }

    private byte[] buffer(int length) {
        if (scratch.length < length) scratch = new byte[length];
        return scratch;
    }

    void clear() {
        java.util.Arrays.fill(scratch, (byte) 0);
        scratch = new byte[0];
    }
}
