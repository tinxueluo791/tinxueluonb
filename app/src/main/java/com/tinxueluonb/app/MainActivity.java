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
            int resId = getResources().getIdentifi
