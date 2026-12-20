package com.tinxueluonb.app;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class MainActivity extends Activity {

    private FrameLayout root;
    private MediaPlayer mediaPlayer;
    private WindowManager windowManager;
    private View overlayView;
    private WindowManager.LayoutParams overlayParams;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable fakeCleanRunnable;
    private boolean overlayAdded = false;

    private static final String VALID_KEY = "1";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        windowManager = (WindowManager) getSystemService(Context.WINDOW_SERVICE);

        root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        setContentView(root);

        showKeyScreen();
    }

    private void showKeyScreen() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(60, 60, 60, 60);

        TextView title = new TextView(this);
        title.setText("TINXUELUONB SYSTEM");
        title.setTextColor(Color.CYAN);
        title.setTextSize(24);
        title.setGravity(Gravity.CENTER);
        box.addView(title);

        EditText keyInput = new EditText(this);
        keyInput.setHint("请输入卡密");
        keyInput.setTextColor(Color.WHITE);
        keyInput.setHintTextColor(Color.GRAY);
        keyInput.setGravity(Gravity.CENTER);
        box.addView(keyInput);

        Button enterBtn = new Button(this);
        enterBtn.setText("验证进入");
        box.addView(enterBtn);

        enterBtn.setOnClickListener(v -> {
            if (VALID_KEY.equals(keyInput.getText().toString().trim())) {
                showMainScreen();
            } else {
                Toast.makeText(this, "卡密错误", Toast.LENGTH_SHORT).show();
            }
        });

        root.removeAllViews();
        root.addView(box);
    }

    private void showMainScreen() {
        root.removeAllViews();

        SnowTextView snowView = new SnowTextView(this);
        root.addView(snowView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER);
        panel.setPadding(50, 50, 50, 50);
        panel.setBackgroundColor(Color.argb(150, 0, 0, 0));

        TextView status = new TextView(this);
        status.setText("设备授权状态检测");
        status.setTextColor(Color.GREEN);
        status.setTextSize(20);
        status.setGravity(Gravity.CENTER);
        panel.addView(status);

        Button authBtn = new Button(this);
        authBtn.setText("授权 ADB / 悬浮窗权限");
        panel.addView(authBtn);

        Button startBtn = new Button(this);
        startBtn.setText("开始");
        startBtn.setEnabled(false);
        startBtn.setVisibility(View.GONE);
        panel.addView(startBtn);

        authBtn.setOnClickListener(v -> {
            boolean adb = isAdbEnabled();
            boolean overlay = canDrawOverlay();

            if (!overlay) {
                Toast.makeText(this, "请先开启显示在其他应用上层权限", Toast.LENGTH_LONG).show();
                try {
                    Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:" + getPackageName()));
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);
                } catch (Exception e) {
                    Toast.makeText(this, "请手动开启悬浮窗权限", Toast.LENGTH_LONG).show();
                }
                return;
            }

            if (!adb) {
                Toast.makeText(this, "请开启 USB调试/无线调试后返回再点授权", Toast.LENGTH_LONG).show();
                try {
                    Intent i = new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);
                } catch (Exception e) {
                    Toast.makeText(this, "请手动进入开发者选项开启调试", Toast.LENGTH_LONG).show();
                }
                return;
            }

            status.setText("ADB 与悬浮窗已授权 ✔");
            status.setTextColor(Color.CYAN);
            startBtn.setVisibility(View.VISIBLE);
            startBtn.setEnabled(true);
            Toast.makeText(this, "授权完成", Toast.LENGTH_SHORT).show();
        });

        startBtn.setOnClickListener(v -> {
            playBuiltInMusic();
            showFakeSystemOverlay();
            openCameraDirect();
        });

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER);
        root.addView(panel, lp);
    }

    private boolean isAdbEnabled() {
        try {
            boolean usb = Settings.Global.getInt(getContentResolver(),
                    Settings.Global.ADB_ENABLED, 0) == 1;
            if (usb) return true;
            if (Build.VERSION.SDK_INT >= 30) {
                try {
                    return Settings.Global.getInt(getContentResolver(),
                            "adb_wifi_enabled", 0) == 1;
                } catch (Exception ignored) {}
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean canDrawOverlay() {
        if (Build.VERSION.SDK_INT >= 23) {
            return Settings.canDrawOverlays(this);
        }
        return true;
    }

    private void playBuiltInMusic() {
        try {
            if (mediaPlayer != null) {
                mediaPlayer.release();
                mediaPlayer = null;
            }
            int resId = getResources().getIdentifier("bgm", "raw", getPackageName());
                            int resId = getResources().getIdentifier("bgm", "raw", getPackageName());
            if (resId != 0) {
                mediaPlayer = MediaPlayer.create(this, resId);
            } else {
                Uri uri = android.media.RingtoneManager.getDefaultUri(
                        android.media.RingtoneManager.TYPE_NOTIFICATION);
                mediaPlayer = MediaPlayer.create(this, uri);
            }
            if (mediaPlayer == null) return;
            if (Build.VERSION.SDK_INT >= 21) {
                mediaPlayer.setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build());
            }
            mediaPlayer.setLooping(true);
            mediaPlayer.start();
        } catch (Exception e) {
            Toast.makeText(this, "音乐播放失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void openCameraDirect() {
        try {
            Intent intent = new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception e) {
            try {
                Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
            } catch (Exception e2) {
                Toast.makeText(this, "无法打开相机: " + e2.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void showFakeSystemOverlay() {
        if (overlayAdded) return;
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "未授予悬浮窗权限", Toast.LENGTH_SHORT).show();
            return;
        }

        final int width = dp(310);
        final int height = dp(340);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(12), dp(10), dp(12), dp(10));

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.argb(235, 5, 15, 5));
        bg.setStroke(dp(2), Color.rgb(0, 255, 120));
        bg.setCornerRadius(dp(10));
        box.setBackground(bg);

        TextView title = new TextView(this);
        title.setText("⚠ 清除所有的系统文件");
        title.setTextColor(Color.RED);
        title.setTextSize(18);
        title.setGravity(Gravity.CENTER);
        box.addView(title);

        TextView sub = new TextView(this);
        sub.setText("@tinxueluonb // SYSTEM CLEANER");
        sub.setTextColor(Color.rgb(0, 255, 120));
        sub.setTextSize(11);
        sub.setGravity(Gravity.CENTER);
        box.addView(sub);

        ScrollView scroll = new ScrollView(this);
        final TextView logView = new TextView(this);
        logView.setTextColor(Color.rgb(0, 255, 120));
        logView.setTextSize(12);
        logView.setPadding(dp(4), dp(6), dp(4), dp(6));
        scroll.addView(logView);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        box.addView(scroll, scrollLp);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setGravity(Gravity.CENTER);

        Button shutdownBtn = new Button(this);
        shutdownBtn.setText("关机");
        shutdownBtn.setTextColor(Color.WHITE);
        shutdownBtn.setBackgroundColor(Color.rgb(160, 20, 20));
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        btnRow.addView(shutdownBtn, bLp);

        Button rebootBtn = new Button(this);
        rebootBtn.setText("重启");
        rebootBtn.setTextColor(Color.WHITE);
        rebootBtn.setBackgroundColor(Color.rgb(20, 90, 160));
        btnRow.addView(rebootBtn, bLp);

        box.addView(btnRow);

        final String[] fakeFiles = {
                "/system/app/SystemUI/systemui.apk",
                "/system/priv-app/Settings/Settings.apk",
                "/system/bin/sh",
                "/system/etc/hosts",
                "/system/lib64/libandroid_runtime.so",
                "/system/framework/framework-res.apk",
                "/vendor/etc/audio_policy.conf",
                "/system/build.prop",
                "/system/media/bootanimation.zip",
                "/data/system/users/0.xml"
        };
        final Random random = new Random();
        fakeCleanRunnable = new Runnable() {
            int count = 0;
            @Override
            public void run() {
                String path = fakeFiles[count % fakeFiles.length];
                count++;
                int kb = 64 + random.nextInt(4096);
                String line = "[CLEAN] 清除 " + path + " (" + kb + " KB)\n";
                logView.append(line);
                if (logView.getLineCount() > 80) {
                    logView.setText("");
                }
                scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
                handler.postDelayed(this, 280);
            }
        };
        handler.post(fakeCleanRunnable);

        View.OnClickListener exitClick = v -> {
            Toast.makeText(this, "正在退出...", Toast.LENGTH_SHORT).show();
            handler.postDelayed(this::exitApp, 350);
        };
        shutdownBtn.setOnClickListener(exitClick);
        rebootBtn.setOnClickListener(exitClick);

        int type = Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        overlayParams = new WindowManager.LayoutParams(
                width, height, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);

        DisplayMetrics dm = getResources().getDisplayMetrics();
        overlayParams.gravity = Gravity.TOP | Gravity.START;
        overlayParams.x = (dm.widthPixels - width) / 2;
        overlayParams.y = (dm.heightPixels - height) / 2;

        box.setOnTouchListener(new View.OnTouchListener() {
            float downX, downY;
            int startX, startY;
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = event.getRawX();
                        downY = event.getRawY();
                        startX = overlayParams.x;
                        startY = overlayParams.y;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        overlayParams.x = startX + (int) (event.getRawX() - downX);
                        overlayParams.y = startY + (int) (event.getRawY() - downY);
                        try {
                            windowManager.updateViewLayout(box, overlayParams);
                        } catch (Exception ignored) {}
                        return true;
                }
                return false;
            }
        });

        overlayView = box;
        windowManager.addView(overlayView, overlayParams);
        overlayAdded = true;
    }

    private void exitApp() {
        handler.removeCallbacksAndMessages(null);
        if (mediaPlayer != null) {
            try { mediaPlayer.stop(); mediaPlayer.release(); } catch (Exception ignored) {}
            mediaPlayer = null;
        }
        if (overlayAdded && overlayView != null) {
            try { windowManager.removeView(overlayView); } catch (Exception ignored) {}
            overlayAdded = false;
            overlayView = null;
        }
        if (Build.VERSION.SDK_INT >= 21) {
            finishAndRemoveTask();
        } else {
            finish();
        }
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        if (mediaPlayer != null) {
            try { mediaPlayer.release(); } catch (Exception ignored) {}
            mediaPlayer = null;
        }
        if (overlayAdded && overlayView != null) {
            try { windowManager.removeView(overlayView); } catch (Exception ignored) {}
            overlayAdded = false;
            overlayView = null;
        }
    }

    public static class SnowTextView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final List<Flake> flakes = new ArrayList<>();
        private final Random random = new Random();
        private static final String TEXT = "@tinxueluonb";
        private final int[] colors = {
                Color.WHITE, Color.CYAN, Color.GREEN,
                Color.YELLOW, Color.MAGENTA, Color.rgb(0, 255, 180)
        };

        public SnowTextView(Context context) {
            super(context);
            paint.setTextSize(42f);
            paint.setFakeBoldText(true);
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            flakes.clear();
            for (int i = 0; i < 45; i++) {
                flakes.add(newFlake(w, h, true));
            }
        }

        private Flake newFlake(int w, int h, boolean randomY) {
            Flake f = new Flake();
            f.x = random.nextFloat() * Math.max(1, w);
            f.y = randomY ? random.nextFloat() * Math.max(1, h) : -60f;
            f.speed = 3f + random.nextFloat() * 6f;
            f.drift = (random.nextFloat() - 0.5f) * 2f;
            f.alpha = 100 + random.nextInt(155);
            f.size = 26f + random.nextFloat() * 22f;
            f.color = colors[random.nextInt(colors.length)];
            return f;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int w = getWidth();
            int h = getHeight();
            for (Flake f : flakes) {
                f.y += f.speed;
                f.x += f.drift;
                if (f.y > h + 60) {
                    f.y = -60f;
                    f.x = random.nextFloat() * Math.max(1, w);
                }
                if (f.x < -150) f.x = w;
                if (f.x > w + 150) f.x = 0;

                paint.setColor(f.color);
                paint.setAlpha(f.alpha);
                paint.setTextSize(f.size);
                canvas.drawText(TEXT, f.x, f.y, paint);
            }
            postInvalidateOnAnimation();
        }

        static class Flake {
            float x, y, speed, drift, size;
            int alpha, color;
        }
    }
}
