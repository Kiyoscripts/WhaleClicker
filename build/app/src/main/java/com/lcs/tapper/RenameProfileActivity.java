package com.lcs.tapper;

import android.app.Activity;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import z.RunnableC0014o;
import z.ViewOnClickListenerC0008i;
import z.ViewOnClickListenerC0013n;

/* JADX INFO: loaded from: classes.dex */
public class RenameProfileActivity extends Activity {
    public static final String EXTRA_OLD = "old";

    private int dp(float f) {
        return (int) ((f * getResources().getDisplayMetrics().density) + 0.5f);
    }

    private GradientDrawable round(int i, float f) {
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor(i);
        gradientDrawable.setCornerRadius(dp(f));
        return gradientDrawable;
    }

    @Override // android.app.Activity
    public void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        String stringExtra = getIntent().getStringExtra(EXTRA_OLD);
        if (stringExtra == null) {
            finish();
            return;
        }
        Window window = getWindow();
        window.setBackgroundDrawableResource(android.R.color.transparent);
        window.clearFlags(2);
        window.addFlags(2);
        WindowManager.LayoutParams attributes = window.getAttributes();
        attributes.dimAmount = 0.45f;
        window.setAttributes(attributes);
        window.setStatusBarColor(0);
        window.setNavigationBarColor(0);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setGravity(17);
        linearLayout.setPadding(dp(18.0f), dp(18.0f), dp(18.0f), dp(18.0f));
        linearLayout.setBackgroundColor(-2013265920);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        linearLayout2.setBackground(round(-1, 26.0f));
        linearLayout2.setPadding(dp(18.0f), dp(16.0f), dp(18.0f), dp(16.0f));
        linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(-1, -2));
        TextView textView = new TextView(this);
        textView.setText("Rename profile");
        textView.setTextSize(18.0f);
        textView.setTextColor(-15658216);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        linearLayout2.addView(textView);
        TextView textView2 = new TextView(this);
        textView2.setText("Enter a new profile name");
        textView2.setTextSize(12.0f);
        textView2.setTextColor(-9538432);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(4.0f);
        linearLayout2.addView(textView2, layoutParams);
        EditText editText = new EditText(this);
        editText.setText(stringExtra);
        editText.setSelection(editText.getText().length());
        editText.setInputType(1);
        editText.setTextSize(16.0f);
        editText.setTextColor(-15000546);
        editText.setSingleLine(true);
        editText.setPadding(dp(14.0f), 0, dp(14.0f), 0);
        editText.setBackground(round(-854793, 14.0f));
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, dp(48.0f));
        layoutParams2.topMargin = dp(14.0f);
        linearLayout2.addView(editText, layoutParams2);
        Button button = new Button(this);
        button.setText("Save name");
        button.setAllCaps(false);
        button.setTextSize(16.0f);
        button.setTextColor(-1);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setBackground(round(-15047937, 23.0f));
        button.setOnClickListener(new ViewOnClickListenerC0008i(this, editText, stringExtra, 1));
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, dp(48.0f));
        layoutParams3.topMargin = dp(14.0f);
        linearLayout2.addView(button, layoutParams3);
        Button button2 = new Button(this);
        button2.setText("Cancel");
        button2.setAllCaps(false);
        button2.setTextSize(15.0f);
        button2.setTextColor(-15000546);
        button2.setBackground(round(-854793, 22.0f));
        button2.setOnClickListener(new ViewOnClickListenerC0013n(this, 0));
        LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(-1, dp(46.0f));
        layoutParams4.topMargin = dp(10.0f);
        linearLayout2.addView(button2, layoutParams4);
        setContentView(linearLayout);
        editText.requestFocus();
        editText.postDelayed(new RunnableC0014o(this, (InputMethodManager) getSystemService("input_method"), editText, 0), 250L);
    }
}
