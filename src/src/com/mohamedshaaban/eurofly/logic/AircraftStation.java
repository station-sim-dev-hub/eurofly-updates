package com.mohamedshaaban.eurofly.logic;

import java.util.Random;

/** Receiving and preparing an aircraft: the five ground steps happen in a fixed order. */
public final class AircraftStation implements Station {
    private int step = 0;
    public String name() { return "استقبال الطيارات"; }
    public String rule() {
        return "قاعدة الطيارة: الترتيب ثابت. توصيل الجسر، نزول المسافرين، تنظيف وتفتيش الكابينة، تزويد الوقود، تحميل الشنط، وبعدين الإقلاع.";
    }
    private static final Task[] STEPS = new Task[] {
        new Task("الطيارة لسه واصلة والمسافرين لسه جوه. أول خطوة إيه؟",
            new String[]{"نوصّل الجسر", "نزود وقود", "نحمّل شنط"}, 0,
            "صح. الجسر الأول عشان المسافرين ينزلوا.",
            "لأ. مينفعش وقود ولا شنط والمسافرين لسه جوه.",
            "door_latch", "ui_error"),
        new Task("المسافرين نزلوا. الخطوة اللي بعدها؟",
            new String[]{"تنظيف وتفتيش الكابينة", "الإقلاع", "تحميل الشنط"}, 0,
            "صح. الكابينة تتنضف وتتفتش الأول.",
            "لأ. الكابينة لسه محتاجة تنظيف وتفتيش.",
            "conveyor", "ui_error"),
        new Task("الكابينة اتظبطت. بعدها إيه؟",
            new String[]{"تزويد الوقود", "الإقلاع", "نزول مسافرين"}, 0,
            "صح. الوقود بعد التجهيز.",
            "لأ. الوقود هو الخطوة اللي بعد التجهيز.",
            "eng_spoolup", "ui_error"),
        new Task("الوقود خلص. بعدها إيه؟",
            new String[]{"تحميل الشنط", "الإقلاع", "توصيل الجسر"}, 0,
            "صح. الشنط تتحمل قبل الإقلاع.",
            "لأ. الشنط لسه ما اتحملتش.",
            "conveyor", "ui_error"),
        new Task("الشنط اتحملت والجسر اتشال. آخر خطوة؟",
            new String[]{"الإقلاع", "تزويد وقود", "تنظيف الكابينة"}, 0,
            "صح. كده الطيارة جاهزة للإقلاع.",
            "لأ. كل حاجة خلصت، فاضل الإقلاع.",
            "eng_turbofan", "ui_error")
    };
    public Task next(Random random) {
        Task t = STEPS[step % STEPS.length];
        step++;
        return t;
    }
    public void reset() { step = 0; }
}
