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

    private final List<ActionNode> actionNodes = new ArrayList<>();
    private boolean isClicking = false;
    private boolean isCustomMode = false;
    private int currentStepIndex = 0;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable actionRunnable;

    private static class ActionNode {
        boolean isSwipe;
        View startView;
        WindowManager.LayoutParams startParams;
        View endView; // Hanya dipakai jika isSwipe == true
        WindowManager.LayoutParams endParams;
        long delayMs;
        long durationMs;

        // Constructor untuk Klik biasa
        ActionNode(View view, WindowManager.LayoutParams params, long delayMs) {
            this.isSwipe = false;
            this.startView = view;
            this.startParams = params;
            this.delayMs = delayMs;
            this.durationMs = 40;
        }

        // Constructor untuk Swipe
        ActionNode(View startView, WindowManager.LayoutParams startParams,
                   View endView, WindowManager.LayoutParams endParams,
                   long delayMs, long durationMs) {
            this.isSwipe = true;
            this.startView = startView;
            this.startParams = startParams;
            this.endView = endView;
            this.endParams = endParams;
            this.delayMs = delayMs;
            this.durationMs = durationMs;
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

    public void showSingleMode() {
        hideAll();
        isCustomMode = false;
        buildControlPanel(false);
        addClickNode(500);
        Toast.makeText(this, "Mode Tunggal aktif", Toast.LENGTH_SHORT).show();
    }

    public void showCustomMode() {
        hideAll();
        isCustomMode = true;
        buildControlPanel(true);
        addClickNode(500);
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

        TextView handle = new TextView(this);
        handle.setText("⋮⋮ ClickGo");
        handle.setTextColor(Color.parseColor("#94A3B8"));
        handle.setTextSize(11);
        handle.setGravity(Gravity.CENTER);
        handle.setPadding(8, 4, 8, 8);
        controlView.addView(handle);

        btnPlayStop = createPanelButton("▶ PLAY", "#16A34A");
        btnPlayStop.setOnClickListener(v -> toggleRunning());
        controlView.addView(btnPlayStop);

        if (!custom) {
            Button btnTime = createPanelButton("⏱ WAKTU", "#2563EB");
            btnTime.setOnClickListener(v -> {
                if (!actionNodes.isEmpty()) {
                    showConfigDialog(actionNodes.get(0), 1);
                }
            });
            controlView.addView(btnTime);
        } else {
            Button btnAdd = createPanelButton("＋ KLIK", "#2563EB");
            btnAdd.setOnClickListener(v -> {
                if (isClicking) {
                    Toast.makeText(this, "Tekan STOP dulu", Toast.LENGTH_SHORT).show();
                    return;
                }
                addClickNode(500);
            });
            controlView.addView(btnAdd);

            Button btnSwipe = createPanelButton("↕ SWIPE", "#0891B2");
            btnSwipe.setOnClickListener(v -> {
                if (isClicking) {
                    Toast.makeText(this, "Tekan STOP dulu", Toast.LENGTH_SHORT).show();
                    return;
                }
                addSwipeNode(600, 300);
            });
            controlView.addView(btnSwipe);

            Button btnRemove = createPanelButton("－ KURANGI", "#D97706");
            btnRemove.setOnClickListener(v -> {
                if (isClicking) {
                    Toast.makeText(this, "Tekan STOP dulu", Toast.LENGTH_SHORT).show();
                    return;
                }
                removeLastNode();
            });
            controlView.addView(btnRemove);
        }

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
        controlParams.y = 300;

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
        lp.setMargins(0, 5, 0, 5);
        btn.setLayoutParams(lp);
        return btn;
    }

    private TextView createCircleView(String text, String colorHex) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(15);
        tv.setGravity(Gravity.CENTER);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(Color.parseColor(colorHex));
        bg.setStroke(4, Color.WHITE);
        tv.setBackground(bg);
        return tv;
    }

    private WindowManager.LayoutParams createNodeParams(int x, int y) {
        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                115, 115,
                getOverlayFlag(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = x;
        params.y = y;
        return params;
    }

    private void addClickNode(long delayMs) {
        int index = actionNodes.size() + 1;
        TextView circle = createCircleView(
                isCustomMode ? String.valueOf(index) : "+",
                isCustomMode ? "#CC7C3AED" : "#CC007BFF"
        );
        WindowManager.LayoutParams params = createNodeParams(
                300 + ((index - 1) * 40),
                650 + ((index - 1) * 40)
        );
        ActionNode node = new ActionNode(circle, params, delayMs);
        attachDragAndTap(circle, params, node, true);
        actionNodes.add(node);
        windowManager.addView(circle, params);
    }

    private void addSwipeNode(long delayMs, long durationMs) {
        int index = actionNodes.size() + 1;
        TextView startCircle = createCircleView("S" + index, "#CC0891B2");
        TextView endCircle = createCircleView("E" + index, "#CC06B6D4");

        WindowManager.LayoutParams startParams = createNodeParams(350, 950);
        WindowManager.LayoutParams endParams = createNodeParams(350, 450);

        ActionNode node = new ActionNode(startCircle, startParams, endCircle, endParams, delayMs, durationMs);
        attachDragAndTap(startCircle, startParams, node, true);
        attachDragAndTap(endCircle, endParams, node, false);

        actionNodes.add(node);
        windowManager.addView(startCircle, startParams);
        windowManager.addView(endCircle, endParams);
        Toast.makeText(this, "Swipe ditambahkan: geser S" + index + " (awal) ke E" + index + " (akhir)", Toast.LENGTH_SHORT).show();
    }

    private void attachDragAndTap(View view, WindowManager.LayoutParams params, ActionNode node, boolean openDialogOnTap) {
        view.setOnTouchListener(new View.OnTouchListener() {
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
                        if (Math.abs(dx) > 10 || Math.abs(dy) > 10) isMoved = true;
                        params.x = initialX + dx;
                        params.y = initialY + dy;
                        windowManager.updateViewLayout(view, params);
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (!isMoved && openDialogOnTap) {
                            int num = actionNodes.indexOf(node) + 1;
                            showConfigDialog(node, num);
                        }
                        return true;
                }
                return false;
            }
        });
    }

    private void removeLastNode() {
        if (actionNodes.size() <= 1) {
            Toast.makeText(this, "Minimal harus ada 1 titik", Toast.LENGTH_SHORT).show();
            return;
        }
        ActionNode last = actionNodes.remove(actionNodes.size() - 1);
        try { windowManager.removeView(last.startView); } catch (Exception ignored) {}
        if (last.isSwipe && last.endView != null) {
            try { windowManager.removeView(last.endView); } catch (Exception ignored) {}
        }
    }

    private EditText createVisibleNumberInput(String value, String hint) {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setText(value);
        input.setHint(hint);
        // Fix agar angka SELALU terlihat jelas
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(Color.parseColor("#94A3B8"));
        input.setTextSize(16);
        input.setPadding(24, 20, 24, 20);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#0F172A"));
        bg.setStroke(2, Color.parseColor("#475569"));
        bg.setCornerRadius(14);
        input.setBackground(bg);
        input.setSelection(value.length());
        return input;
    }

    private void showConfigDialog(ActionNode node, int pointNumber) {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(40, 24, 40, 10);

        TextView lblDelay = new TextView(this);
        lblDelay.setText("Jeda / Waktu (ms) — 1000 ms = 1 detik:");
        lblDelay.setTextColor(Color.parseColor("#E2E8F0"));
        lblDelay.setPadding(0, 0, 0, 10);
        container.addView(lblDelay);

        EditText etDelay = createVisibleNumberInput(String.valueOf(node.delayMs), "Contoh: 500");
        container.addView(etDelay);

        EditText etDuration = null;
        if (node.isSwipe) {
            TextView lblDur = new TextView(this);
            lblDur.setText("Durasi Geser / Swipe (ms):");
            lblDur.setTextColor(Color.parseColor("#E2E8F0"));
            lblDur.setPadding(0, 24, 0, 10);
            container.addView(lblDur);

            etDuration = createVisibleNumberInput(String.valueOf(node.durationMs), "Contoh: 300");
            container.addView(etDuration);
        }

        String title = node.isSwipe
                ? "Atur Swipe #" + pointNumber
                : (isCustomMode ? "Atur Waktu Titik #" + pointNumber : "Atur Waktu Klik");

        final EditText finalEtDuration = etDuration;
        AlertDialog dialog = new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(title)
                .setView(container)
                .setPositiveButton("SIMPAN", (d, which) -> {
                    try {
                        long val = Long.parseLong(etDelay.getText().toString().trim());
                        node.delayMs = Math.max(50, val);
                        if (node.isSwipe && finalEtDuration != null) {
                            long dur = Long.parseLong(finalEtDuration.getText().toString().trim());
                            node.durationMs = Math.max(50, dur);
                        }
                        Toast.makeText(this, "Disimpan!", Toast.LENGTH_SHORT).show();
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

    private void toggleRunning() {
        if (!isClicking) {
            if (actionNodes.isEmpty()) return;
            isClicking = true;
            currentStepIndex = 0;
            btnPlayStop.setText("■ STOP");
            GradientDrawable stopBg = new GradientDrawable();
            stopBg.setColor(Color.parseColor("#E11D48"));
            stopBg.setCornerRadius(16);
            btnPlayStop.setBackground(stopBg);

            for (ActionNode node : actionNodes) {
                node.startParams.flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
                windowManager.updateViewLayout(node.startView, node.startParams);
                if (node.isSwipe && node.endView != null) {
                    node.endParams.flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
                    windowManager.updateViewLayout(node.endView, node.endParams);
                }
            }
            startLoop();
        } else {
            stopRunning();
        }
    }

    private void stopRunning() {
        isClicking = false;
        if (actionRunnable != null) handler.removeCallbacks(actionRunnable);
        if (btnPlayStop != null) {
            btnPlayStop.setText("▶ PLAY");
            GradientDrawable playBg = new GradientDrawable();
            playBg.setColor(Color.parseColor("#16A34A"));
            playBg.setCornerRadius(16);
            btnPlayStop.setBackground(playBg);
        }
        for (ActionNode node : actionNodes) {
            node.startParams.flags &= ~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
            try { windowManager.updateViewLayout(node.startView, node.startParams); } catch (Exception ignored) {}
            if (node.isSwipe && node.endView != null) {
                node.endParams.flags &= ~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
                try { windowManager.updateViewLayout(node.endView, node.endParams); } catch (Exception ignored) {}
            }
        }
    }

    private void startLoop() {
        actionRunnable = new Runnable() {
            @Override
            public void run() {
                if (!isClicking || actionNodes.isEmpty()) return;

                if (currentStepIndex >= actionNodes.size()) currentStepIndex = 0;
                ActionNode node = actionNodes.get(currentStepIndex);

                int[] startLoc = new int[2];
                node.startView.getLocationOnScreen(startLoc);
                float sx = startLoc[0] + (node.startView.getWidth() / 2f);
                float sy = startLoc[1] + (node.startView.getHeight() / 2f);

                long waitAfter = node.delayMs;
                if (node.isSwipe && node.endView != null) {
                    int[] endLoc = new int[2];
                    node.endView.getLocationOnScreen(endLoc);
                    float ex = endLoc[0] + (node.endView.getWidth() / 2f);
                    float ey = endLoc[1] + (node.endView.getHeight() / 2f);
                    performSwipe(sx, sy, ex, ey, node.durationMs);
                    waitAfter = node.delayMs + node.durationMs;
                } else {
                    performClick(sx, sy);
                }

                currentStepIndex = (currentStepIndex + 1) % actionNodes.size();
                handler.postDelayed(this, waitAfter);
            
            }
        };
        handler.post(actionRunnable);
    }

    private void performClick(float x, float y) {
        Path path = new Path();
        path.moveTo(x, y);
        GestureDescription.Builder builder = new GestureDescription.Builder();
        builder.addStroke(new GestureDescription.StrokeDescription(path, 0, 40));
        dispatchGesture(builder.build(), null, null);
    }

    private void performSwipe(float x1, float y1, float x2, float y2, long duration) {
        Path path = new Path();
        path.moveTo(x1, y1);
        path.lineTo(x2, y2);
        GestureDescription.Builder builder = new GestureDescription.Builder();
        builder.addStroke(new GestureDescription.StrokeDescription(path, 0, duration));
        dispatchGesture(builder.build(), null, null);
    }

    public void hideAll() {
        stopRunning();
        for (ActionNode node : actionNodes) {
            try { windowManager.removeView(node.startView); } catch (Exception ignored) {}
            if (node.isSwipe && node.endView != null) {
                try { windowManager.removeView(node.endView); } catch (Exception ignored) {}
            }
        }
        actionNodes.clear();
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
