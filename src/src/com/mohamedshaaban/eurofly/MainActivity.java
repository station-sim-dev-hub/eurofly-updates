package com.mohamedshaaban.eurofly;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.mohamedshaaban.eurofly.logic.AircraftStation;
import com.mohamedshaaban.eurofly.logic.BoardingStation;
import com.mohamedshaaban.eurofly.logic.CustomsStation;
import com.mohamedshaaban.eurofly.logic.PassportStation;
import com.mohamedshaaban.eurofly.logic.Station;
import com.mohamedshaaban.eurofly.logic.Task;
import com.mohamedshaaban.eurofly.logic.TicketsStation;

import java.util.Random;

public class MainActivity extends Activity {

    public static final int VERSION_CODE = 1;
    public static final String VERSION_NAME = "0.1";
    public static final String TELEGRAM_URL = "https://t.me/gaemmedo";

    private static final int TASKS_PER_SHIFT = 8;

    private enum Screen { MENU, STATIONS, STATION, TRAINING, SETTINGS, DEV, REPORT }

    private Prefs prefs;
    private Sfx sfx;
    private Speaker speaker;
    private final Random rnd = new Random();

    private ScrollView scroll;
    private LinearLayout root;
    private Screen screen = Screen.MENU;

    private Station station;
    private Task task;
    private int asked, correct;
    private boolean continueMode;
    private int trainingStep;
    private Button ttsButton;

    private TextView stationProgress, stationPrompt;
    private Button opt1, opt2, opt3;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = new Prefs(this);
        sfx = new Sfx(this);

        scroll = new ScrollView(this);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setPadding(dp(18), dp(18), dp(18), dp(28));
        scroll.addView(root, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(scroll);

        speaker = new Speaker(this, root, prefs.internalSpeech());
        sfx.setVolumes(prefs.aircraftVolume(), prefs.ambienceVolume());

        showMenu();
        scroll.postDelayed(this::checkForUpdates, 1500);
    }

    private int dp(int v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                getResources().getDisplayMetrics()));
    }

    private static String ar(int n) {
        String s = Integer.toString(n);
        char[] map = {'٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩'};
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            b.append(c >= '0' && c <= '9' ? map[c - '0'] : c);
        }
        return b.toString();
    }

    private void clear() { root.removeAllViews(); }

    private TextView addTitle(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(24);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, dp(4), 0, dp(10));
        t.setFocusable(true);
        t.setContentDescription(text);
        root.addView(t, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        return t;
    }

    private TextView addBody(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(18);
        t.setPadding(0, dp(4), 0, dp(10));
        t.setFocusable(true);
        t.setContentDescription(text);
        root.addView(t, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        return t;
    }

    private Button makeButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(20);
        b.setAllCaps(false);
        b.setMinHeight(dp(60));
        b.setContentDescription(text);
        return b;
    }

    private Button addButton(String text, final Runnable action) {
        Button b = makeButton(text);
        b.setOnClickListener(v -> {
            sfx.play("ui_click");
            if (action != null) action.run();
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        root.addView(b, lp);
        return b;
    }

    private void say(String text) { speaker.say(text); }

    private void stationAudio(Station s) {
        if (s instanceof AircraftStation) {
            sfx.stopAmbience();
            sfx.startEngine("eng_turbofan");
        } else {
            sfx.stopEngine();
            sfx.startAmbience();
        }
    }

    private void stopAllAudio() {
        sfx.stopEngine();
        sfx.stopAmbience();
    }

    private void showMenu() {
        screen = Screen.MENU;
        stopAllAudio();
        clear();
        addTitle("يورو فلاي");
        addBody("محاكاة طيران وشغل مطار بالسمع. كل حاجة بتتقال، ومفيش حاجة محتاجة تبص عليها.");
        addButton("التدريب", this::showTraining);
        addButton("الشغل في المطار", this::showStations);
        addButton("الإعدادات", this::showSettings);
        addButton("قائمة المطور", this::showDev);
        addBody("الإصدار " + VERSION_NAME);
        say("يورو فلاي. اختار: التدريب، أو الشغل في المطار، أو الإعدادات، أو قائمة المطور.");
    }

    private void showStations() {
        screen = Screen.STATIONS;
        stopAllAudio();
        clear();
        addTitle("محطات المطار");
        addBody("اختار المحطة اللي عايز تشتغل فيها.");
        addButton("التذاكر", () -> startShift(new TicketsStation()));
        addButton("الجوازات", () -> startShift(new PassportStation()));
        addButton("الجمارك", () -> startShift(new CustomsStation()));
        addButton("تجهيز المسافرين", () -> startShift(new BoardingStation()));
        addButton("استقبال الطيارات", () -> startShift(new AircraftStation()));
        addButton("رجوع", this::showMenu);
        say("محطات المطار: التذاكر، الجوازات، الجمارك، تجهيز المسافرين، استقبال الطيارات.");
    }

    private void startShift(Station s) {
        station = s;
        if (s instanceof AircraftStation) ((AircraftStation) s).reset();
        asked = 0;
        correct = 0;
        continueMode = false;
        task = null;
        stationProgress = null;
        stationPrompt = null;
        screen = Screen.STATION;
        stationAudio(s);
        clear();
        addTitle(s.name());
        addBody(s.rule());
        addButton("ابدأ الوردية", this::nextTask);
        addButton("رجوع", this::showStations);
        say(s.name() + ". " + s.rule() + " اضغط ابدأ الوردية.");
    }

    private void buildStationViews() {
        clear();
        addTitle(station.name());
        stationProgress = addBody("");
        stationPrompt = addBody("");
        opt1 = makeButton("");
        opt2 = makeButton("");
        opt3 = makeButton("");
        Button[] opts = new Button[]{opt1, opt2, opt3};
        for (int i = 0; i < opts.length; i++) {
            final int index = i;
            opts[i].setOnClickListener(v -> {
                sfx.play("ui_click");
                if (continueMode) {
                    continueMode = false;
                    nextTask();
                } else {
                    answer(index);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(8);
            root.addView(opts[i], lp);
        }
        addButton("اسمع الطلب تاني", () -> say(task == null ? "" : task.prompt));
        addButton("رجوع", this::showStations);
    }

    private void nextTask() {
        if (asked >= TASKS_PER_SHIFT) { showReport(); return; }
        if (stationProgress == null || stationPrompt == null) buildStationViews();
        task = station.next(rnd);
        asked++;
        continueMode = false;
        setText(stationProgress, "المهمة " + ar(asked) + " من " + ar(TASKS_PER_SHIFT));
        setText(stationPrompt, task.prompt);
        boolean has3 = task.options.length > 2;
        setOption(0, task.options[0], true);
        setOption(1, task.options[1], true);
        setOption(2, has3 ? task.options[2] : "", has3);
        say(task.prompt + " اختار من الأزرار.");
    }

    private void setOption(int index, String text, boolean visible) {
        Button b = index == 0 ? opt1 : index == 1 ? opt2 : opt3;
        if (b == null) return;
        if (!visible) { b.setVisibility(View.GONE); return; }
        b.setVisibility(View.VISIBLE);
        setText(b, text);
    }

    private void setText(TextView v, String text) {
        if (v == null) return;
        v.setText(text);
        v.setContentDescription(text);
    }

    private void answer(int index) {
        boolean ok = index == task.correct;
        String result;
        if (ok) {
            correct++;
            sfx.play(task.okSound == null ? "ui_ok" : task.okSound);
            result = "صح. " + task.okText;
        } else {
            sfx.play(task.badSound == null ? "ui_error" : task.badSound);
            result = "غلط. " + task.badText;
        }
        setText(stationPrompt, task.prompt + " " + result);
        setOption(0, "المهمة اللي بعدها", true);
        setOption(1, "", false);
        setOption(2, "", false);
        continueMode = true;
        say(result);
    }

    private void showReport() {
        screen = Screen.REPORT;
        stopAllAudio();
        prefs.setBestScore(correct);
        clear();
        addTitle("تقرير الوردية");
        addBody("محطة " + station.name());
        addBody("جاوبت " + ar(correct) + " صح من " + ar(asked) + ".");
        addButton("وردية جديدة", () -> startShift(station));
        addButton("محطات تانية", this::showStations);
        addButton("القائمة الرئيسية", this::showMenu);
        say("خلصت الوردية. جاوبت " + ar(correct) + " صح من " + ar(asked) + ".");
    }

    private static final String[] TRAIN_TEXT = new String[]{
            "أهلاً بيك في يورو فلاي. دي محاكاة طيران وشغل مطار، وكل حاجة فيها بالسمع.",
            "عشان توصل لأي حاجة، اسحب صباعك على الشاشة لحد ما تلاقي زرار، وبعدين اضغط عليه مرتين بسرعة.",
            "كل شاشة فيها عنوان فوق وزرار تحت. في أي مهمة تقدر تسمع الطلب تاني من زرار اسمع الطلب تاني.",
            "من الإعدادات تقدر توطّي صوت الطيارات لوحده، وصوت خلفية المطار لوحده، من غير ما تأثر على التاني.",
            "ده محرك طيارة نفّاثة. هتسمعه في محطة استقبال الطيارات.",
            "وده محرك توربوبروب. صوته أغمق وفيه نبض واضح.",
            "وده إعلان مطار. لما تسمعه في المحطة يبقى في مسافر جديد أو تنبيه.",
            "خلص التدريب. اضغط على الشغل في المطار عشان تبدأ أول وردية."
    };

    private static final String[] TRAIN_SOUND = new String[]{
            null, null, null, null, "eng_turbofan", "eng_turboprop", "chime_pa", null
    };

    private void showTraining() {
        screen = Screen.TRAINING;
        stopAllAudio();
        trainingStep = 0;
        renderTraining();
    }

    private void renderTraining() {
        clear();
        addTitle("التدريب");
        addBody("خطوة " + ar(trainingStep + 1) + " من " + ar(TRAIN_TEXT.length));
        addBody(TRAIN_TEXT[trainingStep]);
        final String snd = TRAIN_SOUND[trainingStep];
        if (snd != null) addButton("اسمع الصوت", () -> sfx.play(snd));
        boolean last = trainingStep >= TRAIN_TEXT.length - 1;
        addButton(last ? "الشغل في المطار" : "الخطوة اللي بعدها", () -> {
            if (last) {
                showStations();
            } else {
                trainingStep++;
                renderTraining();
            }
        });
        addButton("رجوع", this::showMenu);
        if (snd != null) sfx.play(snd);
        say(TRAIN_TEXT[trainingStep]);
    }

    // ---------- settings ----------

    private void showSettings() {
        screen = Screen.SETTINGS;
        clear();
        addTitle("الإعدادات");
        addBody("تقدر توطّي أو تعلّي كل صوت لوحده. التغيير بيتحفظ فورًا.");
        addVolumeRow("صوت الطيارات", true);
        addVolumeRow("صوت خلفية المطار", false);
        ttsButton = addButton("", this::toggleInternalSpeech);
        updateTtsLabel(ttsButton);
        addBody("النطق الداخلي مش محتاج تشغله لو التوك باك شغال. شغله بس لو اللعبة ساكتة.");
        addButton("رجوع", this::showMenu);
        say("الإعدادات. صوت الطيارات " + ar(prefs.aircraftVolume()) + "، وصوت خلفية المطار "
                + ar(prefs.ambienceVolume()) + ".");
    }

    private void addVolumeRow(String label, final boolean aircraft) {
        final int value = aircraft ? prefs.aircraftVolume() : prefs.ambienceVolume();
        final TextView display = addBody(label + ": " + ar(value));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        Button down = makeButton("أوطى");
        Button up = makeButton("أعلى");
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMarginEnd(dp(6));
        row.addView(down, lp);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        row.addView(up, lp2);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.bottomMargin = dp(14);
        root.addView(row, rowLp);
        down.setOnClickListener(v -> changeVolume(aircraft, display, label, -10));
        up.setOnClickListener(v -> changeVolume(aircraft, display, label, 10));
    }

    private void changeVolume(boolean aircraft, TextView display, String label, int delta) {
        sfx.play("ui_click");
        int v;
        if (aircraft) {
            v = Math.max(0, Math.min(100, prefs.aircraftVolume() + delta));
            prefs.setAircraftVolume(v);
        } else {
            v = Math.max(0, Math.min(100, prefs.ambienceVolume() + delta));
            prefs.setAmbienceVolume(v);
        }
        sfx.setVolumes(prefs.aircraftVolume(), prefs.ambienceVolume());
        setText(display, label + ": " + ar(v));
        say(label + " " + ar(v));
        if (v <= 0) return;
        if (aircraft) sfx.play("eng_turbofan");
        else sfx.startAmbience();
    }

    private void toggleInternalSpeech() {
        boolean on = !prefs.internalSpeech();
        prefs.setInternalSpeech(on);
        speaker.setForceTts(this, on);
        updateTtsLabel(ttsButton);
        say(on ? "النطق الداخلي اتفتح" : "النطق الداخلي اتقفل");
    }

    private void updateTtsLabel(Button b) {
        if (b == null) return;
        String text = "النطق الداخلي: " + (prefs.internalSpeech() ? "مفتوح" : "مقفول");
        b.setText(text);
        b.setContentDescription(text);
    }

    // ---------- developer ----------

    private void showDev() {
        screen = Screen.DEV;
        clear();
        addTitle("قائمة المطور");
        addBody(getString(R.string.dev_credit));
        addButton("قناة التليجرام", () -> openUrl(TELEGRAM_URL));
        addButton("فحص التحديثات", () -> {
            say("بفتش على تحديث");
            checkForUpdates();
        });
        addBody("الإصدار " + VERSION_NAME + " — رقم البناء " + ar(VERSION_CODE));
        addButton("رجوع", this::showMenu);
        say("قائمة المطور. " + getString(R.string.dev_credit));
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            say("مش لاقي تطبيق يفتح الرابط");
        }
    }

    // ---------- updates ----------

    private void checkForUpdates() {
        Update.check(this, new Update.Listener() {
            @Override
            public void onUpdate(int versionCode, String versionName, String apkUrl, String sha256, String notes) {
                if (isFinishing()) return;
                String message = "في إصدار جديد " + versionName + ".";
                if (notes != null && notes.length() > 0) message = message + "\n" + notes;
                final String url = apkUrl;
                AlertDialog d = new AlertDialog.Builder(MainActivity.this)
                        .setTitle("تحديث جديد")
                        .setMessage(message)
                        .setPositiveButton("تحديث", (dialog, which) -> openUrl(url))
                        .setNegativeButton("لاحقًا", null)
                        .create();
                d.show();
                say("في تحديث جديد للعبة. اضغط تحديث عشان تنزّله.");
            }

            @Override
            public void onNone() {
                if (screen == Screen.DEV) say("مفيش تحديث جديد. انت على آخر إصدار.");
            }

            @Override
            public void onError() {
                if (screen == Screen.DEV) say("مش قادر أفحص التحديثات دلوقتي. جرب تاني لما النت يبقى شغال.");
            }
        });
    }

    // ---------- lifecycle ----------

    @Override
    protected void onPause() {
        super.onPause();
        sfx.pauseAll();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (screen == Screen.STATION) {
            boolean aircraft = station instanceof AircraftStation;
            sfx.resumeAll(!aircraft, aircraft);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        sfx.release();
        speaker.release();
    }

    @Override
    public void onBackPressed() {
        if (screen == Screen.MENU) {
            super.onBackPressed();
        } else {
            showMenu();
        }
    }
}
