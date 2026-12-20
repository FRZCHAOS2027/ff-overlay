package com.example.ffoverlay;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.graphics.Color;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(40, 40, 40, 40);

        TextView info = new TextView(this);
        info.setText("FF Helper");
        info.setTextSize(20);
        info.setTextColor(Color.WHITE);
        info.setPadding(0, 0, 0, 40);
        root.addView(info);

        Button btnStart = new Button(this);
        btnStart.setText("Start panel");
        btnStart.setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName()));
                startActivity(i);
            } else {
                startService(new Intent(this, OverlayService.class));
            }
        });
        root.addView(btnStart);

        Button btnStop = new Button(this);
        btnStop.setText("Stop panel");
        btnStop.setOnClickListener(v -> stopService(new Intent(this, OverlayService.class)));
        root.addView(btnStop);

        setContentView(root);
    }
}
