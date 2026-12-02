package com.dsh.angle;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public class MainActivity extends Activity {

    /** 教材常数：1 弧度 = 206 265 秒。 */
    private static final double RHO = 206265.0;

    private static final int BG = 0xFF0E1420;
    private static final int CARD = 0xFF151E2E;
    private static final int STROKE = 0xFF253248;
    private static final int FIELD = 0xFF0F1725;
    private static final int ACCENT = 0xFF6EA8FF;
    private static final int TEXT = 0xFFF2F6FF;
    private static final int MUTED = 0xFF8A99B3;
    private static final String PREFS = "angle_rad";
    private static final String KEY_DECIMALS = "decimals";

    private EditText degIn, minIn, secIn, radIn;
    private TextView angleResult, angleSub, radResult, radSub;
    private TextView precisionChip;
    private SharedPreferences prefs;
    private int precision = 6;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        precision = prefs.getInt(KEY_DECIMALS, 6);
        if (precision < 0 || precision > 8) precision = 6;

        Window w = getWindow();
        w.setStatusBarColor(BG);
        w.setNavigationBarColor(BG);
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(24), dp(20), dp(28));
        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(topRow);

        TextView kicker = text("测量学 · 角度与弧度互算", 12, ACCENT);
        kicker.setLetterSpacing(0.08f);
        topRow.addView(kicker, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        precisionChip = text("", 11, ACCENT);
        precisionChip.setGravity(Gravity.CENTER);
        precisionChip.setPadding(dp(10), dp(7), dp(10), dp(7));
        precisionChip.setMinHeight(dp(32));
        GradientDrawable chipBg = new GradientDrawable();
        chipBg.setColor(0x00000000);
        chipBg.setCornerRadius(dp(18));
        chipBg.setStroke(dp(1), 0xFF2E3B52);
        precisionChip.setBackground(new RippleDrawable(
                ColorStateList.valueOf(0x22FFFFFF), chipBg, null));
        precisionChip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showPrecisionDialog();
            }
        });
        topRow.addView(precisionChip);
        updatePrecisionChip();

        TextView title = text("角度 ⇄ 弧度", 30, TEXT);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(0, dp(4), 0, 0);
        root.addView(title);

        TextView sub = text("ρ = 206 265″/rad，按教材常数换算", 13, MUTED);
        sub.setPadding(0, dp(8), 0, dp(20));
        root.addView(sub);

        // ---------- 角度 → 弧度 ----------
        LinearLayout card1 = card();
        root.addView(card1);

        card1.addView(sectionTitle("角度 → 弧度", "①"));
        card1.addView(caption("输入度、分、秒，分和秒可留空"));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(14), 0, 0);
        card1.addView(row);

        degIn = field("度 °", InputType.TYPE_CLASS_NUMBER
                | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        minIn = field("分 ′", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        secIn = field("秒 ″", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        addField(row, degIn, 0);
        addField(row, minIn, dp(8));
        addField(row, secIn, dp(8));

        minIn.setImeOptions(EditorInfo.IME_ACTION_NEXT);
        secIn.setImeOptions(EditorInfo.IME_ACTION_DONE);
        secIn.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, android.view.KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_DONE) {
                    convertAngle();
                    return true;
                }
                return false;
            }
        });

        TextView b1 = actionButton("换算为弧度");
        LinearLayout.LayoutParams b1p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(50));
        b1p.topMargin = dp(14);
        card1.addView(b1, b1p);
        b1.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                convertAngle();
            }
        });

        angleResult = text("", 27, ACCENT);
        angleResult.setTypeface(Typeface.DEFAULT_BOLD);
        angleResult.setPadding(0, dp(16), 0, 0);
        angleResult.setTextIsSelectable(true);
        angleResult.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                return copy(angleResult);
            }
        });
        card1.addView(angleResult);

        angleSub = text("", 12, MUTED);
        angleSub.setPadding(0, dp(6), 0, 0);
        angleSub.setTextIsSelectable(true);
        card1.addView(angleSub);

        // ---------- 弧度 → 角度 ----------
        LinearLayout card2 = card();
        LinearLayout.LayoutParams c2p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        c2p.topMargin = dp(14);
        root.addView(card2, c2p);

        card2.addView(sectionTitle("弧度 → 角度", "②"));
        card2.addView(caption("输入弧度值，如 1.055"));

        radIn = field("弧度 rad", InputType.TYPE_CLASS_NUMBER
                | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        LinearLayout.LayoutParams rip = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        rip.topMargin = dp(14);
        card2.addView(radIn, rip);
        radIn.setImeOptions(EditorInfo.IME_ACTION_DONE);
        radIn.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, android.view.KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_DONE) {
                    convertRad();
                    return true;
                }
                return false;
            }
        });

        TextView b2 = actionButton("换算为度分秒");
        LinearLayout.LayoutParams b2p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(50));
        b2p.topMargin = dp(14);
        card2.addView(b2, b2p);
        b2.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                convertRad();
            }
        });

        radResult = text("", 27, TEXT);
        radResult.setTypeface(Typeface.DEFAULT_BOLD);
        radResult.setPadding(0, dp(16), 0, 0);
        radResult.setTextIsSelectable(true);
        radResult.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                return copy(radResult);
            }
        });
        card2.addView(radResult);

        radSub = text("", 12, MUTED);
        radSub.setPadding(0, dp(6), 0, 0);
        radSub.setTextIsSelectable(true);
        card2.addView(radSub);

        TextView foot = text("1 弧度 = 206 265″ ≈ 57.295 78°\n"
                + "结果按 ρ = 206 265″/rad 计算，右上角可调小数位", 11, 0xFF61708A);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, dp(18), 0, 0);
        root.addView(foot);

        setContentView(scroll);
    }

    private void convertAngle() {
        convertAngle(true);
    }

    private void convertAngle(boolean notify) {
        Double d = parse(degIn, notify);
        Double m = parse(minIn, notify);
        Double s = parse(secIn, notify);
        if (d == null || m == null || s == null) return;

        if (degIn.getText().toString().trim().isEmpty()
                && minIn.getText().toString().trim().isEmpty()
                && secIn.getText().toString().trim().isEmpty()) {
            if (notify) toast("请先输入角度");
            return;
        }
        if (m < 0 || s < 0) {
            if (notify) toast("分、秒请填正数，符号写在度上");
            return;
        }
        if (m >= 60 || s >= 60) {
            if (notify) toast("分和秒应小于 60");
            return;
        }

        double totalSec = Math.abs(d) * 3600.0 + m * 60.0 + s;
        if (d < 0) totalSec = -totalSec;
        double rad = totalSec / RHO;

        angleResult.setText(fixed(rad) + " rad");
        angleSub.setText("共 " + group(Math.abs(totalSec)) + "″ ÷ 206 265 = "
                + fixed(Math.abs(rad)) + " rad");

        if (notify) hideKeyboard();
    }

    private void convertRad() {
        convertRad(true);
    }

    private void convertRad(boolean notify) {
        String raw = radIn.getText().toString().trim();
        if (raw.isEmpty() || raw.equals("-") || raw.equals(".")) {
            if (notify) toast("请先输入弧度值");
            return;
        }
        double rad;
        try {
            rad = Double.parseDouble(raw);
        } catch (NumberFormatException e) {
            if (notify) toast("弧度格式不正确");
            return;
        }
        if (Double.isNaN(rad) || Double.isInfinite(rad)) {
            if (notify) toast("弧度格式不正确");
            return;
        }

        double totalSec = rad * RHO;
        double abs = Math.abs(totalSec);
        long d = (long) Math.floor(abs / 3600.0);
        double rem = abs - d * 3600.0;
        long m = (long) Math.floor(rem / 60.0);
        double s = rem - m * 60.0;

        double scale = Math.pow(10, precision);
        s = Math.round(s * scale) / scale;
        if (s >= 60) { s = 0; m++; }
        if (m >= 60) { m = 0; d++; }

        String sign = rad < 0 ? "−" : "";
        radResult.setText(sign + d + "° " + m + "′ " + trimZeros(fixed(s)) + "″");
        radSub.setText("× 206 265 = " + group(abs) + "″  ·  "
                + fixed(rad * 180.0 / Math.PI) + "°");

        if (notify) hideKeyboard();
    }

    private void showPrecisionDialog() {
        final String[] labels = new String[9];
        labels[0] = "0 位（整数）";
        for (int i = 1; i <= 8; i++) labels[i] = i + " 位小数";

        new AlertDialog.Builder(this)
                .setTitle("结果保留小数位")
                .setSingleChoiceItems(labels, precision, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        precision = which;
                        prefs.edit().putInt(KEY_DECIMALS, precision).apply();
                        updatePrecisionChip();
                        if (angleResult.length() > 0) convertAngle(false);
                        if (radResult.length() > 0) convertRad(false);
                        dialog.dismiss();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void updatePrecisionChip() {
        precisionChip.setText(precision + " 位小数");
    }

    private DecimalFormat decimals() {
        StringBuilder pattern = new StringBuilder("0");
        if (precision > 0) {
            pattern.append('.');
            for (int i = 0; i < precision; i++) pattern.append('0');
        }
        return new DecimalFormat(pattern.toString(),
                DecimalFormatSymbols.getInstance(Locale.US));
    }

    private String fixed(double v) {
        return decimals().format(v);
    }

    private String trimZeros(String s) {
        if (s.indexOf('.') < 0) return s;
        s = s.replaceAll("0+$", "");
        if (s.endsWith(".")) s = s.substring(0, s.length() - 1);
        return s;
    }

    private Double parse(EditText e, boolean notify) {
        String raw = e.getText().toString().trim();
        if (raw.isEmpty()) return 0.0;
        if (raw.equals("-") || raw.equals(".")) return 0.0;
        try {
            return Double.parseDouble(raw);
        } catch (NumberFormatException ex) {
            if (notify) toast("请输入数字");
            return null;
        }
    }

    private String group(double v) {
        return String.format(Locale.US, "%,.0f", v).replace(',', ' ');
    }

    private boolean copy(TextView v) {
        CharSequence cs = v.getText();
        if (cs == null || cs.length() == 0) return false;
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText("结果", cs));
        toast("已复制");
        return true;
    }

    private void hideKeyboard() {
        View focus = getCurrentFocus();
        if (focus != null) {
            InputMethodManager imm =
                    (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            imm.hideSoftInputFromWindow(focus.getWindowToken(), 0);
            focus.clearFocus();
        }
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    // ---------- 界面小工具 ----------

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(18), dp(18), dp(18), dp(18));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(CARD);
        bg.setCornerRadius(dp(20));
        bg.setStroke(dp(1), STROKE);
        c.setBackground(bg);
        c.setElevation(dp(2));
        c.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return c;
    }

    private LinearLayout sectionTitle(String title, String badge) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView num = text(badge, 11, 0xFF0E1420);
        num.setTypeface(Typeface.DEFAULT_BOLD);
        num.setGravity(Gravity.CENTER);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(ACCENT);
        bg.setCornerRadius(dp(7));
        num.setBackground(bg);
        num.setLayoutParams(new LinearLayout.LayoutParams(dp(24), dp(24)));
        row.addView(num);

        TextView t = text(title, 18, TEXT);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tp.leftMargin = dp(10);
        row.addView(t, tp);
        return row;
    }

    private TextView caption(String s) {
        TextView t = text(s, 12, MUTED);
        t.setPadding(0, dp(6), 0, 0);
        return t;
    }

    private void addField(LinearLayout row, EditText e, int leftMargin) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(52), 1f);
        p.leftMargin = leftMargin;
        row.addView(e, p);
    }

    private EditText field(String hint, int inputType) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setHintTextColor(0xFF5B6A82);
        e.setTextColor(TEXT);
        e.setTextSize(19);
        e.setGravity(Gravity.CENTER);
        e.setSingleLine(true);
        e.setInputType(inputType);
        e.setPadding(dp(8), 0, dp(8), 0);
        e.setBackground(fieldBg());
        return e;
    }

    private GradientDrawable fieldBg() {
        GradientDrawable g = new GradientDrawable();
        g.setColor(FIELD);
        g.setCornerRadius(dp(12));
        g.setStroke(dp(1), 0xFF2C3D57);
        return g;
    }

    private TextView actionButton(String label) {
        TextView b = new TextView(this);
        b.setText(label);
        b.setTextSize(15);
        b.setTextColor(Color.WHITE);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setGravity(Gravity.CENTER);
        b.setClickable(true);
        b.setFocusable(true);

        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0xFF3D7BFF, 0xFF6C5CE7});
        bg.setCornerRadius(dp(14));
        b.setBackground(new RippleDrawable(
                ColorStateList.valueOf(0x40FFFFFF), bg, null));
        b.setElevation(dp(2));
        return b;
    }

    private TextView text(String s, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        return t;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
