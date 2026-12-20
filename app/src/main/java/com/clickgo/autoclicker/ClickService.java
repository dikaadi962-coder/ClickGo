package com.clickgo.autoclicker;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;

public class ClickService extends AccessibilityService {
    public static ClickService instance;
    private WindowManager windowManager;

    private LinearLayout controlView;
    private WindowManager.LayoutParams controlParams;
    private Button btnPlayStop;

    private final List<TargetNode> targetNodes = new ArrayList<>();
    private boolean isClicking = false;
    private boolean isCustomMode = false;
    private int currentStepIndex = 0;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable clickRunnable;

    private static class TargetNode {
        View view;
        WindowManager.LayoutParams params;
        long delayMs;

        TargetNode(View view, WindowManager.LayoutParams params, long delayMs) {
            this.view = view;
            this.params = params;
            this.delayMs = delayMs;
        }
    }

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

    private int getOverlayFlag() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
    }

    // --- MODE 1: AUTO CLICKER TUNGGAL ---
    public void showSingleMode() {
        hideAll();
        isCustomMode = false;
        buildControlPanel(false);
        addTargetNode(500);
        Toast.makeText(this, "Mode Tunggal aktif", Toast.LENGTH_SHORT).show();
    }

    // --- MODE 2: AUTO CLICKER CUSTOM (MULTI-TITIK) ---
    public void showCustomMode() {
        hideAll();
        isCustomMode = true;
        buildControlPanel(true);
        addTargetNode(500);
        Toast.makeText(this, "Mode Custom aktif. Ketuk lingkaran untuk atur waktu.", Toast.LENGTH_SHORT).show();
    }

    private void buildControlPanel(boolean custom) {
        if (windowManager == null) {
            windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        }

        controlView = new LinearLayout(this);
        controlView.setOrientation(LinearLayout.VERTICAL);
        controlView.setPadding(14, 14, 14, 14);
        GradientDrawable panelBg = new GradientDrawable();
        panelBg.setColor(Color.parseColor("#E61E293B"));
        panelBg.setCornerRadius(24);
        panelBg.setStroke(2, Color.parseColor("#334155"));
        controlView.setBackground(panelBg);

        // Indikator geser (handle) di bagian atas panel
        TextView handle = new TextView(this);
        handle.setText("⋮⋮ ClickGo");
        handle.setTextColor(Color.parseColor("#94A3B8"));
        handle.setTextSize(11);
        handle.setGravity(Gravity.CENTER);
        handle.setPadding(8, 4, 8, 8);
        controlView.addView(handle);

        // Tombol PLAY / STOP
        btnPlayStop = createPanelButton("▶ PLAY", "#16A34A");
        btnPlayStop.setOnClickListener(v -> toggleClicking());
        controlView.addView(btnPlayStop);

        if (!custom) {
            // Mode Tunggal: Atur Waktu
            Button btnTime = createPanelButton("⏱ WAKTU", "#2563EB");
            btnTime.setOnClickListener(v -> {
                if (!targetNodes.isEmpty()) {
                    showDelayDialog(targetNodes.get(0), 1);
                }
            });
            controlView.addView(btnTime);
        } else {
            // Mode Custom: Tambah (+) & Kurangi (-)
            Button btnAdd = createPanelButton("＋ TAMBAH", "#2563EB");
            btnAdd.setOnClickListener(v -> {
                if (isClicking) {
                    Toast.makeText(this, "Tekan STOP dulu sebelum menambah titik", Toast.LENGTH_SHORT).show();
                    return;
                }
                addTargetNode(500);
            });
            controlView.addView(btnAdd);

            Button btnRemove = createPanelButton("－ KURANGI", "#D97706");
            btnRemove.setOnClickListener(v -> {
                if (isClicking) {
                    Toast.makeText(this, "Tekan STOP dulu sebelum mengurangi titik", Toast.LENGTH_SHORT).show();
                    return;
                }
                removeLastTargetNode();
            });
            controlView.addView(btnRemove);
        }

        // Tombol TUTUP
        Button btnClose = createPanelButton("✕ TUTUP", "#DC2626");
        btnClose.setOnClickListener(v -> hideAll());
        controlView.addView(btnClose);

        controlParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                getOverlayFlag(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        controlParams.gravity = Gravity.TOP | Gravity.START;
        controlParams.x = 30;
        controlParams.y = 320;

        // Agar panel kontrol bisa digeser-geser lewat handle
        View.OnTouchListener dragPanel = new View.OnTouchListener() {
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
        };
        handle.setOnTouchListener(dragPanel);
        controlView.setOnTouchListener(dragPanel);

        windowManager.addView(controlView, controlParams);
    }

    private Button createPanelButton(String label, String hexColor) {
        Button btn = new Button(this);
        btn.setText(label);
        btn.setTextColor(Color.WHITE);
        btn.setTextSize(12);
        btn.setAllCaps(false);
        btn.setPadding(18, 10, 18, 10);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor(hexColor));
        bg.setCornerRadius(16);
        btn.setBackground(bg);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 6, 0, 6);
        btn.setLayoutParams(lp);
        return btn;
    }

    private void addTargetNode(long delayMs) {
        int index = targetNodes.size() + 1;

        TextView circleView = new TextView(this);
        circleView.setText(isCustomMode ? String.valueOf(index) : "+");
        circleView.setTextColor(Color.WHITE);
        circleView.setTextSize(18);
        circleView.setGravity(Gravity.CENTER);

        GradientDrawable circleBg = new GradientDrawable();
        circleBg.setShape(GradientDrawable.OVAL);
        circleBg.setColor(Color.parseColor(isCustomMode ? "#CC7C3AED" : "#CC007BFF"));
        circleBg.setStroke(4, Color.WHITE);
        circleView.setBackground(circleBg);

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                120, 120,
                getOverlayFlag(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = 300 + ((index - 1) * 45);
        params.y = 650 + ((index - 1) * 45);

        TargetNode node = new TargetNode(circleView, params, delayMs);

        // Bisa DIGESER (drag) dan DIKETUK (tap) untuk atur waktu
        circleView.setOnTouchListener(new View.OnTouchListener() {
            private int initialX, initialY;
            private float initialTouchX, initialTouchY;
            private boolean isMoved = false;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (isClicking) return false;
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        initialX = params.x;
                        initialY = params.y;
                        initialTouchX = event.getRawX();
                        initialTouchY = event.getRawY();
                        isMoved = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        int dx = (int) (event.getRawX() - initialTouchX);
                        int dy = (int) (event.getRawY() - initialTouchY);
                        if (Math.abs(dx) > 10 || Math.abs(dy) > 10) {
                            isMoved = true;
                        }
                        params.x = initialX + dx;
                        params.y = initialY + dy;
                        windowManager.updateViewLayout(circleView, params);
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (!isMoved) {
                            // Ketukan singkat: buka dialog atur waktu untuk titik ini
                            int num = targetNodes.indexOf(node) + 1;
                            showDelayDialog(node, num);
                        }
                        return true;
                }
                return false;
            }
        });

        targetNodes.add(node);
        windowManager.addView(circleView, params);
    }

    private void removeLastTargetNode() {
        if (targetNodes.size() <= 1) {
            Toast.makeText(this, "Minimal harus ada 1 titik klik", Toast.LENGTH_SHORT).show();
            return;
        }
        TargetNode last = targetNodes.remove(targetNodes.size() - 1);
        try {
            windowManager.removeView(last.view);
        } catch (Exception ignored) {}
    }

    private void showDelayDialog(TargetNode node, int pointNumber) {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setText(String.valueOf(node.delayMs));
        input.setHint("Contoh: 500 (ms)");

        String title = isCustomMode
                ? "Atur Waktu Titik #" + pointNumber + " (ms)"
                : "Atur Waktu Klik (ms)";

        AlertDialog dialog = new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(title)
                .setMessage("1000 ms = 1 detik\nMinimal: 50 ms")
                .setView(input)
                .setPositiveButton("SIMPAN", (d, which) -> {
                    try {
                        long val = Long.parseLong(input.getText().toString().trim());
                        node.delayMs = Math.max(50, val);
                        Toast.makeText(this, "Waktu disimpan: " + node.delayMs + " ms", Toast.LENGTH_SHORT).show();
                    } catch (Exception e) {
                        Toast.makeText(this, "Masukkan angka yang valid", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("BATAL", null)
                .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setType(getOverlayFlag());
        }
        dialog.show();
    }

    private void toggleClicking() {
        if (!isClicking) {
            if (targetNodes.isEmpty()) return;
            isClicking = true;
            currentStepIndex = 0;
            btnPlayStop.setText("■ STOP");
            GradientDrawable stopBg = new GradientDrawable();
            stopBg.setColor(Color.parseColor("#E11D48"));
            stopBg.setCornerRadius(16);
            btnPlayStop.setBackground(stopBg);

            // Semua lingkaran target jadi TEMBUS SENTUHAN saat PLAY
            for (TargetNode node : targetNodes) {
                node.params.flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
                windowManager.updateViewLayout(node.view, node.params);
            }
            startClickingLoop();
        } else {
            stopClicking();
        }
    }

    private void stopClicking() {
        isClicking = false;
        if (clickRunnable != null) handler.removeCallbacks(clickRunnable);
        if (btnPlayStop != null) {
            btnPlayStop.setText("▶ PLAY");
            GradientDrawable playBg = new GradientDrawable();
            playBg.setColor(Color.parseColor("#16A34A"));
            playBg.setCornerRadius(16);
            btnPlayStop.setBackground(playBg);
        }
        // Kembalikan agar semua lingkaran bisa digeser & diketuk lagi
        for (TargetNode node : targetNodes) {
            node.params.flags &= ~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
            try {
                windowManager.updateViewLayout(node.view, node.params);
            } catch (Exception ignored) {}
        }
    }

    private void startClickingLoop() {
        clickRunnable = new Runnable() {
            @Override
            public void run() {
                if (!isClicking || targetNodes.isEmpty()) return;

                if (currentStepIndex >= targetNodes.size()) {
                    currentStepIndex = 0;
                }
                TargetNode node = targetNodes.get(currentStepIndex);
                int[] loc = new int[2];
                node.view.getLocationOnScreen(loc);
                float x = loc[0] + (node.view.getWidth() / 2f);
                float y = loc[1] + (node.view.getHeight() / 2f);
                performClick(x, y);

                long nextDelay = node.delayMs;
                currentStepIndex = (currentStepIndex + 1) % targetNodes.size();
                handler.postDelayed(this, nextDelay);
            }
        };
        handler.post(clickRunnable);
    }

    private void performClick(float x, float y) {
        Path path = new Path();
        path.moveTo(x, y);
        GestureDescription.Builder builder = new GestureDescription.Builder();
        builder.addStroke(new GestureDescription.StrokeDescription(path, 0, 40));
        dispatchGesture(builder.build(), null, null);
    }

    public void hideAll() {
        stopClicking();
        for (TargetNode node : targetNodes) {
            try { windowManager.removeView(node.view); } catch (Exception ignored) {}
        }
        targetNodes.clear();
        if (controlView != null) {
            try { windowManager.removeView(controlView); } catch (Exception ignored) {}
            controlView = null;
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        hideAll();
        instance = null;
    }
}
