
package com.example.redfruitscroll;

import android.accessibilityservice.AccessibilityService;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toast;

import java.lang.reflect.Method;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import rikka.shizuku.Shizuku;

public class ScrollAccessibilityService extends AccessibilityService {

    private static volatile ScrollAccessibilityService instance;

    // 抖音包名
    private static final String PACKAGE_DOUYIN =
            "com.ss.android.ugc.aweme";

    // 红果短剧包名
    private static final String PACKAGE_HONGGUO =
            "com.phoenix.read";

    // 红果连续滚动次数
    private static final int DEFAULT_HONGGUO_WHEEL_STEPS = 13;

    // 红果滚轮事件发送间隔
    private static final long HONGGUO_STEP_DELAY_MS = 45L;

    // 抖音触发冷却时间
    private static final long DOUYIN_COOLDOWN_MS = 1000L;

    // 最近一次触发时间
    private volatile long lastTriggerTime = 0L;

    // 当前前台应用包名
    private volatile String foregroundPackage = "";

    // 防止重复执行
    private final java.util.concurrent.atomic.AtomicBoolean scrolling =
            new java.util.concurrent.atomic.AtomicBoolean(false);

    /**
     * 纵向滚轮方向。
     */
    private static final float VSCROLL_VALUE = -0.9f;

    private final Handler mainHandler =
            new Handler(Looper.getMainLooper());

    private final ExecutorService scrollExecutor =
            Executors.newSingleThreadExecutor();

    public static ScrollAccessibilityService getInstance() {
        return instance;
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {

        if (event == null || event.getPackageName() == null) {
            return;
        }

        String packageName = event.getPackageName().toString();

        // 只用目标应用的事件更新目标包名，
        // 避免悬浮窗或其他应用的事件覆盖有效状态。
        if (PACKAGE_DOUYIN.equals(packageName)
                || PACKAGE_HONGGUO.equals(packageName)) {

            foregroundPackage = packageName;

            android.util.Log.d(
                    "ScrollHelper",
                    "目标应用状态已更新：" + packageName
            );

        } else {
            android.util.Log.d(
                    "ScrollHelper",
                    "忽略非目标应用事件：" + packageName
            );
        }
    }

    @Override
    public void onInterrupt() {
        // 无障碍服务被中断时不执行额外操作。
    }

    /**
     * 请求当前页面执行纵向鼠标滚轮操作。
     *
     * 注意：
     * true 仅表示任务已提交，不代表广告已经滚动消失。
     */
    public boolean scrollCurrentScreen() {

        if (!Shizuku.pingBinder()) {
            android.util.Log.e(
                    "ScrollHelper",
                    "拒绝滚动：Shizuku Binder 不可用"
            );
            return false;
        }

        if (Shizuku.checkSelfPermission()
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {

            android.util.Log.e(
                    "ScrollHelper",
                    "拒绝滚动：Shizuku 权限未授予"
            );
            return false;
        }

        final String packageName = foregroundPackage;

        final boolean isDouyin = PACKAGE_DOUYIN.equals(packageName);
        final boolean isHongguo = PACKAGE_HONGGUO.equals(packageName);

        if (!isDouyin && !isHongguo) {
            android.util.Log.e(
                    "ScrollHelper",
                    "拒绝滚动：不是目标应用，当前包名=" + packageName
            );
            return false;
        }

        long now = android.os.SystemClock.elapsedRealtime();

        if (isDouyin
                && now - lastTriggerTime < DOUYIN_COOLDOWN_MS) {

            android.util.Log.w(
                    "ScrollHelper",
                    "拒绝滚动：抖音触发冷却中"
            );
            return false;
        }

        if (!scrolling.compareAndSet(false, true)) {
            android.util.Log.w(
                    "ScrollHelper",
                    "拒绝滚动：上一个滚动任务仍处于执行状态"
            );
            return false;
        }

        lastTriggerTime = now;

        try {
            scrollExecutor.execute(() -> {
                try {
                    if (isDouyin) {
                        executeWheelCommand();
                    } else {
                        int wheelSteps = getHongguoWheelSteps();

                        for (int i = 0; i < wheelSteps; i++) {
                            executeWheelCommand();

                            if (i < wheelSteps - 1) {
                                Thread.sleep(HONGGUO_STEP_DELAY_MS);
                            }
                        }
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    android.util.Log.w(
                            "ScrollHelper",
                            "滚动任务被中断",
                            e
                    );
                } catch (RuntimeException e) {
                    android.util.Log.e(
                            "ScrollHelper",
                            "滚动任务执行异常",
                            e
                    );
                } finally {
                    scrolling.set(false);
                    android.util.Log.d(
                            "ScrollHelper",
                            "滚动任务结束，scrolling=false"
                    );
                }
            });

        } catch (java.util.concurrent.RejectedExecutionException e) {
            // 任务提交失败时，必须恢复状态，否则后续请求可能一直被拒绝。
            scrolling.set(false);

            android.util.Log.e(
                    "ScrollHelper",
                    "滚动任务提交失败：线程池拒绝任务",
                    e
            );
            return false;
        }

        return true;
    }

    /**
     * 执行单次鼠标滚轮命令。
     */
    private void executeWheelCommand()  {
        String command = "input mouse scroll "
                + getScreenCenterX() + " "
                + getScreenCenterY()
                + " --axis VSCROLL,"
                + VSCROLL_VALUE;

        Process process = null;

        try {
            Method method = Shizuku.class.getDeclaredMethod(
                    "newProcess",
                    String[].class,
                    String[].class,
                    String.class
            );

            method.setAccessible(true);

            process = (Process) method.invoke(
                    null,
                    new String[]{"sh", "-c", command},
                    null,
                    null
            );

            int exitCode = process.waitFor();

            if (exitCode != 0) {
                throw new RuntimeException(
                        "滚轮命令执行失败，退出码：" + exitCode
                );
            }

        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(
                    "调用 Shizuku 进程接口失败",
                    e
            );
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        } finally {
            if (process != null) {
                process.destroy();
            }
        }
    }


    private int getScreenCenterX() {
        android.util.DisplayMetrics metrics =
                getResources().getDisplayMetrics();

        return metrics.widthPixels / 2;
    }

    private int getScreenCenterY() {
        android.util.DisplayMetrics metrics =
                getResources().getDisplayMetrics();

        return metrics.heightPixels / 2;
    }

    private void showToast(String message) {
        mainHandler.post(() ->
                Toast.makeText(
                        this,
                        message,
                        Toast.LENGTH_LONG
                ).show()
        );
    }
    /**
     * 获取用户设置的红果滚动级别。
     */
    private int getHongguoWheelSteps() {
        return getSharedPreferences(
                "scroll_settings",
                MODE_PRIVATE
        ).getInt(
                "hongguo_wheel_steps",
                DEFAULT_HONGGUO_WHEEL_STEPS
        );
    }
    @Override
    public void onDestroy() {
        if (instance == this) {
            instance = null;
        }

        scrollExecutor.shutdownNow();

        super.onDestroy();
    }
}
