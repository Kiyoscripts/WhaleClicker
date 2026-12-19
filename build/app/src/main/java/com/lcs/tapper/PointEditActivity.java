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
import z.RunnableC0012m;
import z.ViewOnClickListenerC0011l;
import z.a0;

/* JADX INFO: loaded from: classes.dex */
public class PointEditActivity extends Activity {
    public static final String EXTRA_INDEX = "index";
    public EditText etSpeed;
    public EditText etTimes;
    public int index;

    public int dp(float f) {
        return (int) ((f * getResources().getDisplayMetrics().density) + 0.5f);
    }

    public EditText makeField() {
        EditText editText = new EditText(this);
        editText.setInputType(2);
        editText.setTextSize(16.0f);
        editText.setTextColor(-15000546);
        editText.setGravity(16);
        editText.setSingleLine(true);
        editText.setPadding(dp(12.0f), 0, dp(12.0f), 0);
        editText.setBackground(round(-854793, 14.0f));
        return editText;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int read(EditText editText, int i, int i2) {
        int i3;
        try {
            String strTrim = editText.getText().toString().trim();
            if (strTrim.length() != 0 && (i3 = Integer.parseInt(strTrim)) >= i && i3 <= i2) {
                return i3;
            }
            return -1;
        } catch (Throwable unused) {
        }
        return -1;
    }

    public GradientDrawable round(int i, float f) {
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor(i);
        gradientDrawable.setCornerRadius(dp(f));
        return gradientDrawable;
    }

    public LinearLayout row(String str, EditText editText) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(12.0f);
        linearLayout.setLayoutParams(layoutParams);
        TextView textView = new TextView(this);
        textView.setText(str);
        textView.setTextSize(14.0f);
        textView.setTextColor(-9538432);
        textView.setWidth(dp(84.0f));
        linearLayout.addView(textView);
        linearLayout.addView(editText, new LinearLayout.LayoutParams(0, dp(46.0f), 1.0f));
        return linearLayout;
    }

    @Override // android.app.Activity
    public void onCreate(Bundle bundle) {
        StringBuilder sb;
        int i;
        super.onCreate(bundle);
        int intExtra = getIntent().getIntExtra(EXTRA_INDEX, -1);
        this.index = intExtra;
        a0 act = TapService.getAct(intExtra);
        if (act == null) {
            finish();
            return;
        }
        Window window = getWindow();
        window.setBackgroundDrawableResource(android.R.color.transparent);
        int i2 = 2;
        window.clearFlags(2);
        window.addFlags(2);
        WindowManager.LayoutParams attributes = window.getAttributes();
        attributes.dimAmount = 0.55f;
        window.setAttributes(attributes);
        int i3 = 0;
        window.setStatusBarColor(0);
        window.setNavigationBarColor(0);
        LinearLayout linearLayout = new LinearLayout(this);
        int i4 = 1;
        linearLayout.setOrientation(1);
        linearLayout.setGravity(17);
        linearLayout.setPadding(dp(18.0f), dp(18.0f), dp(18.0f), dp(18.0f));
        linearLayout.setBackgroundColor(-654311424);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        linearLayout2.setBackground(round(-1, 26.0f));
        linearLayout2.setPadding(dp(18.0f), dp(16.0f), dp(18.0f), dp(16.0f));
        linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(-1, -2));
        TextView textView = new TextView(this);
        StringBuilder sb2 = new StringBuilder("Point ");
        sb2.append(this.index + 1);
        sb2.append(" · ");
        String[] strArr = TapService.NAMES;
        int i5 = act.a;
        sb2.append(strArr[i5]);
        textView.setText(sb2.toString());
        textView.setTextSize(18.0f);
        textView.setTextColor(-15658216);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        linearLayout2.addView(textView);
        TextView textView2 = new TextView(this);
        if (i5 == 1) {
            sb = new StringBuilder();
            sb.append(act.b);
            sb.append(",");
            sb.append(act.c);
            sb.append(" → ");
            sb.append(act.d);
            sb.append(",");
            i = act.e;
        } else {
            sb = new StringBuilder();
            sb.append(act.b);
            sb.append(",");
            i = act.c;
        }
        sb.append(i);
        textView2.setText(sb.toString());
        textView2.setTextSize(12.0f);
        textView2.setTextColor(-9538432);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(4.0f);
        linearLayout2.addView(textView2, layoutParams);
        EditText editTextMakeField = makeField();
        this.etSpeed = editTextMakeField;
        int iGlobalInterval = TapService.globalInterval();
        int i6 = act.f;
        if (i6 > 0) {
            iGlobalInterval = i6;
        }
        editTextMakeField.setText(String.valueOf(iGlobalInterval));
        linearLayout2.addView(row("Speed ms", this.etSpeed));
        EditText editTextMakeField2 = makeField();
        this.etTimes = editTextMakeField2;
        editTextMakeField2.setText(String.valueOf(act.g));
        linearLayout2.addView(row("Count", this.etTimes));
        TextView textView3 = new TextView(this);
        textView3.setText("Count 0 = loop forever, 5 = stop after 5 runs");
        textView3.setTextSize(11.0f);
        textView3.setTextColor(-6643544);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams2.topMargin = dp(8.0f);
        linearLayout2.addView(textView3, layoutParams2);
        Button button = new Button(this);
        button.setText("Save");
        button.setAllCaps(false);
        button.setTextSize(16.0f);
        button.setTextColor(-1);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setBackground(round(-15047937, 23.0f));
        button.setOnClickListener(new ViewOnClickListenerC0011l(this, i3));
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, dp(48.0f));
        layoutParams3.topMargin = dp(14.0f);
        linearLayout2.addView(button, layoutParams3);
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(0);
        linearLayout3.setPadding(0, dp(10.0f), 0, 0);
        Button button2 = new Button(this);
        button2.setText("Delete");
        button2.setAllCaps(false);
        button2.setTextSize(15.0f);
        button2.setTextColor(-2543579);
        button2.setBackground(round(-136984, 22.0f));
        button2.setOnClickListener(new ViewOnClickListenerC0011l(this, i4));
        LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(0, dp(46.0f), 1.0f);
        layoutParams4.setMargins(dp(4.0f), 0, dp(4.0f), 0);
        linearLayout3.addView(button2, layoutParams4);
        Button button3 = new Button(this);
        button3.setText("Cancel");
        button3.setAllCaps(false);
        button3.setTextSize(15.0f);
        button3.setTextColor(-15000546);
        button3.setBackground(round(-854793, 22.0f));
        button3.setOnClickListener(new ViewOnClickListenerC0011l(this, i2));
        LinearLayout.LayoutParams layoutParams5 = new LinearLayout.LayoutParams(0, dp(46.0f), 1.0f);
        layoutParams5.setMargins(dp(4.0f), 0, dp(4.0f), 0);
        linearLayout3.addView(button3, layoutParams5);
        linearLayout2.addView(linearLayout3);
        setContentView(linearLayout);
    }

    @Override // android.app.Activity
    public void onResume() {
        super.onResume();
        EditText editText = this.etSpeed;
        if (editText != null) {
            editText.requestFocus();
            EditText editText2 = this.etSpeed;
            editText2.setSelection(editText2.getText().length());
            this.etSpeed.postDelayed(new RunnableC0012m(this, (InputMethodManager) getSystemService("input_method"), 0), 250L);
        }
    }
}
