package com.healcut.app;

import android.app.Activity;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public final class LibraryActivity extends Activity {
    private static final int BACKGROUND = 0xFF10110F;
    private static final int TEXT = 0xFFF5F4EE;
    private static final int MUTED = 0xFFC1C3B8;
    private LinearLayout list;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BACKGROUND);
        getWindow().setNavigationBarColor(BACKGROUND);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(24), dp(20), dp(32));
        page.setBackgroundColor(BACKGROUND);
        scroll.addView(page);
        TextView brand = label("HealCUT  /  MY CLIPS", 12, true, 0xFFD6F36A);
        page.addView(brand);
        TextView title = label("Your saved moments", 28, true, TEXT);
        title.setPadding(0, dp(12), 0, dp(6));
        page.addView(title);
        page.addView(label("Clips are stored on this phone in Movies/HealCUT.", 14, false, MUTED));
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams listParams = new LinearLayout.LayoutParams(-1, -2);
        listParams.topMargin = dp(24);
        page.addView(list, listParams);
        setContentView(scroll);
    }

    @Override protected void onResume() { super.onResume(); if (list != null) loadClips(); }

    private void loadClips() {
        list.removeAllViews();
        Uri collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI;
        String[] columns = {MediaStore.Video.Media._ID, MediaStore.Video.Media.DISPLAY_NAME,
                MediaStore.Video.Media.DATE_ADDED, MediaStore.Video.Media.DURATION};
        String selection = android.os.Build.VERSION.SDK_INT >= 29
                ? MediaStore.Video.Media.RELATIVE_PATH + "=?" : MediaStore.Video.Media.DATA + " LIKE ?";
        String[] args = {android.os.Build.VERSION.SDK_INT >= 29 ? "Movies/HealCUT/" : "%/Movies/HealCUT/%"};
        int count = 0;
        try (Cursor cursor = getContentResolver().query(collection, columns, selection, args,
                MediaStore.Video.Media.DATE_ADDED + " DESC")) {
            if (cursor != null) while (cursor.moveToNext()) {
                long id = cursor.getLong(0);
                String name = cursor.getString(1);
                long date = cursor.getLong(2);
                long duration = cursor.getLong(3);
                Uri clip = Uri.withAppendedPath(collection, String.valueOf(id));
                addClip(clip, name, date, duration);
                count++;
            }
        } catch (Exception ignored) { }
        if (count == 0) {
            TextView empty = label("No clips yet", 19, true, TEXT);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(12), dp(42), dp(12), dp(8));
            list.addView(empty);
            TextView hint = label("Your recordings will appear here after you save one.", 14, false, MUTED);
            hint.setGravity(Gravity.CENTER);
            list.addView(hint);
        }
    }

    private void addClip(Uri clip, String name, long date, long duration) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(15), dp(16), dp(15));
        card.setBackgroundColor(0xFF20221D);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(10);
        list.addView(card, params);
        card.addView(label(name == null ? "HealCUT video" : name, 16, true, TEXT));
        long minutes = Math.max(0, duration / 60000);
        long seconds = Math.max(0, (duration / 1000) % 60);
        String detail = String.format(java.util.Locale.US, "%d:%02d  ·  %s", minutes, seconds,
                android.text.format.DateFormat.format("MMM d, yyyy", date * 1000));
        TextView sub = label(detail, 13, false, MUTED);
        sub.setPadding(0, dp(6), 0, 0);
        card.addView(sub);
        card.setOnClickListener(v -> {
            try {
                IntentHelper.openVideo(this, clip);
            } catch (Exception e) {
                Toast.makeText(this, "No video player is available on this phone.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private TextView label(String value, int size, boolean bold, int color) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);
        if (bold) text.setTypeface(null, android.graphics.Typeface.BOLD);
        return text;
    }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }

    private static final class IntentHelper {
        static void openVideo(Activity activity, Uri uri) {
            android.content.Intent intent = new android.content.Intent(android.content.Intent.ACTION_VIEW);
            intent.setDataAndType(uri, "video/mp4");
            activity.startActivity(intent);
        }
    }
}
