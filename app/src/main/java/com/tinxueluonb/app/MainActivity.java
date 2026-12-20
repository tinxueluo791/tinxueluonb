package com.tinxueluonb.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.Html;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.TranslateAnimation;
import android.widget.*;
import java.util.Random;

public class MainActivity extends Activity {
    FrameLayout root;
    MediaPlayer mp;
    WindowManager wm;
    View floatView;
    WindowManager.LayoutParams lp;
    Handler h = new Handler();
    String[] files = {
        "/system/app/SystemUI/systemui.apk",
        "/system/priv-app/Settings/Settings.apk",
        "/system/bin/sh",
        "/system/etc/hosts",
        "/system/framework/framework-res.apk",
        "/system/build.prop",
        "/data/system/users/0.xml"
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        setContentView(root);
        showKey();
    }

    void showKey() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER);
        TextView t = new TextView(this);
        t.setText("TINXUELUONB SYSTEM");
        t.setTextColor(Color.CYAN);
        t.setTextSize(24);
        t.setGravity(Gravity.CENTER);
        EditText e = new EditText(this);
        e.setHint("请输入卡密");
        e.setTextColor(Color.WHITE);
        e.setGravity(Gravity.CENTER);
        Button btn = new Button(this);
        btn.setText("验证进入");
        btn.setOnClickListener(v -> {
            if ("1".equals(e.getText().toString().trim())) showMain();
            else Toast.makeText(this, "卡密错误", Toast.LENGTH_SHORT).show();
        });
        l.addView(t); l.addView(e); l.addView(btn);
        root.removeAllViews();
        root.addView(l);
    }

    void showMain() {
        root.removeAllViews();
        TextView snow = new TextView(this);
        snow.setTextSize(24);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 35; i++) {
            sb.append("<font color='#00FFAA'>@tinxueluonb</font>　　　");
            if (i % 2 == 0) sb.append("<font color='#00CCFF'>@tinxueluonb</font>");
            sb.append("<br>");
        }
        snow.setText(Html.fromHtml(sb.toString()));
        root.addView(snow, new FrameLayout.LayoutParams(-1, -1));
        TranslateAnimation anim = new TranslateAnimation(0, 0, -600, 600);
        anim.setDuration(4000);
        anim.setRepeatCount(-1);
        snow.startAnimation(anim);

        LinearLayout p = new LinearLayout(this);
        p.setOrientation(LinearLayout.VERTICAL);
        p.setGravity(Gravity.CENTER);
        p.setBackgroundColor(Color.argb(160, 0, 0, 0));
        Button auth = new Button(this);
        auth.setText("授权 ADB / 悬浮窗");
        Button start = new Button(this);
        start.setText("开始");
        start.setVisibility(View.GONE);
        auth.setOnClickListener(v -> {
            boolean adb = Settings.Global.getInt(getContentResolver(), Settings.Global.ADB_ENABLED, 0) == 1;
            boolean ov = Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(this);
            if (!ov) {
                Toast.makeText(this, "请开启悬浮窗权限", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                return;
            }
            if (!adb) {
                Toast.makeText(this, "请开启USB/无线调试后返回再点", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                return;
            }
            Toast.makeText(this, "授权成功", Toast.LENGTH_SHORT).show();
            start.setVisibility(View.VISIBLE);
        });
        start.setOnClickListener(v -> {
            playMusic();
            showFloat();
            startActivity(new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        });
        p.addView(auth); p.addView(start);
        root.addView(p, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER));
    }

    void playMusic() {
        try {
            int id = getResources().getIdentifier("bgm", "raw", getPackageName());
            if (id != 0) mp = MediaPlayer.create(this, id);
            if (mp == null) mp = MediaPlayer.create(this, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION));
            if (mp != null) { mp.setLooping(true); mp.start(); }
        } catch (Exception ignored) {}
    }

    void showFloat() {
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) return;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(20, 20, 20, 20);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.argb(230, 5, 15, 5));
        bg.setStroke(3, Color.GREEN);
        box.setBackground(bg);
        TextView title = new TextView(this);
        title.setText("清除所有的系统文件");
        title.setTextColor(Color.RED);
        title.setTextSize(18);
        title.setGravity(Gravity.CENTER);
        TextView log = new TextView(this);
        log.setTextColor(Color.GREEN);
        log.setTextSize(11);
        ScrollView sv = new ScrollView(this);
        sv.addView(log);
        LinearLayout row = new LinearLayout(this);
        Button b1 = new Button(this); b1.setText("关机");
        Button b2 = new Button(this); b2.setText("重启");
        b1.setOnClickListener(v -> finish());
        b2.setOnClickListener(v -> finish());
        row.addView(b1); row.addView(b2);
        box.addView(title);
        box.addView(sv, new LinearLayout.LayoutParams(-1, 250));
        box.addView(row);

        h.post(new Runnable() {
            int i = 0;
            Random r = new Random();
            public void run() {
                log.append("清除 " + files[i++ % files.length] + " (" + (100 + r.nextInt(9000)) + "KB)\n");
                sv.fullScroll(View.FOCUS_DOWN);
                h.postDelayed(this, 300);
            }
        });

        int type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE;
        DisplayMetrics dm = getResources().getDisplayMetrics();
        int w = dm.widthPixels * 2 / 3;
        int ht = dm.heightPixels / 2;
        lp = new WindowManager.LayoutParams(w, ht, type, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        lp.x = (dm.widthPixels - w) / 2;
        lp.y = (dm.heightPixels - ht) / 2;
        box.setOnTouchListener(new View.OnTouchListener() {
            float dx, dy; int ox, oy;
            public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) { dx = e.getRawX(); dy = e.getRawY(); ox = lp.x; oy = lp.y; return true; }
                if (e.getAction() == MotionEvent.ACTION_MOVE) { lp.x = ox + (int)(e.getRawX() - dx); lp.y = oy + (int)(e.getRawY() - dy); wm.updateViewLayout(box, lp); return true; }
                return false;
            }
        });
        floatView = box;
        wm.addView(floatView, lp);
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        if (mp != null) try { mp.release(); } catch (Exception ignored) {}
        if (floatView != null && wm != null) try { wm.removeView(floatView); } catch (Exception ignored) {}
    }
}
