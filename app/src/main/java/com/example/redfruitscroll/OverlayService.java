
package com.example.redfruitscroll;

import android.app.Service;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.Toast;

public class OverlayService extends Service {

    private WindowManager windowManager;
    private View overlay;
    private WindowManager.LayoutParams params;

    private float downRawX;
    private float downRawY;

    private int startX;
    private int startY;

    private boolean moved;

    private int touchSlop;

    private static final int BUTTON_SIZE_DP = 56;

    @Override
    public void onCreate() {
        super.onCreate();

        if (!Settings.canDrawOverlays(this)) {
            stopSelf();
            return;
        }

        windowManager = (WindowManager)
                getSystemService(WINDOW_SERVICE);

        float density = getResources()
                .getDisplayMetrics().density;

        touchSlop = (int) (8 * density + 0.5f);

        // 悬浮球容器
        FrameLayout panel = new FrameLayout(this);

        int buttonSize = (int) (
                BUTTON_SIZE_DP * density + 0.5f
        );

        // 创建自定义悬浮球
        ScrollButtonView button = new ScrollButtonView(this);

        // 半透明玻璃质感背景
        GradientDrawable background = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{
                        Color.argb(190, 180, 180, 180),
                        Color.argb(125, 75, 75, 75)
                }
        );

        background.setShape(GradientDrawable.OVAL);

        background.setStroke(
                Math.max(1, (int) density),
                Color.argb(200, 255, 255, 255)
        );

        button.setBackground(background);
        button.setAlpha(0.88f);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            button.setElevation(8 * density);
        }

        FrameLayout.LayoutParams buttonParams =
                new FrameLayout.LayoutParams(
                        buttonSize,
                        buttonSize,
                        Gravity.CENTER
                );

        panel.addView(button, buttonParams);

        int windowType =
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                        ? WindowManager.LayoutParams
                        .TYPE_APPLICATION_OVERLAY
                        : WindowManager.LayoutParams.TYPE_PHONE;

        params = new WindowManager.LayoutParams(
                buttonSize,
                buttonSize,
                windowType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
        );

        params.gravity = Gravity.TOP | Gravity.START;
        params.x = (int) (24 * density);
        params.y = (int) (260 * density);

        overlay = panel;
        windowManager.addView(overlay, params);

        // 在悬浮球上同时处理点击与拖动
        button.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {

                case MotionEvent.ACTION_DOWN:
                    downRawX = event.getRawX();
                    downRawY = event.getRawY();

                    startX = params.x;
                    startY = params.y;

                    moved = false;
                    return true;

                case MotionEvent.ACTION_MOVE:
                    float dx = event.getRawX() - downRawX;
                    float dy = event.getRawY() - downRawY;

                    if (Math.abs(dx) > touchSlop
                            || Math.abs(dy) > touchSlop) {
                        moved = true;
                    }

                    if (moved) {
                        params.x = startX + (int) dx;
                        params.y = startY + (int) dy;

                        try {
                            windowManager.updateViewLayout(
                                    overlay,
                                    params
                            );
                        } catch (Exception ignored) {
                        }
                    }
                    return true;

                case MotionEvent.ACTION_UP:
                    if (!moved) {
                        performScroll();
                    } else {
                        v.performClick();
                    }
                    return true;

                case MotionEvent.ACTION_CANCEL:
                    return true;
            }

            return false;
        });
    }

    /**
     * 执行原有的滚动逻辑。
     * 保留现有入口，不改动底层鼠标滚轮实现。
     */
    private void performScroll() {
        ScrollAccessibilityService service =
                ScrollAccessibilityService.getInstance();

        if (service == null) {
            Toast.makeText(
                    this,
                    "请先启用本应用的无障碍服务",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        boolean requested = service.scrollCurrentScreen();

        if (!requested) {
            Toast.makeText(
                    this,
                    "滚动请求未能发送，请检查服务状态",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    @Override
    public void onDestroy() {
        if (windowManager != null && overlay != null) {
            try {
                windowManager.removeView(overlay);
            } catch (Exception ignored) {
            }
        }

        overlay = null;
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    /**
     * 绘制白色双箭头的悬浮球。
     */
    private static class ScrollButtonView extends View {

        private final Paint paint = new Paint(
                Paint.ANTI_ALIAS_FLAG
        );

        public ScrollButtonView(android.content.Context context) {
            super(context);

            setClickable(true);

            paint.setColor(Color.WHITE);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(
                    2.2f * getResources()
                            .getDisplayMetrics().density
            );
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);

            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;

            float density = getResources()
                    .getDisplayMetrics().density;

            float halfWidth = 7 * density;
            float halfHeight = 6 * density;
            float gap = 2 * density;

            // 上方箭头
            Path upperArrow = new Path();
            upperArrow.moveTo(
                    cx - halfWidth,
                    cy - gap
            );
            upperArrow.lineTo(
                    cx,
                    cy - halfHeight - gap
            );
            upperArrow.lineTo(
                    cx + halfWidth,
                    cy - gap
            );

            canvas.drawPath(upperArrow, paint);

            // 下方箭头
            Path lowerArrow = new Path();
            lowerArrow.moveTo(
                    cx - halfWidth,
                    cy + gap
            );
            lowerArrow.lineTo(
                    cx,
                    cy + halfHeight + gap
            );
            lowerArrow.lineTo(
                    cx + halfWidth,
                    cy + gap
            );

            canvas.drawPath(lowerArrow, paint);
        }

        @Override
        public boolean performClick() {
            super.performClick();
            return true;
        }
    }
}
