package com.example.ffoverlay;

import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.view.Choreographer;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class OverlayService extends Service {

    private WindowManager windowManager;
    private LinearLayout panelView;
    private WindowManager.LayoutParams params;

    private TextView timerText;
    private TextView matchesText;
    private TextView fpsText;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private long startTime = 0;
    private boolean running = false;
    private int matches = 0;

    private int frames = 0;
    private long fpsLastTime = 0;
    private int currentFps = 0;
    private float hue = 0f;
    private final Choreographer.FrameCallback frameCallback = new Choreographer.FrameCallback() {
        @Override
        public void doFrame(long frameTimeNanos) {
            frames++;
            long now = System.currentTimeMillis();
            if (fpsLastTime == 0) fpsLastTime = now;
            if (now - fpsLastTime >= 1000) {
                currentFps = frames;
                frames = 0;
                fpsLastTime = now;
                updateFpsText();
            }
            Choreographer.getInstance().postFrameCallback(this);
        }
    };

    private final Runnable timerRunnable = new Runnable() {
        @Override
        public void run() {
            if (!running) return;
            long elapsed = (System.currentTimeMillis() - startTime) / 1000;
            long min = elapsed / 60;
            long sec = elapsed % 60;
            timerText.setText(String.format("Session: %02d:%02d", min, sec));
            handler.postDelayed(this, 1000);
        }
    };

    private final Runnable rainbowRunnable = new Runnable() {
        @Override
        public void run() {
            hue = (hue + 0.02f) % 1f;
            int color = Color.HSVToColor(new float[]{hue * 360f, 1f, 1f});
            if (fpsText != null) fpsText.setTextColor(color);
            handler.postDelayed(this, 50);
        }
    };

    private void updateFpsText() {
        if (fpsText != null) {
            fpsText.setText("FPS: " + currentFps);
        }
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public void onCreate() {
        super.onCreate();
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);

        panelView = new LinearLayout(this);
        panelView.setOrientation(LinearLayout.VERTICAL);
        panelView.setBackgroundColor(Color.parseColor("#CC101020"));
        panelView.setPadding(24, 24, 24, 24);

        TextView header = new TextView(this);
        header.setText("★ FF HELPER");
        header.setTextColor(Color.parseColor("#FF6EB4"));
        header.setTextSize(14);
        header.setGravity(Gravity.CENTER);
        header.setPadding(8, 8, 8, 8);
        header.setBackgroundColor(Color.parseColor("#33FF6EB4"));
        panelView.addView(header);

        fpsText = new TextView(this);
        fpsText.setText("FPS: 0");
        fpsText.setTextSize(14);
        fpsText.setPadding(8, 8, 8, 8);
        fpsText.setTextColor(Color.RED);
        panelView.addView(fpsText);

        timerText = new TextView(this);
        timerText.setText("Session: 00:00");
        timerText.setTextColor(Color.WHITE);
        timerText.setTextSize(14);
        timerText.setPadding(8, 4, 8, 8);
        panelView.addView(timerText);

        matchesText = new TextView(this);
        matchesText.setText("Matches: 0");
        matchesText.setTextColor(Color.WHITE);
        matchesText.setTextSize(14);
        matchesText.setPadding(8, 4, 8, 12);
        panelView.addView(matchesText);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);

        Button btnStart = new Button(this);
        btnStart.setText("START");
        btnStart.setTextSize(11);
        btnStart.setOnClickListener(v -> {
            if (!running) {
                startTime = System.currentTimeMillis();
                running = true;
                handler.post(timerRunnable);
            }
        });

        Button btnReset = new Button(this);
        btnReset.setText("RESET");
        btnReset.setTextSize(11);
        btnReset.setOnClickListener(v -> {
            running = false;
            handler.removeCallbacks(timerRunnable);
            timerText.setText("Session: 00:00");
        });

        btnRow.addView(btnStart);
        btnRow.addView(btnReset);
        panelView.addView(btnRow);

        LinearLayout matchRow = new LinearLayout(this);
        matchRow.setOrientation(LinearLayout.HORIZONTAL);

        Button btnMatch = new Button(this);
        btnMatch.setText("+1 MATCH");
        btnMatch.setTextSize(11);
        btnMatch.setOnClickListener(v -> {
            matches++;
            matchesText.setText("Matches: " + matches);
        });

        Button btnMatchReset = new Button(this);
        btnMatchReset.setText("RESET");
        btnMatchReset.setTextSize(11);
        btnMatchReset.setOnClickListener(v -> {
            matches = 0;
            matchesText.setText("Matches: 0");
        });

        matchRow.addView(btnMatch);
        matchRow.addView(btnMatchReset);
        panelView.addView(matchRow);

        Button btnSettings = new Button(this);
        btnSettings.setText("⚙ SETTINGS");
        btnSettings.setTextSize(11);
        btnSettings.setOnClickListener(v -> {
            Intent i = new Intent(Settings.ACTION_SETTINGS);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        });
        panelView.addView(btnSettings);

        Button btnClose = new Button(this);
        btnClose.setText("CLOSE");
        btnClose.setOnClickListener(v -> stopSelf());
        panelView.addView(btnClose);

        params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
        );
        params.gravity = Gravity.TOP | Gravity.LEFT;
        params.x = 50;
        params.y = 100;

        header.setOnTouchListener(new View.OnTouchListener() {
            private int initialX, initialY;
            private float initialTouchX, initialTouchY;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        initialX = params.x;
                        initialY = params.y;
                        initialTouchX = event.getRawX();
                        initialTouchY = event.getRawY();
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        params.x = initialX + (int) (event.getRawX() - initialTouchX);
                        params.y = initialY + (int) (event.getRawY() - initialTouchY);
                        windowManager.updateViewLayout(panelView, params);
                        return true;
                }
                return false;
            }
        });

        windowManager.addView(panelView, params);

        Choreographer.getInstance().postFrameCallback(frameCallback);
        handler.post(rainbowRunnable);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        running = false;
        handler.removeCallbacks(timerRunnable);
        handler.removeCallbacks(rainbowRunnable);
        Choreographer.getInstance().removeFrameCallback(frameCallback);
        if (panelView != null && windowManager != null) {
            windowManager.removeView(panelView);
        }
    }
}
