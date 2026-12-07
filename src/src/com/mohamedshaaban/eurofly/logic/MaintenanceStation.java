package com.mohamedshaaban.eurofly.logic;

import java.util.Random;

/** The maintenance workshop: six steps of real work on an aircraft, each with its own tool sound. */
public final class MaintenanceStation implements Station {
    private int step = 0;

    public String name() { return "ورشة صيانة الطيارات"; }

    public String rule() {
        return "قواعد الورشة: فحص بصري، ثم فك غطاء المحرك، ثم عمل ميكانيكي، ثم تغيير القطعة التالفة، ثم إعادة التركيب، ثم اختبار تشغيل قبل التسليم.";
    }

    private static final Task[] STEPS = new Task[] {
        new Task("الطائرة دخلت الورشة. ما أول خطوة؟",
            new String[]{"فحص بصري للمحرك والهيكل وتنظيف بالهواء المضغوط",
                         "فك غطاء المحرك فورًا",
                         "تشغيل المحرك"},
            0,
            "صحيح. الفحص البصري قبل أي فك.",
            "لا. لا فك ولا تشغيل قبل الفحص البصري.",
            null, null, null, "air_compressor"),
        new Task("الفحص انتهى. ما التالي؟",
            new String[]{"فك غطاء المحرك بالمفك وبالترتيب",
                         "خلع الغطاء باليد",
                         "ضرب الغطاء بمفتاح صدمة"},
            0,
            "صحيح. المفك وبالترتيب.",
            "لا. الغطاء يُفك بالمفك وبالترتيب.",
            null, null, null, "panel_open"),
        new Task("الفحص أظهر صامولة مرتخية.",
            new String[]{"شدها بمفتاح ربط بالعزم المناسب",
                         "شدها بمفتاح صدمة بأقصى قوة",
                         "تركها كما هي"},
            0,
            "صحيح. العزم المناسب هو الصح.",
            "لا. الصدمة بأقصى قوة تُتلف الصامولة.",
            null, null, null, "wrench"),
        new Task("القطعة تالفة وتحتاج تغييرًا.",
            new String[]{"تغييرها بقطعة أصلية مطابقة",
                         "تركيب أي قطعة متاحة",
                         "تجاهل التلف"},
            0,
            "صحيح. القطعة الأصلية المطابقة فقط.",
            "لا. لا قطعة عشوائية في الطائرة.",
            null, null, null, "screwdriver"),
        new Task("تم تغيير القطعة. ما التالي؟",
            new String[]{"إعادة تركيب الغطاء وشد المسامير بالترتيب",
                         "ترك الغطاء مفتوحًا",
                         "تسليم الطائرة كما هي"},
            0,
            "صحيح. الإغلاق بالترتيب جزء من العمل.",
            "لا. لا تسليم بطائرة مفتوحة.",
            null, null, null, "hammer_tap"),
        new Task("قبل تسليم الطائرة.",
            new String[]{"تشغيل المحرك ومراقبة القراءات ثم إيقافه",
                         "تسليمها بدون اختبار",
                         "تشغيل المحرك وتركه يعمل"},
            0,
            "صحيح. اختبار تشغيل ثم إيقاف.",
            "لا. لا تسليم بدون اختبار، ولا محرك يبقى شغالًا.",
            null, null, null, "eng_spoolup")
    };

    public Task next(Random random) { Task t = STEPS[step % STEPS.length]; step++; return t; }
    public int stepCount() { return STEPS.length; }
    public void reset() { step = 0; }
}
