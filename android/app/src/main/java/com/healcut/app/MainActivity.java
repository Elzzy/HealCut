package com.healcut.app;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;
import java.util.regex.Pattern;

public final class MainActivity extends Activity {
    private static final int REQUEST_CAPTURE = 40;
    private static final int REQUEST_AUDIO = 41;
    private static final Pattern VIDEO_ID = Pattern.compile("[A-Za-z0-9_-]{11}");

    private EditText linkInput;
    private EditText inInput;
    private EditText outInput;
    private WebView preview;
    private TextView status;
    private String videoId;
    private double playerTime;
    private boolean playerReady;
    private boolean waitingForAudioPermission;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(0xFF10110F);
        getWindow().setNavigationBarColor(0xFF10110F);
        setContentView(buildScreen());
    }

    private View buildScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(18), dp(20), dp(24));
        page.setBackgroundColor(0xFF10110F);
        scroll.addView(page);

        TextView brand = label("HealCUT", 25, true);
        brand.setTextColor(0xFFD6F36A);
        page.addView(brand);
        TextView title = label("Record a livestream clip", 23, true);
        title.setTextColor(0xFFF5F4EE);
        title.setPadding(0, dp(18), 0, dp(3));
        page.addView(title);
        TextView intro = label("Paste your church YouTube Live link, choose the part to save, and let HealCUT record it to this phone.", 15, false);
        intro.setTextColor(0xFFC1C3B8);
        page.addView(intro);

        page.addView(sectionTitle("1. Paste the livestream link"));
        linkInput = field("Paste a YouTube link", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        page.addView(linkInput);
        Button load = button("Load livestream", true);
        page.addView(load, matchWrap());

        preview = new WebView(this);
        preview.setVisibility(View.GONE);
        preview.setBackgroundColor(0xFF000000);
        preview.getSettings().setJavaScriptEnabled(true);
        preview.getSettings().setDomStorageEnabled(true);
        preview.getSettings().setMediaPlaybackRequiresUserGesture(true);
        preview.setWebChromeClient(new WebChromeClient());
        preview.setWebViewClient(new WebViewClient());
        preview.addJavascriptInterface(new PreviewBridge(), "HealCUT");
        LinearLayout.LayoutParams playerParams = new LinearLayout.LayoutParams(-1, dp(240));
        playerParams.topMargin = dp(12);
        page.addView(preview, playerParams);

        page.addView(sectionTitle("2. Choose the section"));
        TextView timeHint = label("Times are seconds on the livestream. Example: 15 to 300 records 00:15–05:00.", 13, false);
        timeHint.setTextColor(0xFFC1C3B8);
        page.addView(timeHint);
        LinearLayout range = new LinearLayout(this);
        range.setOrientation(LinearLayout.HORIZONTAL);
        range.setGravity(Gravity.CENTER_VERTICAL);
        inInput = field("Start sec", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        inInput.setText("15");
        outInput = field("End sec", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        outInput.setText("300");
        range.addView(inInput, new LinearLayout.LayoutParams(0, dp(52), 1));
        View gap = new View(this);
        range.addView(gap, new LinearLayout.LayoutParams(dp(10), 1));
        range.addView(outInput, new LinearLayout.LayoutParams(0, dp(52), 1));
        page.addView(range);

        LinearLayout marks = new LinearLayout(this);
        marks.setOrientation(LinearLayout.HORIZONTAL);
        Button markIn = button("Set start to player time", false);
        Button markOut = button("Set end to player time", false);
        marks.addView(markIn, new LinearLayout.LayoutParams(0, dp(48), 1));
        View markGap = new View(this);
        marks.addView(markGap, new LinearLayout.LayoutParams(dp(8), 1));
        marks.addView(markOut, new LinearLayout.LayoutParams(0, dp(48), 1));
        page.addView(marks);
        markIn.setOnClickListener(v -> setFieldFromPlayer(inInput));
        markOut.setOnClickListener(v -> setFieldFromPlayer(outInput));

        page.addView(sectionTitle("3. Record and save"));
        TextView notice = label("HealCUT records the fullscreen livestream picture and playback sound from IN to OUT, then saves an MP4 in Movies/HealCUT. Nothing is uploaded. Android will ask you to allow screen and audio capture before recording starts.", 13, false);
        notice.setTextColor(0xFFC1C3B8);
        page.addView(notice);
        Button record = button("Record selected section", true);
        LinearLayout.LayoutParams recordParams = matchWrap();
        recordParams.topMargin = dp(12);
        page.addView(record, recordParams);

        status = label("Ready when you are.", 14, false);
        status.setTextColor(0xFFC1C3B8);
        status.setPadding(0, dp(12), 0, 0);
        page.addView(status);

        load.setOnClickListener(v -> loadPreview());
        record.setOnClickListener(v -> beginRecordFlow());
        return scroll;
    }

    private void loadPreview() {
        String parsed = parseVideoId(linkInput.getText().toString().trim());
        if (parsed == null) {
            setStatus("That does not look like a YouTube video or livestream link.");
            return;
        }
        videoId = parsed;
        playerReady = false;
        preview.setVisibility(View.VISIBLE);
        try {
            String html = AssetHtml.read(this, "player.html")
                    .replace("__VIDEO_ID__", videoId)
                    .replace("__PLAYER_CONTROLS__", "1");
            preview.loadDataWithBaseURL("https://www.youtube.com", html, "text/html", "UTF-8", null);
            setStatus("Loading the YouTube player. Wait until the video is ready, then set your times.");
        } catch (Exception e) {
            setStatus("Could not open the player. Check your internet connection and try again.");
        }
    }

    private void setFieldFromPlayer(EditText field) {
        if (!playerReady) {
            Toast.makeText(this, "Load the video first.", Toast.LENGTH_SHORT).show();
            return;
        }
        preview.evaluateJavascript("window.healcutGetTime()", value -> {
            try {
                double time = Double.parseDouble(value);
                field.setText(String.format(Locale.US, "%.1f", time));
            } catch (Exception ignored) {
                Toast.makeText(this, "Player time is not ready yet.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void beginRecordFlow() {
        if (videoId == null || !playerReady) {
            setStatus("Load the YouTube livestream and wait for it to be ready first.");
            return;
        }
        double start = number(inInput), end = number(outInput);
        if (!Double.isFinite(start) || !Double.isFinite(end) || start < 0 || end <= start) {
            setStatus("Enter an end time greater than the start time.");
            return;
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            waitingForAudioPermission = true;
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQUEST_AUDIO);
            return;
        }
        askForScreenCapture(start, end);
    }

    private void askForScreenCapture(double start, double end) {
        MediaProjectionManager manager = (MediaProjectionManager) getSystemService(Context.MEDIA_PROJECTION_SERVICE);
        if (manager == null) {
            setStatus("This phone does not support screen recording through HealCUT.");
            return;
        }
        getPreferences(MODE_PRIVATE).edit().putString("pending_video_id", videoId)
                .putString("pending_start", String.valueOf(start))
                .putString("pending_end", String.valueOf(end)).apply();
        startActivityForResult(manager.createScreenCaptureIntent(), REQUEST_CAPTURE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_CAPTURE) return;
        if (resultCode != RESULT_OK || data == null) {
            setStatus("Screen recording was not allowed. No recording was made.");
            return;
        }
        String id = getPreferences(MODE_PRIVATE).getString("pending_video_id", null);
        double start = Double.parseDouble(getPreferences(MODE_PRIVATE).getString("pending_start", "15"));
        double end = Double.parseDouble(getPreferences(MODE_PRIVATE).getString("pending_end", "300"));
        Intent capture = new Intent(this, CaptureActivity.class);
        capture.putExtra(CaptureActivity.EXTRA_VIDEO_ID, id);
        capture.putExtra(CaptureActivity.EXTRA_START, start);
        capture.putExtra(CaptureActivity.EXTRA_END, end);
        capture.putExtra(CaptureActivity.EXTRA_RESULT_CODE, resultCode);
        capture.putExtra(CaptureActivity.EXTRA_CAPTURE_DATA, data);
        startActivity(capture);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_AUDIO && waitingForAudioPermission) {
            waitingForAudioPermission = false;
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                beginRecordFlow();
            } else {
                setStatus("HealCUT needs audio-capture permission to save the livestream sound.");
            }
        }
    }

    private double number(EditText input) {
        try { return Double.parseDouble(input.getText().toString().trim()); }
        catch (Exception e) { return Double.NaN; }
    }

    private void setStatus(String message) {
        if (status != null) status.setText(message);
    }

    private final class PreviewBridge {
        @JavascriptInterface public void onReady() { runOnUiThread(() -> { playerReady = true; setStatus("Player ready. Play or scrub to choose the start and end times."); }); }
        @JavascriptInterface public void onError(String message) { runOnUiThread(() -> setStatus("YouTube could not load this stream. Check the link and try again.")); }
        @JavascriptInterface public void onTime(double time, double duration) { playerTime = time; }
    }

    static String parseVideoId(String raw) {
        try {
            Uri uri = Uri.parse(raw);
            String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.US);
            String id = null;
            if (host.equals("youtu.be")) {
                String[] p = uri.getPathSegments().toArray(new String[0]);
                if (p.length > 0) id = p[0];
            } else if (host.endsWith("youtube.com")) {
                id = uri.getQueryParameter("v");
                if (id == null) {
                    String[] p = uri.getPathSegments().toArray(new String[0]);
                    if (p.length >= 2 && (p[0].equals("live") || p[0].equals("embed") || p[0].equals("shorts"))) id = p[1];
                }
            }
            return id != null && VIDEO_ID.matcher(id).matches() ? id : null;
        } catch (Exception e) { return null; }
    }

    private TextView sectionTitle(String text) {
        TextView view = label(text, 17, true);
        view.setTextColor(0xFFF5F4EE);
        view.setPadding(0, dp(20), 0, dp(8));
        return view;
    }

    private TextView label(String text, int sp, boolean bold) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(sp);
        if (bold) view.setTypeface(null, android.graphics.Typeface.BOLD);
        return view;
    }

    private EditText field(String hint, int inputType) {
        EditText view = new EditText(this);
        view.setHint(hint);
        view.setTextSize(16);
        view.setInputType(inputType);
        view.setSingleLine(true);
        view.setPadding(dp(12), 0, dp(12), 0);
        view.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF707268));
        view.setTextColor(0xFFF5F4EE);
        view.setHintTextColor(0xFF9EA095);
        return view;
    }

    private Button button(String text, boolean primary) {
        Button view = new Button(this);
        view.setText(text);
        view.setAllCaps(false);
        view.setTextSize(primary ? 16 : 12);
        view.setTextColor(primary ? 0xFF17190F : 0xFFF5F4EE);
        view.setBackgroundTintList(android.content.res.ColorStateList.valueOf(primary ? 0xFFD6F36A : 0xFF30322C));
        return view;
    }

    private LinearLayout.LayoutParams matchWrap() { return new LinearLayout.LayoutParams(-1, dp(52)); }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
}
