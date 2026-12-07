package com.mohamedshaaban.eurofly;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.mohamedshaaban.eurofly.logic.AircraftStation;
import com.mohamedshaaban.eurofly.logic.BaggageStation;
import com.mohamedshaaban.eurofly.logic.BoardingStation;
import com.mohamedshaaban.eurofly.logic.CabinCrewStation;
import com.mohamedshaaban.eurofly.logic.CustomsStation;
import com.mohamedshaaban.eurofly.logic.MaintenanceStation;
import com.mohamedshaaban.eurofly.logic.MedicalStation;
import com.mohamedshaaban.eurofly.logic.PassportStation;
import com.mohamedshaaban.eurofly.logic.Station;
import com.mohamedshaaban.eurofly.logic.Task;
import com.mohamedshaaban.eurofly.logic.TicketsStation;

import java.io.File;
import java.util.Random;

public class MainActivity extends Activity {

    public static final int VERSION_CODE = 4;
    public static final String TELEGRAM_URL = "https://t.me/gaemmedo";

    private static final int TASKS_PER_SHIFT = 12;

    private enum Screen { MENU, ZONES, ZONE, CREW, FLY, TRAINING, SETTINGS, DEV, REPORT, UPDATE }

    private Prefs prefs;
    private Sfx sfx;
    private Speaker speaker;
    private final Random rnd = new Random();
    private final Handler ui = new Handler(Looper.getMainLooper());

    private ScrollView scroll;
    private LinearLayout root;
    private Screen screen = Screen.MENU;

    // airport zones
    private static final String[] ZONE_NAME = {
            "صالة المغادرة", "شبابيك التذاكر", "الجوازات", "الجمارك",
            "بوابة الصعود", "ساحة الطيارة", "استلام الحقائب", "ورشة الصيانة"};
    private static final String[] ZONE_DESC = {
            "الصالة الرئيسية، ومنها تدخل إلى كل المناطق.",
            "هنا تُطبع التذاكر وتُحتسب الحقائب الزائدة.",
            "هنا يُفحص الجواز: الصلاحية ومطابقة الاسم.",
            "هنا تُفحص الحقيبة والممنوعات.",
            "هنا تُفحص بطاقة الصعود والمقعد قبل الركوب.",
            "هنا تُستقبل الطائرة وتُجهَّز قبل الإقلاع.",
            "هنا تُسلَّم الحقائب ويُطابق رقم الحقيبة ببطاقة الاستلام.",
            "هنا تُصان الطائرة: فحص، فك غطاء المحرك، تغيير قطعة، اختبار تشغيل."};
    private int currentZone = 0;

    private final TicketsStation ticketsStation = new TicketsStation();
    private final PassportStation passportStation = new PassportStation();
    private final CustomsStation customsStation = new CustomsStation();
    private final BoardingStation boardingStation = new BoardingStation();
    private final AircraftStation aircraftStation = new AircraftStation();
    private final BaggageStation baggageStation = new BaggageStation();
    private final MaintenanceStation maintenanceStation = new MaintenanceStation();
    private final CabinCrewStation crewStation = new CabinCrewStation();
    private final MedicalStation medicalStation = new MedicalStation();

    // work shift and cabin crew share one task view
    private int taskMode = 0; // 0 = airport work, 1 = cabin crew
    private int crewMode = 0; // 0 = flight service, 1 = medical case
    private int taskNo, correctNo, crewStep;
    private Task task;
    private boolean answered = false;
    private TextView workStatus, workPrompt, flyInfo, downloadInfo;
    private Button ttsButton;
    private Button opt1, opt2, opt3;

    // flight
    private int flightStage = 0; // 0 = before driving, 1 = driving, 2 = landed
    private String destination = "";
    private int distanceKm = 0, altitudeM = 0, lastSpeedBucket = 0, lastHeadingSaid = 90, lastQuarter = 4;
    private double remainingKmD = 0;
    private float speedKmh = 0, headingDeg = 90;
    private boolean engineOn = false, doorsOpen = true, airborne = false, landingPhase = false;
    private boolean driveOn = false, stallWarned = false;
    private DrivePad pad;

    // update
    private String updateUrl = "", updateSha = "", updateName = "";
    private long downloadId = -1;
    private File downloadTarget;
    private boolean downloading = false;
    private int lastPctStep = -1;

    // training
    private int trainingStep = 0;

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
        ui.postDelayed(this::checkForUpdates, 1800);
    }

    // ---------- helpers ----------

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

    private static final String[] ONES = {"صفر", "واحد", "اتنين", "تلاتة", "أربعة", "خمسة",
            "ستة", "سبعة", "تمانية", "تسعة", "عشرة", "حداشر", "اتناشر", "تلاتاشر", "أربعتاشر",
            "خمستاشر", "ستاشر", "سبعتاشر", "تمنتاشر", "تسعتاشر"};
    private static final String[] TENS = {"", "", "عشرين", "تلاتين", "أربعين", "خمسين",
            "ستين", "سبعين", "تمانين", "تسعين"};

    /** 0 to 100 in spoken words, for progress lines. */
    private static String arWords(int n) {
        if (n <= 0) return ONES[0];
        if (n >= 100) return "مية";
        if (n < 20) return ONES[n];
        int t = n / 10, u = n % 10;
        return u == 0 ? TENS[t] : ONES[u] + " و" + TENS[t];
    }

    private void clear() {
        ui.removeCallbacksAndMessages(null);
        root.removeAllViews();
    }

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
            if (action != null) action.run();
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        root.addView(b, lp);
        return b;
    }

    private void setText(TextView v, String text) {
        if (v == null) return;
        v.setText(text);
        v.setContentDescription(text);
    }

    private void say(String text) { speaker.say(text); }

    /** Delay long enough for a spoken line to finish before the next one starts. */
    private int speechDelay(String text) {
        int ms = 800 + text.length() * 55;
        return Math.max(1800, Math.min(8000, ms));
    }

    /** Effects: one sound, one meaning. Missing recordings fall back to a plain cue. */
    private void playEffect(String name) {
        if (name == null) return;
        switch (name) {
            case "seatbelt": sfx.playOr("seatbelt", "door_latch"); break;
            case "interphone": sfx.playOr("interphone", "tower_radio"); break;
            case "hammer_tap": sfx.playOr("hammer_tap", "hammer_metal"); break;
            case "cough": sfx.playOr("cough", null); break;
            case "crew_trolley": sfx.playOr("crew_trolley", "luggage_wheels"); break;
            case "water_pour": sfx.playOr("water_pour", null); break;
            case "cabin_clean": sfx.playOr("cabin_clean", null); break;
            default: sfx.playOr(name, null);
        }
    }
    // ---------- menu ----------

    private void showMenu() {
        screen = Screen.MENU;
        driveOn = false;
        sfx.stopAll();
        clear();
        addTitle("Eurofly AR");
        addBody("محاكاة طيران وعمل مطار بالصوت بالكامل. كل شيء يُنطق، ولا حاجة إلى النظر إلى الشاشة.");
        addButton("العمل في المطار", this::startShift);
        addButton("الرحلات", this::showFlights);
        addButton("دور المضيف الجوي", this::showCrewMenu);
        addButton("التدريب", this::showTraining);
        addButton("الإعدادات", this::showSettings);
        addButton("قائمة المطور", this::showDev);
        say("يورو فلاي. اختر: العمل في المطار، أو الرحلات، أو دور المضيف الجوي، أو التدريب، أو الإعدادات، أو قائمة المطور.");
    }

    // ---------- airport zones ----------

    private void startShift() {
        taskNo = 0;
        correctNo = 0;
        currentZone = 0;
        answered = false;
        task = null;
        taskMode = 0;
        ticketsStation.reset();
        passportStation.reset();
        customsStation.reset();
        boardingStation.reset();
        aircraftStation.reset();
        baggageStation.reset();
        maintenanceStation.reset();
        showZones();
    }

    private Station stationForZone(int z) {
        switch (z) {
            case 1: return ticketsStation;
            case 2: return passportStation;
            case 3: return customsStation;
            case 4: return boardingStation;
            case 5: return aircraftStation;
            case 6: return baggageStation;
            case 7: return maintenanceStation;
            default: return null;
        }
    }

    private void showZones() {
        screen = Screen.ZONES;
        sfx.stopAll();
        sfx.startAmbience("amb_terminal");
        clear();
        addTitle("مناطق المطار");
        addBody("أنت الآن في " + ZONE_NAME[currentZone] + ". المهام المتبقية في الوردية: "
                + ar(Math.max(0, TASKS_PER_SHIFT - taskNo)) + ".");
        for (int i = 0; i < ZONE_NAME.length; i++) {
            final int z = i;
            addButton((i == currentZone ? "أنت هنا: " : "") + ZONE_NAME[i], () -> enterZone(z));
        }
        addButton("إنهاء الوردية", this::finishShift);
        addButton("القائمة الرئيسية", this::showMenu);
        say("مناطق المطار. أنت في " + ZONE_NAME[currentZone] + ". اختر منطقة: " + zonesList() + ".");
    }

    private String zonesList() {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < ZONE_NAME.length; i++) {
            if (i == currentZone) continue;
            if (b.length() > 0) b.append("، ");
            b.append(ZONE_NAME[i]);
        }
        return b.toString();
    }

    private void enterZone(int z) {
        currentZone = z;
        screen = Screen.ZONE;
        answered = false;
        task = null;
        taskMode = 0;
        sfx.stopAll();
        sfx.startAmbience(z == 7 ? "hangar" : "amb_terminal");
        sfx.play("footstep");
        String line = "دخلت " + ZONE_NAME[z] + ". " + ZONE_DESC[z];
        if (stationForZone(z) == null) {
            sfx.play("footstep");
            showZones();
            return;
        }
        clear();
        addTitle(ZONE_NAME[z]);
        workStatus = addBody(ZONE_DESC[z]);
        workPrompt = addBody("");
        opt1 = makeButton("");
        opt2 = makeButton("");
        opt3 = makeButton("");
        addOptionButtons();
        addButton("أنا فين", this::sayWhereAmI);
        addButton("إعادة الطلب", () -> { if (task != null) say(task.prompt); });
        addButton("منطقة أخرى", this::showZones);
        addButton("إنهاء الوردية", this::finishShift);
        say(line);
        ui.postDelayed(this::arriveNext, speechDelay(line) + 500);
    }

    private void addOptionButtons() {
        opt1.setVisibility(View.GONE);
        opt2.setVisibility(View.GONE);
        opt3.setVisibility(View.GONE);
        Button[] opts = new Button[]{opt1, opt2, opt3};
        for (int i = 0; i < opts.length; i++) {
            final int idx = i;
            opts[i].setOnClickListener(v -> {
                if (!answered && task != null) answer(idx);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(8);
            root.addView(opts[i], lp);
        }
    }

    private void showOptions() {
        if (task == null) return;
        opt1.setVisibility(View.VISIBLE);
        setText(opt1, task.options[0]);
        opt2.setVisibility(View.VISIBLE);
        setText(opt2, task.options[1]);
        if (task.options.length > 2 && task.options[2] != null) {
            opt3.setVisibility(View.VISIBLE);
            setText(opt3, task.options[2]);
        } else {
            opt3.setVisibility(View.GONE);
        }
    }

    private void arriveNext() {
        if (screen != Screen.ZONE) return;
        if (taskNo >= TASKS_PER_SHIFT) { finishShift(); return; }
        Station st = stationForZone(currentZone);
        if (st == null) { showZones(); return; }
        task = st.next(rnd);
        taskNo++;
        answered = false;
        setText(workStatus, "المهمة " + ar(taskNo) + " من " + ar(TASKS_PER_SHIFT) + " في " + ZONE_NAME[currentZone]);
        setText(workPrompt, task.prompt);
        showOptions();
        playEffect(task.sceneSound);
        say(task.prompt + " اختر من الأزرار.");
    }

    private void answer(int index) {
        if (task == null) return;
        answered = true;
        boolean ok = index == task.correct;
        if (ok) correctNo++;
        if (task.optionSounds != null && index < task.optionSounds.length) playEffect(task.optionSounds[index]);
        if (ok && task.okSound != null) playEffect(task.okSound);
        String result = ok ? "صحيح. " + task.okText : "خطأ. " + task.badText;
        setText(workPrompt, task.prompt + " " + result);
        opt1.setVisibility(View.GONE);
        opt2.setVisibility(View.GONE);
        opt3.setVisibility(View.GONE);
        say(result);
        Runnable next = taskMode == 0 ? this::arriveNext : this::nextCrewTask;
        ui.postDelayed(next, speechDelay(result) + 700);
    }

    private void sayWhereAmI() {
        String s = "أنت في " + ZONE_NAME[currentZone] + ". " + ZONE_DESC[currentZone];
        if (taskNo < TASKS_PER_SHIFT) s += " باقي " + ar(TASKS_PER_SHIFT - taskNo) + " مهمة في الوردية.";
        say(s);
    }

    private void finishShift() {
        screen = Screen.REPORT;
        driveOn = false;
        sfx.stopAll();
        clear();
        addTitle("تقرير الوردية");
        addBody("أجبت إجابة صحيحة في " + ar(correctNo) + " من " + ar(taskNo) + " مهمة.");
        prefs.setBestScore(correctNo);
        addButton("وردية جديدة", this::startShift);
        addButton("الرحلات", this::showFlights);
        addButton("القائمة الرئيسية", this::showMenu);
        say("انتهت الوردية. أجبت إجابة صحيحة في " + ar(correctNo) + " من " + ar(taskNo) + " مهمة.");
    }

    // ---------- cabin crew ----------

    private void showCrewMenu() {
        screen = Screen.CREW;
        sfx.stopAll();
        clear();
        addTitle("دور المضيف الجوي");
        addBody("اختر سيناريو الخدمة.");
        addButton("خدمة الرحلة: من الباب إلى الهبوط", () -> startCrew(0));
        addButton("حالة طبية في الجو", () -> startCrew(1));
        addButton("رجوع", this::showMenu);
        say("دور المضيف الجوي. اختر: خدمة الرحلة، أو حالة طبية في الجو.");
    }

    private void startCrew(int scenario) {
        crewMode = scenario;
        crewStep = 0;
        taskNo = 0;
        correctNo = 0;
        answered = false;
        task = null;
        taskMode = 1;
        crewStation.reset();
        medicalStation.reset();
        screen = Screen.CREW;
        sfx.stopAll();
        sfx.startCabin();
        String rule = scenario == 0 ? crewStation.rule() : medicalStation.rule();
        clear();
        addTitle(scenario == 0 ? "خدمة الرحلة" : "حالة طبية في الجو");
        addBody(rule);
        addButton("ابدأ", this::nextCrewTask);
        addButton("رجوع", this::showCrewMenu);
        say(rule + " اضغط ابدأ.");
    }

    private void nextCrewTask() {
        Station st = crewMode == 0 ? crewStation : medicalStation;
        if (crewStep >= st.stepCount()) { crewReport(); return; }
        screen = Screen.CREW;
        clear();
        addTitle(crewMode == 0 ? "خدمة الرحلة" : "حالة طبية في الجو");
        workStatus = addBody("الخطوة " + ar(crewStep + 1) + " من " + ar(st.stepCount()));
        workPrompt = addBody("");
        opt1 = makeButton("");
        opt2 = makeButton("");
        opt3 = makeButton("");
        addOptionButtons();
        addButton("إعادة الطلب", () -> { if (task != null) say(task.prompt); });
        addButton("إنهاء الخدمة", this::crewReport);
        task = st.next(rnd);
        crewStep++;
        taskNo++;
        answered = false;
        setText(workPrompt, task.prompt);
        showOptions();
        playEffect(task.sceneSound);
        say(task.prompt + " اختر من الأزرار.");
    }

    private void crewReport() {
        screen = Screen.REPORT;
        sfx.stopAll();
        clear();
        addTitle("تقرير الخدمة");
        addBody("أجبت إجابة صحيحة في " + ar(correctNo) + " من " + ar(taskNo) + " خطوة.");
        addButton("خدمة جديدة", this::showCrewMenu);
        addButton("القائمة الرئيسية", this::showMenu);
        say("انتهت الخدمة. أجبت إجابة صحيحة في " + ar(correctNo) + " من " + ar(taskNo) + " خطوة.");
    }

    // ---------- flights ----------

    private static final String[] DESTINATIONS = {"إسطنبول", "دبي", "باريس", "أسوان", "جدة", "الخرطوم"};
    private static final int[] DISTANCES = {1200, 2400, 3200, 700, 1500, 1800};

    private void showFlights() {
        screen = Screen.FLY;
        flightStage = 0;
        driveOn = false;
        sfx.stopAll();
        clear();
        addTitle("الرحلات");
        addBody("اختر وجهة الرحلة.");
        for (int i = 0; i < DESTINATIONS.length; i++) {
            final int idx = i;
            addButton(DESTINATIONS[i] + " — " + ar(DISTANCES[i]) + " كيلومتر",
                    () -> preflight(DESTINATIONS[idx], DISTANCES[idx]));
        }
        addButton("رجوع", this::showMenu);
        StringBuilder list = new StringBuilder();
        for (int i = 0; i < DESTINATIONS.length; i++) {
            if (i > 0) list.append("، ");
            list.append(DESTINATIONS[i]);
        }
        say("الرحلات. اختر وجهة: " + list + ".");
    }

    private void preflight(String dest, int km) {
        destination = dest;
        distanceKm = km;
        remainingKmD = km;
        speedKmh = 0;
        headingDeg = 90;
        altitudeM = 0;
        engineOn = false;
        doorsOpen = true;
        airborne = false;
        landingPhase = false;
        stallWarned = false;
        driveOn = false;
        lastSpeedBucket = 0;
        lastHeadingSaid = 90;
        lastQuarter = 4;
        flightStage = 0;
        screen = Screen.FLY;
        sfx.stopAll();
        renderFlight();
        say("الرحلة إلى " + dest + ". الطيارة واقفة، والمحرك مطفّي، والأبواب مفتوحة. شغّل المحرك وأغلق الأبواب.");
    }

    private String engineLabel() { return engineOn ? "المحركات: شغالة" : "المحركات: مطفية"; }

    private String doorsLabel() { return doorsOpen ? "الأبواب: مفتوحة" : "الأبواب: مغلقة"; }

    private String flyInfoLine() {
        return "السرعة " + ar(Math.round(speedKmh)) + " كيلومتر في الساعة. الاتجاه "
                + ar(Math.round(headingDeg)) + " درجة. الارتفاع " + ar(altitudeM) + " متر.";
    }

    private void renderFlight() {
        clear();
        if (flightStage == 1) {
            addTitle("الرحلة إلى " + destination);
            flyInfo = addBody(flyInfoLine());
            pad = new DrivePad(this);
            pad.setContentDescription("لوحة السواقة. امسك إصبعك واسحب: لفوق للزيادة، ولتحت للتقليل، ويمين وشمال للاتجاه.");
            pad.setListener(new DrivePad.Listener() {
                public void onSpeedDelta(float kmh) {
                    speedKmh = Math.max(0, Math.min(900, speedKmh + kmh));
                    setText(flyInfo, flyInfoLine());
                }
                public void onHeadingDelta(float deg) {
                    headingDeg = headingDeg + deg;
                    while (headingDeg < 0) headingDeg += 360;
                    while (headingDeg >= 360) headingDeg -= 360;
                    setText(flyInfo, flyInfoLine());
                }
                public void onRelease() { }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(300));
            lp.bottomMargin = dp(10);
            root.addView(pad, lp);
            addButton("الحالة", this::sayStatus);
            addButton(engineLabel(), this::toggleEngine);
            addButton(doorsLabel(), this::toggleDoors);
            addButton("إلغاء الرحلة", this::showFlights);
            if (driveOn) startDriveTick();
            return;
        }
        if (flightStage == 2) {
            addTitle("وصلت إلى " + destination);
            addBody("هبطت بنجاح. المحرك مطفّي. افتح الأبواب ثم انزل.");
            addButton(engineLabel(), this::toggleEngine);
            addButton(doorsLabel(), this::toggleDoors);
            addButton("النزول من الطيارة", this::leaveAircraft);
            addButton("رحلة جديدة", this::showFlights);
            addButton("القائمة الرئيسية", this::showMenu);
            return;
        }
        addTitle("الرحلة إلى " + destination);
        addBody("الطيارة واقفة. " + engineLabel() + "، و" + doorsLabel() + ". شغّل المحرك وأغلق الأبواب قبل السواقة.");
        addButton(engineLabel(), this::toggleEngine);
        addButton(doorsLabel(), this::toggleDoors);
        addButton("بدء السواقة", this::startDrive);
        addButton("الحالة", this::sayStatus);
        addButton("رجوع", this::showFlights);
    }

    private void toggleEngine() {
        if (engineOn) {
            engineOn = false;
            sfx.stopEngine();
            say("المحرك مطفّي.");
        } else {
            engineOn = true;
            sfx.play("eng_spoolup");
            sfx.startEngine("eng_turbofan");
            sfx.setEnginePitch(0.7f + Math.min(1f, speedKmh / 900f) * 0.9f);
            say("المحرك شغال.");
        }
        renderFlight();
    }

    private void toggleDoors() {
        doorsOpen = !doorsOpen;
        sfx.play("door_latch");
        say(doorsOpen ? "الأبواب مفتوحة." : "الأبواب مغلقة.");
        renderFlight();
    }

    private void startDrive() {
        if (doorsOpen) { say("الأبواب مفتوحة. أغلق الأبواب أولًا."); return; }
        if (!engineOn) { say("المحرك مطفّي. شغّل المحرك أولًا."); return; }
        flightStage = 1;
        driveOn = true;
        screen = Screen.FLY;
        renderFlight();
        say("امسك إصبعك على اللوحة واسحب لفوق للزيادة، ولتحت للتقليل، ويمين وشمال للاتجاه. مع قارئ الشاشة: اضغط مرتين مع الاستمرار ثم اسحب.");
    }

    private void startDriveTick() {
        ui.removeCallbacksAndMessages(null);
        ui.postDelayed(this::driveTick, 250);
    }

    private void driveTick() {
        if (!driveOn || screen != Screen.FLY || flightStage != 1) return;

        if (!engineOn) speedKmh = Math.max(0, speedKmh - 8);
        else speedKmh = Math.max(0, speedKmh - 1.2f);

        if (!airborne && speedKmh >= 240) {
            airborne = true;
            say("السرعة كافية. ارفع العجلات. أنت في الجو.");
        }

        if (airborne) {
            int target = landingPhase ? 0 : (int) Math.min(10000, Math.max(0, (speedKmh - 200) * 14));
            if (altitudeM < target) altitudeM = Math.min(target, altitudeM + 350);
            else if (altitudeM > target) altitudeM = Math.max(target, altitudeM - (landingPhase ? 300 : 450));
            if (!stallWarned && speedKmh < 180) {
                stallWarned = true;
                say("السرعة منخفضة. زوّد السرعة.");
            }
            if (speedKmh >= 220) stallWarned = false;
        }

        if (!landingPhase) {
            remainingKmD -= speedKmh * 0.0042;
            int q = (int) Math.ceil((remainingKmD / Math.max(1, distanceKm)) * 4);
            if (q < lastQuarter && q >= 1) {
                lastQuarter = q;
                say(q == 3 ? "باقي تلات أرباع الطريق." : q == 2 ? "باقي نص الطريق." : "باقي ربع الطريق.");
            }
            if (remainingKmD <= 0) {
                remainingKmD = 0;
                landingPhase = true;
                lastQuarter = 0;
                stallWarned = false;
                say("وصلت إلى نطاق المطار. قلّل السرعة لتبدأ الهبوط تحت سرعة مية وتمانين.");
            }
        } else if (altitudeM <= 0 && speedKmh < 260) {
            landed();
            return;
        } else if (landingPhase && altitudeM <= 0 && speedKmh >= 260 && !stallWarned) {
            stallWarned = true;
            say("قلّل السرعة للهبوط.");
        }

        sfx.setEnginePitch(0.7f + Math.min(1f, speedKmh / 900f) * 0.9f);
        sfx.setWind(Math.min(1f, speedKmh / 900f));

        int bucket = (int) (speedKmh / 100);
        if (bucket != lastSpeedBucket && bucket >= 1) {
            lastSpeedBucket = bucket;
            say("السرعة " + ar(bucket * 100));
        }
        float diff = Math.abs(headingDeg - lastHeadingSaid);
        if (diff > 180) diff = 360 - diff;
        if (diff >= 15) {
            lastHeadingSaid = Math.round(headingDeg);
            say("الاتجاه " + ar(Math.round(headingDeg)) + " درجة.");
        }

        setText(flyInfo, flyInfoLine());
        ui.postDelayed(this::driveTick, 250);
    }

    private void sayStatus() {
        String s = "السرعة " + ar(Math.round(speedKmh)) + " كيلومتر في الساعة. "
                + "الارتفاع " + ar(altitudeM) + " متر. "
                + "الاتجاه " + ar(Math.round(headingDeg)) + " درجة. "
                + (engineOn ? "المحرك شغال. " : "المحرك مطفّي. ")
                + (doorsOpen ? "الأبواب مفتوحة. " : "الأبواب مغلقة. ");
        if (flightStage == 1) s += "باقي " + ar((int) Math.max(0, remainingKmD)) + " كيلومتر.";
        say(s);
    }

    private void landed() {
        driveOn = false;
        flightStage = 2;
        engineOn = false;
        sfx.stopEngine();
        sfx.stopWind();
        sfx.setEnginePitch(1f);
        sfx.play("touchdown");
        renderFlight();
        say("وصلت إلى " + destination + ". المحرك مطفّي. افتح الأبواب ثم انزل.");
    }

    private void leaveAircraft() {
        if (engineOn) { say("أطفئ المحرك أولًا قبل النزول."); return; }
        if (!doorsOpen) { say("افتح الأبواب أولًا قبل النزول."); return; }
        sfx.play("door_latch");
        say("نزلت من الطيارة. المحرك مطفّي والأبواب مفتوحة.");
        ui.postDelayed(this::showZones, 2400);
    }

    // ---------- training ----------

    private static final String[] TRAIN_TEXT = new String[]{
            "أهلًا بك في يورو فلاي. هذه محاكاة طيران وعمل مطار، وكل شيء فيها بالصوت.",
            "للوصول إلى أي زر، اسحب إصبعك على الشاشة حتى تسمعه، ثم اضغط عليه مرتين بسرعة.",
            "في أي مهمة يمكنك إعادة سماع الطلب من زر إعادة الطلب.",
            "المطار مقسّم إلى مناطق: صالة المغادرة، شبابيك التذاكر، الجوازات، الجمارك، بوابة الصعود، ساحة الطيارة، استلام الحقائب، وورشة الصيانة.",
            "أول ما تدخل منطقة تسمع اسمها، وزر أنا فين يقول لك المكان وإيه المتاح فيه.",
            "في الرحلات: شغّل المحرك وأغلق الأبواب، ثم امسك إصبعك على لوحة السواقة واسحب لفوق للزيادة، ولتحت للتقليل، ويمين وشمال للاتجاه.",
            "صوت المحرك يعلو مع السرعة، وصوت الهواء يزيد معها، فتحس بالسرعة من غير ما تبص.",
            "زر الحالة يقول لك السرعة والارتفاع والاتجاه وحالة المحرك والأبواب.",
            "في دور المضيف الجوي: استقبال، أحزمة، خدمة، حالة طبية، وإعلان هبوط.",
            "انتهى التدريب. اضغط العمل في المطار لبدء أول وردية."
    };

    private void showTraining() {
        screen = Screen.TRAINING;
        sfx.stopAll();
        trainingStep = 0;
        renderTraining();
    }

    private void renderTraining() {
        clear();
        addTitle("التدريب");
        addBody("الخطوة " + ar(trainingStep + 1) + " من " + ar(TRAIN_TEXT.length));
        addBody(TRAIN_TEXT[trainingStep]);
        boolean last = trainingStep >= TRAIN_TEXT.length - 1;
        addButton(last ? "العمل في المطار" : "الخطوة التالية", () -> {
            if (last) {
                startShift();
            } else {
                trainingStep++;
                renderTraining();
            }
        });
        addButton("رجوع", this::showMenu);
        say(TRAIN_TEXT[trainingStep]);
    }

    // ---------- settings ----------

    private void showSettings() {
        screen = Screen.SETTINGS;
        clear();
        addTitle("الإعدادات");
        addBody("كل صوت له مستوى مستقل، ويُحفظ فورًا.");
        addVolumeRow("صوت المحركات", true);
        addVolumeRow("صوت خلفية المطار", false);
        ttsButton = addButton("", this::toggleInternalSpeech);
        updateTtsLabel(ttsButton);
        addBody("النطق الداخلي لا يلزم مع قارئ الشاشة. شغّله فقط لو كانت اللعبة صامتة عندك.");
        addButton("رجوع", this::showMenu);
        say("الإعدادات. صوت المحركات " + ar(prefs.aircraftVolume()) + "، وصوت خلفية المطار "
                + ar(prefs.ambienceVolume()) + ".");
    }

    private void addVolumeRow(String label, final boolean aircraft) {
        final int value = aircraft ? prefs.aircraftVolume() : prefs.ambienceVolume();
        final TextView display = addBody(label + ": " + ar(value));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        Button down = makeButton("خفض");
        Button up = makeButton("رفع");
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
        if (aircraft) sfx.play("eng_spoolup");
        else sfx.startAmbience("amb_terminal");
    }

    private void toggleInternalSpeech() {
        boolean on = !prefs.internalSpeech();
        prefs.setInternalSpeech(on);
        speaker.setForceTts(this, on);
        updateTtsLabel(ttsButton);
        say(on ? "تم تشغيل النطق الداخلي" : "تم إيقاف النطق الداخلي");
    }

    private void updateTtsLabel(Button b) {
        if (b == null) return;
        String text = "النطق الداخلي: " + (prefs.internalSpeech() ? "مشغّل" : "متوقف");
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
            say("جارٍ فحص التحديثات.");
            checkForUpdates();
        });
        addBody("المؤثرات الصوتية من Freesound بترخيص CC0");
        addButton("رجوع", this::showMenu);
        say("قائمة المطور. " + getString(R.string.dev_credit));
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            say("لا يوجد تطبيق يفتح هذا الرابط.");
        }
    }

    // ---------- in-game update ----------

    private void checkForUpdates() {
        Update.check(this, new Update.Listener() {
            @Override
            public void onUpdate(int versionCode, String versionName, String apkUrl, String sha256, String notes) {
                if (isFinishing()) return;
                showUpdate(versionName, apkUrl, sha256, notes);
            }

            @Override
            public void onNone() {
                if (screen == Screen.DEV) say("لا يوجد تحديث جديد. أنت على آخر إصدار.");
            }

            @Override
            public void onError() {
                if (screen == Screen.DEV) say("تعذر فحص التحديثات الآن. أعد المحاولة عند توفر الإنترنت.");
            }
        });
    }

    private void showUpdate(String versionName, String apkUrl, String sha256, String notes) {
        if (apkUrl == null || apkUrl.length() == 0) return;
        screen = Screen.UPDATE;
        updateUrl = apkUrl;
        updateSha = sha256 == null ? "" : sha256;
        updateName = versionName == null || versionName.length() == 0 ? "new" : versionName;
        clear();
        addTitle("تحديث جديد");
        addBody(notes == null || notes.length() == 0 ? "يوجد إصدار جديد من اللعبة." : notes);
        addButton("تنزيل التحديث", this::startDownload);
        addButton("لاحقًا", this::showMenu);
        say("يوجد تحديث جديد. اضغط تنزيل التحديث.");
    }

    private void startDownload() {
        File target = UpdateDownloader.targetFile(this, updateName);
        long id = UpdateDownloader.enqueue(this, updateUrl, target);
        if (id < 0) {
            say("تعذر بدء التنزيل. حاول مرة أخرى.");
            return;
        }
        downloadId = id;
        downloadTarget = target;
        downloading = true;
        lastPctStep = -1;
        clear();
        addTitle("تنزيل التحديث");
        downloadInfo = addBody("جاري التنزيل.");
        addButton("إلغاء", () -> {
            downloading = false;
            showMenu();
        });
        say("جاري التنزيل.");
        ui.postDelayed(this::pollDownload, 800);
    }

    private void pollDownload() {
        if (!downloading) return;
        UpdateDownloader.Status s = UpdateDownloader.poll(this, downloadId, downloadTarget);
        if (s.failed) {
            downloading = false;
            setText(downloadInfo, "تعذر التنزيل. جرّب تاني.");
            addButton("رجوع", this::showMenu);
            say("تعذر تنزيل التحديث. جرّب تاني لما يكون الإنترنت كويس.");
            return;
        }
        if (s.done) {
            downloading = false;
            setText(downloadInfo, "تم التنزيل. جاري التحقق ثم التثبيت.");
            say("تم التنزيل. جاري التثبيت.");
            verifyAndInstall();
            return;
        }
        if (s.percent >= 0) {
            setText(downloadInfo, "جاري التنزيل، " + arWords(s.percent) + " بالمية.");
            int step = s.percent / 25;
            if (step > lastPctStep) {
                lastPctStep = step;
                say("جاري التنزيل، " + arWords(s.percent) + " بالمية.");
            }
        }
        ui.postDelayed(this::pollDownload, 900);
    }

    private void verifyAndInstall() {
        final File f = downloadTarget;
        final String sha = updateSha;
        new Thread(() -> {
            final boolean ok = UpdateDownloader.verify(f, sha);
            runOnUiThread(() -> {
                if (!ok) {
                    setText(downloadInfo, "الملف المنزّل لا يطابق التحديث. لم يتم التثبيت.");
                    say("الملف المنزّل لا يطابق التحديث. لم يتم التثبيت.");
                    addButton("رجوع", this::showMenu);
                    return;
                }
                installApk(f);
            });
        }).start();
    }

    private void installApk(File f) {
        if (Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
            say("الجهاز مش مسموح له بالتثبيت من برامج تانية. افتح الإعدادات واسمح للتطبيق، وبعدها اضغط تنزيل التحديث تاني.");
            addButton("فتح إعدادات التثبيت", this::openInstallSettings);
            addButton("رجوع", this::showMenu);
            return;
        }
        try {
            Uri uri = ApkProvider.uriFor(this, f);
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(uri, ApkProvider.MIME);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            say("افتح شاشة التثبيت وكمّل.");
        } catch (Exception e) {
            say("تعذر فتح المثبّت. جرّب تاني.");
        }
    }

    private void openInstallSettings() {
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + getPackageName())));
            } else {
                startActivity(new Intent(Settings.ACTION_SECURITY_SETTINGS));
            }
        } catch (Exception e) {
            say("لم أجد شاشة الإعدادات على هذا الجهاز.");
        }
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
        sfx.resumeAll();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        ui.removeCallbacksAndMessages(null);
        sfx.release();
        speaker.release();
    }

    @Override
    public void onBackPressed() {
        if (screen == Screen.MENU) {
            super.onBackPressed();
        } else {
            driveOn = false;
            showMenu();
        }
    }
}
