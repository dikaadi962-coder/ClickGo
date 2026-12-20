package com.clickgo.autoclicker;

import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(60, 120, 60, 60);

        TextView title = new TextView(this);
        title.setText("ClickGo - Auto Clicker");
        title.setTextSize(26);
        title.setPadding(0, 0, 0, 40);
        layout.addView(title);

        Button btnAccess = new Button(this);
        btnAccess.setText("1. Aktifkan Aksesibilitas ClickGo");
        btnAccess.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        );
        layout.addView(btnAccess);

        TextView labelInterval = new TextView(this);
        labelInterval.setText("Interval Klik (ms) - 1000 ms = 1 detik:");
        labelInterval.setPadding(0, 40, 0, 8);
        layout.addView(labelInterval);

        EditText etInterval = new EditText(this);
        etInterval.setText("500");
        layout.addView(etInterval);

        Button btnStart = new Button(this);
        btnStart.setText("2. Tampilkan Tombol Melayang");
        btnStart.setOnClickListener(v -> {
            if (ClickService.instance == null) {
                Toast.makeText(this, "Aktifkan Aksesibilitas ClickGo terlebih dahulu!", Toast.LENGTH_LONG).show();
                return;
            }
            long interval = 500;
            try {
                interval = Long.parseLong(etInterval.getText().toString().trim());
            } catch (Exception ignored) {}

            ClickService.instance.showOverlay(interval);
            moveTaskToBack(true);
        });
        layout.addView(btnStart);

        setContentView(layout);
    }
}
