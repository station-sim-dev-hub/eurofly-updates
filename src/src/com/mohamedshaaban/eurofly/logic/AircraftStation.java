package com.mohamedshaaban.eurofly.logic;

import java.util.Random;

/** Receiving and preparing an aircraft: the ground steps happen in a fixed order. */
public final class AircraftStation implements Station {
    private int step = 0;
    public String name() { return "استقبال الطائرات"; }
    public String rule() {
        return "قاعدة الطائرة: الترتيب ثابت. توصيل الجسر، ثم نزول المسافرين، ثم تنظيف الكابينة وتفتيشها، ثم تزويد الوقود، ثم تحميل الحقائب، ثم الإقلاع.";
    }
    private static final Task[] STEPS = new Task[] {
        new Task("الطائرة وصلت للتو والمسافرون ما زالوا في الداخل. ما الخطوة الأولى؟",
            new String[]{"توصيل الجسر", "تزويد الوقود", "تحميل الحقائب"}, 0,
            "صحيح. الجسر أولًا لينزل المسافرون.",
            "لا. لا وقود ولا حقائب والمسافرون في الداخل.",
            "door_latch", "ui_error"),
        new Task("نزل المسافرون. ما الخطوة التالية؟",
            new String[]{"تنظيف الكابينة وتفتيشها", "الإقلاع", "تحميل الحقائب"}, 0,
            "صحيح. الكابينة تُنظف وتُفتش أولًا.",
            "لا. الكابينة ما زالت تحتاج تنظيفًا وتفتيشًا.",
            "conveyor", "ui_error"),
        new Task("تم تجهيز الكابينة. ما التالي؟",
            new String[]{"تزويد الوقود", "الإقلاع", "نزول المسافرين"}, 0,
            "صحيح. الوقود بعد التجهيز.",
            "لا. الوقود هو الخطوة التالية للتجهيز.",
            "eng_spoolup", "ui_error"),
        new Task("انتهى التزويد بالوقود. ما التالي؟",
            new String[]{"تحميل الحقائب", "الإقلاع", "توصيل الجسر"}, 0,
            "صحيح. الحقائب تُحمّل قبل الإقلاع.",
            "لا. الحقائب لم تُحمّل بعد.",
            "conveyor", "ui_error"),
        new Task("حُمّلت الحقائب وأُزيل الجسر. ما الخطوة الأخيرة؟",
            new String[]{"الإقلاع", "تزويد الوقود", "تنظيف الكابينة"}, 0,
            "صحيح. الطائرة جاهزة للإقلاع.",
            "لا. كل شيء انتهى، وبقي الإقلاع.",
            "eng_turbofan", "ui_error")
    };
    public Task next(Random random) {
        Task t = STEPS[step % STEPS.length];
        step++;
        return t;
    }
    public void reset() { step = 0; }
}
