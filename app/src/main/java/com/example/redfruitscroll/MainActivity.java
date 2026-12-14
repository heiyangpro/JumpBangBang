
package com.example.redfruitscroll;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;


import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {

    private static final int REQUEST_OVERLAY = 1001;
    private static final int REQUEST_SHIZUKU = 1002;

    private final Shizuku.OnRequestPermissionResultListener
            shizukuPermissionListener = (requestCode, grantResult) -> {
        if (requestCode != REQUEST_SHIZUKU) {
            return;
        }

        runOnUiThread(() -> {
            if (grantResult == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(
                        MainActivity.this,
                        "Shizuku 权限已授权",
                        Toast.LENGTH_SHORT
                ).show();
            } else {
                Toast.makeText(
                        MainActivity.this,
                        "Shizuku 权限未授权，无法模拟鼠标滚轮",
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Shizuku.addRequestPermissionResultListener(
                shizukuPermissionListener
        );

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 48, 40, 40);
        layout.setGravity(Gravity.CENTER_VERTICAL);

        TextView intro = new TextView(this);
        intro.setText(
                "JumpBangBang:\n\n"
                        + "1. 启动 Shizuku 并授予本应用权限\n"
                        + "2. 授予悬浮窗权限\n"
                        + "3. 开启无障碍服务\n"
                        + "4. 启动悬浮按钮\n"
        );
        intro.setTextSize(16);
        layout.addView(intro);
// 红果滚动级别设置
        TextView stepsLabel = new TextView(this);
        stepsLabel.setText("红果滚动级别（1～50）");
        stepsLabel.setTextSize(16);
        stepsLabel.setPadding(0, 24, 0, 8);
        layout.addView(stepsLabel);

// 读取已保存的滚动级别，默认 13
        android.content.SharedPreferences preferences =
                getSharedPreferences("scroll_settings", MODE_PRIVATE);

        int savedSteps = preferences.getInt("hongguo_wheel_steps", 13);

        EditText stepsInput = new EditText(this);
        stepsInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        stepsInput.setSingleLine(true);
        stepsInput.setText(String.valueOf(savedSteps));
        stepsInput.setHint("请输入滚动次数，例如：13");
        layout.addView(stepsInput);

// 保存设置
        Button saveSteps = new Button(this);
        saveSteps.setText("保存滚动级别");

        saveSteps.setOnClickListener(v -> {
            String input = stepsInput.getText().toString().trim();

            if (input.isEmpty()) {
                Toast.makeText(
                        this,
                        "请输入滚动级别",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            int steps;

            try {
                steps = Integer.parseInt(input);
            } catch (NumberFormatException e) {
                Toast.makeText(
                        this,
                        "输入格式不正确",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            if (steps < 1 || steps > 50) {
                Toast.makeText(
                        this,
                        "滚动级别必须在 1～50 之间",
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            preferences.edit()
                    .putInt("hongguo_wheel_steps", steps)
                    .apply();

            Toast.makeText(
                    this,
                    "红果滚动级别已保存：" + steps,
                    Toast.LENGTH_SHORT
            ).show();
        });

        layout.addView(saveSteps);
        Button shizukuPermission = new Button(this);
        shizukuPermission.setText("检查 / 申请 Shizuku 权限");
        shizukuPermission.setOnClickListener(v ->
                checkAndRequestShizukuPermission()
        );
        layout.addView(shizukuPermission);

        Button accessibility = new Button(this);
        accessibility.setText("打开无障碍设置");
        accessibility.setOnClickListener(v ->
                startActivity(
                        new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                )
        );
        layout.addView(accessibility);

        Button overlayPermission = new Button(this);
        overlayPermission.setText("授予悬浮窗权限");
        overlayPermission.setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                Intent intent = new Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName())
                );
                startActivityForResult(intent, REQUEST_OVERLAY);
            } else {
                Toast.makeText(
                        this,
                        "悬浮窗权限已授予",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });
        layout.addView(overlayPermission);

        Button start = new Button(this);
        start.setText("启动悬浮按钮");
        start.setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                overlayPermission.performClick();
                return;
            }

            if (!isShizukuPermissionGranted()) {
                checkAndRequestShizukuPermission();
                Toast.makeText(
                        this,
                        "请先完成 Shizuku 授权，再点击启动",
                        Toast.LENGTH_LONG
                ).show();
                return;
            }

            startService(new Intent(this, OverlayService.class));
            finish();
        });
        layout.addView(start);

        Button stop = new Button(this);
        stop.setText("关闭悬浮按钮");
        stop.setOnClickListener(v ->
                stopService(new Intent(this, OverlayService.class))
        );
        layout.addView(stop);

        setContentView(layout);
    }

    /**
     * 检查 Shizuku 服务状态并申请权限。
     */
    private void checkAndRequestShizukuPermission() {
        if (!Shizuku.pingBinder()) {
            Toast.makeText(
                    this,
                    "Shizuku 未运行，请先启动 Shizuku 服务",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        if (isShizukuPermissionGranted()) {
            Toast.makeText(
                    this,
                    "Shizuku 权限已授予",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        Shizuku.requestPermission(REQUEST_SHIZUKU);
    }

    /**
     * 判断应用是否已经获得 Shizuku 授权。
     */
    private boolean isShizukuPermissionGranted() {
        return Shizuku.pingBinder()
                && Shizuku.checkSelfPermission()
                == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    protected void onDestroy() {
        Shizuku.removeRequestPermissionResultListener(
                shizukuPermissionListener
        );
        super.onDestroy();
    }
}
