
package com.example.redfruitscroll;

import android.accessibilityservice.AccessibilityService;
import android.content.pm.PackageManager;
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
    private static final int HONGGUO_WHEEL_STEPS = 13;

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
     * 第一阶段发送的滚轮事件数量。
     */
    private static final int FIRST_WHEEL_STEPS = 1;

    /**
     * 第二阶段发送的滚轮事件数量。
     */
    private static final int SECOND_WHEEL_STEPS = 13;

    /**
     * 两个阶段之间的等待时间。
     */
    private static final long FIRST_STEP_DELAY_MS = 300L;

    /**
     * 第二阶段内部相邻滚轮事件的间隔。
     */
    private static final long STEP_DELAY_MS = 45L;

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

        foregroundPackage = event.getPackageName().toString();

        android.util.Log.d(
                "ScrollHelper",
                "前台应用包名：" + foregroundPackage
        );
        // 不监听广告，不自动触发。
        // 仅响应用户点击悬浮窗按钮的操作。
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
            return false;
        }

        if (Shizuku.checkSelfPermission()
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            return false;
        }

        final String packageName = foregroundPackage;

        final boolean isDouyin =
                PACKAGE_DOUYIN.equals(packageName);

        final boolean isHongguo =
                PACKAGE_HONGGUO.equals(packageName);

        // 未识别应用时，不执行连续滚动，避免误操作
        if (!isDouyin && !isHongguo) {
            return false;
        }

        long now = android.os.SystemClock.elapsedRealtime();

        // 抖音增加冷却时间
        if (isDouyin
                && now - lastTriggerTime < DOUYIN_COOLDOWN_MS) {
            return false;
        }

        // 正在执行时，不接受新的滚动请求
        if (!scrolling.compareAndSet(false, true)) {
            return false;
        }

        lastTriggerTime = now;

        scrollExecutor.execute(() -> {
            try {
                if (isDouyin) {
                    // 抖音：只发送一次
                    executeWheelCommand();

                } else {
                    // 红果：连续发送 13 次
                    for (int i = 0;
                         i < HONGGUO_WHEEL_STEPS;
                         i++) {

                        executeWheelCommand();

                        if (i < HONGGUO_WHEEL_STEPS - 1) {
                            Thread.sleep(HONGGUO_STEP_DELAY_MS);
                        }
                    }
                }

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();

            } finally {
                scrolling.set(false);
            }
        });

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

    @Override
    public void onDestroy() {
        if (instance == this) {
            instance = null;
        }

        scrollExecutor.shutdownNow();

        super.onDestroy();
    }
}
