package com.lcs.tapper;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.Base64;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import z.AbstractC0000a;
import z.ViewOnClickListenerC0013n;
import z.e0;

/* JADX INFO: loaded from: classes.dex */
public class TicketWordActivity extends Activity {
    private int dp(float f) {
        return (int) ((f * getResources().getDisplayMetrics().density) + 0.5f);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void save(SharedPreferences sharedPreferences, int i, String str) {
        String[] strArrSplit = sharedPreferences.getString("ticket_zones", "").split(";");
        StringBuilder sb = new StringBuilder();
        for (int i2 = 0; i2 < strArrSplit.length; i2++) {
            String strEncodeToString = strArrSplit[i2];
            if (strEncodeToString.length() != 0) {
                String[] strArrSplit2 = strEncodeToString.split(",", -1);
                if (i2 == i) {
                    String encodedKw = Base64.encodeToString(str.getBytes(java.nio.charset.StandardCharsets.UTF_8), 2);
                    if (strArrSplit2.length >= 5) {
                        sb.append(strArrSplit2[0]);
                        sb.append(',');
                        sb.append(strArrSplit2[1]);
                        sb.append(',');
                        sb.append(strArrSplit2[2]);
                        sb.append(',');
                        sb.append(strArrSplit2[3]);
                        sb.append(',');
                        sb.append(encodedKw);
                        if (strArrSplit2.length >= 6 && strArrSplit2[5].length() > 0) {
                            sb.append(',');
                            sb.append(strArrSplit2[5]);
                        }
                        strEncodeToString = "";
                    } else {
                        sb.append(strEncodeToString);
                        sb.append(',');
                        strEncodeToString = encodedKw;
                    }
                }
                sb.append(strEncodeToString);
                sb.append(';');
            }
        }
        sharedPreferences.edit().putString("ticket_zones", sb.toString()).apply();
    }

    @Override // android.app.Activity
    public void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        if (!AbstractC0000a.a(this)) {
            finish();
            return;
        }
        try {
            Window window = getWindow();
            window.setLayout(-1, -2);
            window.setGravity(17);
        } catch (Throwable unused) {
        }
        int intExtra = getIntent().getIntExtra(PointEditActivity.EXTRA_INDEX, 0);
        SharedPreferences sharedPreferences = getSharedPreferences("tap", 0);
        String str = "";
        String[] strArrSplit = sharedPreferences.getString("ticket_zones", "").split(";");
        if (intExtra >= 0 && intExtra < strArrSplit.length) {
            String[] strArrSplit2 = strArrSplit[intExtra].split(",");
            if (strArrSplit2.length >= 5) {
                try {
                    str = new String(Base64.decode(strArrSplit2[4], 2));
                } catch (Throwable unused2) {
                }
            }
        }
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(dp(22.0f), dp(18.0f), dp(22.0f), dp(16.0f));
        TextView textView = new TextView(this);
        textView.setText("Area " + (intExtra + 1) + "  keyword");
        textView.setTextSize(17.0f);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        textView.setTextColor(-15658216);
        linearLayout.addView(textView);
        TextView textView2 = new TextView(this);
        textView2.setText("Taps only when this text appears — one character counts");
        textView2.setTextSize(12.0f);
        textView2.setTextColor(-7696228);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(4.0f);
        linearLayout.addView(textView2, layoutParams);
        EditText editText = new EditText(this);
        editText.setInputType(1);
        editText.setSingleLine(true);
        editText.setText(str);
        editText.setSelection(editText.getText().length());
        editText.setTextSize(16.0f);
        editText.setHint("e.g. Buy now");
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams2.topMargin = dp(12.0f);
        linearLayout.addView(editText, layoutParams2);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(8388613);
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams3.topMargin = dp(12.0f);
        linearLayout.addView(linearLayout2, layoutParams3);
        Button button = new Button(this);
        button.setText("Cancel");
        button.setAllCaps(false);
        button.setOnClickListener(new ViewOnClickListenerC0013n(this, 1));
        linearLayout2.addView(button);
        Button button2 = new Button(this);
        button2.setText("Save");
        button2.setAllCaps(false);
        button2.setOnClickListener(new e0(this, editText, sharedPreferences, intExtra));
        linearLayout2.addView(button2);
        setContentView(linearLayout);
        editText.requestFocus();
    }
}
