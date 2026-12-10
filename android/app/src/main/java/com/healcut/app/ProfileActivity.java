package com.healcut.app;

import android.app.Activity;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public final class ProfileActivity extends Activity {
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xFF10110F);
        getWindow().setNavigationBarColor(0xFF10110F);
        ScrollView scroll = new ScrollView(this);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(22), dp(28), dp(22), dp(32));
        page.setBackgroundColor(0xFF10110F);
        scroll.addView(page);
        addLabel(page, "HealCUT  /  YOUR PROFILE", 12, true, 0xFFD6F36A);
        addLabel(page, "Welcome to HealCUT", 27, true, 0xFFF5F4EE).setPadding(0, dp(18), 0, dp(6));
        addLabel(page, "Sign in to manage your profile across devices.", 14, false, 0xFFC1C3B8);

        Button google = new Button(this);
        google.setText("Continue with Google");
        google.setAllCaps(false);
        google.setTextSize(16);
        google.setTextColor(0xFF17190F);
        google.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFFD6F36A));
        LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(-1, dp(54));
        buttonParams.topMargin = dp(28);
        page.addView(google, buttonParams);

        TextView divider = addLabel(page, "OR USE EMAIL", 11, true, 0xFF9EA095);
        divider.setGravity(Gravity.CENTER);
        divider.setPadding(0, dp(20), 0, dp(10));
        EditText email = field("Email address", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        page.addView(email, new LinearLayout.LayoutParams(-1, dp(54)));
        EditText password = field("Password", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        LinearLayout.LayoutParams passwordParams = new LinearLayout.LayoutParams(-1, dp(54));
        passwordParams.topMargin = dp(10);
        page.addView(password, passwordParams);
        Button signIn = new Button(this);
        signIn.setText("Sign in");
        signIn.setAllCaps(false);
        page.addView(signIn, buttonParams);
        Button create = new Button(this);
        create.setText("Create an account");
        create.setAllCaps(false);
        page.addView(create, new LinearLayout.LayoutParams(-1, dp(50)));

        TextView note = addLabel(page, "Sign-in is not connected yet. Account actions will work after the app owner configures its secure sign-in service.", 13, false, 0xFFC1C3B8);
        note.setPadding(0, dp(18), 0, 0);
        android.view.View.OnClickListener notReady = v -> Toast.makeText(this, "Secure sign-in is being set up. Your password has not been sent or saved.", Toast.LENGTH_LONG).show();
        google.setOnClickListener(notReady);
        signIn.setOnClickListener(notReady);
        create.setOnClickListener(notReady);
        addLabel(page, "Recordings stay on this phone. Learn more in the privacy policy.", 12, false, 0xFF9EA095).setPadding(0, dp(26), 0, 0);
        setContentView(scroll);
    }

    private EditText field(String hint, int inputType) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setTextSize(16);
        e.setSingleLine(true);
        e.setInputType(inputType);
        e.setPadding(dp(14), 0, dp(14), 0);
        e.setTextColor(0xFFF5F4EE);
        e.setHintTextColor(0xFF9EA095);
        e.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF707268));
        return e;
    }

    private TextView addLabel(LinearLayout parent, String text, int size, boolean bold, int color) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(null, android.graphics.Typeface.BOLD);
        parent.addView(view);
        return view;
    }
}
