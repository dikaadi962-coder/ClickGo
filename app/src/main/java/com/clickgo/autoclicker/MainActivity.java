package com.clickgo.autoclicker;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {
    private TextView tvStatusBadge;
    private TextView tvStatusDesc;
    private View statusDot;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Color.parseColor("#070B14"));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(44, 90, 44, 60);
        scrollView.addView(root);

        // --- Header Card (Logo + Brand) ---
        LinearLayout headerCard = new LinearLayout(this);
        headerCard.setOrientation(LinearLayout.VERTICAL);
        headerCard.setPadding(36, 42, 36, 42);
        GradientDrawable headerBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{
                        Color.parseColor("#0EA5E9"),
                        Color.parseColor("#1D4ED8"),
                        Color.parseColor("#0F172A")
                }
        );
        headerBg.setCornerRadius(36);
        headerBg.setStroke(2, Color.parseColor("#38BDF8"));
        headerCard.setBackground(headerBg);

        TextView badge = new TextView(this);
        badge.setText("AUTO CLICKER ENGINE");
        badge.setTextColor(Color.parseColor("#BAE6FD"));
        badge.setTextSize(11);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setLetterSpacing(0.12f);
        headerCard.addView(badge);

        TextView title = new TextView(this);
        title.setText("ClickGo");
        title.setTextColor(Color.WHITE);
        title.setTextSize(36);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(0, 8, 0, 4);
        headerCard.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Klik tunggal, multi-titik custom, dan swipe otomatis presisi.");
        subtitle.setTextColor(Color.parseColor("#E0F2FE"));
        subtitle.setTextSize(14);
        headerCard.addView(subtitle);

        root.addView(headerCard);
        addSpacer(root, 28);

        // --- Status Aksesibilitas Card ---
        LinearLayout statusCard = new LinearLayout(this);
        statusCard.setOrientation(LinearLayout.HORIZONTAL);
        statusCard.setGravity(Gravity.CENTER_VERTICAL);
        statusCard.setPadding(28, 26, 28, 26);
        GradientDrawable statusBg = new GradientDrawable();
        statusBg.setColor(Color.parseColor("#111827"));
        statusBg.setCornerRadius(28);
        statusBg.setStroke(2, Color.parseColor("#1E293B"));
        statusCard.setBackground(statusBg);

        statusDot = new View(this);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(24, 24);
        dotLp.setMargins(0, 0, 22, 0);
        statusDot.setLayoutParams(dotLp);
        statusCard.addView(statusDot);

        LinearLayout statusTextWrap = new LinearLayout(this);
        statusTextWrap.setOrientation(LinearLayout.VERTICAL);

        tvStatusBadge = new TextView(this);
        tvStatusBadge.setTextSize(15);
        tvStatusBadge.setTypeface(Typeface.DEFAULT_BOLD);
        statusTextWrap.addView(tvStatusBadge);

        tvStatusDesc = new TextView(this);
        tvStatusDesc.setTextSize(12);
        tvStatusDesc.setTextColor(Color.parseColor("#94A3B8"));
        tvStatusDesc.setPadding(0, 4, 0, 0);
        statusTextWrap.addView(tvStatusDesc);

        statusCard.addView(statusTextWrap);
        root.addView(statusCard);
        addSpacer(root, 24);

        // 1. Tombol Aktifkan Aksesibilitas
        Button btnAccess = createActionButton(
                "1. Aktifkan Aksesibilitas",
                "Buka pengaturan layanan sistem ClickGo",
                "#1D4ED8",
                "#60A5FA"
        );
        btnAccess.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        );
        root.addView(btnAccess);
        addSpacer(root, 32);

        // Section Label
        TextView sectionLabel = new TextView(this);
        sectionLabel.setText("PILIH MODE OVERLAY");
        sectionLabel.setTextColor(Color.parseColor("#64748B"));
        sectionLabel.setTextSize(12);
        sectionLabel.setTypeface(Typeface.DEFAULT_BOLD);
        sectionLabel.setLetterSpacing(0.1f);
        sectionLabel.setPadding(6, 0, 0, 14);
        root.addView(sectionLabel);

        // 2. Mode Tunggal
        Button btnSingle = createActionButton(
                "2. Auto Clicker Tunggal",
                "1 titik klik + atur waktu + panel bisa digeser",
                "#047857",
                "#34D399"
        );
        btnSingle.setOnClickListener(v -> {
            if (ClickService.instance == null) {
                Toast.makeText(this, "Aktifkan Aksesibilitas ClickGo dulu!", Toast.LENGTH_LONG).show();
                return;
            }
            ClickService.instance.showSingleMode();
            moveTaskToBack(true);
        });
        root.addView(btnSingle);
        addSpacer(root, 20);

        // 3. Mode Custom
        Button btnCustom = createActionButton(
                "3. Auto Clicker Custom",
                "Multi-titik (+ / -), swipe (S1 -> E1), tap lingkaran atur waktu",
                "#6D28D9",
                "#A78BFA"
        );
        btnCustom.setOnClickListener(v -> {
            if (ClickService.instance == null) {
                Toast.makeText(this, "Aktifkan Aksesibilitas ClickGo dulu!", Toast.LENGTH_LONG).show();
                return;
            }
            ClickService.instance.showCustomMode();
            moveTaskToBack(true);
        });
        root.addView(btnCustom);
        addSpacer(root, 32);

        // --- Quick Tips Card ---
        LinearLayout tipsCard = new LinearLayout(this);
        tipsCard.setOrientation(LinearLayout.VERTICAL);
        tipsCard.setPadding(28, 24, 28, 24);
        GradientDrawable tipsBg = new GradientDrawable();
        tipsBg.setColor(Color.parseColor("#0F172A"));
        tipsBg.setCornerRadius(24);
        tipsBg.setStroke(1, Color.parseColor("#1E293B"));
        tipsCard.setBackground(tipsBg);

        TextView tipsTitle = new TextView(this);
        tipsTitle.setText("Tips Cepat");
        tipsTitle.setTextColor(Color.parseColor("#E2E8F0"));
        tipsTitle.setTextSize(13);
        tipsTitle.setTypeface(Typeface.DEFAULT_BOLD);
        tipsCard.addView(tipsTitle);

        TextView tipsBody = new TextView(this);
        tipsBody.setText("• Ketuk lingkaran nomor / S1 untuk atur jeda (ms) & durasi swipe.\n• Geser handle ⋮⋮ untuk memindahkan panel kontrol.\n• Tekan STOP sebelum menambah, mengurangi, atau menggeser titik.");
        tipsBody.setTextColor(Color.parseColor("#94A3B8"));
        tipsBody.setTextSize(12);
        tipsBody.setLineSpacing(6f, 1.1f);
        tipsBody.setPadding(0, 10, 0, 0);
        tipsCard.addView(tipsBody);

        root.addView(tipsCard);

        setContentView(scrollView);
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateStatus();
    }

    private void updateStatus() {
        GradientDrawable dotBg = new GradientDrawable();
        dotBg.setShape(GradientDrawable.OVAL);

        if (ClickService.instance != null) {
            dotBg.setColor(Color.parseColor("#22C55E"));
            tvStatusBadge.setText("Aksesibilitas Aktif");
            tvStatusBadge.setTextColor(Color.parseColor("#4ADE80"));
            tvStatusDesc.setText("Siap menjalankan mode Tunggal maupun Custom.");
        } else {
            dotBg.setColor(Color.parseColor("#EF4444"));
            tvStatusBadge.setText("Aksesibilitas Belum Aktif");
            tvStatusBadge.setTextColor(Color.parseColor("#FCA5A5"));
            tvStatusDesc.setText("Aktifkan dulu di Pengaturan agar overlay bisa muncul.");
        }
        statusDot.setBackground(dotBg);
    }

    private Button createActionButton(String title, String desc, String fillHex, String strokeHex) {
        Button btn = new Button(this);
        btn.setText(title + "\n" + desc);
        btn.setTextColor(Color.WHITE);
        btn.setTextSize(14);
        btn.setAllCaps(false);
        btn.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        btn.setLineSpacing(8f, 1.1f);
        btn.setPadding(32, 30, 32, 30);

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor(fillHex));
        bg.setCornerRadius(28);
        bg.setStroke(2, Color.parseColor(strokeHex));
        btn.setBackground(bg);
        return btn;
    }

    private void addSpacer(LinearLayout parent, int heightPx) {
        View space = new View(this);
        space.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, heightPx));
        parent.addView(space);
    }
}
