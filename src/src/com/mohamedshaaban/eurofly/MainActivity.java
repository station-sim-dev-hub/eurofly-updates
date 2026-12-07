package com.mohamedshaaban.eurofly;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.MotionEvent;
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

import java.util.ArrayList;
import java.util.Random;

public class MainActivity extends Activity {

    public static final int VERSION_CODE = 3;
    public static final String TELEGRAM_URL = "https://t.me/gaemmedo";

    private static final int TASKS_PER_SHIFT = 12;

    private enum Screen { MENU, WORK, FLIGHT, TRAINING, SETTINGS, DEV, REPORT }

    private Prefs prefs;
    private Sfx sfx;
    private Speaker speaker;
    private final Random rnd = new Random();
    private final Handler ui = new Handler(Looper.getMainLooper());

    private ScrollView scroll;
    private LinearLayout root;
    private Screen screen = Screen.MENU;

    // work shift
    private final Station[] stations = new Station[]{
            new TicketsStation(), new PassportStation(), new CustomsStation(),
            new BoardingStation(), new AircraftStation()};
    private int stationIndex = 0;
    private Station station;
    private Task task;
    private int taskNo, correctNo;
    private boolean answered = false;

    private TextView workStatus, workPrompt;
    private Button opt1, opt2, opt3;
    private Button ttsButton;

    // flight
    private int flightPhase = 0;
    private String destination = "";
    private int distanceKm = 0, remainingKm = 0, altitudeM = 0, flightScore = 0;
    private boolean checklistFuel, checklistDoors, checklistEngines, weatherHandled;
    private boolean climbing = false, descending = false;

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
        ui.postDelayed(this::checkForUpdates, 1500);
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
            sfx.play("ui_click");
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
        int ms = 1800 + text.length() * 85;
        return Math.max(2500, Math.min(14000, ms));
    }

    // ---------- menu ----------

    private void showMenu() {
        screen = Screen.MENU;
        sfx.stopAll();
        clear();
        addTitle("Eurofly AR");
        addBody("محاكاة طيران وعمل مطار بالصوت بالكامل. كل شيء يُنطق، ولا حاجة إلى النظر إلى الشاشة.");
        addButton("بدء العمل في المطار", this::showWork);
        addButton("الرحلات", this::showFlights);
        addButton("التدريب", this::showTraining);
        addButton("الإعدادات", this::showSettings);
        addButton("قائمة المطور", this::showDev);
        say("يورو فلاي. اختر: بدء العمل في المطار، أو الرحلات، أو التدريب، أو الإعدادات، أو قائمة المطور.");
    }

    // ---------- work shift: work arrives on its own ----------

    private void showWork() {
        screen = Screen.WORK;
        taskNo = 0;
        correctNo = 0;
        stationIndex = 0;
        answered = false;
        clear();
        addTitle("العمل في المطار");
        addBody("المسافرون والطائرات يصلون تلقائيًا. استمع إلى التنبيه، ثم إلى الطلب، ثم اختر الإجراء الصحيح.");
        addButton("بدء العمل", this::beginShift);
        addButton("رجوع", this::showMenu);
        say("العمل في المطار. المسافرون يصلون تلقائيًا. اضغط بدء العمل.");
    }

    private void beginShift() {
        screen = Screen.WORK;
        taskNo = 0;
        correctNo = 0;
        stationIndex = 0;
        answered = false;
        buildWorkViews();
        setText(workStatus, "جارٍ انتظار أول مسافر.");
        setText(workPrompt, "");
        opt1.setVisibility(View.GONE);
        opt2.setVisibility(View.GONE);
        opt3.setVisibility(View.GONE);
        say("بدأ العمل. انتظر وصول أول مسافر.");
        ui.postDelayed(this::arriveNext, 2500);
    }

    private void buildWorkViews() {
        clear();
        addTitle("العمل في المطار");
        workStatus = addBody("");
        workPrompt = addBody("");
        opt1 = makeButton("");
        opt2 = makeButton("");
        opt3 = makeButton("");
        Button[] opts = new Button[]{opt1, opt2, opt3};
        for (int i = 0; i < opts.length; i++) {
            final int index = i;
            opts[i].setOnClickListener(v -> {
                sfx.play("ui_click");
                if (!answered) answer(index);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(8);
            root.addView(opts[i], lp);
        }
        addButton("إعادة الطلب", () -> {
            if (task != null) say(task.prompt);
        });
        addButton("إنهاء العمل", this::finishShift);
    }

    private void arriveNext() {
        if (screen != Screen.WORK) return;
        if (taskNo >= TASKS_PER_SHIFT) { finishShift(); return; }
        if (workStatus == null || workPrompt == null) buildWorkViews();
        answered = false;
        station = stations[stationIndex % stations.length];
        stationIndex++;
        if (station instanceof AircraftStation) ((AircraftStation) station).reset();
        task = station.next(rnd);
        taskNo++;

        setText(workStatus, "المهمة " + ar(taskNo) + " من " + ar(TASKS_PER_SHIFT) + " — محطة " + station.name());
        setText(workPrompt, task.prompt);
        opt1.setVisibility(View.VISIBLE);
        opt2.setVisibility(View.VISIBLE);
        opt3.setVisibility(View.VISIBLE);
        setText(opt1, task.options[0]);
        setText(opt2, task.options[1]);
        setText(opt3, task.options.length > 2 ? task.options[2] : "");

        if (station instanceof AircraftStation) {
            sfx.play("door_latch");
            sfx.startEngine("eng_turbofan");
        } else if (station instanceof BoardingStation) {
            sfx.play("bus");
            sfx.startAmbience("amb_terminal");
        } else {
            sfx.play("chime_pa");
            sfx.startAmbience("amb_terminal");
        }
        String line = "محطة " + station.name() + ". " + task.prompt + " اختر من الأزرار.";
        say(line);
    }

    private void answer(int index) {
        answered = true;
        boolean ok = index == task.correct;
        String result;
        if (ok) {
            correctNo++;
            sfx.play(task.okSound == null ? "ui_ok" : task.okSound);
            result = "إجابة صحيحة. " + task.okText;
        } else {
            sfx.play(task.badSound == null ? "ui_error" : task.badSound);
            result = "إجابة خاطئة. " + task.badText;
        }
        setText(workPrompt, task.prompt + " " + result);
        opt1.setVisibility(View.GONE);
        opt2.setVisibility(View.GONE);
        opt3.setVisibility(View.GONE);
        say(result);
        ui.postDelayed(this::arriveNext, speechDelay(result) + 900);
    }

    private void finishShift() {
        screen = Screen.REPORT;
        sfx.stopAll();
        clear();
        addTitle("تقرير العمل");
        addBody("أجبت إجابة صحيحة في " + ar(correctNo) + " من " + ar(taskNo) + " مهمة.");
        prefs.setBestScore(correctNo);
        addButton("عمل جديد", this::showWork);
        addButton("الرحلات", this::showFlights);
        addButton("القائمة الرئيسية", this::showMenu);
        say("انتهى العمل. أجبت إجابة صحيحة في " + ar(correctNo) + " من " + ar(taskNo) + " مهمة.");
    }

    // ---------- flights ----------

    private static final String[] DESTINATIONS = {"إسطنبول", "دبي", "باريس", "أسوان", "جدة", "الخرطوم"};
    private static final int[] DISTANCES = {1200, 2400, 3200, 700, 1500, 1800};

    private void showFlights() {
        screen = Screen.FLIGHT;
        sfx.stopAll();
        flightPhase = 0;
        clear();
        addTitle("الرحلات");
        addBody("اختر وجهة الرحلة.");
        for (int i = 0; i < DESTINATIONS.length; i++) {
            final int idx = i;
            addButton(DESTINATIONS[i] + " — " + ar(DISTANCES[i]) + " كيلومتر",
                    () -> startFlight(DESTINATIONS[idx], DISTANCES[idx]));
        }
        addButton("رجوع", this::showMenu);
        say("الرحلات. اختر وجهة: " + String.join("، ", DESTINATIONS) + ".");
    }

    private void startFlight(String dest, int km) {
        destination = dest;
        distanceKm = km;
        remainingKm = km;
        altitudeM = 0;
        flightScore = 0;
        checklistFuel = false;
        checklistDoors = false;
        checklistEngines = false;
        weatherHandled = false;
        flightPhase = 1;
        showChecklist();
    }

    private void showChecklist() {
        clear();
        addTitle("الرحلة إلى " + destination);
        addBody("قائمة الفحص قبل الإقلاع. نفّذ الخطوات الثلاث كلها.");
        Button fuel = addButton(checkLabel("فحص الوقود", checklistFuel), () -> {
            checklistFuel = true;
            sfx.play("fuel_truck");
            say("تم فحص الوقود.");
            showChecklist();
        });
        Button doors = addButton(checkLabel("إغلاق الأبواب", checklistDoors), () -> {
            checklistDoors = true;
            sfx.play("door_latch");
            say("تم إغلاق الأبواب.");
            showChecklist();
        });
        Button engines = addButton(checkLabel("تشغيل المحركات", checklistEngines), () -> {
            checklistEngines = true;
            sfx.play("eng_spoolup");
            sfx.startEngine("eng_turbofan");
            say("تم تشغيل المحركات.");
            showChecklist();
        });
        if (checklistFuel && checklistDoors && checklistEngines) {
            addButton("الانتقال إلى الإقلاع", this::showTakeoff);
            say("اكتملت قائمة الفحص. اضغط الانتقال إلى الإقلاع.");
        } else {
            say("قائمة الفحص: فحص الوقود، إغلاق الأبواب، تشغيل المحركات.");
        }
        addButton("إلغاء الرحلة", this::showFlights);
    }

    private String checkLabel(String label, boolean done) {
        return done ? "تم: " + label : label;
    }

    private void showTakeoff() {
        flightPhase = 2;
        clear();
        addTitle("الإقلاع من المطار");
        addBody("اضغط مطولًا على الزر حتى تسمع صوت المحركات، ثم ارفع العجلات.");
        Button hold = makeButton("اضغط مطولًا للإقلاع");
        hold.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                ui.postDelayed(this::releaseBrakes, 1200);
            }
            return false;
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        root.addView(hold, lp);
        addButton("رجوع", this::showFlights);
        say("اضغط مطولًا على زر الإقلاع.");
    }

    private void releaseBrakes() {
        if (screen != Screen.FLIGHT) return;
        sfx.play("eng_spoolup");
        sfx.startEngine("eng_turbofan");
        say("السرعة مئة. السرعة مئة وأربعون. ارفع العجلات.");
        ui.postDelayed(this::showGearUp, 4500);
    }

    private void showGearUp() {
        if (screen != Screen.FLIGHT) return;
        clear();
        addTitle("الإقلاع");
        addBody("أنت في الجو. ارفع العجلات ثم ابدأ الصعود.");
        addButton("رفع العجلات", () -> {
            sfx.play("gate_ok");
            say("تم رفع العجلات.");
            ui.postDelayed(this::showClimb, 2500);
        });
        say("ارفع العجلات.");
    }

    private void showClimb() {
        flightPhase = 3;
        clear();
        addTitle("الصعود");
        addBody("اضغط مطولًا على الزر للصعود. اترك الزر عند عشرة آلاف متر.");
        final TextView altView = addBody("الارتفاع الحالي: " + ar(altitudeM) + " متر");
        Button hold = makeButton("اضغط مطولًا للصعود");
        hold.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                climbing = true;
                startClimbTicks(altView);
            } else if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                climbing = false;
            }
            return false;
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        root.addView(hold, lp);
        addButton("متابعة إلى الطيران", () -> {
            climbing = false;
            if (altitudeM < 3000) {
                say("الارتفاع منخفض. اصعد أكثر قبل المتابعة.");
                return;
            }
            showCruise();
        });
        say("اضغط مطولًا للصعود.");
    }

    private void startClimbTicks(final TextView altView) {
        ui.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (!climbing || screen != Screen.FLIGHT) return;
                altitudeM += 500;
                setText(altView, "الارتفاع الحالي: " + ar(altitudeM) + " متر");
                if (altitudeM % 2000 == 0) say("الارتفاع " + ar(altitudeM) + " متر.");
                if (altitudeM >= 10000) {
                    climbing = false;
                    say("وصلت إلى عشرة آلاف متر. اترك الزر وابدأ الطيران.");
                    return;
                }
                ui.postDelayed(this, 700);
            }
        }, 700);
    }

    private void showCruise() {
        flightPhase = 4;
        sfx.startCabin();
        clear();
        addTitle("الطيران إلى " + destination);
        final TextView info = addBody("الارتفاع: " + ar(altitudeM) + " متر. المتبقي: " + ar(remainingKm) + " كيلومتر.");
        addBody("ستسمع تحديثًا كل فترة. عند الاضطراب اختر الصعود.");
        addButton("متابعة", () -> ui.postDelayed(this::cruiseTick, 500));
        say("بدأ الطيران إلى " + destination + ". المتبقي " + ar(remainingKm) + " كيلومتر.");
    }

    private void cruiseTick() {
        if (screen != Screen.FLIGHT || flightPhase != 4) return;
        remainingKm -= Math.max(50, distanceKm / 12);
        if (remainingKm <= 0) { showLanding(); return; }
        say("الارتفاع " + ar(altitudeM) + " متر. المتبقي " + ar(remainingKm) + " كيلومتر.");
        if (!weatherHandled && remainingKm < distanceKm * 6 / 10) {
            weatherHandled = true;
            ui.postDelayed(this::weatherEvent, 1500);
            return;
        }
        ui.postDelayed(this::cruiseTick, 9000);
    }

    private void weatherEvent() {
        if (screen != Screen.FLIGHT) return;
        sfx.play("tower_radio");
        clear();
        addTitle("اضطراب جوي");
        addBody("هناك اضطراب أمام الطائرة. ماذا تفعل؟");
        addButton("الصعود ألف متر", () -> {
            altitudeM += 1000;
            flightScore++;
            sfx.play("ui_ok");
            say("قرار صحيح. صعدت ألف متر وتجاوزت الاضطراب.");
            ui.postDelayed(this::showCruise, 3500);
        });
        addButton("الاستمرار على الارتفاع نفسه", () -> {
            sfx.play("ui_error");
            say("قرار خاطئ. الطائرة اهتزت بقوة، وكان يجب الصعود.");
            ui.postDelayed(this::showCruise, 3500);
        });
        say("اضطراب جوي أمام الطائرة. اختر: الصعود ألف متر، أو الاستمرار على الارتفاع نفسه.");
    }

    private void showLanding() {
        flightPhase = 5;
        sfx.stopCabin();
        clear();
        addTitle("الهبوط في " + destination);
        addBody("اضغط مطولًا على الزر للهبوط تدريجيًا.");
        final TextView altView = addBody("الارتفاع الحالي: " + ar(altitudeM) + " متر");
        Button hold = makeButton("اضغط مطولًا للهبوط");
        hold.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                descending = true;
                startLandingTicks(altView);
            } else if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                descending = false;
            }
            return false;
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        root.addView(hold, lp);
        addButton("رجوع", this::showFlights);
        say("الهبوط في " + destination + ". اضغط مطولًا للهبوط.");
    }

    private void startLandingTicks(final TextView altView) {
        ui.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (!descending || screen != Screen.FLIGHT) return;
                altitudeM -= 500;
                if (altitudeM < 0) altitudeM = 0;
                setText(altView, "الارتفاع الحالي: " + ar(altitudeM) + " متر");
                if (altitudeM % 2000 == 0 && altitudeM > 0) say("الارتفاع " + ar(altitudeM) + " متر.");
                if (altitudeM <= 0) {
                    descending = false;
                    landed();
                    return;
                }
                ui.postDelayed(this, 700);
            }
        }, 700);
    }

    private void landed() {
        flightPhase = 6;
        sfx.stopEngine();
        sfx.play("touchdown");
        clear();
        addTitle("وصلت إلى " + destination);
        addBody("تم الهبوط بنجاح. مدة الرحلة كانت " + ar(distanceKm) + " كيلومتر.");
        addBody("قرارات صحيحة في الجو: " + ar(flightScore) + ".");
        addButton("رحلة جديدة", this::showFlights);
        addButton("القائمة الرئيسية", this::showMenu);
        say("وصلت إلى " + destination + ". تم الهبوط بنجاح.");
    }

    // ---------- training ----------

    private static final String[] TRAIN_TEXT = new String[]{
            "أهلًا بك في يورو فلاي. هذه محاكاة طيران وعمل مطار، وكل شيء فيها بالصوت.",
            "للوصول إلى أي زر، اسحب إصبعك على الشاشة حتى تسمعه، ثم اضغط عليه مرتين بسرعة.",
            "في أي مهمة يمكنك إعادة سماع الطلب من زر إعادة الطلب.",
            "من الإعدادات يمكنك خفض صوت المحركات وحده، وخفض صوت خلفية المطار وحده.",
            "هذا محرك طائرة نفاثة. ستسمعه في محطة استقبال الطائرات.",
            "وهذا محرك توربيني مروحي. صوته أعمق وفيه نبض واضح.",
            "وهذا إعلان مطار. عند سماعه في المحطة يصل مسافر جديد أو تنبيه.",
            "انتهى التدريب. اضغط على العمل في المطار لبدء أول وردية."
    };

    private static final String[] TRAIN_SOUND = new String[]{
            null, null, null, null, "eng_turbofan", "eng_turboprop", "chime_pa", null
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
        final String snd = TRAIN_SOUND[trainingStep];
        if (snd != null) addButton("اسمع الصوت", () -> sfx.play(snd));
        boolean last = trainingStep >= TRAIN_TEXT.length - 1;
        addButton(last ? "العمل في المطار" : "الخطوة التالية", () -> {
            if (last) {
                showWork();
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
        addBody("يمكنك خفض أو رفع كل صوت على حدة. يُحفظ التغيير فورًا.");
        addVolumeRow("صوت المحركات", true);
        addVolumeRow("صوت خلفية المطار", false);
        ttsButton = addButton("", this::toggleInternalSpeech);
        updateTtsLabel(ttsButton);
        addBody("النطق الداخلي لا يلزم تشغيله إذا كان قارئ الشاشة يعمل. شغّله فقط إذا كانت اللعبة صامتة.");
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

    // ---------- updates ----------

    private void checkForUpdates() {
        Update.check(this, new Update.Listener() {
            @Override
            public void onUpdate(int versionCode, String versionName, String apkUrl, String sha256, String notes) {
                if (isFinishing()) return;
                String message = notes == null || notes.length() == 0 ? "يوجد تحديث جديد." : notes;
                final String url = apkUrl;
                AlertDialog d = new AlertDialog.Builder(MainActivity.this)
                        .setTitle("تحديث جديد")
                        .setMessage(message)
                        .setPositiveButton("تحديث", (dialog, which) -> openUrl(url))
                        .setNegativeButton("لاحقًا", null)
                        .create();
                d.show();
                say("يوجد تحديث جديد للعبة. اضغط تحديث لتنزيله.");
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
            showMenu();
        }
    }
}
