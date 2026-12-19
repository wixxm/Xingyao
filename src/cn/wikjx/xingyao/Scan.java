package cn.wikjx.xingyao;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ImageFormat;
import android.graphics.Insets;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.SurfaceTexture;
import android.graphics.drawable.GradientDrawable;
import android.hardware.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

import android.graphics.Rect;
import java.io.IOException;
import java.util.Collections;
import java.util.List;

@SuppressWarnings("deprecation")
public class Scan extends Activity implements TextureView.SurfaceTextureListener {
    private static final String CAMERA = Manifest.permission.CAMERA;
    private static final int MINT = 0xff58e4c2;
    private static final String AIM = "对准验证器或 Google 迁移码\n保留四周白边，点按画面对焦";
    private static final String HELP = "仍未识别？请调整距离，避开反光\n可在 Google 验证器中分批勾选导出";
    private final HandlerThread thread = new HandlerThread("QR camera");
    private Handler worker;
    private TextureView preview;
    private Guide guide;
    private TextView hint, action;
    private boolean resumed, asked, requesting;
    private volatile Session current;

    private int dp(int n) {
        return Math.round(n * getResources().getDisplayMetrics().density);
    }

    private TextView label(String text, int size, int color) {
        TextView v = new TextView(this);
        v.setText(text);
        v.setTextSize(size);
        v.setTextColor(color);
        v.setGravity(Gravity.CENTER);
        return v;
    }

    private TextView button(String text) {
        TextView v = new Button(this);
        v.setText(text);
        v.setTextSize(15);
        v.setTextColor(MINT);
        v.setPadding(dp(18), 0, dp(18), 0);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xff112b41);
        bg.setCornerRadius(dp(16));
        v.setBackground(bg);
        return v;
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        Window w = getWindow();
        LocalImage.apply(this);
        w.setStatusBarColor(Color.BLACK);
        w.setNavigationBarColor(Color.BLACK);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(Color.BLACK);
        root.setOnApplyWindowInsetsListener((v, i) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                Insets b = i.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                v.setPadding(b.left, b.top, b.right, b.bottom);
            } else {
                v.setPadding(i.getSystemWindowInsetLeft(), i.getSystemWindowInsetTop(),
                        i.getSystemWindowInsetRight(), i.getSystemWindowInsetBottom());
            }
            return i;
        });
        LinearLayout bar = new LinearLayout(this);
        bar.setPadding(dp(20), dp(8), dp(12), dp(8));
        TextView title = label("扫描二维码", 20, Color.WHITE);
        title.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        bar.addView(title, new LinearLayout.LayoutParams(0, -1, 1));
        TextView exit = button("退出");
        exit.setOnClickListener(v -> finish());
        bar.addView(exit, -2, dp(48));
        root.addView(bar, -1, -2);

        FrameLayout stage = new FrameLayout(this);
        preview = new TextureView(this);
        guide = new Guide();
        stage.addView(preview, -1, -1);
        stage.addView(guide, -1, -1);
        root.addView(stage, new LinearLayout.LayoutParams(-1, 0, 1));
        hint = label("正在准备相机…", 15, 0xffd3e6ef);
        hint.setPadding(dp(16), dp(16), dp(16), dp(16));
        hint.setMinLines(3);
        hint.setMinHeight(dp(76));
        hint.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        root.addView(hint, -1, -2);
        action = button("");
        action.setVisibility(View.GONE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, dp(48));
        lp.bottomMargin = dp(16);
        root.addView(action, lp);
        thread.start();
        worker = new Handler(thread.getLooper());
        preview.setSurfaceTextureListener(this);
        setContentView(root);
        asked = state != null && state.getBoolean("asked");
        if (!allowed() && !asked) ask();
    }

    private boolean allowed() {
        return checkSelfPermission(CAMERA) == PackageManager.PERMISSION_GRANTED;
    }

    private void ask() {
        asked = requesting = true;
        requestPermissions(new String[]{CAMERA}, 1);
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putBoolean("asked", asked);
    }

    @Override public void onRequestPermissionsResult(int code, String[] names, int[] results) {
        super.onRequestPermissionsResult(code, names, results);
        if (code == 1) {
            requesting = false;
            start();
        }
    }

    private void offer(String message, String text, View.OnClickListener click) {
        hint.setText(message);
        action.setText(text);
        action.setOnClickListener(click);
        action.setVisibility(View.VISIBLE);
    }

    private void start() {
        if (!resumed || requesting || isFinishing() || current != null) return;
        if (!allowed()) {
            boolean retry = shouldShowRequestPermissionRationale(CAMERA);
            offer("扫码需要相机权限，画面仅在本机识别", retry ? "重新授权" : "前往设置", v -> {
                if (retry) ask();
                else try {
                    startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:" + getPackageName())));
                } catch (RuntimeException e) {
                    hint.setText("请在系统设置中允许本应用使用相机");
                }
            });
            return;
        }
        action.setVisibility(View.GONE);
        if (!preview.isAvailable() || preview.getWidth() == 0 || preview.getHeight() == 0) return;
        hint.setText(AIM);
        current = new Session();
        worker.post(current::open);
    }

    private void stop() {
        Session old = current;
        current = null;
        guide.setBackgroundColor(Color.BLACK);
        if (old != null) worker.post(old::close);
    }

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        start();
    }

    @Override protected void onPause() {
        resumed = false;
        stop();
        super.onPause();
    }

    @Override protected void onDestroy() {
        stop();
        thread.quitSafely();
        super.onDestroy();
    }

    @Override public void onSurfaceTextureAvailable(SurfaceTexture s, int w, int h) { start(); }
    @Override public void onSurfaceTextureUpdated(SurfaceTexture s) {}
    @Override public void onSurfaceTextureSizeChanged(SurfaceTexture s, int w, int h) {
        if (current != null && (w != current.vw || h != current.vh)) {
            stop();
            start();
        }
    }
    @Override public boolean onSurfaceTextureDestroyed(SurfaceTexture s) {
        stop();
        // Queue destruction behind camera release if the worker is still running.
        return !worker.post(s::release);
    }

    private int side(int w, int h) {
        return Math.round(Math.min(w, h) * 0.9f);
    }

    private final class Guide extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float x, y;
        long until;
        Guide() {
            super(Scan.this);
            setBackgroundColor(Color.BLACK);
            setContentDescription("点按对焦");
            setOnClickListener(v -> focus(getWidth() / 2f, getHeight() / 2f));
            setOnTouchListener((v, e) -> {
                if (e.getActionMasked() == MotionEvent.ACTION_UP) focus(e.getX(), e.getY());
                return true;
            });
        }
        void focus(float px, float py) {
            Session s = current;
            if (s == null) return;
            x = px;
            y = py;
            until = SystemClock.uptimeMillis() + 900;
            invalidate();
            postInvalidateDelayed(910);
            worker.post(() -> s.focus(px, py));
        }
        @Override protected void onDraw(Canvas c) {
            if (SystemClock.uptimeMillis() < until) {
                p.setColor(MINT);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(dp(2));
                c.drawCircle(x, y, dp(26), p);
            }
            int w = getWidth(), h = getHeight();
            float r = side(w, h) / 2f;
            c.translate(w / 2f, h / 2f);
            c.save();
            c.clipOutRect(-r, -r, r, r);
            c.drawColor(0xaa04111e);
            c.restore();
            p.setColor(MINT);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(dp(4));
            float end = Math.min(dp(28), r / 3) - r;
            for (int i = 0; i < 4; i++) {
                c.drawLine(-r, -r, end, -r, p);
                c.drawLine(-r, -r, -r, end, p);
                c.rotate(90);
            }
        }
    }

    // Camera callbacks run on the opening looper. Only the current session can update the UI.
    private final class Session implements Camera.PreviewCallback {
        final SurfaceTexture surface = preview.getSurfaceTexture();
        final int vw = preview.getWidth(), vh = preview.getHeight();
        final int rotation = getWindowManager().getDefaultDisplay().getRotation() * 90;
        final FrameDecoder decoder = new FrameDecoder();
        Camera camera;
        int width, height, crop, angle;
        float scale;
        boolean front, wrongCode, help, canAuto, oneShot;
        String normalFocus;
        long nextFocus, started, wrongUntil;
        byte[] buffer;
        final Runnable request = this::requestFrame;
        final Runnable restore = this::restoreFocus;

        void ui(Runnable task) {
            runOnUiThread(() -> {
                if (this == current && !isFinishing()) task.run();
            });
        }

        void fail(String message) {
            ui(() -> {
                stop();
                offer(message, "重试", v -> start());
            });
        }

        void close() {
            worker.removeCallbacks(timeout);
            worker.removeCallbacks(request);
            worker.removeCallbacks(restore);
            if (camera != null) {
                try { camera.setPreviewCallbackWithBuffer(null); } catch (RuntimeException ignored) {}
                try { camera.stopPreview(); } catch (RuntimeException ignored) {}
                try { camera.release(); } catch (RuntimeException ignored) {}
                camera = null;
            }
            if (buffer != null) java.util.Arrays.fill(buffer, (byte) 0);
            buffer = null;
            decoder.clear();
        }

        void open() {
            if (current != this) return;
            try {
                int count = Camera.getNumberOfCameras();
                if (count == 0) {
                    fail("未检测到可用相机");
                    return;
                }
                Camera.CameraInfo info = new Camera.CameraInfo();
                int id = 0;
                for (int i = 0; i < count; i++) {
                    Camera.getCameraInfo(i, info);
                    if (info.facing == Camera.CameraInfo.CAMERA_FACING_BACK) {
                        id = i;
                        break;
                    }
                }
                Camera.getCameraInfo(id, info);
                front = info.facing == Camera.CameraInfo.CAMERA_FACING_FRONT;
                angle = front ? (720 - info.orientation - rotation) % 360
                        : (360 + info.orientation - rotation) % 360;
                camera = Camera.open(id);
                if (current != this) return;
                camera.setErrorCallback((error, c) -> fail("相机已断开，请重试"));
                camera.setDisplayOrientation(angle);
                Camera.Parameters params = camera.getParameters();
                List<Camera.Size> sizes = params.getSupportedPreviewSizes();
                if (sizes != null) {
                    sizes.sort((a, b) -> Double.compare(score(b), score(a)));
                    for (Camera.Size size : sizes) {
                        if (score(size) <= 0) continue;
                        params.setPreviewSize(size.width, size.height);
                        params.setPreviewFormat(ImageFormat.NV21);
                        try { camera.setParameters(params); break; }
                        catch (RuntimeException ignored) { /* Try the next supported size. */ }
                    }
                }
                params = camera.getParameters();
                List<String> modes = params.getSupportedFocusModes();
                if (modes != null) {
                    canAuto = modes.contains(Camera.Parameters.FOCUS_MODE_AUTO);
                    for (String mode : new String[]{Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE,
                            Camera.Parameters.FOCUS_MODE_CONTINUOUS_VIDEO, Camera.Parameters.FOCUS_MODE_AUTO}) {
                        if (!modes.contains(mode)) continue;
                        params.setFocusMode(mode);
                        try { camera.setParameters(params); break; }
                        catch (RuntimeException ignored) {}
                    }
                }
                params = camera.getParameters();
                if (params.getPreviewFormat() != ImageFormat.NV21) {
                    fail("此相机不支持所需的预览格式");
                    return;
                }
                normalFocus = params.getFocusMode();
                Camera.Size actual = params.getPreviewSize();
                width = actual.width;
                height = actual.height;
                if (score(actual) <= 0) {
                    fail("相机预览尺寸不受支持");
                    return;
                }
                float pw = angle % 180 == 0 ? width : height;
                float ph = angle % 180 == 0 ? height : width;
                scale = Math.max(vw / pw, vh / ph);
                crop = Math.min(Math.min(width, height), Math.round(Math.min(vw, vh) / scale));
                buffer = new byte[width * height * 3 / 2];
                camera.setPreviewTexture(surface);
                try { camera.setPreviewCallbackWithBuffer(this); }
                catch (RuntimeException ignored) { oneShot = true; }
                camera.startPreview();
                started = SystemClock.uptimeMillis();
                ui(() -> {
                    Matrix m = new Matrix();
                    m.setScale(pw * scale / vw, ph * scale / vh, vw / 2f, vh / 2f);
                    preview.setTransform(m);
                    guide.setBackgroundColor(Color.TRANSPARENT);
                });
                requestFrame();
            } catch (IOException | RuntimeException e) {
                fail("无法打开相机，请检查权限或关闭占用相机的应用");
            }
        }

        double score(Camera.Size s) {
            // Maximize the visible square, bounding work and NV21 storage on older phones.
            if (s.width < 40 || s.height < 40 || (long) s.width * s.height > 3400000L) return 0;
            double pw = angle % 180 == 0 ? s.width : s.height;
            double ph = angle % 180 == 0 ? s.height : s.width;
            return Math.min(pw / vw, ph / vh) * Math.min(vw, vh) - pw * ph / 10000000;
        }

        int coordinate(float offset, int dimension) {
            return Math.max(-850, Math.min(850, Math.round(offset * 2000 / (scale * dimension))));
        }

        void focus(float px, float py) {
            if (current != this || camera == null) return;
            float dx = px - vw / 2f, dy = py - vh / 2f;
            float sx = angle == 90 ? dy : angle == 180 ? -dx : angle == 270 ? -dy : dx;
            float sy = angle == 90 ? -dx : angle == 180 ? -dy : angle == 270 ? dx : dy;
            int x = coordinate(front ? -sx : sx, width), y = coordinate(sy, height);
            List<Camera.Area> area = Collections.singletonList(new Camera.Area(
                    new Rect(x - 150, y - 150, x + 150, y + 150), 1000));
            worker.removeCallbacks(restore);
            try { camera.cancelAutoFocus(); } catch (RuntimeException ignored) {}
            try {
                Camera.Parameters p = camera.getParameters();
                if (canAuto) p.setFocusMode(Camera.Parameters.FOCUS_MODE_AUTO);
                if (p.getMaxNumFocusAreas() > 0) p.setFocusAreas(area);
                if (p.getMaxNumMeteringAreas() > 0) p.setMeteringAreas(area);
                camera.setParameters(p);
            } catch (RuntimeException ignored) { /* Some lenses only support center AF. */ }
            nextFocus = SystemClock.uptimeMillis() + 2600;
            try { camera.autoFocus(null); } catch (RuntimeException ignored) {}
            worker.postDelayed(restore, 2400);
        }

        void restoreFocus() {
            if (current != this || camera == null) return;
            try { camera.cancelAutoFocus(); } catch (RuntimeException ignored) {}
            try {
                Camera.Parameters p = camera.getParameters();
                if (normalFocus != null) p.setFocusMode(normalFocus);
                if (p.getMaxNumFocusAreas() > 0) p.setFocusAreas(null);
                if (p.getMaxNumMeteringAreas() > 0) p.setMeteringAreas(null);
                camera.setParameters(p);
            } catch (RuntimeException ignored) {}
        }

        void retryOnce(String message) {
            if (oneShot) { fail(message); return; }
            oneShot = true;
            try { camera.setPreviewCallbackWithBuffer(null); } catch (RuntimeException ignored) {}
            worker.postDelayed(request, 100);
        }
        final Runnable timeout = () -> retryOnce("未收到相机画面，请检查系统相机开关");

        void requestFrame() {
            if (current != this || camera == null) return;
            long now = SystemClock.uptimeMillis();
            if (now >= nextFocus && Camera.Parameters.FOCUS_MODE_AUTO.equals(normalFocus)) {
                nextFocus = now + 2400;
                try { camera.autoFocus(null); } catch (RuntimeException ignored) {}
            }
            try {
                if (!oneShot) {
                    try { camera.addCallbackBuffer(buffer); }
                    catch (RuntimeException ignored) { oneShot = true; }
                }
                if (oneShot) camera.setOneShotPreviewCallback(this);
                worker.postDelayed(timeout, 5000);
            } catch (RuntimeException e) {
                fail("无法读取相机画面，请重试");
            }
        }

        @Override public void onPreviewFrame(byte[] data, Camera source) {
            worker.removeCallbacks(timeout);
            if (this != current || source != camera) return;
            if (data == null || data.length < width * height) {
                retryOnce("相机画面异常，请重试");
                return;
            }
            try {
                String rawText = decoder.decode(data, width, height, crop);
                if (rawText != null && (rawText.regionMatches(true, 0, "otpauth://", 0, 10) ||
                        rawText.regionMatches(true, 0, "otpauth-migration://", 0, 20))) {
                    ui(() -> {
                        setResult(RESULT_OK, new Intent().putExtra("qr", rawText));
                        finish();
                    });
                    return;
                }
                long now = SystemClock.uptimeMillis();
                if (rawText != null) {
                    wrongUntil = now + 1800;
                    if (!wrongCode) ui(() -> hint.setText("请换用验证器二维码或 Google 迁移码"));
                    wrongCode = true;
                } else if (now >= wrongUntil) {
                    boolean delayed = now - started >= 6500;
                    if (wrongCode || delayed != help) ui(() -> hint.setText(delayed ? HELP : AIM));
                    help = delayed;
                    wrongCode = false;
                }
            } catch (RuntimeException e) {
                fail("识别失败，请重试或在 Google 验证器中分批勾选导出");
                return;
            }
            if (current == this) worker.postDelayed(request, 55);
        }
    }
}
