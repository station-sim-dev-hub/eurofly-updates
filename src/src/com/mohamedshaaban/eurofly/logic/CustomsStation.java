package com.mohamedshaaban.eurofly.logic;

import java.util.Random;

public final class CustomsStation implements Station {
    public String name() { return "الجمارك"; }
    public String rule() {
        return "قاعدة الجمارك: السوائل أكتر من لتر ممنوعة والزيادة بتتصادر، والمنتجات الطازجة زي اللحمة والخضار ممنوعة. الأجهزة الإلكترونية والبن والشاي والأكل المعلب مسموحين.";
    }
    private static final Task[] CASES = new Task[] {
        new Task("شنطة فيها لابتوب وشاحن.",
            new String[]{"سماح", "مصادرة اللابتوب", "تحويل لغرفة التفتيش"}, 0,
            "صح. الأجهزة مسموحة.",
            "لأ. اللابتوب مسموح، مفيش مصادرة.",
            "beep_scan", "ui_error"),
        new Task("شنطة فيها تلات لتر عطر.",
            new String[]{"مصادرة السوائل الزيادة", "سماح", "تحويله للشرطة"}, 0,
            "صح. أكتر من لتر ممنوع، الزيادة بتتصادر.",
            "لأ. تلات لتر أكتر من المسموح.",
            "beep_scan", "ui_error"),
        new Task("شنطة فيها طماطم ولحمة طازجة.",
            new String[]{"مصادرة المنتجات الطازجة", "سماح", "اطلب رسوم"}, 0,
            "صح. المنتجات الطازجة ممنوعة.",
            "لأ. اللحمة والطماطم الطازجة ممنوعة.",
            "beep_scan", "ui_error"),
        new Task("شنطة فيها كيلو بن جاف وأكياس شاي.",
            new String[]{"سماح", "مصادرة", "تحويل لغرفة التفتيش"}, 0,
            "صح. البن والشاي مسموحين.",
            "لأ. البن والشاي مسموحين.",
            "beep_scan", "ui_error"),
        new Task("شنطة فيها لتر مية بالظبط وعلبة شوكولاتة.",
            new String[]{"سماح", "مصادرة", "اطلب رسوم"}, 0,
            "صح. لتر بالظبط مسموح.",
            "لأ. لتر بالظبط مسموح، مفيش مصادرة.",
            "beep_scan", "ui_error")
    };
    public Task next(Random random) { return CASES[random.nextInt(CASES.length)]; }
}
