package com.toolx.app;

import android.content.ActivityNotFoundException;
import android.graphics.Bitmap;
import android.net.Uri;
import androidx.activity.result.ActivityResultLauncher;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.DynamicColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;
import java.util.Collections;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import java.text.SimpleDateFormat;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.content.*;
import android.content.ClipboardManager;
import android.hardware.camera2.*;
import android.os.*;
import android.media.*;
import android.text.*;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.security.SecureRandom;
import java.time.*;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    private TextView scanResult;
    private final ActivityResultLauncher<ScanOptions> scanner =
        registerForActivityResult(new ScanContract(), result -> {
            if (result.getContents() == null) return;
            this.prefs.edit().putString("scan", result.getContents()).apply();
            if (this.scanResult != null) this.scanResult.setText(result.getContents());
        });
    private static final String[] TOOLS = {"ক্যালকুলেটর", "একক রূপান্তর", "টর্চ", "স্টপওয়াচ",
        "টাইমার", "গণনা যন্ত্র", "বিল ভাগ", "বিএমআই", "বয়স হিসাব", "ডিসকাউন্ট",
        "ছক্কা ও কয়েন", "পাসওয়ার্ড তৈরি", "শব্দ গণনা", "নোট",
        "জমির হিসাব", "সোনার হিসাব", "বাংলা তারিখ", "যাকাত হিসাব",
        "কিস্তি (EMI)", "সঞ্চয় হিসাব", "বিদ্যুৎ বিল", "কম্পাস", "লেভেল মিটার", "দেনা-পাওনা", "QR কোড"};

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final SecureRandom random = new SecureRandom();
    private LinearLayout page;
    private SharedPreferences prefs;
    private boolean home = true, torch = false, dark = false, inSettings = false;
    private static final String[] THEMES = {"ফোনের মতো", "লাইট", "ডার্ক", "AMOLED কালো"};
    private static final String[] COLOR_NAMES = {"সবুজ", "নীল", "বেগুনি", "কমলা", "ওয়ালপেপার (Android 12+)"};
    private static final int[] COLORS = {0xFF00796B, 0xFF1565C0, 0xFF6A1B9A, 0xFFE65100};
    private static final String[] SIZE_NAMES = {"ছোট", "মাঝারি", "বড়"};
    private static final float[] SIZES = {0.85f, 1f, 1.25f};
    private String torchId;

    @Override protected void onCreate(Bundle state) {
        prefs = getSharedPreferences("toolx", MODE_PRIVATE);
        dark = wantsDark(getResources().getConfiguration());
        applyTheme();
        super.onCreate(state);
        if (prefs.getInt("theme", 0) == 3)
            getWindow().setBackgroundDrawable(new ColorDrawable(0xFF000000));
        if (state != null && state.getBoolean("settings")) showSettings(); else showHome();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putBoolean("settings", inSettings);
    }
    @Override public void onConfigurationChanged(Configuration config) {
        super.onConfigurationChanged(config);
        if (wantsDark(config) != dark) recreate();
    }
    private boolean wantsDark(Configuration config) {
        int choice = prefs.getInt("theme", 0);
        if (choice != 0) return choice >= 2;
        return (config.uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    }
    private int accent() {
        int i = prefs.getInt("color", 0);
        if (i < COLORS.length) return COLORS[i];
        return Build.VERSION.SDK_INT >= 31 ? getColor(android.R.color.system_accent1_600) : COLORS[0];
    }
    private void applyTheme() {
        setTheme(dark ? com.google.android.material.R.style.Theme_Material3_Dark_NoActionBar
            : com.google.android.material.R.style.Theme_Material3_Light_NoActionBar);
        int i = prefs.getInt("color", 0);
        if (i >= COLORS.length) { DynamicColors.applyToActivityIfAvailable(this); return; }
        int[][] overlays = {
            {R.style.Green_Light, R.style.Blue_Light, R.style.Purple_Light, R.style.Orange_Light},
            {R.style.Green_Dark, R.style.Blue_Dark, R.style.Purple_Dark, R.style.Orange_Dark}};
        getTheme().applyStyle(overlays[dark ? 1 : 0][i], true);
    }
    private float scale() { return SIZES[prefs.getInt("size", 1)]; }

    // ---------- helpers ----------
    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    private void newPage(String title) {
        handler.removeCallbacksAndMessages(null);
        setTorch(false);
        stopSensor();
        sensorListener = null;
        scanResult = null;
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(16), dp(16), dp(16), dp(16));
        scroll.addView(page);
        setContentView(scroll);
        inSettings = false;
        // dark status bar icons on the light theme
        getWindow().getDecorView().setSystemUiVisibility(dark ? 0 : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        if (title != null) label(title, 28).setTextColor(accent());
    }
    private TextView label(String text, int size) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(size * scale());
        t.setPadding(0, dp(8), 0, dp(8));
        page.addView(t);
        return t;
    }
    private Button button(String text, Runnable action) {
        MaterialButton b = new MaterialButton(this);
        b.setText(text);
        b.setTextSize(16 * scale());
        b.setOnClickListener(v -> { buzz(v); action.run(); });
        page.addView(b, new LinearLayout.LayoutParams(-1, -2));
        return b;
    }
    private EditText input(String hint, int type) {
        TextInputLayout box = new TextInputLayout(this, null,
            com.google.android.material.R.attr.textInputOutlinedStyle);
        box.setHint(hint);
        TextInputEditText e = new TextInputEditText(box.getContext());
        e.setInputType(type);
        box.addView(e);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(6), 0, dp(6));
        page.addView(box, lp);
        return e;
    }
    private EditText number(String hint) {
        return input(hint, InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL
            | InputType.TYPE_NUMBER_FLAG_SIGNED);
    }
    private static double val(EditText e) { return Double.parseDouble(e.getText().toString().trim()); }
    private static String fmt(double d) {
        if (Double.isNaN(d) || Double.isInfinite(d)) return "ভুল";
        return new java.math.BigDecimal(d).round(new java.math.MathContext(10))
            .stripTrailingZeros().toPlainString();
    }
    private void onChange(EditText e, Runnable r) {
        e.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable s) { r.run(); }
        });
    }

    private void buzz(View v) { v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY); }

    /** Accent gradient with rounded corners and a touch ripple. */
    private Drawable rounded(int radius) {
        int c = accent();
        int light = Color.rgb((Color.red(c) * 3 + 255) / 4, (Color.green(c) * 3 + 255) / 4,
            (Color.blue(c) * 3 + 255) / 4);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{c, light});
        g.setCornerRadius(dp(radius));
        return new RippleDrawable(ColorStateList.valueOf(0x55FFFFFF), g, null);
    }

    // ---------- navigation ----------
    private static final String[] ICONS = {"🧮", "📏", "🔦", "⏱️", "⏲️", "🔢", "🧾", "⚖️", "🎂", "🏷️",
        "🎲", "🔑", "🔤", "📝", "🌾", "🪙", "📅", "🤲",
        "🏦", "💰", "💡", "🧭", "📐", "📒", "🔳"};
    private static final int[] ORDER = {24, 23, 20, 18, 19, 14, 15, 16, 17, 21, 22, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13};

    private void showHome() {
        newPage(null);
        home = true;
        page.setFocusableInTouchMode(true); // keeps the keyboard closed until search is tapped

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackground(rounded(24));
        header.setPadding(dp(20), dp(18), dp(20), dp(18));
        page.addView(header);
        Calendar now = Calendar.getInstance();
        int hour = now.get(Calendar.HOUR_OF_DAY);
        String greeting = hour >= 5 && hour < 12 ? "শুভ সকাল" : hour >= 12 && hour < 16 ? "শুভ দুপুর"
            : hour >= 16 && hour < 18 ? "শুভ বিকাল" : hour >= 18 && hour < 20 ? "শুভ সন্ধ্যা" : "শুভ রাত্রি";
        headerLine(header, "ToolX", 30);
        headerLine(header, greeting, 18);
        headerLine(header, Bd.banglaDate(now) + " বঙ্গাব্দ", 15);
        headerLine(header, new SimpleDateFormat("EEEE, d MMMM yyyy", new Locale("bn", "BD"))
            .format(now.getTime()), 15);

        EditText search = input("🔍 টুল খুঁজুন", InputType.TYPE_CLASS_TEXT);
        label("পিন করতে বা সরাতে কার্ড চেপে ধরে রাখুন", 13);
        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        page.addView(grid);
        fillGrid(grid, "", true);
        onChange(search, () -> fillGrid(grid, search.getText().toString().trim(), false));
        button("⚙ সেটিংস", this::showSettings);
    }
    private void headerLine(LinearLayout parent, String text, int size) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(size * scale());
        t.setTextColor(0xFFFFFFFF);
        parent.addView(t);
    }
    private void fillGrid(LinearLayout grid, String query, boolean animate) {
        grid.removeAllViews();
        List<Integer> shown = new ArrayList<>();
        for (boolean pinned : new boolean[]{true, false})
            for (int n : ORDER)
                if (prefs.getBoolean("pin" + n, false) == pinned && !prefs.getBoolean("hide" + n, false)
                        && TOOLS[n].contains(query)) shown.add(n);
        if (shown.isEmpty()) {
            TextView none = new TextView(this);
            none.setText("কোনো টুল পাওয়া যায়নি");
            grid.addView(none);
        }
        LinearLayout row = null;
        for (int i = 0; i < shown.size(); i++) {
            if (i % 2 == 0) {
                row = new LinearLayout(this);
                grid.addView(row);
            }
            View card = card(grid, shown.get(i), query);
            row.addView(card, cell());
            if (animate) {
                card.setAlpha(0f);
                card.setTranslationY(dp(24));
                card.animate().alpha(1f).translationY(0).setStartDelay(i * 30L).setDuration(220);
            }
        }
        if (shown.size() % 2 == 1) row.addView(new View(this), cell());
    }
    private LinearLayout.LayoutParams cell() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1);
        lp.setMargins(dp(5), dp(5), dp(5), dp(5));
        return lp;
    }
    private View card(LinearLayout grid, int n, String query) {
        boolean pinned = prefs.getBoolean("pin" + n, false);
        MaterialCardView card = new MaterialCardView(this);
        card.setRadius(dp(20));
        TextView text = new TextView(this);
        text.setText((pinned ? "📌 " : "") + ICONS[n] + "\n" + TOOLS[n]);
        text.setTextSize(17 * scale());
        text.setGravity(Gravity.CENTER);
        text.setMinHeight(dp(104));
        text.setPadding(dp(8), dp(14), dp(8), dp(14));
        card.addView(text, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        card.setOnClickListener(v -> { buzz(v); open(n); });
        card.setOnLongClickListener(v -> {
            prefs.edit().putBoolean("pin" + n, !pinned).apply();
            fillGrid(grid, query, false);
            return true;
        });
        return card;
    }
    private void showSettings() {
        newPage("সেটিংস");
        home = false;
        inSettings = true;
        choice("থিম", "theme", 0, THEMES);
        choice("রঙ", "color", 0, COLOR_NAMES);
        choice("লেখার আকার", "size", 1, SIZE_NAMES);
        label("হোম স্ক্রিনে যেসব টুল দেখাবে", 18);
        for (int i = 0; i < TOOLS.length; i++) {
            final int n = i;
            MaterialSwitch box = new MaterialSwitch(this);
            box.setText(TOOLS[n]);
            box.setTextSize(16 * scale());
            box.setChecked(!prefs.getBoolean("hide" + n, false));
            box.setOnCheckedChangeListener((v, on) -> prefs.edit().putBoolean("hide" + n, !on).apply());
            page.addView(box);
        }
    }
    private void choice(String title, String key, int fallback, String[] names) {
        label(title + ": " + names[prefs.getInt(key, fallback)], 18);
        button(title + " বদলান", () -> new MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setSingleChoiceItems(names, prefs.getInt(key, fallback), (dialog, which) -> {
                prefs.edit().putInt(key, which).apply();
                dialog.dismiss();
                inSettings = true;
                recreate();
            }).show());
    }
    private void open(int n) {
        newPage(TOOLS[n]);
        home = false;
        switch (n) {
            case 0: calculator(); break;
            case 1: converter(); break;
            case 2: flashlight(); break;
            case 3: stopwatch(); break;
            case 4: timer(); break;
            case 5: counter(); break;
            case 6: bill(); break;
            case 7: bmi(); break;
            case 8: age(); break;
            case 9: discount(); break;
            case 10: dice(); break;
            case 11: password(); break;
            case 12: words(); break;
            case 13: notes(); break;
            case 14: land(); break;
            case 15: gold(); break;
            case 16: banglaDate(); break;
            case 17: zakat(); break;
            case 18: emi(); break;
            case 19: savings(); break;
            case 20: electricity(); break;
            case 21: compass(); break;
            case 22: level(); break;
            case 23: ledger(); break;
            default: qr();
        }
    }
    @Override public void onBackPressed() {
        if (home) super.onBackPressed(); else showHome();
    }
    @Override protected void onStop() { super.onStop(); setTorch(false); stopSensor(); }
    @Override protected void onStart() { super.onStart(); startSensor(); }
    @Override protected void onDestroy() { handler.removeCallbacksAndMessages(null); super.onDestroy(); }

    // ---------- tools ----------
    private void calculator() {
        TextView screen = label("", 32);
        screen.setGravity(Gravity.END);
        final StringBuilder exp = new StringBuilder();
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(4);
        page.addView(grid);
        int width = (getResources().getDisplayMetrics().widthPixels - dp(32)) / 4;
        for (String key : "C ( ) / 7 8 9 * 4 5 6 - 1 2 3 + 0 . % = ⌫".split(" ")) {
            MaterialButton b = new MaterialButton(this);
            b.setPadding(0, 0, 0, 0);
            b.setText(key);
            b.setTextSize(20);
            b.setOnClickListener(v -> {
                if (key.equals("C")) exp.setLength(0);
                else if (key.equals("⌫")) { if (exp.length() > 0) exp.setLength(exp.length() - 1); }
                else if (key.equals("=")) {
                    try {
                        String r = fmt(Calc.eval(exp.toString()));
                        exp.setLength(0);
                        if (!r.equals("ভুল")) exp.append(r);
                        screen.setText(r);
                    } catch (RuntimeException ex) { screen.setText("ভুল"); }
                    return;
                } else exp.append(key);
                screen.setText(exp);
            });
            grid.addView(b, new ViewGroup.LayoutParams(width, dp(64)));
        }
    }

    private void converter() {
        // {name, factor to the base unit of its group, group}
        final String[][] u = {
            {"মিটার", "1", "L"}, {"কিলোমিটার", "1000", "L"}, {"সেন্টিমিটার", "0.01", "L"},
            {"ইঞ্চি", "0.0254", "L"}, {"ফুট", "0.3048", "L"}, {"মাইল", "1609.344", "L"},
            {"কেজি", "1", "W"}, {"গ্রাম", "0.001", "W"}, {"পাউন্ড", "0.45359237", "W"},
            {"সেলসিয়াস", "1", "T"}, {"ফারেনহাইট", "1", "T"}};
        String[] names = new String[u.length];
        for (int i = 0; i < u.length; i++) names[i] = u[i][0];
        EditText in = number("মান");
        label("থেকে", 16);
        Spinner from = spinner(names);
        label("এতে", 16);
        Spinner to = spinner(names);
        TextView out = label("", 28);
        Runnable run = () -> {
            try {
                String[] a = u[from.getSelectedItemPosition()], b = u[to.getSelectedItemPosition()];
                if (!a[2].equals(b[2])) { out.setText("একই ধরনের একক বাছুন"); return; }
                double x = val(in);
                if (a[2].equals("T")) {
                    double c = a[0].equals("সেলসিয়াস") ? x : (x - 32) * 5 / 9;
                    x = b[0].equals("সেলসিয়াস") ? c : c * 9 / 5 + 32;
                } else x = x * Double.parseDouble(a[1]) / Double.parseDouble(b[1]);
                out.setText(fmt(x) + " " + b[0]);
            } catch (NumberFormatException e) { out.setText(""); }
        };
        onChange(in, run);
        AdapterView.OnItemSelectedListener l = new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> p, View v, int pos, long id) { run.run(); }
            public void onNothingSelected(AdapterView<?> p) {}
        };
        from.setOnItemSelectedListener(l);
        to.setOnItemSelectedListener(l);
    }
    private Spinner spinner(String[] items) {
        Spinner s = new Spinner(this);
        s.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, items));
        page.addView(s);
        return s;
    }

    private void flashlight() {
        TextView status = label("বন্ধ", 24);
        button("চালু / বন্ধ", () -> {
            if (setTorch(!torch)) status.setText(torch ? "চালু" : "বন্ধ");
            else status.setText("টর্চ পাওয়া যায়নি");
        });
    }
    private boolean setTorch(boolean on) {
        if (!on && !torch) return true;
        try {
            CameraManager m = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
            if (torchId == null) for (String id : m.getCameraIdList()) {
                if (Boolean.TRUE.equals(m.getCameraCharacteristics(id)
                        .get(CameraCharacteristics.FLASH_INFO_AVAILABLE))) { torchId = id; break; }
            }
            if (torchId == null) return false;
            m.setTorchMode(torchId, on);
            torch = on;
            return true;
        } catch (CameraAccessException | IllegalArgumentException e) { return false; }
    }

    private void stopwatch() {
        TextView t = label("00:00.0", 48);
        final long[] start = {0}, saved = {0};
        final boolean[] on = {false};
        Runnable tick = new Runnable() {
            public void run() {
                long ms = saved[0] + (on[0] ? SystemClock.elapsedRealtime() - start[0] : 0);
                t.setText(String.format(Locale.US, "%02d:%02d.%d", ms / 60000, ms / 1000 % 60, ms / 100 % 10));
                if (on[0]) handler.postDelayed(this, 100);
            }
        };
        button("শুরু / বিরতি", () -> {
            handler.removeCallbacks(tick);
            if (on[0]) saved[0] += SystemClock.elapsedRealtime() - start[0];
            else start[0] = SystemClock.elapsedRealtime();
            on[0] = !on[0];
            tick.run();
        });
        button("রিসেট", () -> { handler.removeCallbacks(tick); on[0] = false; saved[0] = 0; tick.run(); });
    }

    private void timer() {
        label("টাইমার চলাকালে এই পাতা খোলা রাখুন।", 14);
        EditText min = number("মিনিট");
        TextView t = label("00:00", 48);
        final long[] end = {0};
        Runnable tick = new Runnable() {
            public void run() {
                long left = Math.max(0, end[0] - SystemClock.elapsedRealtime());
                long sec = (left + 999) / 1000;
                t.setText(String.format(Locale.US, "%02d:%02d", sec / 60, sec % 60));
                if (left > 0) handler.postDelayed(this, 200);
                else {
                    new ToneGenerator(AudioManager.STREAM_ALARM, 100)
                        .startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 2000);
                    getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                }
            }
        };
        button("শুরু", () -> {
            try {
                double m = val(min);
                if (m <= 0) return;
                handler.removeCallbacks(tick);
                end[0] = SystemClock.elapsedRealtime() + (long) (m * 60000);
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                tick.run();
            } catch (NumberFormatException e) { t.setText("মিনিট লিখুন"); }
        });
        button("থামান", () -> {
            handler.removeCallbacks(tick);
            t.setText("00:00");
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        });
    }

    private void counter() {
        TextView t = label(String.valueOf(prefs.getInt("count", 0)), 64);
        java.util.function.IntConsumer set = n -> {
            prefs.edit().putInt("count", n).apply();
            t.setText(String.valueOf(n));
        };
        button("+1", () -> set.accept(prefs.getInt("count", 0) + 1));
        button("-1", () -> set.accept(prefs.getInt("count", 0) - 1));
        button("রিসেট", () -> set.accept(0));
    }

    private void bill() {
        EditText total = number("মোট বিল"), tip = number("টিপ % (না দিলেও চলে)"), people = number("কতজন");
        TextView out = label("", 24);
        button("ভাগ করুন", () -> {
            try {
                double extra = tip.length() == 0 ? 0 : val(tip), p = val(people);
                if (p < 1) { out.setText("কমপক্ষে ১ জন"); return; }
                out.setText("প্রত্যেকে দেবে " + String.format(Locale.US, "%.2f", val(total) * (1 + extra / 100) / p));
            } catch (NumberFormatException e) { out.setText("বিল ও জনসংখ্যা লিখুন"); }
        });
    }

    private void bmi() {
        EditText kg = number("ওজন (কেজি)"), cm = number("উচ্চতা (সেমি)");
        TextView out = label("", 24);
        button("হিসাব করুন", () -> {
            try {
                double m = val(cm) / 100, w = val(kg);
                if (m <= 0 || w <= 0) { out.setText("শূন্যের বড় সংখ্যা লিখুন"); return; }
                out.setText("বিএমআই " + String.format(Locale.US, "%.1f", w / (m * m)));
            } catch (NumberFormatException e) { out.setText("দুটি ঘরই পূরণ করুন"); }
        });
    }

    private void age() {
        DatePicker picker = new DatePicker(this);
        picker.setMaxDate(System.currentTimeMillis());
        page.addView(picker);
        TextView out = label("", 24);
        button("হিসাব করুন", () -> {
            // java.time needs Android 8
            if (Build.VERSION.SDK_INT < 26) { out.setText("Android 8 বা নতুন ফোন লাগবে"); return; }
            Period p = Period.between(LocalDate.of(picker.getYear(), picker.getMonth() + 1,
                picker.getDayOfMonth()), LocalDate.now());
            out.setText(p.getYears() + " বছর, " + p.getMonths() + " মাস, " + p.getDays() + " দিন");
        });
    }

    private void discount() {
        EditText price = number("দাম"), off = number("ডিসকাউন্ট %");
        TextView out = label("", 24);
        button("হিসাব করুন", () -> {
            try {
                double p = val(price), save = p * val(off) / 100;
                out.setText(String.format(Locale.US, "দিতে হবে %.2f\nবাঁচলো %.2f", p - save, save));
            } catch (NumberFormatException e) { out.setText("দুটি ঘরই পূরণ করুন"); }
        });
    }

    private void dice() {
        TextView out = label("-", 64);
        button("ছক্কা ফেলুন", () -> out.setText(String.valueOf(random.nextInt(6) + 1)));
        button("কয়েন টস", () -> out.setText(random.nextBoolean() ? "হেড" : "টেল"));
    }

    private void password() {
        TextView out = label("", 22);
        out.setTextIsSelectable(true);
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789!@#$%&*?";
        button("তৈরি করুন (১৬ অক্ষর)", () -> {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < 16; i++) b.append(chars.charAt(random.nextInt(chars.length())));
            out.setText(b);
        });
        button("কপি", () -> {
            if (out.length() == 0) return;
            ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE))
                .setPrimaryClip(ClipData.newPlainText("password", out.getText()));
        });
    }

    private void words() {
        EditText in = input("লিখুন বা পেস্ট করুন",
            InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        TextView out = label("০ শব্দ, ০ অক্ষর", 20);
        onChange(in, () -> {
            String s = in.getText().toString().trim();
            out.setText((s.isEmpty() ? 0 : s.split("\\s+").length) + " শব্দ, " + in.length() + " অক্ষর");
        });
    }

    private void notes() {
        label("নিজে থেকেই সেভ হয়।", 14);
        EditText in = input("এখানে লিখুন",
            InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        in.setMinLines(10);
        in.setGravity(Gravity.TOP);
        in.setText(prefs.getString("note", ""));
        onChange(in, () -> prefs.edit().putString("note", in.getText().toString()).apply());
    }

    // ---------- Bangladesh tools ----------
    private static String money(double d) { return String.format(Locale.US, "%,.2f", d); }
    private static double opt(EditText e) { return e.length() == 0 ? 0 : val(e); }

    private void land() {
        label("আঞ্চলিক মাপ ভিন্ন হতে পারে। এখানে ১ কাঠা = ৭২০ বর্গফুট ধরা হয়েছে।", 14);
        EditText in = number("পরিমাণ");
        Spinner from = spinner(Bd.LAND_NAMES);
        TextView out = label("", 20);
        Runnable run = () -> {
            try {
                double sqft = val(in) * Bd.LAND_SQFT[from.getSelectedItemPosition()];
                StringBuilder b = new StringBuilder();
                for (int i = 0; i < Bd.LAND_NAMES.length; i++)
                    b.append(Bd.LAND_NAMES[i]).append(": ").append(fmt(sqft / Bd.LAND_SQFT[i])).append('\n');
                out.setText(b);
            } catch (NumberFormatException e) { out.setText(""); }
        };
        onChange(in, run);
        from.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> p, View v, int pos, long id) { run.run(); }
            public void onNothingSelected(AdapterView<?> p) {}
        });
    }

    private void gold() {
        label("১ ভরি = ১৬ আনা = ৯৬ রতি = ১১.৬৬৪ গ্রাম", 14);
        EditText price = number("প্রতি ভরির আজকের দাম (টাকা)"), vori = number("ভরি"),
            ana = number("আনা"), roti = number("রতি"),
            making = number("মজুরি, মোট টাকা (না দিলেও চলে)"), vat = number("ভ্যাট % (না দিলেও চলে)");
        TextView out = label("", 22);
        button("হিসাব করুন", () -> {
            try {
                double w = opt(vori) + opt(ana) / 16 + opt(roti) / 96;
                double metal = w * val(price);
                double total = (metal + opt(making)) * (1 + opt(vat) / 100);
                out.setText("ওজন: " + fmt(w * Bd.GRAM_PER_VORI) + " গ্রাম\nসোনার দাম: " + money(metal)
                    + " টাকা\nমোট: " + money(total) + " টাকা");
            } catch (NumberFormatException e) { out.setText("দাম ও ওজন লিখুন"); }
        });
    }

    private void banglaDate() {
        label(Bd.banglaDate(Calendar.getInstance()), 28);
        label("অন্য তারিখ দেখুন:", 16);
        DatePicker picker = new DatePicker(this);
        page.addView(picker);
        TextView out = label("", 24);
        button("দেখুন", () -> out.setText(Bd.banglaDate(
            new GregorianCalendar(picker.getYear(), picker.getMonth(), picker.getDayOfMonth()))));
    }

    private void zakat() {
        label("এক চান্দ্র বছর মালিকানায় থাকা সম্পদের হিসাব দিন। নিসাব ধরা হয়েছে ৫২.৫ ভরি রুপার দাম। "
            + "আপনার ক্ষেত্রে সঠিক বিধান জানতে আলেমের পরামর্শ নিন।", 14);
        EditText silverPrice = number("প্রতি ভরি রুপার দাম (টাকা)"), cash = number("নগদ ও ব্যাংকের টাকা"),
            metals = number("সোনা ও রুপার বর্তমান মূল্য"), goods = number("ব্যবসার পণ্যের মূল্য"),
            owed = number("পাওনা টাকা (ফেরত পাওয়ার আশা আছে)"), debt = number("পরিশোধযোগ্য ঋণ");
        TextView out = label("", 22);
        button("হিসাব করুন", () -> {
            try {
                double nisab = val(silverPrice) * 52.5;
                if (nisab <= 0) { out.setText("রুপার সঠিক দাম লিখুন"); return; }
                double net = opt(cash) + opt(metals) + opt(goods) + opt(owed) - opt(debt);
                out.setText("নিসাব: " + money(nisab) + " টাকা\nনিট সম্পদ: " + money(net) + " টাকা\n"
                    + (net >= nisab ? "যাকাত: " + money(Bd.zakat(net, nisab)) + " টাকা" : "যাকাত ফরজ হয়নি"));
            } catch (NumberFormatException e) { out.setText("রুপার দাম লিখুন"); }
        });
    }

    // ---------- money ----------
    private void emi() {
        EditText loan = number("ঋণের পরিমাণ (টাকা)"), rate = number("বার্ষিক সুদ %"), months = number("মেয়াদ (মাস)");
        TextView out = label("", 22);
        button("হিসাব করুন", () -> {
            try {
                double p = val(loan), r = val(rate), n = val(months);
                if (p <= 0 || r < 0 || n < 1) { out.setText("সঠিক সংখ্যা লিখুন"); return; }
                double monthly = Bd.emi(p, r, n);
                out.setText("মাসিক কিস্তি: " + money(monthly) + " টাকা\nমোট পরিশোধ: " + money(monthly * n)
                    + " টাকা\nমোট সুদ: " + money(monthly * n - p) + " টাকা");
            } catch (NumberFormatException e) { out.setText("সব ঘর পূরণ করুন"); }
        });
        label("আনুমানিক হিসাব। ব্যাংকের ফি ও নিয়ম অনুযায়ী পার্থক্য হতে পারে।", 13);
    }

    private void savings() {
        EditText deposit = number("মাসিক জমা (টাকা)"), rate = number("বার্ষিক মুনাফা %"), months = number("মেয়াদ (মাস)");
        TextView out = label("", 22);
        button("হিসাব করুন", () -> {
            try {
                double d = val(deposit), r = val(rate), n = val(months);
                if (d <= 0 || r < 0 || n < 1) { out.setText("সঠিক সংখ্যা লিখুন"); return; }
                double total = Bd.savings(d, r, n);
                out.setText("মোট জমা: " + money(d * n) + " টাকা\nমুনাফা: " + money(total - d * n)
                    + " টাকা\nমেয়াদ শেষে: " + money(total) + " টাকা");
            } catch (NumberFormatException e) { out.setText("সব ঘর পূরণ করুন"); }
        });
        label("আনুমানিক হিসাব। কর ও চার্জ বাদ দেওয়া হয়নি।", 13);
    }

    private void electricity() {
        label("আবাসিক (LT-A) রেট, জুন ২০২৬ থেকে। রেট বদলালে অ্যাপ আপডেট করতে হবে।", 14);
        EditText units = number("ব্যবহৃত ইউনিট"), load = number("অনুমোদিত লোড (কিলোওয়াট)"),
            rent = number("মিটার ভাড়া, টাকা (না থাকলে খালি রাখুন)");
        TextView out = label("", 22);
        button("হিসাব করুন", () -> {
            try {
                double u = val(units), kw = val(load);
                if (u < 0 || kw < 0) { out.setText("সঠিক সংখ্যা লিখুন"); return; }
                double energy = Bd.energyCharge(u), demand = kw * Bd.DEMAND_PER_KW, meter = opt(rent);
                double vat = (energy + demand + meter) * 0.05;
                out.setText("ইউনিটের দাম: " + money(energy) + "\nডিমান্ড চার্জ: " + money(demand)
                    + "\nমিটার ভাড়া: " + money(meter) + "\nভ্যাট ৫%: " + money(vat)
                    + "\nমোট: " + money(energy + demand + meter + vat) + " টাকা");
            } catch (NumberFormatException e) { out.setText("ইউনিট ও লোড লিখুন"); }
        });
    }

    // ---------- sensors ----------
    private SensorEventListener sensorListener;
    private int sensorType;

    private void startSensor() {
        if (sensorListener == null) return;
        SensorManager m = (SensorManager) getSystemService(SENSOR_SERVICE);
        m.registerListener(sensorListener, m.getDefaultSensor(sensorType), SensorManager.SENSOR_DELAY_UI);
    }
    private void stopSensor() {
        if (sensorListener != null)
            ((SensorManager) getSystemService(SENSOR_SERVICE)).unregisterListener(sensorListener);
    }
    private boolean useSensor(int type, java.util.function.Consumer<float[]> onValues) {
        if (((SensorManager) getSystemService(SENSOR_SERVICE)).getDefaultSensor(type) == null) return false;
        sensorType = type;
        sensorListener = new SensorEventListener() {
            public void onSensorChanged(SensorEvent e) { onValues.accept(e.values); }
            public void onAccuracyChanged(Sensor s, int accuracy) {}
        };
        startSensor();
        return true;
    }

    private void compass() {
        TextView reading = label("", 26);
        reading.setGravity(Gravity.CENTER);
        TextView needle = label("⬆\nউ", 64);
        needle.setGravity(Gravity.CENTER);
        needle.setTextColor(accent());
        String[] names = {"উত্তর", "উত্তর-পূর্ব", "পূর্ব", "দক্ষিণ-পূর্ব", "দক্ষিণ", "দক্ষিণ-পশ্চিম", "পশ্চিম", "উত্তর-পশ্চিম"};
        float[] matrix = new float[9], angles = new float[3];
        boolean ok = useSensor(Sensor.TYPE_ROTATION_VECTOR, v -> {
            SensorManager.getRotationMatrixFromVector(matrix, v);
            SensorManager.getOrientation(matrix, angles);
            int deg = (int) Math.round((Math.toDegrees(angles[0]) + 360) % 360) % 360;
            reading.setText(deg + "° " + names[(int) Math.round(deg / 45.0) % 8]);
            needle.setRotation(-deg);
        });
        label(ok ? "ফোন সমতল রাখুন। চুম্বক বা ধাতু থেকে দূরে থাকুন।" : "এই ফোনে কম্পাস সেন্সর নেই", 14);
    }

    private void level() {
        TextView reading = label("", 24);
        reading.setGravity(Gravity.CENTER);
        FrameLayout area = new FrameLayout(this);
        GradientDrawable ring = new GradientDrawable();
        ring.setShape(GradientDrawable.OVAL);
        ring.setStroke(dp(3), accent());
        area.setBackground(ring);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(260), dp(260));
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        page.addView(area, lp);
        View bubble = new View(this);
        GradientDrawable dot = new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(accent());
        bubble.setBackground(dot);
        area.addView(bubble, new FrameLayout.LayoutParams(dp(44), dp(44), Gravity.CENTER));
        boolean ok = useSensor(Sensor.TYPE_ACCELEROMETER, v -> {
            double x = Math.toDegrees(Math.atan2(v[0], Math.hypot(v[1], v[2])));
            double y = Math.toDegrees(Math.atan2(v[1], Math.hypot(v[0], v[2])));
            reading.setText(String.format(Locale.US, "X %.1f°   Y %.1f°", x, y));
            // the bubble drifts towards the raised side
            bubble.setTranslationX((float) Math.max(-1, Math.min(1, x / 30)) * dp(100));
            bubble.setTranslationY((float) -Math.max(-1, Math.min(1, y / 30)) * dp(100));
        });
        label(ok ? "সমান হলে গোলকটি মাঝখানে থাকবে।" : "এই ফোনে সেন্সর নেই", 14);
    }

    // ---------- debt ledger ----------
    private void ledger() {
        EditText name = input("নাম", InputType.TYPE_CLASS_TEXT), amount = number("টাকার পরিমাণ");
        TextView total = label("", 20);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        java.util.function.Consumer<Boolean> add = owedToMe -> {
            try {
                String who = name.getText().toString().trim();
                double a = val(amount);
                if (who.isEmpty() || a <= 0) { total.setText("নাম ও সঠিক পরিমাণ লিখুন"); return; }
                JSONArray entries = entries();
                entries.put(new JSONObject().put("name", who).put("amount", a).put("mine", owedToMe)
                    .put("date", new SimpleDateFormat("dd/MM/yyyy", Locale.US).format(new java.util.Date())));
                prefs.edit().putString("ledger", entries.toString()).apply();
                name.setText("");
                amount.setText("");
                showEntries(list, total);
            } catch (NumberFormatException e) { total.setText("টাকার পরিমাণ লিখুন"); }
            catch (JSONException e) { total.setText("সেভ করা যায়নি"); }
        };
        button("পাবো (আমি দিয়েছি)", () -> add.accept(true));
        button("দেবো (আমি নিয়েছি)", () -> add.accept(false));
        page.addView(list);
        showEntries(list, total);
        button("তালিকা শেয়ার / ব্যাকআপ", () -> {
            StringBuilder b = new StringBuilder("ToolX দেনা-পাওনা\n");
            JSONArray entries = entries();
            for (int i = 0; i < entries.length(); i++) b.append(describe(entries.optJSONObject(i))).append('\n');
            startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, b.toString()), "শেয়ার"));
        });
    }
    private JSONArray entries() {
        try { return new JSONArray(prefs.getString("ledger", "[]")); }
        catch (JSONException e) { return new JSONArray(); }
    }
    private static String describe(JSONObject o) {
        return o.optString("name") + " — " + money(o.optDouble("amount"))
            + (o.optBoolean("mine") ? " টাকা পাবো" : " টাকা দেবো") + " (" + o.optString("date") + ")";
    }
    private void showEntries(LinearLayout list, TextView total) {
        list.removeAllViews();
        JSONArray entries = entries();
        double get = 0, give = 0;
        for (int i = entries.length() - 1; i >= 0; i--) {
            JSONObject o = entries.optJSONObject(i);
            if (o.optBoolean("mine")) get += o.optDouble("amount"); else give += o.optDouble("amount");
            final int index = i;
            TextView row = new TextView(this);
            row.setText(describe(o) + "   ✕");
            row.setTextSize(17 * scale());
            row.setPadding(0, dp(12), 0, dp(12));
            row.setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                .setMessage("এই হিসাবটি মুছবেন?\n" + describe(o))
                .setPositiveButton("মুছুন", (d, w) -> {
                    JSONArray current = entries();
                    current.remove(index);
                    prefs.edit().putString("ledger", current.toString()).apply();
                    showEntries(list, total);
                })
                .setNegativeButton("থাক", null).show());
            list.addView(row);
        }
        total.setText("মোট পাবো: " + money(get) + " টাকা\nমোট দেবো: " + money(give) + " টাকা");
    }

    // ---------- QR ----------
    private void qr() {
        button("📷 QR স্ক্যান করুন", () -> scanner.launch(new ScanOptions()
            .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
            .setPrompt("QR কোডটি ফ্রেমের ভেতরে রাখুন")
            .setBeepEnabled(false)
            .setOrientationLocked(false)));
        scanResult = label(prefs.getString("scan", ""), 18);
        scanResult.setTextIsSelectable(true);
        button("কপি", () -> {
            if (scanResult.length() == 0) return;
            ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE))
                .setPrimaryClip(ClipData.newPlainText("qr", scanResult.getText()));
        });
        button("লিংক খুলুন", () -> {
            String link = scanResult.getText().toString().trim();
            String lower = link.toLowerCase(Locale.ROOT);
            if (!lower.startsWith("https://") && !lower.startsWith("http://")) {
                Toast.makeText(this, "এটি কোনো ওয়েব লিংক নয়", Toast.LENGTH_SHORT).show();
                return;
            }
            new MaterialAlertDialogBuilder(this)
                .setMessage("এই লিংকটি খুলবেন?\n\n" + link)
                .setPositiveButton("খুলুন", (d, w) -> {
                    try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(link))); }
                    catch (ActivityNotFoundException e) {
                        Toast.makeText(this, "ব্রাউজার পাওয়া যায়নি", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("থাক", null).show();
        });
        label("নিজের QR তৈরি করুন", 20);
        EditText text = input("লেখা বা লিংক", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        ImageView image = new ImageView(this);
        button("QR তৈরি করুন", () -> {
            String value = text.getText().toString();
            if (value.isEmpty()) return;
            try {
                BitMatrix m = new QRCodeWriter().encode(value, BarcodeFormat.QR_CODE, 600, 600,
                    Collections.singletonMap(EncodeHintType.CHARACTER_SET, "UTF-8"));
                int w = m.getWidth(), h = m.getHeight();
                int[] pixels = new int[w * h];
                for (int y = 0; y < h; y++)
                    for (int x = 0; x < w; x++) pixels[y * w + x] = m.get(x, y) ? Color.BLACK : Color.WHITE;
                image.setImageBitmap(Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888));
            } catch (WriterException e) {
                Toast.makeText(this, "লেখাটি অনেক বড়", Toast.LENGTH_SHORT).show();
            }
        });
        image.setAdjustViewBounds(true);
        page.addView(image);
    }
}
