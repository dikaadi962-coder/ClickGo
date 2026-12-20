package com.clickgo.autoclicker;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {
    private TextView tvStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#0F172A"));
        root.setPadding(50, 100, 50, 50);

        TextView title = new TextView(this);
        title.setText("ClickGo");
        title.setTextColor(Color.WHITE);
        title.setTextSize(32);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 0, 0, 10);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Auto Clicker Tunggal & Custom");
        subtitle.setTextColor(Color.parseColor("#94A3B8"));
        subtitle.setTextSize(15);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, 0, 0, 40);
        root.addView(subtitle);

        tvStatus = new TextView(this);
        tvStatus.setTextSize(14);
        tvStatus.setGravity(Gravity.CENTER);
        tvStatus.setPadding(24, 20, 24, 20);
        root.addView(tvStatus);

        addSpacer(root, 40);

        // 1. Tombol Aksesibilitas
        Button btnAccess = createStyledButton("1. AKTIFKAN AKSESIBILITAS", "#2563EB");
        btnAccess.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        );
        root.addView(btnAccess);

        addSpacer(root, 30);

        // 2. Mode Auto Clicker Tunggal
        Button btnSingle = createStyledButton("2. AUTO CLICKER TUNGGAL", "#059669");
        btnSingle.setOnClickListener(v -> {
            if (ClickService.instance == null) {
                Toast.makeText(this, "Aktifkan Aksesibilitas ClickGo dulu!", Toast.LENGTH_LONG).show();
                return;
            }
            ClickService.instance.showSingleMode();
            moveTaskToBack(true);
        });
        root.addView(btnSingle);

        addSpacer(root, 30);

        // 3. Mode Auto Clicker Custom (Multi-Titik)
        Button btnCustom = createStyledButton("3. AUTO CLICKER CUSTOM", "#7C3AED");
        btnCustom.setOnClickListener(v -> {
            if (ClickService.instance == null) {
                Toast.makeText(this, "Aktifkan Aksesibilitas ClickGo dulu!", Toast.LENGTH_LONG).show();
                return;
            }
            ClickService.instance.showCustomMode();
            moveTaskToBack(true);
        });
        root.addView(btnCustom);

        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateStatus();
    }

    private void updateStatus() {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(24);
        if (ClickService.instance != null) {
            tvStatus.setText("Status Aksesibilitas: AKTIF");
            tvStatus.setTextColor(Color.parseColor("#4ADE80"));
            bg.setColor(Color.parseColor("#14532D"));
        } else {
            tvStatus.setText("Status Aksesibilitas: BELUM AKTIF");
            tvStatus.setTextColor(Color.parseColor("#FCA5A5"));
            bg.setColor(Color.parseColor("#7F1D1D"));
        }
        tvStatus.setBackground(bg);
    }

    private Button createStyledButton(String text, String hexColor) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextColor(Color.WHITE);
        btn.setTextSize(15);
        btn.setAllCaps(false);
        btn.setPadding(30, 36, 30, 36);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor(hexColor));
        bg.setCornerRadius(28);
        btn.setBackground(bg);
        return btn;
    }

    private void addSpacer(LinearLayout parent, int heightPx) {
        TextView space = new TextView(this);
        space.setHeight(heightPx);
        parent.addView(space);
    }
}
