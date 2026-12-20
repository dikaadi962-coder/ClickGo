package com.clickgo.autoclicker;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Color;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class ClickService extends AccessibilityService {
    public static ClickService instance;
    private WindowManager windowManager;
    private View targetView;
    private LinearLayout controlView;
    private WindowManager.LayoutParams targetParams;
    private WindowManager.LayoutParams controlParams;

    private boolean isClicking = false;
    private long clickInterval = 500;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable clickRunnable;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        Toast.makeText(this, "ClickGo Aksesibilitas Aktif!", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {}

    @Override
    public void onInterrupt() {}

    public void showOverlay(long intervalMs) {
        this.clickInterval = Math.max(50, intervalMs);
        if (windowManager == null) {
            windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        }
        if (targetView != null || controlView != null) {
            Toast.makeText(this, "Tombol melayang sudah tampil", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            int layoutFlag = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    ? WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
                    : WindowManager.LayoutParams.TYPE_PHONE;

            // --- 1. Lingkaran Target Klik ---
            TextView target = new TextView(this);
            target.setText("+");
            target.setTextColor(Color.WHITE);
            target.setTextSize(22);
            target.setGravity(Gravity.CENTER);
            GradientDrawable circle = new GradientDrawable();
            circle.setShape(GradientDrawable.OVAL);
            circle.setColor(Color.parseColor("#AA007BFF"));
            circle.setStroke(5, Color.WHITE);
            target.setBackground(circle);
            targetView = target;

            targetParams = new WindowManager.LayoutParams(
                    130, 130, layoutFlag,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT);
            targetParams.gravity = Gravity.TOP | Gravity.START;
            targetParams.x = 300;
            targetParams.y = 700;

            targetView.setOnTouchListener(new View.OnTouchListener() {
                private int initialX, initialY;
                private float initialTouchX, initialTouchY;

                @Override
                public boolean onTouch(View v, MotionEvent event) {
                    switch (event.getAction()) {
                        case MotionEvent.ACTION_DOWN:
                            initialX = targetParams.x;
                            initialY = targetParams.y;
                            initialTouchX = event.getRawX();
                            initialTouchY = event.getRawY();
                            return true;
                        case MotionEvent.ACTION_MOVE:
                            targetParams.x = initialX + (int) (event.getRawX() - initialTouchX);
                            targetParams.y = initialY + (int) (event.getRawY() - initialTouchY);
                            windowManager.updateViewLayout(targetView, targetParams);
                            return true;
                    }
                    return false;
                }
            });

            // --- 2. Panel Tombol Kontrol ---
            controlView = new LinearLayout(this);
            controlView.setOrientation(LinearLayout.VERTICAL);
            controlView.setPadding(16, 16, 16, 16);
            controlView.setBackgroundColor(Color.parseColor("#DD1E1E1E"));

            Button btnPlay = new Button(this);
            btnPlay.setText("PLAY");
            btnPlay.setOnClickListener(v -> {
                if (!isClicking) {
                    isClicking = true;
                    btnPlay.setText("STOP");
                    // Bikin lingkaran target TEMBUS SENTUHAN saat PLAY
                    if (targetView != null) {
                        targetParams.flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
                        windowManager.updateViewLayout(targetView, targetParams);
                    }
                    startClicking();
                } else {
                    isClicking = false;
                    btnPlay.setText("PLAY");
                    if (clickRunnable != null) handler.removeCallbacks(clickRunnable);
                    // Kembalikan agar lingkaran target bisa digeser lagi saat STOP
                    if (targetView != null) {
                        targetParams.flags &= ~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
                        windowManager.updateViewLayout(targetView, targetParams);
                    }
                }
            });
            controlView.addView(btnPlay);

            Button btnClose = new Button(this);
            btnClose.setText("TUTUP");
            btnClose.setOnClickListener(v -> hideOverlay());
            controlView.addView(btnClose);

            controlParams = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    layoutFlag,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                    PixelFormat.TRANSLUCENT);
            controlParams.gravity = Gravity.TOP | Gravity.START;
            controlParams.x = 40;
            controlParams.y = 350;

            controlView.setOnTouchListener(new View.OnTouchListener() {
                private int initialX, initialY;
                private float initialTouchX, initialTouchY;

                @Override
                public boolean onTouch(View v, MotionEvent event) {
                    switch (event.getAction()) {
                        case MotionEvent.ACTION_DOWN:
                            initialX = controlParams.x;
                            initialY = controlParams.y;
                            initialTouchX = event.getRawX();
                            initialTouchY = event.getRawY();
                            return true;
                        case MotionEvent.ACTION_MOVE:
                            controlParams.x = initialX + (int) (event.getRawX() - initialTouchX);
                            controlParams.y = initialY + (int) (event.getRawY() - initialTouchY);
                            windowManager.updateViewLayout(controlView, controlParams);
                            return true;
                    }
                    return false;
                }
            });

            windowManager.addView(targetView, targetParams);
            windowManager.addView(controlView, controlParams);
            Toast.makeText(this, "Tombol melayang aktif!", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Gagal tampil overlay: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void startClicking() {
        clickRunnable = new Runnable() {
            @Override
            public void run() {
                if (isClicking && targetView != null) {
                    int[] loc = new int[2];
                    targetView.getLocationOnScreen(loc);
                    float x = loc[0] + (targetView.getWidth() / 2f);
                    float y = loc[1] + (targetView.getHeight() / 2f);
                    performClick(x, y);
                    handler.postDelayed(this, clickInterval);
                }
            }
        };
        handler.post(clickRunnable);
    }

    public void performClick(float x, float y) {
        Path path = new Path();
        path.moveTo(x, y);
        GestureDescription.Builder builder = new GestureDescription.Builder();
        builder.addStroke(new GestureDescription.StrokeDescription(path, 0, 50));
        dispatchGesture(builder.build(), null, null);
    }

    public void hideOverlay() {
        isClicking = false;
        if (clickRunnable != null) handler.removeCallbacks(clickRunnable);
        if (targetView != null) {
            try { windowManager.removeView(targetView); } catch (Exception ignored) {}
            targetView = null;
        }
        if (controlView != null) {
            try { windowManager.removeView(controlView); } catch (Exception ignored) {}
            controlView = null;
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        hideOverlay();
        instance = null;
    }
}
