package com.healcut.app;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

public final class CaptureActivity extends Activity {
    public static final String EXTRA_VIDEO_ID = "videoId";
    public static final String EXTRA_START = "startSeconds";
    public static final String EXTRA_END = "endSeconds";
    public static final String EXTRA_RESULT_CODE = "projectionResultCode";
    public static final String EXTRA_CAPTURE_DATA = "projectionData";

    private WebView player;
    private TextView overlay;
    private String videoId;
    private double startSeconds;
    private double endSeconds;
    private int projectionResultCode;
    private Intent projectionData;
    private boolean serviceStarted;
    private boolean stopRequested;
    private boolean receiverRegistered;

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (ScreenRecordService.ACTION_READY.equals(action)) {
                overlay.setVisibility(View.GONE);
                player.evaluateJavascript("window.healcutPlay()", null);
            } else if (ScreenRecordService.ACTION_FINISHED.equals(action)) {
                String message = intent.getStringExtra(ScreenRecordService.EXTRA_MESSAGE);
                if (message == null || message.isEmpty()) message = "Clip saved in Movies/HealCUT.";
                Toast.makeText(CaptureActivity.this, message, Toast.LENGTH_LONG).show();
                finish();
            } else if (ScreenRecordService.ACTION_ERROR.equals(action)) {
                String message = intent.getStringExtra(ScreenRecordService.EXTRA_MESSAGE);
                overlay.setText(message == null ? "Recording stopped." : message);
                overlay.setVisibility(View.VISIBLE);
            }
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        hideSystemBars();
        videoId = getIntent().getStringExtra(EXTRA_VIDEO_ID);
        startSeconds = getIntent().getDoubleExtra(EXTRA_START, 15);
        endSeconds = getIntent().getDoubleExtra(EXTRA_END, 300);
        projectionResultCode = getIntent().getIntExtra(EXTRA_RESULT_CODE, RESULT_CANCELED);
        projectionData = parcelableIntent(getIntent(), EXTRA_CAPTURE_DATA);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF000000);
        player = new WebView(this);
        player.setBackgroundColor(0xFF000000);
        player.getSettings().setJavaScriptEnabled(true);
        player.getSettings().setDomStorageEnabled(true);
        player.getSettings().setMediaPlaybackRequiresUserGesture(false);
        player.setWebChromeClient(new WebChromeClient());
        player.setWebViewClient(new WebViewClient());
        player.addJavascriptInterface(new CaptureBridge(), "HealCUT");
        root.addView(player, new FrameLayout.LayoutParams(-1, -1));

        overlay = new TextView(this);
        overlay.setText("Loading your selected section…");
        overlay.setTextColor(0xFFFFFFFF);
        overlay.setTextSize(16);
        overlay.setGravity(Gravity.CENTER);
        overlay.setPadding(32, 28, 32, 28);
        overlay.setBackgroundColor(0xD9000000);
        FrameLayout.LayoutParams overlayParams = new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER);
        root.addView(overlay, overlayParams);
        setContentView(root);

        IntentFilter filter = new IntentFilter();
        filter.addAction(ScreenRecordService.ACTION_READY);
        filter.addAction(ScreenRecordService.ACTION_FINISHED);
        filter.addAction(ScreenRecordService.ACTION_ERROR);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(receiver, filter);
        receiverRegistered = true;

        try {
            String html = AssetHtml.read(this, "player.html")
                    .replace("__VIDEO_ID__", videoId)
                    .replace("__PLAYER_CONTROLS__", "0");
            player.loadDataWithBaseURL("https://www.youtube.com", html, "text/html", "UTF-8", null);
        } catch (Exception e) {
            showError("HealCUT could not load the player. Check your internet and try again.");
        }
    }

    private Intent parcelableIntent(Intent source, String key) {
        if (Build.VERSION.SDK_INT >= 33) return source.getParcelableExtra(key, Intent.class);
        //noinspection deprecation
        return source.getParcelableExtra(key);
    }

    private void startCaptureService() {
        if (serviceStarted) return;
        serviceStarted = true;
        Intent service = new Intent(this, ScreenRecordService.class);
        service.setAction(ScreenRecordService.ACTION_START);
        service.putExtra(EXTRA_RESULT_CODE, projectionResultCode);
        service.putExtra(EXTRA_CAPTURE_DATA, projectionData);
        service.putExtra(ScreenRecordService.EXTRA_DURATION_SECONDS, Math.max(1, endSeconds - startSeconds));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(service);
        else startService(service);
        overlay.setText("Preparing the recording…");
    }

    private void hideSystemBars() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }

    private void showError(String message) {
        overlay.setText(message);
        overlay.setVisibility(View.VISIBLE);
        if (serviceStarted) stopService(new Intent(this, ScreenRecordService.class));
    }

    private final class CaptureBridge {
        @JavascriptInterface public void onReady() {
            runOnUiThread(() -> player.evaluateJavascript("window.healcutSeekAndWait(" + startSeconds + ")", null));
        }
        @JavascriptInterface public void onPositionReady() { runOnUiThread(CaptureActivity.this::startCaptureService); }
        @JavascriptInterface public void onCaptureError(String message) { runOnUiThread(() -> showError(message)); }
        @JavascriptInterface public void onError(String ignored) { runOnUiThread(() -> showError("YouTube could not play this video. Check that it is public or unlisted and allows embedding.")); }
        @JavascriptInterface public void onTime(double time, double duration) {
            if (time >= endSeconds && serviceStarted && !stopRequested) runOnUiThread(() -> {
                if (stopRequested) return;
                stopRequested = true;
                Intent stop = new Intent(CaptureActivity.this, ScreenRecordService.class).setAction(ScreenRecordService.ACTION_STOP);
                startService(stop);
                overlay.setText("Finishing your clip…");
                overlay.setVisibility(View.VISIBLE);
            });
        }
        @JavascriptInterface public void onPlaying() {
            runOnUiThread(() -> {
                if (!serviceStarted) return;
                Intent timer = new Intent(CaptureActivity.this, ScreenRecordService.class).setAction(ScreenRecordService.ACTION_BEGIN_TIMER);
                startService(timer);
            });
        }
    }

    @Override public void onBackPressed() {
        stopRequested = true;
        if (serviceStarted) startService(new Intent(this, ScreenRecordService.class).setAction(ScreenRecordService.ACTION_STOP));
        super.onBackPressed();
    }

    @Override protected void onDestroy() {
        if (receiverRegistered) unregisterReceiver(receiver);
        if (player != null) { player.stopLoading(); player.destroy(); }
        super.onDestroy();
    }
}
