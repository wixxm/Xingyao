package cn.wikjx.xingyao;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import java.util.Arrays;
import java.util.Random;

/** Synthetic luminance tests only. No account data or images are saved. */
public final class Dense {
    private static String payload(int length) {
        Random rand = new Random(length);
        String alphabet = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        StringBuilder text = new StringBuilder("otpauth-migration://offline?data=");
        while (text.length() < length) text.append(alphabet.charAt(rand.nextInt(alphabet.length())));
        return text.toString();
    }

    static void check(int length, int scale, int dx, boolean inverse, int rotation, boolean noise) throws Exception {
        int w = 1920, h = 1080;
        String text = payload(length);
        BitMatrix qr = new QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 1, 1);
        qr.rotate(rotation);
        int edge = qr.getWidth() * scale;
        int left = (w - edge) / 2 + dx, top = (h - edge) / 2;
        if (top < 0 || left < 0 || left + edge > w) throw new AssertionError("bad fixture");
        byte[] data = new byte[w * h * 3 / 2];
        Arrays.fill(data, (byte) (inverse ? 22 : 235));
        Random random = new Random(17);
        for (int y = 0; y < edge; y++) for (int x = 0; x < edge; x++) {
            int level = qr.get(x / scale, y / scale) ^ inverse ? 22 : 235;
            if (noise) level += random.nextInt(39) - 19;
            data[(top + y) * w + left + x] = (byte) level;
        }
        byte[] original = data.clone();
        FrameDecoder decoder = new FrameDecoder();
        String result = null;
        int frames = 0;
        while (frames < 8 && result == null) {
            frames++;
            result = decoder.decode(data, w, h, 1080);
        }
        decoder.clear();
        String details = "bytes=" + length + " modules=" + (qr.getWidth() - 8) + " scale=" + scale
                + " dx=" + dx + " inverse=" + inverse + " angle=" + rotation + " frames=" + frames;
        if (!text.equals(result) || !Arrays.equals(original, data)) throw new AssertionError(details);
        System.out.println("PASS " + details);
    }

    public static void main(String[] args) throws Exception {
        check(2900, 5, 0, false, 90, true);
        check(2900, 5, 310, true, 270, true);
        check(2450, 4, -430, false, 180, true);
        check(1950, 3, 0, true, 0, false);
        check(1600, 2, 0, false, 90, false);
        check(850, 7, 280, false, 270, true);
        check(120, 8, 0, false, 180, false);
        FrameDecoder decoder = new FrameDecoder();
        byte[] blank = new byte[1280 * 720];
        for (int i = 0; i < 8; i++) {
            if (decoder.decode(blank, 1280, 720, 600) != null) throw new AssertionError("blank");
        }
        if (decoder.decode(null, 800, 600, 600) != null || decoder.decode(blank, 1920, 1080, 800) != null)
            throw new AssertionError("short frame");
        decoder.clear();
        System.out.println("PASS blank and malformed frames");
    }
}
